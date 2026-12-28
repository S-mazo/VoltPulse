use std::fs;
use std::path::Path;

const CPUFREQ_EMA_ALPHA: f64 = 0.35;
const MAX_CPU_SCAN: i32 = 32;

#[derive(Debug, Clone, Copy, Default, PartialEq)]
pub struct MemInfo {
    pub total_mb: f64,
    pub used_mb: f64,
    pub available_mb: f64,
    pub cached_mb: f64,
    pub zram_total_mb: f64,
    pub zram_used_mb: f64,
}

#[derive(Debug, Clone, Copy, Default, PartialEq, Eq)]
pub struct CpuCoreSample {
    pub index: i32,
    pub min_khz: i32,
    pub cur_khz: i32,
    pub max_khz: i32,
}

#[derive(Debug, Clone, Copy, Default, PartialEq, Eq)]
pub struct CpuStatSample {
    pub total: u64,
    pub idle: u64,
}

#[derive(Debug, Default)]
pub struct LinuxTelemetryState {
    prev_stat: Option<CpuStatSample>,
    cpufreq_ema: Option<f64>,
    last_cores: Vec<CpuCoreSample>,
}

impl LinuxTelemetryState {
    pub fn new() -> Self {
        Self::default()
    }

    pub fn last_cores(&self) -> &[CpuCoreSample] {
        &self.last_cores
    }

    /// Returns `(usage_pct, core_count, avg_freq_mhz, max_freq_mhz, source_code, cores)`.
    /// `source_code`: 0 = unavailable, 1 = /proc/stat, 2 = cpufreq estimate.
    pub fn sample_cpu(&mut self) -> (f64, i32, i32, i32, i32, Vec<CpuCoreSample>) {
        let cores = read_cpu_cores();
        self.last_cores = cores.clone();
        let core_count = cores.len() as i32;

        let mut cur_sum_khz = 0.0_f64;
        let mut cur_count = 0_usize;
        let mut max_khz_overall = 0_i32;

        for core in &cores {
            if core.cur_khz > 0 {
                cur_sum_khz += core.cur_khz as f64;
                cur_count += 1;
            }
            if core.max_khz > max_khz_overall {
                max_khz_overall = core.max_khz;
            }
        }

        let avg_freq_mhz = if cur_count > 0 {
            ((cur_sum_khz / cur_count as f64) / 1000.0).round() as i32
        } else {
            0
        };
        let max_freq_mhz = max_khz_overall / 1000;

        match read_proc_stat_sample() {
            Some(curr) => {
                if let Some(prev) = self.prev_stat.replace(curr) {
                    if let Some(usage) = cpu_usage_from_stat_delta(prev, curr) {
                        return (usage, core_count, avg_freq_mhz, max_freq_mhz, 1, cores);
                    }
                }
            }
            None => {
                self.prev_stat = None;
            }
        }

        if let Some(raw_pct) = cpufreq_weighted_load(&cores) {
            let smoothed = match self.cpufreq_ema {
                Some(prev) => prev + CPUFREQ_EMA_ALPHA * (raw_pct - prev),
                None => raw_pct,
            }
            .clamp(0.0, 100.0);
            self.cpufreq_ema = Some(smoothed);
            return (smoothed, core_count, avg_freq_mhz, max_freq_mhz, 2, cores);
        }

        (0.0, core_count, avg_freq_mhz, max_freq_mhz, 0, cores)
    }
}

