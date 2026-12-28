#!/usr/bin/env bash
set -euo pipefail

PROJECT_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
RUST_CORE_DIR="${PROJECT_ROOT}/rust-core"
TARGET_TRIPLE="aarch64-linux-android"
API_LEVEL="26"
BUILT_LIB="${RUST_CORE_DIR}/target/${TARGET_TRIPLE}/release/libvoltpulse_core.so"
JNI_OUT_DIR="${PROJECT_ROOT}/app/src/main/jniLibs/arm64-v8a"
DEST_LIB="${JNI_OUT_DIR}/libvoltpulse_core.so"

find_android_ndk() {
  for direct in "${ANDROID_NDK_HOME:-}" "${ANDROID_NDK_ROOT:-}" "${ANDROID_NDK_LATEST_HOME:-}"; do
    if [[ -n "${direct}" && -d "${direct}" ]]; then
      echo "${direct}"
      return 0
    fi
  done

  for sdk in "${ANDROID_HOME:-}" "${ANDROID_SDK_ROOT:-}"; do
    if [[ -n "${sdk}" && -d "${sdk}/ndk" ]]; then
      local latest
      latest="$(find "${sdk}/ndk" -mindepth 1 -maxdepth 1 -type d | sort -V | tail -n 1 || true)"
      if [[ -n "${latest}" && -d "${latest}" ]]; then
        echo "${latest}"
        return 0
      fi
    fi
  done

  return 1
}

if ! NDK_DIR="$(find_android_ndk)"; then
  echo "ERROR: Android NDK not found. Set ANDROID_NDK_HOME or install NDK under ANDROID_HOME/ndk." >&2
  exit 1
fi

case "$(uname -s)" in
  Linux*)  HOST_TAG="linux-x86_64" ;;
  Darwin*) HOST_TAG="darwin-x86_64" ;;
  *)
    echo "ERROR: Unsupported host OS: $(uname -s). Use scripts/build-rust.ps1 on Windows." >&2
    exit 1
    ;;
esac

LLVM_BIN="${NDK_DIR}/toolchains/llvm/prebuilt/${HOST_TAG}/bin"
LINKER="${LLVM_BIN}/aarch64-linux-android${API_LEVEL}-clang"
AR_TOOL="${LLVM_BIN}/llvm-ar"

if [[ ! -x "${LINKER}" ]]; then
  echo "ERROR: NDK clang linker not found or not executable: ${LINKER}" >&2
  exit 1
fi
if [[ ! -x "${AR_TOOL}" ]]; then
  echo "ERROR: NDK llvm-ar not found or not executable: ${AR_TOOL}" >&2
  exit 1
fi

echo "Using Android NDK: ${NDK_DIR}"
echo "LLVM_BIN=${LLVM_BIN}"
if [[ -n "${GITHUB_ENV:-}" ]]; then
  echo "LLVM_BIN=${LLVM_BIN}" >> "${GITHUB_ENV}"
fi

export CARGO_TARGET_AARCH64_LINUX_ANDROID_LINKER="${LINKER}"
export CARGO_TARGET_AARCH64_LINUX_ANDROID_AR="${AR_TOOL}"
export CARGO_TARGET_AARCH64_LINUX_ANDROID_RUSTFLAGS="-C link-arg=-Wl,-z,max-page-size=16384"

pushd "${RUST_CORE_DIR}" >/dev/null
cargo build --release --locked --target "${TARGET_TRIPLE}"
popd >/dev/null

if [[ ! -f "${BUILT_LIB}" ]]; then
  echo "ERROR: Built library not found: ${BUILT_LIB}" >&2
  exit 1
fi

mkdir -p "${JNI_OUT_DIR}"
cp -f "${BUILT_LIB}" "${DEST_LIB}"

SIZE_BYTES="$(wc -c < "${DEST_LIB}" | tr -d '[:space:]')"
echo "Copied libvoltpulse_core.so -> ${DEST_LIB} (${SIZE_BYTES} bytes)"
