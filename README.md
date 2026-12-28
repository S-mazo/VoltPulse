<div align="center">

**English** · [Español](README.es.md)

<img src="docs/icon.svg" alt="VoltPulse" width="76" height="76" />

# VoltPulse

**Ultra-lightweight Android charging, thermal, CPU & RAM monitor powered by a zero-unsafe-block Rust JNI core and Jetpack Compose.**

**[Live Website: voltpulse.s-mazo.tech](https://voltpulse.s-mazo.tech)** · **[Latest Release](https://github.com/S-mazo/VoltPulse/releases/latest)**

[![CI](https://github.com/S-mazo/VoltPulse/actions/workflows/ci.yml/badge.svg)](https://github.com/S-mazo/VoltPulse/actions/workflows/ci.yml)
[![Pages](https://github.com/S-mazo/VoltPulse/actions/workflows/pages.yml/badge.svg)](https://voltpulse.s-mazo.tech)
[![Release](https://img.shields.io/github/v/release/S-mazo/VoltPulse?style=flat-square&label=Release&color=2563EB)](https://github.com/S-mazo/VoltPulse/releases/latest)
[![Downloads](https://img.shields.io/github/downloads/S-mazo/VoltPulse/total?style=flat-square&label=Downloads&color=10B981)](https://github.com/S-mazo/VoltPulse/releases)
![Rust Core](https://img.shields.io/badge/Rust_Core-0_unsafe_blocks-000000?style=flat-square&logo=rust&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-2.0.21_+_Compose-7F52FF?style=flat-square&logo=kotlin&logoColor=white)
![Android](https://img.shields.io/badge/Android-8.0_to_16_(16KB_aligned)-3DDC84?style=flat-square&logo=android&logoColor=white)
![APK Size](https://img.shields.io/badge/APK_Release-~1.4_MB-10B981?style=flat-square)
![Offline](https://img.shields.io/badge/Privacy-100%25_Offline-0EA5E9?style=flat-square)
[![License](https://img.shields.io/badge/License-PolyForm_Noncommercial_1.0.0-F59E0B?style=flat-square)](LICENSE)

</div>

---

## Download

Get the latest signed build directly from **[GitHub Releases](https://github.com/S-mazo/VoltPulse/releases/latest)**:

- **Artifact:** `VoltPulse-v1.1.0-arm64-v8a.apk` (`~1.4 MB`)
- **Compatibility:** Android **8.0 – 16** (API 26–36), **`arm64-v8a`** (16 KB page-aligned)
- **Integrity:** verify your download using `SHA256SUMS.txt` attached to the release.
- **Install:** open the APK on your device and enable *"Install unknown apps"* for your browser or file manager.

---

## Real-Device Screenshots

<table>
  <tr>
    <td align="center" width="25%">
      <img src="docs/screenshots/energy-superfast.png" alt="Energy — Super Fast Charging 25.2 W" width="100%" />
      <br /><sub><b>Energy · Super Fast (25.2 W)</b></sub>
    </td>
    <td align="center" width="25%">
      <img src="docs/screenshots/system-cpu-ram.png" alt="System — CPU Clusters and RAM" width="100%" />
      <br /><sub><b>System · CPU & RAM/ZRAM</b></sub>
    </td>
    <td align="center" width="25%">
      <img src="docs/screenshots/device-rust-core.png" alt="Device — Rust Core Engine and Battery Health" width="100%" />
      <br /><sub><b>Device · Rust Core & Health</b></sub>
    </td>
    <td align="center" width="25%">
      <img src="docs/screenshots/themes-studio.png" alt="Themes — Customization Studio" width="100%" />
      <br /><sub><b>Themes · Visual Studio</b></sub>
    </td>
  </tr>
</table>

<sub>Captured on a real Android 16 (API 36, <code>arm64-v8a</code>) device running the R8-minified release binary. The app supports both <b>English</b> and <b>Español</b> (first-launch language picker + instant switcher in Themes). Status and navigation bars were cropped for privacy.</sub>

---

## Features

- **Real-Time Power & Charging**
  - Live wattage (**W**), current (**mA / A**), and voltage (**V**) with EMA smoothing and tabular numerals (`tnum`) to prevent layout jitter.
  - Automatic charge tier classification (`Trickle`, `Standard`, `Fast`, `Super Fast`, `HyperCharge`, `Wireless`).
  - **CC-CV ETA estimator** with configurable target (`80%`–`100%`) modeling constant-current and constant-voltage taper phases, plus discharging time-remaining estimates.
  - Live sparkline chart (`Watts` / `Current` / `Temperature`) and session summary (peak, average, integrated Δ mAh, max temp, and duration).
- **Thermal & Battery Health**
  - Battery temperature (`°C` / `°F`), official thermal status (`PowerManager`), and **Thermal Headroom** when exposed by the kernel.
  - Estimated real vs. design capacity, health percentage, chemistry, and cycle count (API 34+).
- **System & Hardware Telemetry**
  - Automatic CPU core clustering (`Efficiency`, `Performance`, `Prime`) with live per-core frequencies.
  - RAM breakdown (used, available, cached) + ZRAM/Swap from `/proc/meminfo`, internal storage (`StatFs`), live network throughput (`↓ / ↑`, Wi-Fi band/Mbps/RSSI), and display metrics (Hz, resolution, DPI, brightness).
- **Theme Studio & Deep Customization**
  - **8 curated presets** (`Obsidian OLED`, `Midnight Slate`, `Nordic Frost`, `Amber Carbon`, `Crimson Pulse`, `Violet Nebula`, `Porcelain Light`, `Paper Warm`) plus `Manual / System` appearance mode.
  - **Dynamic semantic accent** (shifts smoothly toward cyan on super-fast charging, amber near your thermal threshold, and coral on overheating) or **custom free-form accent** (swatches + hue/saturation sliders).
  - **4 card styles** (`Hairline`, `Elevated`, `Glass`, `AMOLED`), **3 corner radii**, **3 hero gauges** (`Radial Ring`, `Speedometer`, `Minimal Bar`), **3 chart styles**, UI density, **reorderable & toggleable modules**, units, sampling interval (`0.5s – 3s`), polarity/capacity calibration, and an optional silent charging notification.

---

## Architecture

```mermaid
flowchart LR
    subgraph Android["Android (Kotlin + Jetpack Compose)"]
        UI["OLED UI & Canvas<br/>(25 custom vector icons · tnum)"]
        VM["VoltPulseViewModel<br/>(StateFlow · Lifecycle-aware)"]
        COL["AndroidTelemetryCollector<br/>(Battery · Power · Wifi · StatFs)"]
        SVC["ChargingNotificationService<br/>(Optional · IMPORTANCE_LOW)"]
    end

    subgraph JNI["JNI Bridge (R8-safe)"]
        BR["NativeTelemetryBridge<br/>8 exported functions"]
    end

    subgraph Rust["rust-core (libvoltpulse_core.so · ~368 KB)"]
        REG["Safe Handle Registry<br/>OnceLock + Mutex + HashMap + catch_unwind"]
        PWR["PowerEngine<br/>OEM Normalization · EMA · CC-CV ETA"]
        LIN["LinuxTelemetry<br/>/proc/meminfo · /proc/uptime · cpufreq"]
        RB["RingBuffer f32 × 5<br/>Fixed-capacity, zero realloc"]
    end

    UI --> VM --> BR
    COL --> VM
    VM -. optional .-> SVC
    BR --> REG --> PWR & LIN & RB
```

---

## Engineering Decisions & Real-World Challenges Solved

| Real-World Challenge | Solution Implemented |
|---|---|
| **Android 16 SELinux restrictions** (`/proc/stat` and `/sys/class/thermal` blocked without root) | Attempts `/proc/stat` first and transparently falls back to frequency-weighted load from `cpufreq` plus official `PowerManager` thermal APIs, honestly labeling the active source in the UI. |
| **OEM inconsistencies in `BatteryManager`** (e.g. Xiaomi reporting `Charge counter` in mAh instead of µAh and varying current polarity) | Automatic unit detection with latching (**µA ↔ mA**, **µAh ↔ mAh**) and automatic polarity calibration (`AUTO / INVERT / NORMAL`). |
| **16 KB page-size alignment (Android 15/16)** | Linked via NDK with `-Wl,-z,max-page-size=16384`; all 4 `PT_LOAD` segments are verified at `Alignment: 16384`. |
| **Safety across the JNI boundary** | **`#![deny(unsafe_code)]`** at crate root and **`#[forbid(unsafe_code)]`** on all 4 core logic modules (`engine`, `linux_telemetry`, `power`, `ring_buffer`). Uses an ID-keyed handle registry (`OnceLock<Mutex<HashMap<i64, Arc<Mutex<VoltEngine>>>>>`) with `catch_unwind` and clamped capacity (`1..=3600`): **0 `unsafe` blocks and 0 raw pointers**. |
| **Tiny APK without bloat** | Zero `material-icons-extended` (25 custom `ImageVector`s), zero Room/Retrofit/charting libraries (pure Compose `Canvas`), R8 + `shrinkResources`, LTO + `opt-level = "z"` + `strip` in Rust → **~1.38 MB release**. |

---

## Security & Privacy by Design

- **No `INTERNET` permission:** strictly 100% offline — the app cannot open network sockets or send data off-device.
- **No location, camera, external storage, or root access required.**
- **Zero analytics, ads, or third-party tracking SDKs.**
- **`android:allowBackup="false"`**, optional service `exported="false"`, `PendingIntent` with `FLAG_IMMUTABLE`, and `BroadcastReceiver` with `RECEIVER_NOT_EXPORTED`.
- **Background-paused sampling:** polling automatically stops on `ON_STOP` unless the optional charging notification is enabled.
- **Clean signing setup:** release builds only sign via gitignored `keystore.properties` or an explicit `-PuseDebugSigning=true` flag for local ADB testing.

---

## CI/CD & Automated Verification

VoltPulse ships full **GitHub Actions** pipelines and weekly **Dependabot** maintenance:

- **CI ([`ci.yml`](.github/workflows/ci.yml))** — runs on every `push` and `pull_request` to `main`:
  - **`rust-core` job:** `cargo fmt --check`, `cargo clippy --all-targets -D warnings`, `cargo test --locked`, **0 `unsafe` blocks / `unsafe fn` audit**, ARM64 cross-compile via `scripts/build-rust.sh`, **16 KB ELF `PT_LOAD` alignment verification**, **8/8 JNI symbol contract check**, and binary size budget (`< 512 KB`).
  - **`android-app` job:** JVM unit tests, `lintVitalRelease`, R8-minified release build, uncompressed `.so` check (`Stored` for 16 KB alignment), APK size budget (`< 3 MB`), **offline privacy gate** (`aapt2 dump permissions` blocking `INTERNET` and location permissions), and a Markdown verification table in `$GITHUB_STEP_SUMMARY`.
- **Automated Release ([`release.yml`](.github/workflows/release.yml))** — triggered by `v*.*.*` tags or `workflow_dispatch`:
  - Re-runs every quality and security gate, signs with encrypted **GitHub Secrets** (always cleaning up temporary signing files in `if: always()`), verifies signatures with `apksigner`, generates `SHA256SUMS.txt`, attaches a **SLSA Build Provenance Attestation** (`actions/attest-build-provenance@v4`), and publishes the GitHub Release.
- **Dependabot ([`dependabot.yml`](.github/dependabot.yml))** — weekly dependency updates for `cargo`, `gradle`, and `github-actions`.

---

## Reproducible Build

### Prerequisites
- **Rust** (`rustup target add aarch64-linux-android`)
- **Android SDK** (API 35) + **Android NDK** (tested with NDK 28.2)
- **JDK 21** and **Gradle 8.14+** (no Gradle Wrapper committed)

### 1. Build the Rust native core
Build scripts auto-detect the NDK from `ANDROID_NDK_HOME`, `ANDROID_NDK_ROOT`, `ANDROID_HOME`, `ANDROID_SDK_ROOT`, or `%LOCALAPPDATA%\Android\Sdk\ndk`:

```powershell
# Windows (PowerShell)
cd rust-core
cargo test --locked
cd ..
powershell -ExecutionPolicy Bypass -File scripts/build-rust.ps1
```

```bash
# Linux / macOS (Bash)
(cd rust-core && cargo test --locked)
bash scripts/build-rust.sh
```

### 2. Run JVM tests and build the release APK
```powershell
$env:JAVA_HOME = "C:\Program Files\Java\jdk-21"
gradle testDebugUnitTest assembleRelease -PuseDebugSigning=true
```

> To sign with your own production key, create `keystore.properties` at the repo root (gitignored) with `storeFile`, `storePassword`, `keyAlias`, and `keyPassword`, then run `gradle assembleRelease` without `-PuseDebugSigning=true`.

---

## Project Structure

```text
VoltPulse/
├── .github/
│   ├── workflows/ci.yml       # Rust, ELF 16KB, JNI, R8 & privacy gates
│   ├── workflows/pages.yml    # GitHub Pages validation & deployment
│   ├── workflows/release.yml  # Signed build, apksigner, SLSA & GitHub Release
│   └── dependabot.yml         # Weekly updates (cargo, gradle, actions)
├── rust-core/                 # Native Rust engine (voltpulse_core, 0 unsafe blocks)
│   ├── .cargo/config.toml.example
│   ├── Cargo.toml
│   └── src/
│       ├── lib.rs             # Safe handle registry + 8 JNI exports
│       ├── engine.rs          # Orchestrator + 32-index snapshot
│       ├── linux_telemetry.rs # /proc/meminfo, /proc/uptime & cpufreq parsers
│       ├── power.rs           # OEM normalization, EMA, CC-CV ETA & session tracker
│       └── ring_buffer.rs     # Fixed-capacity f32 ring buffer
├── app/src/main/java/com/voltpulse/app/
│   ├── model/                 # Telemetry & customization contracts
│   ├── nativebridge/          # R8-safe JNI bridge with Kotlin fallback
│   ├── data/                  # Android collectors, SharedPreferences & repository
│   ├── service/               # Optional silent charging notification service
│   ├── viewmodel/             # Reactive StateFlow state holder
│   └── ui/                    # Theme studio (8 presets), custom icons, Canvas & 4 screens
├── scripts/
│   ├── build-rust.ps1         # Portable Windows ARM64 build (16 KB aligned)
│   └── build-rust.sh          # Portable Linux/macOS/CI ARM64 build (16 KB aligned)
├── site/                      # Landing page (voltpulse.s-mazo.tech), SEO & OG assets
└── docs/
    ├── icon.svg               # Vector launcher icon used in READMEs
    └── screenshots/           # Cropped real-device screenshots
```

---

## License

Source-available under the **[PolyForm Noncommercial License 1.0.0](LICENSE)** (see [NOTICE](NOTICE)): free for personal, educational, and noncommercial use.

For commercial use, resale, corporate integration, or redistribution in commercial products, please obtain a separate commercial license — see **[COMMERCIAL_LICENSE.md](COMMERCIAL_LICENSE.md)** or reach out via **[s-mazo.tech/#contact](https://s-mazo.tech/#contact)**.

Built by **[@S-mazo](https://github.com/S-mazo)**.