pub fn parse_meminfo(contents: &str) -> MemInfo {
    let mut mem_total = 0_u64;
    let mut mem_available: Option<u64> = None;
    let mut mem_free = 0_u64;
    let mut buffers = 0_u64;
    let mut cached = 0_u64;
    let mut swap_total = 0_u64;
    let mut swap_free = 0_u64;

    for line in contents.lines() {
        let Some((key, rest)) = line.split_once(':') else {
            continue;
        };
        let Some(val_token) = rest.split_whitespace().next() else {
            continue;
        };
        let Ok(val_kb) = val_token.parse::<u64>() else {
            continue;
        };
        match key.trim() {
            "MemTotal" => mem_total = val_kb,
            "MemAvailable" => mem_available = Some(val_kb),
            "MemFree" => mem_free = val_kb,
            "Buffers" => buffers = val_kb,
            "Cached" => cached = val_kb,
            "SwapTotal" => swap_total = val_kb,
            "SwapFree" => swap_free = val_kb,
            _ => {}
        }
    }

    let available_kb =
        mem_available.unwrap_or_else(|| mem_free.saturating_add(buffers).saturating_add(cached));
    let used_kb = mem_total.saturating_sub(available_kb);
    let zram_used_kb = swap_total.saturating_sub(swap_free);

    MemInfo {
        total_mb: mem_total as f64 / 1024.0,
        used_mb: used_kb as f64 / 1024.0,
        available_mb: available_kb as f64 / 1024.0,
        cached_mb: cached as f64 / 1024.0,
        zram_total_mb: swap_total as f64 / 1024.0,
        zram_used_mb: zram_used_kb as f64 / 1024.0,
    }
}

pub fn parse_uptime_seconds(contents: &str) -> f64 {
    contents
        .split_whitespace()
        .next()
        .and_then(|token| token.parse::<f64>().ok())
        .filter(|v| v.is_finite() && *v >= 0.0)
        .unwrap_or(0.0)
}

pub fn parse_proc_stat(contents: &str) -> Option<CpuStatSample> {
    let line = contents.lines().find(|l| l.starts_with("cpu "))?;
    let fields: Vec<u64> = line
        .split_whitespace()
        .skip(1)
        .map_while(|t| t.parse::<u64>().ok())
        .collect();
    if fields.len() < 4 {
        return None;
    }
    let total = fields.iter().copied().fold(0_u64, u64::saturating_add);
    let idle = fields[3].saturating_add(fields.get(4).copied().unwrap_or(0));
    Some(CpuStatSample { total, idle })
}

pub fn cpu_usage_from_stat_delta(prev: CpuStatSample, curr: CpuStatSample) -> Option<f64> {
    let delta_total = curr.total.saturating_sub(prev.total);
    if delta_total == 0 {
        return None;
    }
    let delta_idle = curr.idle.saturating_sub(prev.idle).min(delta_total);
    Some(((delta_total - delta_idle) as f64 / delta_total as f64 * 100.0).clamp(0.0, 100.0))
}

pub fn cpufreq_weighted_load(cores: &[CpuCoreSample]) -> Option<f64> {
    let mut weighted_sum = 0.0_f64;
    let mut weight_total = 0.0_f64;
    for core in cores {
        if core.max_khz > 0 && core.cur_khz >= 0 {
            let norm = if core.max_khz > core.min_khz {
                ((core.cur_khz - core.min_khz) as f64 / (core.max_khz - core.min_khz) as f64)
                    .clamp(0.0, 1.0)
            } else {
                (core.cur_khz as f64 / core.max_khz as f64).clamp(0.0, 1.0)
            };
            let weight = core.max_khz as f64;
            weighted_sum += norm * weight;
            weight_total += weight;
        }
    }
    if weight_total > 0.0 {
        Some(((weighted_sum / weight_total) * 100.0).clamp(0.0, 100.0))
    } else {
        None
    }
}

pub fn read_meminfo() -> MemInfo {
    fs::read_to_string("/proc/meminfo")
        .map(|s| parse_meminfo(&s))
        .unwrap_or_default()
}

pub fn read_uptime_seconds() -> f64 {
    fs::read_to_string("/proc/uptime")
        .map(|s| parse_uptime_seconds(&s))
        .unwrap_or(0.0)
}

pub fn read_proc_stat_sample() -> Option<CpuStatSample> {
    let contents = fs::read_to_string("/proc/stat").ok()?;
    parse_proc_stat(&contents)
}

pub fn read_cpu_cores() -> Vec<CpuCoreSample> {
    let mut cores = Vec::new();
    for idx in 0..MAX_CPU_SCAN {
        let base = format!("/sys/devices/system/cpu/cpu{idx}");
        if !Path::new(&base).exists() {
            continue;
        }
        let min_khz = read_i32_file(&format!("{base}/cpufreq/cpuinfo_min_freq")).unwrap_or(0);
        let cur_khz = read_i32_file(&format!("{base}/cpufreq/scaling_cur_freq")).unwrap_or(0);
        let max_khz = read_i32_file(&format!("{base}/cpufreq/cpuinfo_max_freq")).unwrap_or(0);
        cores.push(CpuCoreSample {
            index: idx,
            min_khz,
            cur_khz,
            max_khz,
        });
    }
    cores
}

