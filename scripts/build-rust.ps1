$ErrorActionPreference = "Stop"

$ProjectRoot = Split-Path -Parent $PSScriptRoot
$RustCoreDir = Join-Path $ProjectRoot "rust-core"
$TargetTriple = "aarch64-linux-android"
$ApiLevel = 26
$BuiltLib = Join-Path $RustCoreDir "target\$TargetTriple\release\libvoltpulse_core.so"
$JniOutDir = Join-Path $ProjectRoot "app\src\main\jniLibs\arm64-v8a"
$DestLib = Join-Path $JniOutDir "libvoltpulse_core.so"

if (-not (Test-Path $RustCoreDir)) {
    throw "No se encontro rust-core en: $RustCoreDir"
}

function Find-AndroidNdk {
    foreach ($direct in @($env:ANDROID_NDK_HOME, $env:ANDROID_NDK_ROOT)) {
        if ($direct -and (Test-Path $direct)) {
            return $direct
        }
    }

    $sdkCandidates = @(
        $env:ANDROID_HOME,
        $env:ANDROID_SDK_ROOT,
        $(if ($env:LOCALAPPDATA) { Join-Path $env:LOCALAPPDATA "Android\Sdk" } else { $null })
    ) | Where-Object { $_ -and (Test-Path $_) }

    foreach ($sdk in $sdkCandidates) {
        $ndkRoot = Join-Path $sdk "ndk"
        if (Test-Path $ndkRoot) {
            $latest = Get-ChildItem -Path $ndkRoot -Directory |
                Sort-Object {
                    try { [version]$_.Name } catch { [version]"0.0" }
                } -Descending |
                Select-Object -First 1
            if ($latest) {
                return $latest.FullName
            }
        }
    }

    throw "No se encontro Android NDK. Define ANDROID_NDK_HOME o instala el NDK via Android Studio/SDK Manager."
}

$NdkDir = Find-AndroidNdk
$LlvmBin = Join-Path $NdkDir "toolchains\llvm\prebuilt\windows-x86_64\bin"
$Linker = Join-Path $LlvmBin "aarch64-linux-android$ApiLevel-clang.cmd"
$Ar = Join-Path $LlvmBin "llvm-ar.exe"

if (-not (Test-Path $Linker)) {
    throw "No se encontro el linker clang en: $Linker"
}
if (-not (Test-Path $Ar)) {
    throw "No se encontro llvm-ar en: $Ar"
}

Write-Host "Usando Android NDK: $NdkDir" -ForegroundColor DarkGray
Write-Host "Compilando rust-core ($TargetTriple, release, 16KB aligned)..." -ForegroundColor Cyan

$env:CARGO_TARGET_AARCH64_LINUX_ANDROID_LINKER = $Linker
$env:CARGO_TARGET_AARCH64_LINUX_ANDROID_AR = $Ar
$env:CARGO_TARGET_AARCH64_LINUX_ANDROID_RUSTFLAGS = "-C link-arg=-Wl,-z,max-page-size=16384"

Push-Location $RustCoreDir
try {
    & cargo build --release --target $TargetTriple
    if ($LASTEXITCODE -ne 0) {
        throw "cargo build fallo con codigo de salida $LASTEXITCODE"
    }
} finally {
    Pop-Location
}

if (-not (Test-Path $BuiltLib)) {
    throw "No se encontro la libreria compilada: $BuiltLib"
}

New-Item -ItemType Directory -Force -Path $JniOutDir | Out-Null
Copy-Item -Path $BuiltLib -Destination $DestLib -Force

$SizeBytes = (Get-Item $DestLib).Length
$SizeKb = [Math]::Round($SizeBytes / 1024.0, 2)
Write-Host "Copiado libvoltpulse_core.so -> $DestLib ($SizeKb KB)" -ForegroundColor Green
