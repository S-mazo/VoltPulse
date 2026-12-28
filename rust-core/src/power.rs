const DEFAULT_DESIGN_CAPACITY_MAH: f64 = 5000.0;
const POWER_EMA_ALPHA: f64 = 0.30;
const MICROAMP_LATCH_THRESHOLD: u64 = 20_000;
const CHARGE_COUNTER_UAH_THRESHOLD: i64 = 100_000;

pub const POLARITY_AUTO: i32 = 0;
pub const POLARITY_INVERT: i32 = 1;
pub const POLARITY_NORMAL: i32 = 2;

pub const TIER_DISCHARGING: i32 = 0;
pub const TIER_FULL: i32 = 1;
pub const TIER_TRICKLE: i32 = 2;
pub const TIER_STANDARD: i32 = 3;
pub const TIER_FAST: i32 = 4;
pub const TIER_SUPER_FAST: i32 = 5;
pub const TIER_HYPER_CHARGE: i32 = 6;
pub const TIER_WIRELESS: i32 = 7;

#[derive(Debug, Clone, Copy, Default)]
pub struct PowerSample {
    pub watts_instant: f64,
    pub watts_smoothed: f64,
    pub current_ma_instant: f64,
    pub current_ma_smoothed: f64,
    pub voltage_v: f64,
    pub temperature_c: f64,
    pub eta_seconds: f64,
    pub charge_tier_code: i32,
    pub estimated_capacity_mah: f64,
    pub health_pct: f64,
    pub peak_watts: f64,
    pub avg_watts: f64,
    pub max_temp_c: f64,
    pub mah_delta: f64,
    pub session_duration_sec: f64,
    pub max_charger_watts: f64,
}

#[derive(Debug, Default)]
struct SessionTracker {
    start_ts_ms: Option<i64>,
    last_ts_ms: Option<i64>,
    last_abs_current_ma: Option<f64>,
    peak_watts: f64,
    watts_sum: f64,
    sample_count: u64,
    max_temp_c: f64,
    has_temp: bool,
    mah_delta: f64,
    duration_sec: f64,
}

impl SessionTracker {
    fn reset(&mut self) {
        *self = Self::default();
    }

    fn update(
        &mut self,
        timestamp_ms: i64,
        temp_c: f64,
        valid_current: Option<(f64, f64)>,
    ) {
        let start = *self.start_ts_ms.get_or_insert(timestamp_ms);
        if timestamp_ms >= start {
            self.duration_sec = (timestamp_ms - start) as f64 / 1000.0;
        }
        if !self.has_temp || temp_c > self.max_temp_c {
            self.max_temp_c = temp_c;
            self.has_temp = true;
        }
        if let Some((current_ma_instant, watts_instant)) = valid_current {
            let abs_watts = watts_instant.abs();
            if abs_watts > self.peak_watts {
                self.peak_watts = abs_watts;
            }
            self.watts_sum += abs_watts;
            self.sample_count += 1;

            let abs_cur = current_ma_instant.abs();
            if let (Some(prev_ts), Some(prev_abs_cur)) =
                (self.last_ts_ms, self.last_abs_current_ma)
            {
                let dt_ms = timestamp_ms - prev_ts;
                if dt_ms > 0 {
                    let dt_hours = dt_ms as f64 / 3_600_000.0;
                    self.mah_delta += 0.5 * (prev_abs_cur + abs_cur) * dt_hours;
                }
            }
            self.last_ts_ms = Some(timestamp_ms);
            self.last_abs_current_ma = Some(abs_cur);
        }
    }

    fn avg_watts(&self) -> f64 {
        if self.sample_count > 0 {
            self.watts_sum / self.sample_count as f64
        } else {
            0.0
        }
    }
}

#[derive(Debug)]
pub struct PowerEngine {
    design_capacity_mah: f64,
    eta_target_pct: i32,
    polarity_mode: i32,
    is_microamps: bool,
    invert_polarity: Option<bool>,
    prev_is_charging: Option<bool>,
    current_ma_ema: Option<f64>,
    watts_ema: Option<f64>,
    last_current_ma: f64,
    last_charge_counter_mah: f64,
    session: SessionTracker,
}