fn read_i32_file(path: &str) -> Option<i32> {
    fs::read_to_string(path).ok()?.trim().parse::<i32>().ok()
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn parses_xiaomi_23117ra68g_meminfo() {
        let sample = "\
MemTotal:        7832504 kB
MemFree:           99668 kB
MemAvailable:    2105000 kB
Buffers:            1436 kB
Cached:          2125728 kB
SwapTotal:       8388604 kB
SwapFree:        5251924 kB
";
        let mem = parse_meminfo(sample);
        assert!((mem.total_mb - 7832504.0 / 1024.0).abs() < 1e-6);
        assert!((mem.available_mb - 2105000.0 / 1024.0).abs() < 1e-6);
        assert!((mem.used_mb - (7832504.0 - 2105000.0) / 1024.0).abs() < 1e-6);
        assert!((mem.cached_mb - 2125728.0 / 1024.0).abs() < 1e-6);
        assert!((mem.zram_total_mb - 8388604.0 / 1024.0).abs() < 1e-6);
        assert!((mem.zram_used_mb - (8388604.0 - 5251924.0) / 1024.0).abs() < 1e-6);
    }

    #[test]
    fn meminfo_falls_back_when_mem_available_missing() {
        let sample = "\
MemTotal:        4096 kB
MemFree:          512 kB
Buffers:          256 kB
Cached:           256 kB
SwapTotal:       1024 kB
SwapFree:         512 kB
";
        let mem = parse_meminfo(sample);
        assert!((mem.available_mb - 1.0).abs() < 1e-6);
        assert!((mem.used_mb - 3.0).abs() < 1e-6);
        assert!((mem.zram_used_mb - 0.5).abs() < 1e-6);
    }

    #[test]
    fn parses_uptime_and_handles_invalid() {
        assert!((parse_uptime_seconds("12345.67 98765.43\n") - 12345.67).abs() < 1e-6);
        assert_eq!(parse_uptime_seconds(""), 0.0);
        assert_eq!(parse_uptime_seconds("-5.0 1.0"), 0.0);
        assert_eq!(parse_uptime_seconds("NaN 1.0"), 0.0);
    }

    #[test]
    fn parses_proc_stat_and_computes_delta() {
        let stat1 = "\
cpu  100 10 50 800 40 0 0 0 0 0
cpu0 50 5 25 400 20 0 0 0 0 0
";
        let stat2 = "\
cpu  160 10 90 890 50 0 0 0 0 0
cpu0 80 5 45 445 25 0 0 0 0 0
";
        let s1 = parse_proc_stat(stat1).unwrap();
        let s2 = parse_proc_stat(stat2).unwrap();
        assert_eq!(
            s1,
            CpuStatSample {
                total: 1000,
                idle: 840
            }
        );
        assert_eq!(
            s2,
            CpuStatSample {
                total: 1200,
                idle: 940
            }
        );
        // delta_total = 200, delta_idle = 100 => 50.0%
        let usage = cpu_usage_from_stat_delta(s1, s2).unwrap();
        assert!((usage - 50.0).abs() < 1e-6);
        assert!(cpu_usage_from_stat_delta(s2, s2).is_none());
    }

    #[test]
    fn computes_weighted_cpufreq_load() {
        let cores = vec![
            CpuCoreSample {
                index: 0,
                min_khz: 500_000,
                cur_khz: 1_000_000,
                max_khz: 2_000_000,
            },
            CpuCoreSample {
                index: 1,
                min_khz: 500_000,
                cur_khz: 2_500_000,
                max_khz: 2_500_000,
            },
        ];
        // core 0: (500/1500) = 1/3, weight 2.0; core 1: 1.0, weight 2.5
        let expected = ((1.0 / 3.0 * 2.0 + 1.0 * 2.5) / 4.5) * 100.0;
        let actual = cpufreq_weighted_load(&cores).unwrap();
        assert!((actual - expected).abs() < 1e-6);
    }
}
