<div align="center">

[English](README.md) · **Español**

<img src="docs/icon.svg" alt="VoltPulse" width="76" height="76" />

# VoltPulse

**Monitor Android ultraligero de carga, térmica, CPU y RAM impulsado por un motor nativo en Rust y UI en Jetpack Compose.**

**[Sitio web: voltpulse.s-mazo.tech](https://voltpulse.s-mazo.tech)** · **[Última Release](https://github.com/S-mazo/VoltPulse/releases/latest)**

[![CI](https://github.com/S-mazo/VoltPulse/actions/workflows/ci.yml/badge.svg)](https://github.com/S-mazo/VoltPulse/actions/workflows/ci.yml)
[![Pages](https://github.com/S-mazo/VoltPulse/actions/workflows/pages.yml/badge.svg)](https://voltpulse.s-mazo.tech)
[![Release](https://img.shields.io/github/v/release/S-mazo/VoltPulse?style=flat-square&label=Release&color=2563EB)](https://github.com/S-mazo/VoltPulse/releases/latest)
[![Descargas](https://img.shields.io/github/downloads/S-mazo/VoltPulse/total?style=flat-square&label=Descargas&color=10B981)](https://github.com/S-mazo/VoltPulse/releases)
![Rust Core](https://img.shields.io/badge/Rust_Core-0_unsafe_blocks-000000?style=flat-square&logo=rust&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-2.0.21_+_Compose-7F52FF?style=flat-square&logo=kotlin&logoColor=white)
![Android](https://img.shields.io/badge/Android-8.0_to_16_(16KB_aligned)-3DDC84?style=flat-square&logo=android&logoColor=white)
![APK Size](https://img.shields.io/badge/APK_Release-~1.4_MB-10B981?style=flat-square)
![Offline](https://img.shields.io/badge/Privacy-100%25_Offline-0EA5E9?style=flat-square)
[![License](https://img.shields.io/badge/License-PolyForm_Noncommercial_1.0.0-F59E0B?style=flat-square)](LICENSE)

</div>

---

## Descargar

Obtén la última versión firmada directamente desde **[GitHub Releases](https://github.com/S-mazo/VoltPulse/releases/latest)**:

- **Archivo:** `VoltPulse-v1.1.0-arm64-v8a.apk` (`~1.4 MB`)
- **Compatibilidad:** Android **8.0 – 16** (API 26–36), arquitectura **`arm64-v8a`** (alineado a 16 KB)
- **Integridad:** verifica la descarga con el archivo `SHA256SUMS.txt` adjunto en la release.
- **Instalación:** abre el APK en tu teléfono y habilita *"Instalar apps desconocidas"* para tu navegador o gestor de archivos.

---

## Capturas reales

<table>
  <tr>
    <td align="center" width="25%">
      <img src="docs/screenshots/energy-superfast.png" alt="Energía — Carga Super Fast 25.2 W" width="100%" />
      <br /><sub><b>Energía · Super Fast (25.2 W)</b></sub>
    </td>
    <td align="center" width="25%">
      <img src="docs/screenshots/system-cpu-ram.png" alt="Sistema — CPU por clústeres y RAM" width="100%" />
      <br /><sub><b>Sistema · CPU y RAM/ZRAM</b></sub>
    </td>
    <td align="center" width="25%">
      <img src="docs/screenshots/device-rust-core.png" alt="Equipo — Rust Core Engine y salud de batería" width="100%" />
      <br /><sub><b>Equipo · Rust Core y Salud</b></sub>
    </td>
    <td align="center" width="25%">
      <img src="docs/screenshots/themes-studio.png" alt="Temas — Estudio de personalización" width="100%" />
      <br /><sub><b>Temas · Estudio Visual</b></sub>
    </td>
  </tr>
</table>

<sub>Capturas tomadas en un dispositivo real Android 16 (API 36, <code>arm64-v8a</code>) ejecutando el binario release minificado. La barra de estado superior y la barra de navegación inferior fueron recortadas por privacidad.</sub>

---

## Funcionalidades

- **Energía y Carga en tiempo real**
  - Potencia (**W**), amperaje (**mA / A**) y voltaje (**V**) con suavizado EMA y tipografía tabular (`tnum`) para evitar saltos visuales.
  - Clasificación automática del perfil de carga (`Lenta`, `Estándar`, `Rápida`, `Super Fast`, `HyperCharge`, `Inalámbrica`).
  - **Estimador ETA CC-CV** configurable (meta `80%` a `100%`) que modela el tramo de corriente constante y la desaceleración en voltaje constante, y estima tiempo restante en descarga.
  - Gráfica sparkline en vivo (`Watts` / `Corriente` / `Temperatura`) y resumen de sesión (pico, promedio, Δ mAh integrado, temp máx y duración).
- **Térmica y Salud de batería**
  - Temperatura en `°C` o `°F`, nivel térmico oficial (`PowerManager`) y **Thermal Headroom** cuando el kernel lo reporta.
  - Estimación de capacidad real vs. diseño, salud en porcentaje, tecnología y conteo de ciclos (API 34+).
- **Sistema y Hardware**
  - Agrupación automática de núcleos CPU en clústeres (`Eficiencia`, `Rendimiento`, `Prime`) con frecuencias en vivo.
  - Desglose de RAM (usada, disponible, caché) + ZRAM/Swap desde `/proc/meminfo`, almacenamiento (`StatFs`), red en vivo (`↓ / ↑`, banda/Mbps/RSSI Wi-Fi) y pantalla (Hz, resolución, DPI, brillo).
- **Estudio de Temas y Personalización total**
  - **8 presets curados** (`Obsidian OLED`, `Midnight Slate`, `Nordic Frost`, `Amber Carbon`, `Crimson Pulse`, `Violet Nebula`, `Porcelain Light`, `Paper Warm`) + modo `Manual / Sistema` + selector de idioma **English / Español** (en el primer inicio y cambiable al instante en Temas).
  - **Acento semántico dinámico** (cambia sutilmente a cian en carga ultrarrápida, ámbar cerca del umbral térmico y coral en sobrecalentamiento) o **color personalizado libre** (paleta + sliders de matiz y saturación).
  - **4 estilos de tarjeta** (`Hairline`, `Elevada`, `Cristal`, `AMOLED`), **3 radios de esquina**, **3 medidores hero** (`Anillo`, `Velocímetro`, `Barra`), **3 estilos de gráfica**, densidad, **módulos ocultables y reordenables**, unidades, intervalo de muestreo (`0.5s – 3s`), calibración de polaridad/capacidad y notificación silenciosa opcional al cargar.

---

## Arquitectura

```mermaid
flowchart LR
    subgraph Android["Android (Kotlin + Jetpack Compose)"]
        UI["UI OLED & Canvas<br/>(25 íconos propios · tnum)"]
        VM["VoltPulseViewModel<br/>(StateFlow · Lifecycle-aware)"]
        COL["AndroidTelemetryCollector<br/>(Battery · Power · Wifi · StatFs)"]
        SVC["ChargingNotificationService<br/>(Opcional · IMPORTANCE_LOW)"]
    end

    subgraph JNI["Puente JNI (R8-safe)"]
        BR["NativeTelemetryBridge<br/>8 funciones exportadas"]
    end

    subgraph Rust["rust-core (libvoltpulse_core.so · ~368 KB)"]
        REG["Registro seguro de handles<br/>OnceLock + Mutex + HashMap + catch_unwind"]
        PWR["PowerEngine<br/>Normalización OEM · EMA · ETA CC-CV"]
        LIN["LinuxTelemetry<br/>/proc/meminfo · /proc/uptime · cpufreq"]
        RB["RingBuffer f32 × 5<br/>Capacidad fija sin realocación"]
    end

    UI --> VM --> BR
    COL --> VM
    VM -. opcional .-> SVC
    BR --> REG --> PWR & LIN & RB
```

---

## Decisiones de ingeniería y retos reales resueltos

| Reto real encontrado | Solución implementada |
|---|---|
| **Restricciones SELinux en Android 16** (`/proc/stat` y `/sys/class/thermal` bloqueados sin root) | Intento seguro a `/proc/stat` con fallback automático a carga ponderada por frecuencia desde `cpufreq` + APIs térmicas oficiales (`PowerManager`), etiquetando honestamente la fuente en la UI. |
| **Inconsistencias OEM en `BatteryManager`** (ej. Xiaomi reporta `Charge counter` en mAh en lugar de µAh y varía el signo de corriente) | Detección y latching automático de escala (**µA ↔ mA**, **µAh ↔ mAh**) y calibración automática de polaridad (`AUTO / INVERT / NORMAL`). |
| **Alineación de páginas de 16 KB (Android 15/16)** | Enlace NDK con `-Wl,-z,max-page-size=16384`; los 4 segmentos `PT_LOAD` quedan verificados en `Alignment: 16384`. |
| **Seguridad en la frontera JNI** | **`#![deny(unsafe_code)]`** en la raíz del crate y **`#[forbid(unsafe_code)]`** en los 4 módulos de lógica pura (`engine`, `linux_telemetry`, `power`, `ring_buffer`). Registro de handles por ID (`OnceLock<Mutex<HashMap<i64, Arc<Mutex<VoltEngine>>>>>`) con `catch_unwind` y acotado de capacidad (`1..=3600`): **0 bloques `unsafe` y 0 punteros crudos**. |
| **APK liviano sin bloat** | Sin `material-icons-extended` (25 `ImageVector` propios), sin Room, Retrofit ni librerías de gráficas (todo en `Canvas` puro), R8 + `shrinkResources`, LTO + `opt-level = "z"` + `strip` en Rust → **~1.38 MB release**. |

---

## Seguridad y privacidad por diseño

- **Sin permiso `INTERNET`:** la app es 100% offline y no puede abrir conexiones ni enviar telemetría externa.
- **Sin ubicación, cámara, almacenamiento externo ni root.**
- **Sin analítica, publicidad ni SDKs de terceros.**
- **`android:allowBackup="false"`**, servicio opcional `exported="false"`, `PendingIntent` con `FLAG_IMMUTABLE` y `BroadcastReceiver` con `RECEIVER_NOT_EXPORTED`.
- **Muestreo pausado en segundo plano:** el bucle de lectura se detiene automáticamente en `ON_STOP` (salvo que el usuario active la notificación opcional de carga).
- **Configuración de firma limpia:** `release` solo firma con `keystore.properties` (no versionado) o con `-PuseDebugSigning=true` explícito para pruebas locales por ADB.

---

## CI/CD y verificación automatizada

El repositorio incluye pipelines completos en **GitHub Actions** y mantenimiento automático con **Dependabot**:

- **CI ([`ci.yml`](.github/workflows/ci.yml))** — en cada `push` y `pull_request` a `main`:
  - **Job `rust-core`:** `cargo fmt --check`, `cargo clippy --all-targets -D warnings`, `cargo test --locked`, auditoría de **0 bloques `unsafe` / `unsafe fn`**, compilación ARM64 con `scripts/build-rust.sh`, verificación de alineación ELF **16 KB** en todos los `PT_LOAD`, validación de los **8/8 símbolos JNI** exportados y presupuesto de tamaño (`< 512 KB`).
  - **Job `android-app`:** tests unitarios JVM, `lintVitalRelease`, build release con R8, verificación de `.so` empaquetado sin comprimir (`Stored`), presupuesto de tamaño (`< 3 MB`), **gate de privacidad offline** (`aapt2 dump permissions` prohibiendo `INTERNET` y ubicación) y resumen en `$GITHUB_STEP_SUMMARY`.
- **Release automatizada ([`release.yml`](.github/workflows/release.yml))** — al publicar un tag `v*.*.*` o ejecutar `workflow_dispatch`:
  - Repite todos los gates de calidad y seguridad, firma con los **GitHub Secrets** cifrados (borrando el keystore temporal en `if: always()`), valida la firma con `apksigner`, genera `SHA256SUMS.txt`, adjunta **SLSA Build Provenance Attestation** (`actions/attest-build-provenance@v4`) y publica la GitHub Release.
- **Dependabot ([`dependabot.yml`](.github/dependabot.yml))** — revisiones semanales para `cargo`, `gradle` y `github-actions`.

---

## Compilación reproducible

### Requisitos
- **Rust** (`rustup target add aarch64-linux-android`)
- **Android SDK** (API 35) + **Android NDK** (probado con NDK 28.2)
- **JDK 21** y **Gradle 8.14+** (el repo no incluye Gradle Wrapper)

### 1. Compilar el motor nativo en Rust
Los scripts autodetectan el NDK desde `ANDROID_NDK_HOME`, `ANDROID_NDK_ROOT`, `ANDROID_HOME`, `ANDROID_SDK_ROOT` o `%LOCALAPPDATA%\Android\Sdk\ndk`:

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

### 2. Ejecutar tests JVM y compilar APK release
```powershell
$env:JAVA_HOME = "C:\Program Files\Java\jdk-21"
gradle testDebugUnitTest assembleRelease -PuseDebugSigning=true
```

> Para una firma de producción propia, crea `keystore.properties` en la raíz (ignorado por `.gitignore`) con `storeFile`, `storePassword`, `keyAlias` y `keyPassword`, y ejecuta `gradle assembleRelease` sin `-PuseDebugSigning=true`.

---

## Estructura del proyecto

```text
VoltPulse/
├── .github/
│   ├── workflows/ci.yml       # Gates de Rust, ELF 16KB, JNI, R8 y privacidad
│   ├── workflows/pages.yml    # Validación y despliegue de GitHub Pages
│   ├── workflows/release.yml  # Build firmado, apksigner, SLSA y GitHub Release
│   └── dependabot.yml         # Actualizaciones semanales (cargo, gradle, actions)
├── rust-core/                 # Motor nativo Rust (voltpulse_core, 0 bloques unsafe)
│   ├── .cargo/config.toml.example
│   ├── Cargo.toml
│   └── src/
│       ├── lib.rs             # Registro seguro de handles + 8 exports JNI
│       ├── engine.rs          # Orquestador + snapshot de 32 índices
│       ├── linux_telemetry.rs # Parsers /proc/meminfo, /proc/uptime, cpufreq
│       ├── power.rs           # Normalización OEM, EMA, ETA CC-CV y sesión
│       └── ring_buffer.rs     # Buffer circular f32 de capacidad fija
├── app/src/main/java/com/voltpulse/app/
│   ├── model/                 # Contratos de telemetría y personalización
│   ├── nativebridge/          # Bridge JNI R8-safe con fallback Kotlin
│   ├── data/                  # Colectores Android, SharedPreferences y repositorio
│   ├── service/               # Notificación silenciosa opcional de carga
│   ├── viewmodel/             # Estado reactivo StateFlow
│   └── ui/                    # Tema (8 presets), íconos propios, Canvas y 4 pantallas
├── scripts/
│   ├── build-rust.ps1         # Build portable Windows ARM64 (16 KB aligned)
│   └── build-rust.sh          # Build portable Linux/macOS/CI ARM64 (16 KB aligned)
├── site/                      # Landing page (voltpulse.s-mazo.tech), SEO y OG assets
└── docs/
    ├── icon.svg               # Ícono vectorial usado en los READMEs
    └── screenshots/           # Capturas recortadas del dispositivo real
```

---

## Licencia

Código disponible (*source-available*) bajo **[PolyForm Noncommercial License 1.0.0](LICENSE)** (ver [NOTICE](NOTICE)): gratuito para uso personal, educativo y no comercial.

Para uso comercial, reventa, integración corporativa o redistribución en productos comerciales, es necesario adquirir una licencia comercial — consulta **[COMMERCIAL_LICENSE.md](COMMERCIAL_LICENSE.md)** o escribe en **[s-mazo.tech/#contact](https://s-mazo.tech/#contact)**.

Desarrollado por **[@S-mazo](https://github.com/S-mazo)**.
