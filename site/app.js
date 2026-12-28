/* VoltPulse Landing Page — Zero-dependency vanilla JS */
(() => {
  'use strict';

  const REPO = 'S-mazo/VoltPulse';
  const RELEASES_API = `https://api.github.com/repos/${REPO}/releases?per_page=20`;
  const FALLBACK_RELEASE = {
    tag: 'v1.1.0',
    apkUrl: `https://github.com/${REPO}/releases/download/v1.1.0/VoltPulse-v1.1.0-arm64-v8a.apk`,
    shaUrl: `https://github.com/${REPO}/releases/download/v1.1.0/SHA256SUMS.txt`,
    filename: 'VoltPulse-v1.1.0-arm64-v8a.apk',
    size: '1.38 MB',
    sha256: '858ca6a25e3a7507eff7567dca0ac02246e26cb293ff6b71ab7ddbbd0a9daf26'
  };

  const THEMES = [
    {
      id: 'obsidian',
      name: 'Obsidian OLED',
      short: 'OLED',
      mode: 'dark',
      canvas: '#000000',
      surface: '#0B0E14',
      border: '#1B2230',
      borderStrong: '#2C384F',
      accent: '#10B981',
      accentRgb: '16, 185, 129',
      text: '#F8FAFC',
      onAccent: '#04120D'
    },
    {
      id: 'midnight',
      name: 'Midnight Slate',
      short: 'Slate',
      mode: 'dark',
      canvas: '#0B1120',
      surface: '#131C31',
      border: '#22304C',
      borderStrong: '#334873',
      accent: '#38BDF8',
      accentRgb: '56, 189, 248',
      text: '#F8FAFC',
      onAccent: '#04131E'
    },
    {
      id: 'nordic',
      name: 'Nordic Frost',
      short: 'Frost',
      mode: 'dark',
      canvas: '#0F141B',
      surface: '#171F2A',
      border: '#273446',
      borderStrong: '#394D68',
      accent: '#5EEAD4',
      accentRgb: '94, 234, 212',
      text: '#F1F5F9',
      onAccent: '#051816'
    },
    {
      id: 'amber',
      name: 'Amber Carbon',
      short: 'Amber',
      mode: 'dark',
      canvas: '#0B0A08',
      surface: '#15130F',
      border: '#2A251D',
      borderStrong: '#40382B',
      accent: '#F59E0B',
      accentRgb: '245, 158, 11',
      text: '#FAF7F2',
      onAccent: '#181002'
    },
    {
      id: 'crimson',
      name: 'Crimson Pulse',
      short: 'Crimson',
      mode: 'dark',
      canvas: '#0C080A',
      surface: '#171014',
      border: '#2E1E26',
      borderStrong: '#492F3C',
      accent: '#FB7185',
      accentRgb: '251, 113, 133',
      text: '#FDF4F6',
      onAccent: '#1E050B'
    },
    {
      id: 'violet',
      name: 'Violet Nebula',
      short: 'Violet',
      mode: 'dark',
      canvas: '#09070F',
      surface: '#130F21',
      border: '#261E3D',
      borderStrong: '#3D2F61',
      accent: '#A78BFA',
      accentRgb: '167, 139, 250',
      text: '#F7F5FF',
      onAccent: '#0F0820'
    },
    {
      id: 'porcelain',
      name: 'Porcelain Light',
      short: 'Porcelain',
      mode: 'light',
      canvas: '#F4F6F9',
      surface: '#FFFFFF',
      border: '#E2E8F0',
      borderStrong: '#CBD5E1',
      accent: '#059669',
      accentRgb: '5, 150, 105',
      text: '#0F172A',
      onAccent: '#FFFFFF'
    },
    {
      id: 'paper',
      name: 'Paper Warm',
      short: 'Paper',
      mode: 'light',
      canvas: '#F6F2EA',
      surface: '#FFFDF8',
      border: '#E5DCCB',
      borderStrong: '#CEC0A6',
      accent: '#B45309',
      accentRgb: '180, 83, 9',
      text: '#1C1917',
      onAccent: '#FFFFFF'
    }
  ];

  const SCENARIOS = {
    superfast: {
      pct: 78,
      watts: 25.2,
      wattsText: '25.2 W',
      currentMa: 5720,
      currentText: '+5,720 mA',
      voltage: 4.40,
      voltageText: '4.40 V',
      temp: 33.4,
      tempText: '33.4 °C',
      accent: '#22D3EE',
      accentRgb: '34, 211, 238',
      usePreset: false,
      label: { en: 'Super Fast', es: 'Super Fast' },
      eta: { en: '~13 min to 100%', es: '~13 min para 100%' },
      source: { en: 'AC Adapter', es: 'Adaptador AC' },
      accentTag: { en: 'Cyan semantic', es: 'Acento cian' },
      series: {
        watts: [6.0, 7.2, 8.9, 10.6, 11.9, 13.0, 14.3, 15.8, 17.2, 18.7, 20.1, 21.4, 22.8, 23.9, 24.7, 25.2],
        current: [1480, 1760, 2120, 2480, 2790, 3050, 3340, 3680, 3980, 4310, 4620, 4910, 5210, 5450, 5610, 5720],
        temp: [29.8, 30.0, 30.2, 30.5, 30.8, 31.1, 31.4, 31.6, 31.9, 32.2, 32.4, 32.7, 32.9, 33.1, 33.3, 33.4]
      }
    },
    hypercharge: {
      pct: 42,
      watts: 54.6,
      wattsText: '54.6 W',
      currentMa: 12400,
      currentText: '+12,400 mA',
      voltage: 4.40,
      voltageText: '4.40 V',
      temp: 37.2,
      tempText: '37.2 °C',
      accent: '#38BDF8',
      accentRgb: '56, 189, 248',
      usePreset: false,
      label: { en: 'HyperCharge', es: 'HyperCharge' },
      eta: { en: '~18 min to 100%', es: '~18 min para 100%' },
      source: { en: 'HyperCharge', es: 'HyperCharge' },
      accentTag: { en: 'Sky semantic', es: 'Acento cielo' },
      series: {
        watts: [18.4, 24.8, 32.5, 41.2, 47.6, 51.4, 53.2, 54.1, 54.8, 54.5, 55.0, 54.7, 54.9, 54.4, 54.8, 54.6],
        current: [4320, 5810, 7490, 9380, 10820, 11680, 12080, 12280, 12440, 12390, 12490, 12420, 12470, 12360, 12450, 12400],
        temp: [31.2, 31.8, 32.5, 33.3, 34.1, 34.8, 35.3, 35.7, 36.1, 36.4, 36.6, 36.8, 37.0, 37.1, 37.2, 37.2]
      }
    },
    warm: {
      pct: 86,
      watts: 7.4,
      wattsText: '7.4 W',
      currentMa: 1716,
      currentText: '+1,716 mA',
      voltage: 4.32,
      voltageText: '4.32 V',
      temp: 40.1,
      tempText: '40.1 °C',
      accent: '#F59E0B',
      accentRgb: '245, 158, 11',
      usePreset: false,
      label: { en: 'Warm', es: 'Tibia' },
      eta: { en: '~26 min to 100%', es: '~26 min para 100%' },
      source: { en: 'Thermal Throttled', es: 'Limitado térmico' },
      accentTag: { en: 'Amber thermal', es: 'Ámbar térmico' },
      series: {
        watts: [16.8, 15.2, 13.7, 12.1, 11.4, 10.6, 9.8, 9.2, 8.8, 8.4, 8.1, 7.9, 7.7, 7.6, 7.5, 7.4],
        current: [3890, 3520, 3170, 2800, 2640, 2450, 2270, 2130, 2040, 1945, 1875, 1830, 1785, 1760, 1735, 1716],
        temp: [36.4, 36.9, 37.4, 37.9, 38.3, 38.7, 39.0, 39.3, 39.5, 39.7, 39.8, 39.9, 40.0, 40.0, 40.1, 40.1]
      }
    },
    discharging: {
      pct: 85,
      watts: -3.9,
      wattsText: '-3.9 W',
      currentMa: -933,
      currentText: '-933 mA',
      voltage: 4.18,
      voltageText: '4.18 V',
      temp: 35.8,
      tempText: '35.8 °C',
      accent: null,
      accentRgb: null,
      usePreset: true,
      label: { en: 'Discharging', es: 'Descargando' },
      eta: { en: '~3h 39m remaining', es: '~3h 39m restantes' },
      source: { en: 'On Battery', es: 'En batería' },
      accentTag: { en: 'Preset accent', es: 'Acento del tema' },
      series: {
        watts: [-2.1, -2.4, -3.2, -5.1, -4.6, -3.8, -3.4, -4.2, -4.8, -4.1, -3.6, -3.5, -3.8, -4.1, -4.0, -3.9],
        current: [-502, -574, -765, -1220, -1100, -909, -813, -1005, -1148, -981, -861, -837, -909, -981, -957, -933],
        temp: [36.5, 36.4, 36.4, 36.3, 36.3, 36.2, 36.1, 36.1, 36.0, 36.0, 35.9, 35.9, 35.9, 35.8, 35.8, 35.8]
      }
    }
  };

  const I18N = {
    en: {
      skip_to_content: 'Skip to main content',
      nav_features: 'Features',
      nav_themes: 'Themes',
      nav_screenshots: 'Screenshots',
      nav_engineering: 'Engineering',
      nav_download: 'Download',
      theme_open_studio: 'Open Theme Studio →',
      hero_badge: 'LIVE · Rust Core · 0 unsafe blocks',
      hero_title: 'Precision Android telemetry, engineered in Rust.',
      hero_subtitle: 'Real-time charging watts, signed current, voltage, CC-CV ETA, thermals, CPU clusters, and RAM/ZRAM inside a pure OLED instrument. 8 calibrated themes. 100% offline.',
      cta_download: 'Download APK',
      cta_github: 'View on GitHub',
      spec_android: 'Android 8–16',
      spec_aligned: '16 KB aligned',
      spec_offline: '100% Offline',
      sc_superfast: 'Super Fast',
      sc_hypercharge: 'HyperCharge',
      sc_warm: 'Warm',
      sc_discharging: 'Discharging',
      gauge_live_pill: 'LIVE · 1s',
      metric_current: 'Current',
      metric_voltage: 'Voltage',
      metric_temp: 'Temp',
      spark_title: 'Live trend',
      spark_sub: 'Latest sampled window',
      tab_watts: 'Watts',
      tab_current: 'Current',
      tab_temp: 'Temp',
      stat_min: 'MIN',
      stat_act: 'NOW',
      stat_max: 'MAX',
      themes_title: '8 Curated Themes — Try Live',
      themes_sub: 'OLED true-black surfaces and daylight-tuned reading palettes. Clicking any swatch re-themes this entire page instantly.',
      mode_dark: 'Dark',
      mode_light: 'Light',
      features_kicker: 'INSTRUMENT CAPABILITIES',
      features_title: 'Built like lab gear, sized like a utility.',
      features_desc: 'Every reading comes straight from hardware nodes and Android power APIs — zero bloat, zero ads, zero telemetry phoning home.',
      feat1_title: 'Power & CC-CV ETA',
      feat1_desc: 'Signed milliamps, live wattage, cell voltage, AC/USB/Wireless source detection, and taper-aware ETA modeling for fast charging and discharge.',
      feat2_title: 'CPU Clusters & RAM / ZRAM',
      feat2_desc: 'Per-core clock bars grouped by Efficiency and Performance clusters, cluster averages, max frequencies, plus segmented memory, cache, and ZRAM usage.',
      feat3_title: 'Thermals & Battery Health',
      feat3_desc: 'Live battery temperature, PowerManager thermal headroom, design vs. estimated capacity, charge cycles, SoC platform, kernel build, and uptime.',
      feat4_title: 'OLED Craft & Semantic Accent',
      feat4_desc: 'Tabular numerals eliminate jitter at 1s refresh rates. Dynamic semantic accents subtly shift with heat or hypercharging across 8 OLED and light palettes.',
      shots_kicker: 'REAL DEVICE CAPTURES',
      shots_title: 'Captured straight from Android 16 hardware.',
      shots_desc: 'No mockups or synthetic renders. Click any screen to inspect full-resolution detail.',
      shots_swipe_hint: 'Swipe horizontally to browse all 4 screens →',
      shot0_title: 'Energy · Super Fast',
      shot0_desc: '25.2 W radial ring, +5,720 mA, 4.40 V, dynamic cyan accent and live Watts trend.',
      shot1_title: 'System · CPU & RAM',
      shot1_desc: '6 Efficiency + 2 Performance cores via cpufreq fallback, load curve and RAM/ZRAM bar.',
      shot2_title: 'Device · Rust Core',
      shot2_desc: 'Native aarch64 16 KB aligned engine, SoC & Android 16 kernel info, health & cycles.',
      shot3_title: 'Themes · 8 Palettes',
      shot3_desc: 'Live hairline preview, 6 dark OLED + 2 daylight themes and semantic accent toggle.',
      eng_kicker: 'ENGINEERING & SECURITY',
      eng_title: 'Memory-safe core. Verified supply chain.',
      eng_desc: 'Designed to be audited in minutes — minimal surface area, explicit compiler forbids, and automated provenance checks on every release.',
      bento1_tag: 'Rust Core Engine',
      bento1_title: '0 unsafe blocks in telemetry core',
      bento1_desc: 'Compiled with crate-level #![deny(unsafe_code)] and strict #[forbid(unsafe_code)] across 4 core modules. Session handles live inside a synchronized OnceLock + Mutex + HashMap registry backed by fixed ring buffers for deterministic memory usage.',
      chip_ring: 'Fixed ring buffers',
      bento2_tag: 'Android 16 Ready',
      bento2_title: 'Built for strict SELinux & modern kernels',
      bento2_li1: 'SELinux fallback: <code>/proc/stat</code> → <code>cpufreq</code> weighted load',
      bento2_li2: '<code>PowerManager</code> thermal headroom integration',
      bento2_li3: '16 KB ELF <code>PT_LOAD</code> page alignment verified',
      bento2_li4: 'Xiaomi mAh & current polarity auto-calibration',
      bento3_tag: '100% Offline Privacy',
      bento3_pill: '0 Permissions',
      bento3_title: 'Structurally incapable of phoning home',
      bento3_li1: 'No <code>INTERNET</code> permission — asserted by <code>aapt2</code> in CI',
      bento3_li2: 'No location, Bluetooth, or background trackers',
      bento3_li3: '<code>allowBackup="false"</code> keeps device telemetry local',
      bento3_li4: 'This landing page ships zero cookies or analytics',
      bento4_tag: 'CI/CD & Supply Chain',
      bento4_title: 'Dual pipelines & verifiable release binaries',
      bento4_desc: 'GitHub Actions builds the native Rust library and Android APK across dual CI workflows, verifying all 8/8 JNI exports, uncompressed .so packaging, Dependabot updates, and SLSA Build Provenance Attestation before publishing SHA256SUMS.txt.',
      pipe_jni: '✓ 8/8 JNI exports',
      pipe_uncomp: '✓ Uncompressed .so',
      pipe_dep: '✓ Dependabot',
      pipe_actions: '↗ View Actions',
      arch_tag: 'Architecture Flow',
      arch_pill: '1s sample loop',
      arch_ui_sub: 'Kotlin · 1s reactive state · 8 themes',
      arch_jni_sub: 'Handle registry · OnceLock + Mutex',
      arch_rust_sub: '~368 KB .so · 0 unsafe · Ring buffers',
      arch_sys_sub: '/proc/meminfo · cpufreq · Battery API',
      dl_badge: 'Latest Release',
      dl_title: 'Install VoltPulse & verify every byte.',
      dl_desc: 'Signed standalone APK direct from GitHub Releases. Compare the SHA-256 digest below before installing.',
      dl_meta_file: 'Artifact',
      dl_meta_size: 'File Size',
      dl_meta_req: 'Compatibility',
      dl_meta_req_val: 'Android 8.0–16 · 16 KB aligned',
      dl_btn_apk: 'Download APK',
      copy: 'Copy',
      copied: 'Copied!',
      footer_releases: 'Releases',
      footer_ci: 'CI Status',
      footer_license: 'PolyForm Noncommercial 1.0.0',
      footer_commercial: 'Commercial License',
      dl_downloads_unit: 'downloads',
      toast_theme: 'Theme applied:',
      toast_copied: 'Copied to clipboard',
      toast_copy_fail: 'Select and copy manually',
      dl_synced: 'Synced live from GitHub Releases',
      dl_fallback: 'Showing verified v1.1.0 release metadata',
      dl_see_sums: 'Verify via SHA256SUMS.txt'
    },
    es: {
      skip_to_content: 'Saltar al contenido principal',
      nav_features: 'Funciones',
      nav_themes: 'Temas',
      nav_screenshots: 'Capturas',
      nav_engineering: 'Ingeniería',
      nav_download: 'Descargar',
      theme_open_studio: 'Abrir estudio de temas →',
      hero_badge: 'VIVO · Rust Core · 0 bloques unsafe',
      hero_title: 'Telemetría Android de precisión, creada en Rust.',
      hero_subtitle: 'Vatios de carga en vivo, corriente con signo, voltaje, ETA CC-CV, térmicas, clústeres CPU y RAM/ZRAM en un instrumento OLED puro. 8 temas calibrados. 100% offline.',
      cta_download: 'Descargar APK',
      cta_github: 'Ver en GitHub',
      spec_android: 'Android 8–16',
      spec_aligned: 'Alineado 16 KB',
      spec_offline: '100% Offline',
      sc_superfast: 'Super Fast',
      sc_hypercharge: 'HyperCharge',
      sc_warm: 'Tibia',
      sc_discharging: 'Descargando',
      gauge_live_pill: 'VIVO · 1s',
      metric_current: 'Corriente',
      metric_voltage: 'Voltaje',
      metric_temp: 'Temp',
      spark_title: 'Tendencia en vivo',
      spark_sub: 'Últimas muestras registradas',
      tab_watts: 'Watts',
      tab_current: 'Corriente',
      tab_temp: 'Temp',
      stat_min: 'MIN',
      stat_act: 'ACT',
      stat_max: 'MAX',
      themes_title: '8 temas calibrados — Pruébalos en vivo',
      themes_sub: 'Superficies OLED negro puro y paletas diurnas. Al hacer clic en cualquier muestra, toda la página cambia al instante.',
      mode_dark: 'Oscuro',
      mode_light: 'Claro',
      features_kicker: 'CAPACIDADES DEL INSTRUMENTO',
      features_title: 'Precisión de laboratorio, tamaño de utilidad.',
      features_desc: 'Cada lectura viene directo de nodos de hardware y APIs de energía de Android — sin relleno, sin anuncios y sin telemetría externa.',
      feat1_title: 'Potencia y ETA CC-CV',
      feat1_desc: 'Miliamperios con signo, vatios en vivo, voltaje de celda, detección AC/USB/inalámbrica y modelo ETA consciente de la curva CC-CV.',
      feat2_title: 'Clústeres CPU y RAM / ZRAM',
      feat2_desc: 'Barras por núcleo separadas en Eficiencia y Rendimiento, promedios, frecuencias máximas y uso segmentado de RAM, caché y ZRAM.',
      feat3_title: 'Térmicas y salud de batería',
      feat3_desc: 'Temperatura en tiempo real, margen térmico PowerManager, capacidad de diseño vs. estimada, ciclos, plataforma SoC, kernel y uptime.',
      feat4_title: 'Detalle OLED y acento semántico',
      feat4_desc: 'Cifras tabulares sin vibración al muestrear cada 1s. El acento semántico cambia sutilmente con el calor o carga ultrarrápida en 8 paletas.',
      shots_kicker: 'CAPTURAS EN HARDWARE REAL',
      shots_title: 'Capturadas directamente en Android 16.',
      shots_desc: 'Sin maquetas ni renders sintéticos. Haz clic en cualquier pantalla para inspeccionarla a tamaño completo.',
      shots_swipe_hint: 'Desliza horizontalmente para ver las 4 pantallas →',
      shot0_title: 'Energía · Super Fast',
      shot0_desc: 'Anillo radial de 25.2 W, +5,720 mA, 4.40 V, acento cian dinámico y curva de vatios en vivo.',
      shot1_title: 'Sistema · CPU y RAM',
      shot1_desc: '6 núcleos de Eficiencia + 2 de Rendimiento con respaldo cpufreq, curva de carga y barra RAM/ZRAM.',
      shot2_title: 'Equipo · Rust Core',
      shot2_desc: 'Motor nativo aarch64 alineado a 16 KB, SoC y kernel Android 16, salud y ciclos registrados.',
      shot3_title: 'Temas · 8 Paletas',
      shot3_desc: 'Vista previa hairline en vivo, 6 temas OLED oscuros + 2 diurnos y control de acento semántico.',
      eng_kicker: 'INGENIERÍA Y SEGURIDAD',
      eng_title: 'Núcleo seguro en memoria. Cadena verificada.',
      eng_desc: 'Pensado para auditarse en minutos: superficie mínima, prohibiciones explícitas del compilador y verificación de procedencia en cada release.',
      bento1_tag: 'Rust Core Engine',
      bento1_title: '0 bloques unsafe en el núcleo',
      bento1_desc: 'Compilado con #![deny(unsafe_code)] a nivel de crate y #[forbid(unsafe_code)] en 4 módulos clave. Los handles de sesión usan OnceLock + Mutex + HashMap con buffers circulares fijos.',
      chip_ring: 'Buffers circulares fijos',
      bento2_tag: 'Listo para Android 16',
      bento2_title: 'Preparado para SELinux estricto y kernels modernos',
      bento2_li1: 'Respaldo SELinux: <code>/proc/stat</code> → carga ponderada <code>cpufreq</code>',
      bento2_li2: 'Integración de margen térmico <code>PowerManager</code>',
      bento2_li3: 'Alineación de página ELF <code>PT_LOAD</code> de 16 KB verificada',
      bento2_li4: 'Autocalibración Xiaomi de mAh y polaridad de corriente',
      bento3_tag: 'Privacidad 100% Offline',
      bento3_pill: '0 Permisos',
      bento3_title: 'Incapaz por diseño de enviar datos',
      bento3_li1: 'Sin permiso <code>INTERNET</code> — verificado con <code>aapt2</code> en CI',
      bento3_li2: 'Sin ubicación, Bluetooth ni rastreadores en segundo plano',
      bento3_li3: '<code>allowBackup="false"</code> mantiene la telemetría local',
      bento3_li4: 'Esta web tampoco usa cookies ni analíticas',
      bento4_tag: 'CI/CD y Cadena de Suministro',
      bento4_title: 'Pipelines duales y binarios verificables',
      bento4_desc: 'GitHub Actions compila la librería Rust y el APK en dos flujos independientes, verificando 8/8 exports JNI, .so sin comprimir, Dependabot y SLSA Build Provenance Attestation antes de publicar SHA256SUMS.txt.',
      pipe_jni: '✓ 8/8 exports JNI',
      pipe_uncomp: '✓ .so sin comprimir',
      pipe_dep: '✓ Dependabot',
      pipe_actions: '↗ Ver Actions',
      arch_tag: 'Flujo de Arquitectura',
      arch_pill: 'Ciclo de 1s',
      arch_ui_sub: 'Kotlin · Estado reactivo 1s · 8 temas',
      arch_jni_sub: 'Registro handles · OnceLock + Mutex',
      arch_rust_sub: '~368 KB .so · 0 unsafe · Ring buffers',
      arch_sys_sub: '/proc/meminfo · cpufreq · Battery API',
      dl_badge: 'Última Versión',
      dl_title: 'Instala VoltPulse y verifica cada byte.',
      dl_desc: 'APK independiente firmado directo desde GitHub Releases. Compara el resumen SHA-256 antes de instalar.',
      dl_meta_file: 'Artefacto',
      dl_meta_size: 'Tamaño',
      dl_meta_req: 'Compatibilidad',
      dl_meta_req_val: 'Android 8.0–16 · Alineado 16 KB',
      dl_btn_apk: 'Descargar APK',
      copy: 'Copiar',
      copied: '¡Copiado!',
      footer_releases: 'Releases',
      footer_ci: 'Estado CI',
      footer_license: 'PolyForm No Comercial 1.0.0',
      footer_commercial: 'Licencia Comercial',
      dl_downloads_unit: 'descargas',
      toast_theme: 'Tema aplicado:',
      toast_copied: 'Copiado al portapapeles',
      toast_copy_fail: 'Selecciona y copia manualmente',
      dl_synced: 'Sincronizado en vivo con GitHub Releases',
      dl_fallback: 'Mostrando metadatos verificados v1.1.0',
      dl_see_sums: 'Verificar en SHA256SUMS.txt'
    }
  };

  const SHOTS = [
    { src: 'assets/energy-superfast.png', titleKey: 'shot0_title', descKey: 'shot0_desc' },
    { src: 'assets/system-cpu-ram.png', titleKey: 'shot1_title', descKey: 'shot1_desc' },
    { src: 'assets/device-rust-core.png', titleKey: 'shot2_title', descKey: 'shot2_desc' },
    { src: 'assets/themes-studio.png', titleKey: 'shot3_title', descKey: 'shot3_desc' }
  ];

  // Runtime state
  const prefersReducedMotion = window.matchMedia('(prefers-reduced-motion: reduce)').matches;
  const RING_RADIUS = 108;
  const RING_CIRCUMFERENCE = 2 * Math.PI * RING_RADIUS;

  let currentLang = detectInitialLang();
  let currentThemeId = detectInitialTheme();
  let currentScenarioKey = 'superfast';
  let currentMetricKey = 'watts';
  let activeShotIndex = 0;
  let lastFocusedEl = null;
  let totalApkDownloads = null;
  let toastTimer = null;

  // Animated gauge state
  let displayState = {
    pct: SCENARIOS.superfast.pct,
    watts: SCENARIOS.superfast.watts,
    currentMa: SCENARIOS.superfast.currentMa,
    voltage: SCENARIOS.superfast.voltage,
    temp: SCENARIOS.superfast.temp
  };
  let gaugeRaf = null;
  let sparkCurrentSeries = SCENARIOS.superfast.series.watts.slice();
  let sparkTargetSeries = SCENARIOS.superfast.series.watts.slice();
  let sparkBreathPhase = 0;
  let sparkRaf = null;

  // Cached DOM references
  const root = document.documentElement;
  const metaThemeColor = document.getElementById('meta-theme-color');
  const langToggle = document.getElementById('lang-toggle');
  const themeQuickBtn = document.getElementById('theme-quick-btn');
  const activeThemeShort = document.getElementById('active-theme-short');
  const themePopover = document.getElementById('theme-popover');
  const themePopoverGrid = document.getElementById('theme-popover-grid');
  const themeGrid = document.getElementById('theme-grid');
  const studioActiveName = document.getElementById('studio-active-name');
  const mobileMenuBtn = document.getElementById('mobile-menu-btn');
  const mobileNav = document.getElementById('mobile-nav');

  const gaugeArc = document.getElementById('gauge-arc');
  const gaugeDotHalo = document.getElementById('gauge-dot-halo');
  const gaugeDotCore = document.getElementById('gauge-dot-core');
  const gaugePct = document.getElementById('gauge-pct');
  const gaugeWatts = document.getElementById('gauge-watts');
  const gaugeStatusText = document.getElementById('gauge-status-text');
  const metricCurrent = document.getElementById('metric-current');
  const metricVoltage = document.getElementById('metric-voltage');
  const metricTemp = document.getElementById('metric-temp');
  const gaugeEta = document.getElementById('gauge-eta');
  const gaugeSource = document.getElementById('gauge-source');
  const sparkAccentTag = document.getElementById('spark-accent-tag');
  const sparkMin = document.getElementById('spark-min');
  const sparkAct = document.getElementById('spark-act');
  const sparkMax = document.getElementById('spark-max');
  const sparkCanvas = document.getElementById('hero-sparkline');
  const sparkCtx = sparkCanvas ? sparkCanvas.getContext('2d') : null;

  const lightbox = document.getElementById('lightbox');
  const lightboxBackdrop = document.getElementById('lightbox-backdrop');
  const lightboxClose = document.getElementById('lightbox-close');
  const lightboxPrev = document.getElementById('lightbox-prev');
  const lightboxNext = document.getElementById('lightbox-next');
  const lightboxImg = document.getElementById('lightbox-img');
  const lightboxTitle = document.getElementById('lightbox-title');
  const lightboxCaption = document.getElementById('lightbox-caption');
  const lightboxCounter = document.getElementById('lightbox-counter');
  const toastEl = document.getElementById('toast');

  function detectInitialLang() {
    try {
      const saved = localStorage.getItem('vp-lang');
      if (saved === 'en' || saved === 'es') return saved;
    } catch (_) {}
    const nav = (navigator.language || '').toLowerCase();
    return nav.startsWith('es') ? 'es' : 'en';
  }

  function detectInitialTheme() {
    try {
      const saved = localStorage.getItem('vp-theme');
      if (THEMES.some(t => t.id === saved)) return saved;
    } catch (_) {}
    return 'obsidian';
  }

  function getTheme(id) {
    return THEMES.find(t => t.id === id) || THEMES[0];
  }

  function t(key) {
    return (I18N[currentLang] && I18N[currentLang][key]) || I18N.en[key] || key;
  }

  function showToast(message) {
    if (!toastEl) return;
    toastEl.textContent = message;
    toastEl.hidden = false;
    clearTimeout(toastTimer);
    toastTimer = setTimeout(() => {
      toastEl.hidden = true;
    }, 2400);
  }

  /* ------------------------------ Theme Engine ------------------------------ */
  function buildThemeControls() {
    if (themeGrid) {
      themeGrid.innerHTML = '';
      THEMES.forEach(theme => {
        const btn = document.createElement('button');
        btn.type = 'button';
        btn.className = 'theme-swatch';
        btn.setAttribute('role', 'radio');
        btn.setAttribute('data-theme-id', theme.id);
        btn.setAttribute('aria-checked', String(theme.id === currentThemeId));
        btn.style.setProperty('--sw-canvas', theme.canvas);
        btn.style.setProperty('--sw-surface', theme.surface);
        btn.style.setProperty('--sw-border', theme.border);
        btn.style.setProperty('--sw-border-strong', theme.borderStrong);
        btn.style.setProperty('--sw-accent', theme.accent);
        btn.style.setProperty('--sw-accent-rgb', theme.accentRgb);
        btn.style.setProperty('--sw-text', theme.text);
        btn.style.setProperty('--sw-on-accent', theme.onAccent);

        btn.innerHTML = `
          <div class="theme-swatch-top">
            <span class="swatch-dots" aria-hidden="true">
              <span class="swatch-dot-canvas"></span>
              <span class="swatch-dot-accent"></span>
            </span>
            <span class="swatch-check" aria-hidden="true">
              <svg width="11" height="11" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="3.2" stroke-linecap="round" stroke-linejoin="round"><path d="m5 12 5 5L20 7"/></svg>
            </span>
          </div>
          <div class="swatch-bottom">
            <span class="swatch-name">${theme.name}</span>
            <span class="swatch-mode" data-mode-label="${theme.mode}">${t(theme.mode === 'dark' ? 'mode_dark' : 'mode_light')}</span>
          </div>
        `;
        btn.addEventListener('click', () => applyTheme(theme.id, true));
        themeGrid.appendChild(btn);
      });
    }

    if (themePopoverGrid) {
      themePopoverGrid.innerHTML = '';
      THEMES.forEach(theme => {
        const btn = document.createElement('button');
        btn.type = 'button';
        btn.className = 'popover-swatch';
        btn.setAttribute('role', 'menuitemradio');
        btn.setAttribute('data-theme-id', theme.id);
        btn.setAttribute('aria-checked', String(theme.id === currentThemeId));
        btn.innerHTML = `
          <span class="popover-dots" aria-hidden="true">
            <span class="popover-dot" style="background:${theme.canvas}"></span>
            <span class="popover-dot" style="background:${theme.accent}"></span>
          </span>
          <span>${theme.short}</span>
        `;
        btn.addEventListener('click', () => {
          applyTheme(theme.id, true);
          closeThemePopover();
        });
        themePopoverGrid.appendChild(btn);
      });
    }
  }

  function applyTheme(themeId, announce = false) {
    const theme = getTheme(themeId);
    currentThemeId = theme.id;
    root.setAttribute('data-theme', theme.id);
    if (metaThemeColor) metaThemeColor.setAttribute('content', theme.canvas);

    try {
      localStorage.setItem('vp-theme', theme.id);
    } catch (_) {}

    if (studioActiveName) studioActiveName.textContent = theme.name;
    if (activeThemeShort) activeThemeShort.textContent = theme.short;

    document.querySelectorAll('[data-theme-id]').forEach(el => {
      const isActive = el.getAttribute('data-theme-id') === theme.id;
      el.classList.toggle('is-active', isActive);
      if (el.hasAttribute('aria-checked')) {
        el.setAttribute('aria-checked', String(isActive));
      }
    });

    // If current hero scenario uses preset accent, sync immediately
    syncHeroAccent(SCENARIOS[currentScenarioKey]);
    drawSparkline();

    if (announce) {
      showToast(`${t('toast_theme')} ${theme.name}`);
    }
  }

  function openThemePopover() {
    if (!themePopover || !themeQuickBtn) return;
    themePopover.hidden = false;
    themeQuickBtn.setAttribute('aria-expanded', 'true');
  }

  function closeThemePopover() {
    if (!themePopover || !themeQuickBtn) return;
    themePopover.hidden = true;
    themeQuickBtn.setAttribute('aria-expanded', 'false');
  }

  /* ------------------------------ i18n Engine ------------------------------- */
  function applyLanguage(lang, persist = false) {
    currentLang = lang === 'es' ? 'es' : 'en';
    root.setAttribute('lang', currentLang);
    if (persist) {
      try {
        localStorage.setItem('vp-lang', currentLang);
      } catch (_) {}
    }

    document.querySelectorAll('[data-lang-opt]').forEach(el => {
      el.classList.toggle('is-active', el.getAttribute('data-lang-opt') === currentLang);
    });

    document.querySelectorAll('[data-i18n]').forEach(el => {
      const key = el.getAttribute('data-i18n');
      const val = t(key);
      // Only trusted internal I18N strings containing <code> tags use innerHTML
      if (val.includes('<code>')) {
        el.innerHTML = val;
      } else {
        el.textContent = val;
      }
    });

    document.querySelectorAll('[data-mode-label]').forEach(el => {
      const mode = el.getAttribute('data-mode-label');
      el.textContent = t(mode === 'dark' ? 'mode_dark' : 'mode_light');
    });

    document.title = currentLang === 'es'
      ? 'VoltPulse — Telemetría Android de Precisión en Rust'
      : 'VoltPulse — Precision Android Telemetry in Rust';

    updateScenarioText(SCENARIOS[currentScenarioKey]);
    updateSparkStats();

    if (lightbox && !lightbox.hidden) {
      renderLightboxSlide(activeShotIndex);
    }

    // Update release status caption and downloads pill if already fetched
    const statusEl = document.getElementById('dl-release-status');
    if (statusEl && statusEl.dataset.state) {
      const tagSuffix = statusEl.dataset.state === 'dl_synced' && statusEl.dataset.tag ? ` (${statusEl.dataset.tag})` : '';
      statusEl.textContent = `${t(statusEl.dataset.state)}${tagSuffix}`;
    }
    renderDownloadsPill();
  }

  function renderDownloadsPill() {
    const pill = document.getElementById('dl-downloads-pill');
    if (!pill || totalApkDownloads === null) return;
    pill.textContent = `${totalApkDownloads.toLocaleString('en-US')} ${t('dl_downloads_unit')}`;
    pill.hidden = false;
  }

  /* ----------------------- Hero Gauge & Live Sparkline ---------------------- */
  function formatCurrent(val) {
    const rounded = Math.round(val);
    const sign = rounded >= 0 ? '+' : '-';
    return `${sign}${Math.abs(rounded).toLocaleString('en-US')} mA`;
  }

  function formatWatts(val) {
    const clean = Math.abs(val) < 0.05 ? 0 : val;
    return `${clean.toFixed(1)} W`;
  }

  function formatVoltage(val) {
    return `${val.toFixed(2)} V`;
  }

  function formatTemp(val) {
    return `${val.toFixed(1)} °C`;
  }

  function getActiveHeroAccent() {
    const sc = SCENARIOS[currentScenarioKey];
    if (sc.usePreset) {
      const theme = getTheme(currentThemeId);
      return { hex: theme.accent, rgb: theme.accentRgb };
    }
    return { hex: sc.accent, rgb: sc.accentRgb };
  }

  function syncHeroAccent(scenario) {
    const theme = getTheme(currentThemeId);
    const accent = scenario.usePreset ? theme.accent : scenario.accent;
    const rgb = scenario.usePreset ? theme.accentRgb : scenario.accentRgb;
    root.style.setProperty('--hero-accent', accent);
    root.style.setProperty('--hero-accent-rgb', rgb);
  }

  function updateGaugeGeometry(pct) {
    if (!gaugeArc) return;
    const clamped = Math.max(0, Math.min(100, pct));
    const offset = RING_CIRCUMFERENCE * (1 - clamped / 100);
    gaugeArc.setAttribute('stroke-dasharray', String(RING_CIRCUMFERENCE));
    gaugeArc.setAttribute('stroke-dashoffset', String(offset));

    const angleRad = (clamped / 100) * Math.PI * 2 - Math.PI / 2;
    const cx = 130 + RING_RADIUS * Math.cos(angleRad);
    const cy = 130 + RING_RADIUS * Math.sin(angleRad);
    if (gaugeDotHalo) {
      gaugeDotHalo.setAttribute('cx', cx.toFixed(2));
      gaugeDotHalo.setAttribute('cy', cy.toFixed(2));
    }
    if (gaugeDotCore) {
      gaugeDotCore.setAttribute('cx', cx.toFixed(2));
      gaugeDotCore.setAttribute('cy', cy.toFixed(2));
    }
  }

  function updateScenarioText(scenario) {
    if (gaugeStatusText) gaugeStatusText.textContent = scenario.label[currentLang] || scenario.label.en;
    if (gaugeEta) gaugeEta.textContent = scenario.eta[currentLang] || scenario.eta.en;
    if (gaugeSource) gaugeSource.textContent = scenario.source[currentLang] || scenario.source.en;
    if (sparkAccentTag) sparkAccentTag.textContent = scenario.accentTag[currentLang] || scenario.accentTag.en;
  }

  function renderGaugeNumbers(state) {
    if (gaugePct) gaugePct.textContent = `${Math.round(state.pct)}%`;
    if (gaugeWatts) gaugeWatts.textContent = formatWatts(state.watts);
    if (metricCurrent) metricCurrent.textContent = formatCurrent(state.currentMa);
    if (metricVoltage) metricVoltage.textContent = formatVoltage(state.voltage);
    if (metricTemp) metricTemp.textContent = formatTemp(state.temp);
  }

  function selectScenario(key, immediate = false) {
    if (!SCENARIOS[key]) return;
    currentScenarioKey = key;
    const target = SCENARIOS[key];

    document.querySelectorAll('.scenario-pill').forEach(btn => {
      const isActive = btn.getAttribute('data-scenario') === key;
      btn.classList.toggle('is-active', isActive);
      btn.setAttribute('aria-selected', String(isActive));
    });

    syncHeroAccent(target);
    updateScenarioText(target);
    sparkTargetSeries = target.series[currentMetricKey].slice();
    updateSparkStats();

    if (immediate || prefersReducedMotion) {
      displayState = {
        pct: target.pct,
        watts: target.watts,
        currentMa: target.currentMa,
        voltage: target.voltage,
        temp: target.temp
      };
      sparkCurrentSeries = sparkTargetSeries.slice();
      updateGaugeGeometry(displayState.pct);
      renderGaugeNumbers(displayState);
      drawSparkline();
      return;
    }

    if (gaugeRaf) cancelAnimationFrame(gaugeRaf);
    const start = { ...displayState };
    const startSeries = sparkCurrentSeries.slice();
    const duration = 520;
    const t0 = performance.now();

    function step(now) {
      const p = Math.min(1, (now - t0) / duration);
      const ease = 1 - Math.pow(1 - p, 3);

      displayState.pct = start.pct + (target.pct - start.pct) * ease;
      displayState.watts = start.watts + (target.watts - start.watts) * ease;
      displayState.currentMa = start.currentMa + (target.currentMa - start.currentMa) * ease;
      displayState.voltage = start.voltage + (target.voltage - start.voltage) * ease;
      displayState.temp = start.temp + (target.temp - start.temp) * ease;

      sparkCurrentSeries = sparkTargetSeries.map((val, i) => {
        const s = startSeries[i] !== undefined ? startSeries[i] : val;
        return s + (val - s) * ease;
      });

      updateGaugeGeometry(displayState.pct);
      renderGaugeNumbers(displayState);
      drawSparkline();

      if (p < 1) {
        gaugeRaf = requestAnimationFrame(step);
      } else {
        gaugeRaf = null;
      }
    }

    gaugeRaf = requestAnimationFrame(step);
  }

  function formatMetricValue(val, metric) {
    if (metric === 'watts') return `${val.toFixed(1)} W`;
    if (metric === 'current') {
      const r = Math.round(val);
      return `${r >= 0 ? '+' : '-'}${Math.abs(r).toLocaleString('en-US')} mA`;
    }
    return `${val.toFixed(1)} °C`;
  }

  function updateSparkStats() {
    const arr = SCENARIOS[currentScenarioKey].series[currentMetricKey];
    const minVal = Math.min(...arr);
    const maxVal = Math.max(...arr);
    const actVal = arr[arr.length - 1];

    if (sparkMin) sparkMin.textContent = formatMetricValue(minVal, currentMetricKey);
    if (sparkAct) sparkAct.textContent = formatMetricValue(actVal, currentMetricKey);
    if (sparkMax) sparkMax.textContent = formatMetricValue(maxVal, currentMetricKey);
  }

  function resizeSparkCanvas() {
    if (!sparkCanvas) return;
    const rect = sparkCanvas.getBoundingClientRect();
    if (rect.width === 0 || rect.height === 0) return;
    const dpr = Math.min(window.devicePixelRatio || 1, 2);
    const targetW = Math.round(rect.width * dpr);
    const targetH = Math.round(rect.height * dpr);
    if (sparkCanvas.width !== targetW || sparkCanvas.height !== targetH) {
      sparkCanvas.width = targetW;
      sparkCanvas.height = targetH;
    }
  }

  function drawSparkline() {
    if (!sparkCanvas || !sparkCtx) return;
    resizeSparkCanvas();
    const dpr = Math.min(window.devicePixelRatio || 1, 2);
    const w = sparkCanvas.width / dpr;
    const h = sparkCanvas.height / dpr;
    if (w <= 0 || h <= 0) return;

    const ctx = sparkCtx;
    ctx.save();
    ctx.scale(dpr, dpr);
    ctx.clearRect(0, 0, w, h);

    const { hex: accentHex, rgb: accentRgb } = getActiveHeroAccent();
    const styles = getComputedStyle(root);
    const gridColor = styles.getPropertyValue('--grid-line').trim() || 'rgba(148,163,184,0.12)';

    const padX = 6;
    const padRight = 14;
    const padY = 12;
    const plotW = w - padX - padRight;
    const plotH = h - padY * 2;

    // Subtle horizontal gridlines
    ctx.strokeStyle = gridColor;
    ctx.lineWidth = 1;
    for (let i = 0; i < 3; i++) {
      const y = padY + (plotH / 2) * i;
      ctx.beginPath();
      ctx.moveTo(padX, y);
      ctx.lineTo(w - 4, y);
      ctx.stroke();
    }

    const pts = sparkCurrentSeries;
    const min = Math.min(...pts);
    const max = Math.max(...pts);
    const span = Math.max(max - min, 0.2);

    const coords = pts.map((v, i) => {
      const x = padX + (plotW * i) / (pts.length - 1);
      const norm = (v - min) / span;
      const breath = (!prefersReducedMotion && i === pts.length - 1)
        ? Math.sin(sparkBreathPhase) * 1.4
        : 0;
      const y = padY + plotH - norm * plotH + breath;
      return { x, y };
    });

    // Smooth curve path helper
    function traceCurve() {
      ctx.moveTo(coords[0].x, coords[0].y);
      for (let i = 1; i < coords.length; i++) {
        const prev = coords[i - 1];
        const curr = coords[i];
        const midX = (prev.x + curr.x) / 2;
        ctx.bezierCurveTo(midX, prev.y, midX, curr.y, curr.x, curr.y);
      }
    }

    // Vertical gradient fill
    const grad = ctx.createLinearGradient(0, padY, 0, h);
    grad.addColorStop(0, `rgba(${accentRgb}, 0.34)`);
    grad.addColorStop(1, `rgba(${accentRgb}, 0.0)`);

    ctx.beginPath();
    traceCurve();
    ctx.lineTo(coords[coords.length - 1].x, h);
    ctx.lineTo(coords[0].x, h);
    ctx.closePath();
    ctx.fillStyle = grad;
    ctx.fill();

    // Glowing hairline stroke
    ctx.beginPath();
    traceCurve();
    ctx.strokeStyle = accentHex;
    ctx.lineWidth = 2.4;
    ctx.lineJoin = 'round';
    ctx.lineCap = 'round';
    ctx.stroke();

    // Concentric glowing endpoint dot
    const last = coords[coords.length - 1];
    const pulseR = prefersReducedMotion ? 8.5 : 8.5 + Math.sin(sparkBreathPhase * 1.5) * 2.2;

    ctx.beginPath();
    ctx.arc(last.x, last.y, pulseR, 0, Math.PI * 2);
    ctx.fillStyle = `rgba(${accentRgb}, 0.24)`;
    ctx.fill();

    ctx.beginPath();
    ctx.arc(last.x, last.y, 4, 0, Math.PI * 2);
    ctx.fillStyle = '#FFFFFF';
    ctx.strokeStyle = accentHex;
    ctx.lineWidth = 2.2;
    ctx.fill();
    ctx.stroke();

    ctx.restore();
  }

  function startSparkBreathLoop() {
    if (prefersReducedMotion || sparkRaf) return;
    function tick() {
      sparkBreathPhase += 0.055;
      if (!gaugeRaf) drawSparkline();
      sparkRaf = requestAnimationFrame(tick);
    }
    sparkRaf = requestAnimationFrame(tick);
  }

  function selectSparkMetric(metric) {
    if (!['watts', 'current', 'temp'].includes(metric)) return;
    currentMetricKey = metric;
    document.querySelectorAll('.spark-tab').forEach(btn => {
      const isActive = btn.getAttribute('data-metric') === metric;
      btn.classList.toggle('is-active', isActive);
      btn.setAttribute('aria-selected', String(isActive));
    });
    selectScenario(currentScenarioKey, prefersReducedMotion);
  }

  /* --------------------------- Lightbox Viewer ------------------------------ */
  function renderLightboxSlide(index) {
    const wrapped = ((index % SHOTS.length) + SHOTS.length) % SHOTS.length;
    activeShotIndex = wrapped;
    const shot = SHOTS[wrapped];
    if (lightboxImg) {
      lightboxImg.src = shot.src;
      lightboxImg.alt = `${t(shot.titleKey)} — ${t(shot.descKey)}`;
    }
    if (lightboxTitle) lightboxTitle.textContent = t(shot.titleKey);
    if (lightboxCaption) lightboxCaption.textContent = t(shot.descKey);
    if (lightboxCounter) lightboxCounter.textContent = `${wrapped + 1} / ${SHOTS.length}`;
  }

  function openLightbox(index, triggerEl) {
    if (!lightbox) return;
    lastFocusedEl = triggerEl || document.activeElement;
    renderLightboxSlide(index);
    lightbox.hidden = false;
    document.body.style.overflow = 'hidden';
    if (lightboxClose) lightboxClose.focus();
  }

  function closeLightbox() {
    if (!lightbox || lightbox.hidden) return;
    lightbox.hidden = true;
    document.body.style.overflow = '';
    if (lastFocusedEl && typeof lastFocusedEl.focus === 'function') {
      lastFocusedEl.focus();
    }
  }

  /* ----------------------- Clipboard Copy Controls -------------------------- */
  async function copyText(text) {
    if (navigator.clipboard && window.isSecureContext) {
      await navigator.clipboard.writeText(text);
      return true;
    }
    const ta = document.createElement('textarea');
    ta.value = text;
    ta.setAttribute('readonly', '');
    ta.style.position = 'fixed';
    ta.style.left = '-9999px';
    document.body.appendChild(ta);
    ta.select();
    const ok = document.execCommand('copy');
    document.body.removeChild(ta);
    if (!ok) throw new Error('execCommand copy failed');
    return true;
  }

  function bindCopyButtons() {
    document.querySelectorAll('.copy-btn').forEach(btn => {
      btn.addEventListener('click', async () => {
        const targetId = btn.getAttribute('data-copy-target');
        const target = document.getElementById(targetId);
        if (!target) return;
        const text = target.textContent.trim();
        const labelSpan = btn.querySelector('span');
        try {
          await copyText(text);
          btn.classList.add('is-copied');
          if (labelSpan) labelSpan.textContent = t('copied');
          showToast(t('toast_copied'));
          setTimeout(() => {
            btn.classList.remove('is-copied');
            if (labelSpan) labelSpan.textContent = t('copy');
          }, 1800);
        } catch (_) {
          showToast(t('toast_copy_fail'));
        }
      });
    });
  }

  /* -------------------- Live GitHub Releases Sync --------------------------- */
  function formatBytes(bytes) {
    if (!Number.isFinite(bytes) || bytes <= 0) return FALLBACK_RELEASE.size;
    return `${(bytes / (1024 * 1024)).toFixed(2)} MB`;
  }

  async function syncLatestRelease() {
    const statusEl = document.getElementById('dl-release-status');
    const controller = typeof AbortController !== 'undefined' ? new AbortController() : null;
    const timeoutId = controller ? setTimeout(() => controller.abort(), 6000) : null;

    try {
      const res = await fetch(RELEASES_API, {
        cache: 'no-store',
        headers: { Accept: 'application/vnd.github+json' },
        signal: controller ? controller.signal : undefined
      });
      if (!res.ok) throw new Error(`HTTP ${res.status}`);
      const list = await res.json();
      if (!Array.isArray(list)) throw new Error('Invalid releases payload');

      const published = list.filter(r => r && !r.draft && !r.prerelease);
      const data = published[0];
      if (!data || !data.tag_name) throw new Error('No published releases');

      // Sum APK download counts across all published releases (100% offline telemetry!)
      totalApkDownloads = published.reduce((sum, rel) => {
        const relAssets = Array.isArray(rel.assets) ? rel.assets : [];
        return sum + relAssets.reduce((aSum, a) => {
          const isApk = typeof a.name === 'string' && a.name.toLowerCase().endsWith('.apk');
          return aSum + (isApk && Number.isFinite(a.download_count) ? a.download_count : 0);
        }, 0);
      }, 0);
      renderDownloadsPill();

      const tag = data.tag_name;
      const assets = Array.isArray(data.assets) ? data.assets : [];
      const apkAsset = assets.find(a => typeof a.name === 'string' && a.name.toLowerCase().endsWith('.apk'));
      const shaAsset = assets.find(a => typeof a.name === 'string' && a.name.toUpperCase().includes('SHA256'));

      document.querySelectorAll('.js-version-tag').forEach(el => {
        el.textContent = tag;
      });

      const apkUrl = (apkAsset && apkAsset.browser_download_url) || data.html_url || FALLBACK_RELEASE.apkUrl;
      document.querySelectorAll('.js-apk-link').forEach(el => {
        el.setAttribute('href', apkUrl);
      });

      if (shaAsset && shaAsset.browser_download_url) {
        const shaLink = document.getElementById('dl-sha-link');
        if (shaLink) shaLink.setAttribute('href', shaAsset.browser_download_url);
      }

      if (apkAsset) {
        const sizeStr = formatBytes(apkAsset.size);
        const dlSize = document.getElementById('dl-size');
        const dlName = document.getElementById('dl-filename');
        const psCmd = document.getElementById('cmd-powershell');
        const shCmd = document.getElementById('cmd-bash');

        if (dlSize) dlSize.textContent = sizeStr;
        document.querySelectorAll('.js-size-inline').forEach(el => {
          el.textContent = sizeStr;
        });
        if (dlName) dlName.textContent = apkAsset.name;
        if (psCmd) psCmd.textContent = `Get-FileHash .\\${apkAsset.name} -Algorithm SHA256`;
        if (shCmd) shCmd.textContent = `sha256sum ${apkAsset.name}`;

        // Resolve SHA-256 from GitHub asset digest or release body
        let resolvedHash = null;
        if (typeof apkAsset.digest === 'string' && /^sha256:[a-f0-9]{64}$/i.test(apkAsset.digest)) {
          resolvedHash = apkAsset.digest.slice(7).toLowerCase();
        } else if (typeof data.body === 'string') {
          const match = data.body.match(/\b[a-f0-9]{64}\b/i);
          if (match) resolvedHash = match[0].toLowerCase();
        }

        const digestEl = document.getElementById('sha256-digest');
        if (digestEl) {
          if (resolvedHash) {
            digestEl.textContent = resolvedHash;
          } else if (tag !== FALLBACK_RELEASE.tag) {
            digestEl.textContent = t('dl_see_sums');
          }
        }
      }

      if (statusEl) {
        statusEl.dataset.state = 'dl_synced';
        statusEl.dataset.tag = tag;
        statusEl.textContent = `${t('dl_synced')} (${tag})`;
      }
    } catch (_) {
      if (statusEl) {
        statusEl.dataset.state = 'dl_fallback';
        statusEl.textContent = t('dl_fallback');
      }
    } finally {
      if (timeoutId) clearTimeout(timeoutId);
    }
  }

  /* ------------------------------ Event Wiring ------------------------------ */
  function bindEvents() {
    if (langToggle) {
      langToggle.addEventListener('click', () => {
        applyLanguage(currentLang === 'en' ? 'es' : 'en', true);
      });
    }

    if (themeQuickBtn) {
      themeQuickBtn.addEventListener('click', e => {
        e.stopPropagation();
        if (themePopover && themePopover.hidden) {
          openThemePopover();
        } else {
          closeThemePopover();
        }
      });
    }

    const themeJump = document.getElementById('theme-popover-jump');
    if (themeJump) {
      themeJump.addEventListener('click', () => closeThemePopover());
    }

    document.addEventListener('click', e => {
      if (themePopover && !themePopover.hidden) {
        if (!themePopover.contains(e.target) && !themeQuickBtn.contains(e.target)) {
          closeThemePopover();
        }
      }
    });

    if (mobileMenuBtn && mobileNav) {
      mobileMenuBtn.addEventListener('click', () => {
        const willOpen = mobileNav.hidden;
        mobileNav.hidden = !willOpen;
        mobileMenuBtn.setAttribute('aria-expanded', String(willOpen));
      });
      mobileNav.querySelectorAll('a').forEach(a => {
        a.addEventListener('click', () => {
          mobileNav.hidden = true;
          mobileMenuBtn.setAttribute('aria-expanded', 'false');
        });
      });
    }

    document.querySelectorAll('.scenario-pill').forEach(btn => {
      btn.addEventListener('click', () => selectScenario(btn.getAttribute('data-scenario')));
    });

    document.querySelectorAll('.spark-tab').forEach(btn => {
      btn.addEventListener('click', () => selectSparkMetric(btn.getAttribute('data-metric')));
    });

    document.querySelectorAll('.shot-trigger').forEach(btn => {
      btn.addEventListener('click', () => {
        const idx = Number(btn.getAttribute('data-shot-index')) || 0;
        openLightbox(idx, btn);
      });
    });

    if (lightboxBackdrop) lightboxBackdrop.addEventListener('click', closeLightbox);
    if (lightboxClose) lightboxClose.addEventListener('click', closeLightbox);
    if (lightboxPrev) lightboxPrev.addEventListener('click', () => renderLightboxSlide(activeShotIndex - 1));
    if (lightboxNext) lightboxNext.addEventListener('click', () => renderLightboxSlide(activeShotIndex + 1));

    document.addEventListener('keydown', e => {
      if (e.key === 'Escape') {
        if (lightbox && !lightbox.hidden) {
          closeLightbox();
        } else if (themePopover && !themePopover.hidden) {
          closeThemePopover();
          themeQuickBtn.focus();
        } else if (mobileNav && !mobileNav.hidden) {
          mobileNav.hidden = true;
          mobileMenuBtn.setAttribute('aria-expanded', 'false');
        }
      } else if (lightbox && !lightbox.hidden) {
        if (e.key === 'ArrowLeft') renderLightboxSlide(activeShotIndex - 1);
        if (e.key === 'ArrowRight') renderLightboxSlide(activeShotIndex + 1);
      }
    });

    let resizeTimer = null;
    window.addEventListener('resize', () => {
      clearTimeout(resizeTimer);
      resizeTimer = setTimeout(() => drawSparkline(), 80);
    });

    bindCopyButtons();
  }

  /* --------------------------------- Boot ----------------------------------- */
  function init() {
    buildThemeControls();
    applyTheme(currentThemeId, false);
    applyLanguage(currentLang, false);
    selectScenario('superfast', true);
    bindEvents();
    startSparkBreathLoop();
    syncLatestRelease();
  }

  if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', init, { once: true });
  } else {
    init();
  }
})();