impl PowerEngine {
    pub fn new(design_capacity_mah: f64) -> Self {
        let cap = if design_capacity_mah.is_finite() && design_capacity_mah > 0.0 {
            design_capacity_mah
        } else {
            DEFAULT_DESIGN_CAPACITY_MAH
        };
        Self {
            design_capacity_mah: cap,
            eta_target_pct: 100,
            polarity_mode: POLARITY_AUTO,
            is_microamps: false,
            invert_polarity: None,
            prev_is_charging: None,
            current_ma_ema: None,
            watts_ema: None,
            last_current_ma: 0.0,
            last_charge_counter_mah: 0.0,
            session: SessionTracker::default(),
        }
    }

    pub fn configure(
        &mut self,
        design_capacity_mah: f64,
        eta_target_pct: i32,
        polarity_mode: i32,
    ) {
        if design_capacity_mah.is_finite() && design_capacity_mah > 0.0 {
            self.design_capacity_mah = design_capacity_mah;
        }
        self.eta_target_pct = eta_target_pct.clamp(50, 100);
        if polarity_mode != self.polarity_mode {
            self.polarity_mode = match polarity_mode {
                POLARITY_INVERT => POLARITY_INVERT,
                POLARITY_NORMAL => POLARITY_NORMAL,
                _ => POLARITY_AUTO,
            };
            if self.polarity_mode == POLARITY_AUTO {
                self.invert_polarity = None;
            }
        }
    }

    pub fn reset_session(&mut self) {
        self.session.reset();
    }

    #[allow(clippy::too_many_arguments)]
    pub fn ingest(
        &mut self,
        timestamp_ms: i64,
        level_pct: i32,
        is_charging: bool,
        is_full: bool,
        plugged: i32,
        voltage_mv: i32,
        temp_tenths_c: i32,
        raw_current_now: i64,
        raw_charge_counter: i64,
        android_eta_ms: i64,
        max_charger_ua: i64,
        max_charger_uv: i64,
    ) -> PowerSample {
        let clamped_level = level_pct.clamp(0, 100);
        let voltage_v = if voltage_mv > 0 {
            voltage_mv as f64 / 1000.0
        } else {
            0.0
        };
        let temperature_c = temp_tenths_c as f64 / 10.0;

        if let Some(prev) = self.prev_is_charging {
            if prev != is_charging {
                self.current_ma_ema = None;
                self.watts_ema = None;
                self.session.reset();
            }
        }
        self.prev_is_charging = Some(is_charging);

        let valid_current = if raw_current_now == i64::MIN || raw_current_now == i64::MAX {
            None
        } else {
            if raw_current_now.unsigned_abs() >= MICROAMP_LATCH_THRESHOLD {
                self.is_microamps = true;
            }
            let raw_ma = if self.is_microamps {
                raw_current_now as f64 / 1000.0
            } else {
                raw_current_now as f64
            };
            let current_ma = self.normalize_polarity(raw_ma, is_charging, is_full, plugged);
            let watts = voltage_v * current_ma / 1000.0;
            self.last_current_ma = current_ma;
            self.current_ma_ema = Some(match self.current_ma_ema {
                Some(prev) => prev + POWER_EMA_ALPHA * (current_ma - prev),
                None => current_ma,
            });
            self.watts_ema = Some(match self.watts_ema {
                Some(prev) => prev + POWER_EMA_ALPHA * (watts - prev),
                None => watts,
            });
            Some((current_ma, watts))
        };

        let (current_ma_instant, watts_instant) = match valid_current {
            Some(pair) => pair,
            None => (
                self.last_current_ma,
                voltage_v * self.last_current_ma / 1000.0,
            ),
        };
        let current_ma_smoothed = self.current_ma_ema.unwrap_or(current_ma_instant);
        let watts_smoothed = self.watts_ema.unwrap_or(watts_instant);

        let charge_counter_mah = if raw_charge_counter > CHARGE_COUNTER_UAH_THRESHOLD {
            raw_charge_counter as f64 / 1000.0
        } else if raw_charge_counter >= 50 {
            raw_charge_counter as f64
        } else {
            0.0
        };
        if charge_counter_mah > 50.0 {
            self.last_charge_counter_mah = charge_counter_mah;
        }
        let effective_counter_mah = self.last_charge_counter_mah;

        let estimated_capacity_mah = if effective_counter_mah > 50.0 && clamped_level >= 5 {
            effective_counter_mah / (clamped_level as f64 / 100.0)
        } else {
            self.design_capacity_mah
        };

        let health_pct = if self.design_capacity_mah > 500.0
            && effective_counter_mah > 50.0
            && clamped_level >= 15
        {
            ((estimated_capacity_mah / self.design_capacity_mah) * 100.0)
                .round()
                .clamp(1.0, 100.0)
        } else {
            -1.0
        };

        let charge_tier_code = classify_charge_tier(
            is_charging,
            is_full,
            plugged,
            watts_smoothed,
            watts_instant,
        );

        let eta_seconds = self.estimate_eta_seconds(
            clamped_level,
            is_charging,
            is_full,
            estimated_capacity_mah,
            current_ma_smoothed,
            current_ma_instant,
            android_eta_ms,
        );

        self.session.update(timestamp_ms, temperature_c, valid_current);

        let max_charger_watts = if max_charger_ua > 0 && max_charger_uv > 0 {
            (max_charger_ua as f64 / 1_000_000.0) * (max_charger_uv as f64 / 1_000_000.0)
        } else {
            0.0
        };

        PowerSample {
            watts_instant,
            watts_smoothed,
            current_ma_instant,
            current_ma_smoothed,
            voltage_v,
            temperature_c,
            eta_seconds,
            charge_tier_code,
            estimated_capacity_mah,
            health_pct,
            peak_watts: self.session.peak_watts,
            avg_watts: self.session.avg_watts(),
            max_temp_c: self.session.max_temp_c,
            mah_delta: self.session.mah_delta,
            session_duration_sec: self.session.duration_sec,
            max_charger_watts,
        }
    }

