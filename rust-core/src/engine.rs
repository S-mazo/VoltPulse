use crate::linux_telemetry::{read_meminfo, read_uptime_seconds, LinuxTelemetryState};
use crate::power::PowerEngine;
use crate::ring_buffer::{RingBuffer, DEFAULT_CAPACITY};

pub const SAMPLE_LEN: usize = 32;

pub struct VoltEngine {
    power: PowerEngine,
    linux: LinuxTelemetryState,
    watts_history: RingBuffer,
    current_ma_history: RingBuffer,
    temp_c_history: RingBuffer,
    cpu_pct_history: RingBuffer,
    ram_pct_history: RingBuffer,
}

impl VoltEngine {
    pub fn new(design_capacity_mah: f64, history_capacity: usize) -> Self {
        let cap = if history_capacity == 0 {
            DEFAULT_CAPACITY
        } else {
            history_capacity
        };
        Self {
            power: PowerEngine::new(design_capacity_mah),
            linux: LinuxTelemetryState::new(),
            watts_history: RingBuffer::new(cap),
            current_ma_history: RingBuffer::new(cap),
            temp_c_history: RingBuffer::new(cap),
            cpu_pct_history: RingBuffer::new(cap),
            ram_pct_history: RingBuffer::new(cap),
        }
    }

    pub fn configure(
        &mut self,
        design_capacity_mah: f64,
        eta_target_pct: i32,
        polarity_mode: i32,
    ) {
        self.power
            .configure(design_capacity_mah, eta_target_pct, polarity_mode);
    }

    pub fn reset_session(&mut self) {
        self.power.reset_session();
    }

    #[allow(clippy::too_many_arguments)]
    pub fn ingest_and_sample(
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
    ) -> [f64; SAMPLE_LEN] {
        let p = self.power.ingest(
            timestamp_ms,
            level_pct,
            is_charging,
            is_full,
            plugged,
            voltage_mv,
            temp_tenths_c,
            raw_current_now,
            raw_charge_counter,
            android_eta_ms,
            max_charger_ua,
            max_charger_uv,
        );

        let (cpu_usage_pct, cpu_core_count, cpu_avg_freq_mhz, cpu_max_freq_mhz, cpu_source_code, _cores) =
            self.linux.sample_cpu();
        let mem = read_meminfo();
        let uptime_seconds = read_uptime_seconds();
        let ram_pct = if mem.total_mb > 0.0 {
            (mem.used_mb / mem.total_mb * 100.0).clamp(0.0, 100.0)
        } else {
            0.0
        };

        self.watts_history.push(p.watts_smoothed as f32);
        self.current_ma_history.push(p.current_ma_smoothed as f32);
        self.temp_c_history.push(p.temperature_c as f32);
        self.cpu_pct_history.push(cpu_usage_pct as f32);
        self.ram_pct_history.push(ram_pct as f32);

        let (watts_min, watts_max) = self.watts_history.min_max();
        let (temp_min, temp_max) = self.temp_c_history.min_max();

        [
            p.watts_instant,              // [0]
            p.watts_smoothed,             // [1]
            p.current_ma_instant,         // [2]
            p.current_ma_smoothed,        // [3]
            p.voltage_v,                  // [4]
            p.temperature_c,              // [5]
            p.eta_seconds,                // [6]
            p.charge_tier_code as f64,    // [7]
            p.estimated_capacity_mah,     // [8]
            p.health_pct,                 // [9]
            p.peak_watts,                 // [10]
            p.avg_watts,                  // [11]
            p.max_temp_c,                 // [12]
            p.mah_delta,                  // [13]
            p.session_duration_sec,       // [14]
            cpu_usage_pct,                // [15]
            cpu_core_count as f64,        // [16]
            cpu_avg_freq_mhz as f64,      // [17]
            cpu_max_freq_mhz as f64,      // [18]
            cpu_source_code as f64,       // [19]
            mem.total_mb,                 // [20]
            mem.used_mb,                  // [21]
            mem.available_mb,             // [22]
            mem.cached_mb,                // [23]
            mem.zram_total_mb,            // [24]
            mem.zram_used_mb,             // [25]
            uptime_seconds,               // [26]
            watts_min as f64,             // [27]
            watts_max as f64,             // [28]
            temp_min as f64,              // [29]
            temp_max as f64,              // [30]
            p.max_charger_watts,          // [31]
        ]
    }

    pub fn get_cpu_cores_flat(&self) -> Vec<i32> {
        let cores = self.linux.last_cores();
        let mut out = Vec::with_capacity(cores.len() * 4);
        for core in cores {
            out.push(core.index);
            out.push(core.min_khz);
            out.push(core.cur_khz);
            out.push(core.max_khz);
        }
        out
    }

    pub fn get_history(&self, channel: i32) -> Vec<f32> {
        match channel {
            0 => self.watts_history.as_vec(),
            1 => self.current_ma_history.as_vec(),
            2 => self.temp_c_history.as_vec(),
            3 => self.cpu_pct_history.as_vec(),
            4 => self.ram_pct_history.as_vec(),
            _ => Vec::new(),
        }
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn engine_emits_32_element_layout_and_history_channels() {
        let mut engine = VoltEngine::new(5000.0, 4);
        let s1 = engine.ingest_and_sample(
            1000, 75, true, false, 1, 4200, 335, 3000, 2998, -1, 3_000_000, 9_000_000,
        );
        assert_eq!(s1.len(), 32);
        assert!((s1[0] - 12.6).abs() < 1e-6);
        assert!((s1[1] - 12.6).abs() < 1e-6);
        assert!((s1[2] - 3000.0).abs() < 1e-6);
        assert!((s1[4] - 4.2).abs() < 1e-6);
        assert!((s1[5] - 33.5).abs() < 1e-6);
        assert!((s1[27] - 12.6).abs() < 1e-4);
        assert!((s1[28] - 12.6).abs() < 1e-4);
        assert!((s1[29] - 33.5).abs() < 1e-4);
        assert!((s1[30] - 33.5).abs() < 1e-4);
        assert!((s1[31] - 27.0).abs() < 1e-6);

        assert_eq!(engine.get_history(0).len(), 1);
        assert_eq!(engine.get_history(1).len(), 1);
        assert_eq!(engine.get_history(2).len(), 1);
        assert_eq!(engine.get_history(3).len(), 1);
        assert_eq!(engine.get_history(4).len(), 1);
        assert!(engine.get_history(99).is_empty());
    }
}