    fn normalize_polarity(
        &mut self,
        raw_ma: f64,
        is_charging: bool,
        is_full: bool,
        plugged: i32,
    ) -> f64 {
        match self.polarity_mode {
            POLARITY_INVERT => -raw_ma,
            POLARITY_NORMAL => raw_ma,
            _ => {
                if !is_charging && !is_full {
                    if raw_ma > 5.0 {
                        self.invert_polarity = Some(true);
                    } else if raw_ma < -5.0 {
                        self.invert_polarity = Some(false);
                    }
                } else if is_charging && plugged == 1 {
                    if raw_ma < -50.0 {
                        self.invert_polarity = Some(true);
                    } else if raw_ma > 50.0 {
                        self.invert_polarity = Some(false);
                    }
                }
                if self.invert_polarity.unwrap_or(false) {
                    -raw_ma
                } else {
                    raw_ma
                }
            }
        }
    }

    #[allow(clippy::too_many_arguments)]
    fn estimate_eta_seconds(
        &self,
        level_pct: i32,
        is_charging: bool,
        is_full: bool,
        estimated_capacity_mah: f64,
        current_ma_smoothed: f64,
        current_ma_instant: f64,
        android_eta_ms: i64,
    ) -> f64 {
        let target = self.eta_target_pct.clamp(50, 100);
        if is_full || (is_charging && level_pct >= target) {
            return 0.0;
        }
        let cap = if estimated_capacity_mah > 1000.0 && estimated_capacity_mah < 12_000.0 {
            estimated_capacity_mah
        } else {
            self.design_capacity_mah
        };
        let current_abs = if current_ma_smoothed.abs() >= 50.0 {
            current_ma_smoothed.abs()
        } else {
            current_ma_instant.abs()
        };

        if is_charging {
            if current_abs >= 50.0 && cap > 0.0 {
                let cc_end = target.min(80);
                let cc_pct = (cc_end - level_pct).max(0) as f64;
                let cv_start = level_pct.max(80);
                let cv_pct = (target - cv_start).max(0) as f64;
                let taper_factor = if level_pct < 80 {
                    1.45
                } else {
                    let t = ((level_pct - 80) as f64 / 18.0).clamp(0.0, 1.0);
                    1.45 + (1.10 - 1.45) * t
                };
                let cc_hours = (cap * (cc_pct / 100.0)) / current_abs;
                let cv_hours = (cap * (cv_pct / 100.0) * taper_factor) / current_abs;
                let model_sec = ((cc_hours + cv_hours) * 3600.0).clamp(0.0, 86_400.0);
                if target == 100 && android_eta_ms > 0 {
                    (0.55 * (android_eta_ms as f64 / 1000.0) + 0.45 * model_sec)
                        .clamp(0.0, 86_400.0)
                } else {
                    model_sec
                }
            } else if target == 100 && android_eta_ms > 0 {
                (android_eta_ms as f64 / 1000.0).clamp(0.0, 86_400.0)
            } else {
                -1.0
            }
        } else if current_abs >= 50.0 && cap > 0.0 {
            let rem_mah = cap * (level_pct as f64 / 100.0);
            ((rem_mah / current_abs) * 3600.0).clamp(0.0, 604_800.0)
        } else {
            -1.0
        }
    }
}

fn classify_charge_tier(
    is_charging: bool,
    is_full: bool,
    plugged: i32,
    watts_smoothed: f64,
    watts_instant: f64,
) -> i32 {
    if is_full {
        return TIER_FULL;
    }
    if !is_charging {
        return TIER_DISCHARGING;
    }
    if plugged == 4 {
        return TIER_WIRELESS;
    }
    let watts_abs = if watts_smoothed.abs() >= 0.1 {
        watts_smoothed.abs()
    } else {
        watts_instant.abs()
    };
    if watts_abs < 4.0 {
        TIER_TRICKLE
    } else if watts_abs < 12.0 {
        TIER_STANDARD
    } else if watts_abs < 22.0 {
        TIER_FAST
    } else if watts_abs < 40.0 {
        TIER_SUPER_FAST
    } else {
        TIER_HYPER_CHARGE
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn microamp_latching_persists_for_small_readings() {
        let mut engine = PowerEngine::new(5000.0);
        // 3_000_000 uA -> latches to microamps => 3000 mA
        let s1 = engine.ingest(0, 50, true, false, 1, 4000, 300, 3_000_000, 0, -1, 0, 0);
        assert!((s1.current_ma_instant - 3000.0).abs() < 1e-6);
        // Subsequent reading below 20_000 stays latched in uA (12_000 uA = 12 mA)
        let s2 = engine.ingest(1000, 99, true, false, 1, 4350, 300, 12_000, 0, -1, 0, 0);
        assert!((s2.current_ma_instant - 12.0).abs() < 1e-6);
    }

    #[test]
    fn xiaomi_charge_counter_mah_estimation_and_health() {
        let mut engine = PowerEngine::new(5000.0);
        // Xiaomi 23117RA68G reports 2998 (already mAh) at 75%
        let s = engine.ingest(0, 75, false, false, 0, 4000, 310, 450, 2998, -1, 0, 0);
        assert!((s.estimated_capacity_mah - (2998.0 / 0.75)).abs() < 0.01);
        assert!((s.health_pct - 80.0).abs() < 1e-6);

        // Values > 100_000 are converted from uAh to mAh
        let s_uah = engine.ingest(1000, 75, false, false, 0, 4000, 310, 450, 3_750_000, -1, 0, 0);
        assert!((s_uah.estimated_capacity_mah - 5000.0).abs() < 0.01);
        assert!((s_uah.health_pct - 100.0).abs() < 1e-6);
    }

    #[test]
    fn auto_polarity_inverts_oem_conventions() {
        // Discharge positive raw -> inverted to negative
        let mut e1 = PowerEngine::new(5000.0);
        let s1 = e1.ingest(0, 60, false, false, 0, 3900, 300, 500, 0, -1, 0, 0);
        assert!((s1.current_ma_instant + 500.0).abs() < 1e-6);
        assert!(s1.watts_instant < 0.0);

        // Charging negative raw on AC -> inverted to positive
        let mut e2 = PowerEngine::new(5000.0);
        let s2 = e2.ingest(0, 40, true, false, 1, 4100, 320, -2500, 0, -1, 0, 0);
        assert!((s2.current_ma_instant - 2500.0).abs() < 1e-6);
        assert!(s2.watts_instant > 0.0);
        assert_eq!(s2.charge_tier_code, TIER_STANDARD);
    }

    #[test]
    fn ignores_sentinel_current_and_resets_ema_on_plug_flip() {
        let mut engine = PowerEngine::new(5000.0);
        let s1 = engine.ingest(0, 50, true, false, 1, 4000, 300, 2000, 0, -1, 0, 0);
        assert!((s1.current_ma_smoothed - 2000.0).abs() < 1e-6);

        // i64::MIN is ignored without corrupting EMA or panicking
        let s_min = engine.ingest(1000, 50, true, false, 1, 4000, 300, i64::MIN, 0, -1, 0, 0);
        assert!((s_min.current_ma_smoothed - 2000.0).abs() < 1e-6);
        assert!((s_min.current_ma_instant - 2000.0).abs() < 1e-6);

        // EMA smoothing while staying in same charging regime
        let s2 = engine.ingest(2000, 50, true, false, 1, 4000, 300, 4000, 0, -1, 0, 0);
        let expected_ema = 2000.0 + 0.30 * (4000.0 - 2000.0);
        assert!((s2.current_ma_smoothed - expected_ema).abs() < 1e-6);

        // Flip to discharging resets EMA immediately and resets session
        let s3 = engine.ingest(3000, 50, false, false, 0, 3900, 290, 600, 0, -1, 0, 0);
        assert!((s3.current_ma_smoothed + 600.0).abs() < 1e-6);
        assert_eq!(s3.session_duration_sec, 0.0);
        assert!((s3.mah_delta - 0.0).abs() < 1e-6);
    }

    #[test]
    fn eta_cc_cv_blend_and_discharging() {
        let mut engine = PowerEngine::new(5000.0);

        // 50% -> 100% at 2500 mA:
        // cc = 30% = 1500 mAh / 2500 mA = 0.6 h
        // cv = 20% * 1.45 = 1450 mAh / 2500 mA = 0.58 h
        // total = 1.18 h = 4248 s
        let s_100 = engine.ingest(0, 50, true, false, 1, 4000, 300, 2500, 0, -1, 0, 0);
        assert!((s_100.eta_seconds - 4248.0).abs() < 1e-3);

        // Blend with android_eta_ms = 5_000_000 ms (5000 s) when target == 100
        let s_blend = engine.ingest(1000, 50, true, false, 1, 4000, 300, 2500, 0, 5_000_000, 0, 0);
        let expected_blend = 0.55 * 5000.0 + 0.45 * 4248.0;
        assert!((s_blend.eta_seconds - expected_blend).abs() < 1e-3);

        // 75% -> 80% target at 2500 mA (pure CC, no android blend)
        engine.configure(5000.0, 80, POLARITY_AUTO);
        let s_80 = engine.ingest(2000, 75, true, false, 1, 4200, 300, 2500, 0, 5_000_000, 0, 0);
        // 5% = 250 mAh / 2500 mA = 0.1 h = 360 s
        assert!((s_80.eta_seconds - 360.0).abs() < 1e-3);

        // Discharging ETA at 50% and 1000 mA -> 2500 mAh / 1000 mA = 2.5 h = 9000 s
        let s_dis = engine.ingest(3000, 50, false, false, 0, 3800, 300, -1000, 0, -1, 0, 0);
        assert!((s_dis.eta_seconds - 9000.0).abs() < 1e-3);
    }

    #[test]
    fn session_tracker_integrates_mah_and_tracks_peak_watts() {
        let mut engine = PowerEngine::new(5000.0);
        // t = 0: 1000 mA at 4.0 V => 4.0 W
        let s1 = engine.ingest(0, 50, true, false, 1, 4000, 300, 1000, 0, -1, 5_000_000, 11_000_000);
        assert!((s1.max_charger_watts - 55.0).abs() < 1e-6);
        assert!((s1.peak_watts - 4.0).abs() < 1e-6);
        assert!((s1.mah_delta - 0.0).abs() < 1e-6);

        // t = 1800s (0.5h): 3000 mA at 4.0 V => 12.0 W
        // trapezoidal mAh = 0.5 * (1000 + 3000) * 0.5 = 1000 mAh
        let s2 = engine.ingest(1_800_000, 60, true, false, 1, 4000, 355, 3000, 0, -1, 5_000_000, 11_000_000);
        assert!((s2.peak_watts - 12.0).abs() < 1e-6);
        assert!((s2.avg_watts - 8.0).abs() < 1e-6);
        assert!((s2.max_temp_c - 35.5).abs() < 1e-6);
        assert!((s2.mah_delta - 1000.0).abs() < 1e-6);
        assert!((s2.session_duration_sec - 1800.0).abs() < 1e-6);
    }
}
