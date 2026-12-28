#![deny(unsafe_code)]

#[forbid(unsafe_code)]
mod engine;
#[forbid(unsafe_code)]
mod linux_telemetry;
#[forbid(unsafe_code)]
mod power;
#[forbid(unsafe_code)]
mod ring_buffer;

use std::collections::HashMap;
use std::panic::{catch_unwind, AssertUnwindSafe};
use std::sync::atomic::{AtomicI64, Ordering};
use std::sync::{Arc, Mutex, OnceLock};

use jni::objects::JClass;
use jni::sys::{jboolean, jdouble, jdoubleArray, jfloatArray, jint, jintArray, jlong, jstring};
use jni::JNIEnv;

use crate::engine::VoltEngine;
use crate::ring_buffer::DEFAULT_CAPACITY;

const MIN_HISTORY_CAPACITY: usize = 1;
const MAX_HISTORY_CAPACITY: usize = 3600;

type EngineHandle = Arc<Mutex<VoltEngine>>;
type EngineRegistry = Mutex<HashMap<i64, EngineHandle>>;

static NEXT_HANDLE_ID: AtomicI64 = AtomicI64::new(1);
static ENGINES: OnceLock<EngineRegistry> = OnceLock::new();

fn registry() -> &'static EngineRegistry {
    ENGINES.get_or_init(|| Mutex::new(HashMap::new()))
}

fn clamp_history_capacity(history_capacity: jint) -> usize {
    if history_capacity <= 0 {
        DEFAULT_CAPACITY
    } else {
        (history_capacity as usize).clamp(MIN_HISTORY_CAPACITY, MAX_HISTORY_CAPACITY)
    }
}

fn create_engine_handle(design_capacity_mah: f64, history_capacity: jint) -> i64 {
    let cap = clamp_history_capacity(history_capacity);
    let handle = NEXT_HANDLE_ID.fetch_add(1, Ordering::Relaxed);
    let engine = Arc::new(Mutex::new(VoltEngine::new(design_capacity_mah, cap)));
    let mut map = registry().lock().unwrap_or_else(|e| e.into_inner());
    map.insert(handle, engine);
    handle
}

fn destroy_engine_handle(handle: i64) -> bool {
    if handle <= 0 {
        return false;
    }
    let mut map = registry().lock().unwrap_or_else(|e| e.into_inner());
    map.remove(&handle).is_some()
}

fn with_engine<R>(handle: jlong, f: impl FnOnce(&mut VoltEngine) -> R) -> Option<R> {
    if handle <= 0 {
        return None;
    }
    let engine = {
        let map = registry().lock().unwrap_or_else(|e| e.into_inner());
        map.get(&handle).cloned()
    }?;
    let mut guard = engine.lock().unwrap_or_else(|e| e.into_inner());
    Some(f(&mut guard))
}

// `#[allow(unsafe_code)]` is required solely for `#[no_mangle]` JNI symbol exports;
// this crate contains zero `unsafe` blocks and zero raw pointer dereferences.
#[allow(unsafe_code)]
#[no_mangle]
pub extern "system" fn Java_com_voltpulse_app_nativebridge_NativeTelemetryBridge_nativeInit(
    _env: JNIEnv,
    _class: JClass,
    design_capacity_mah: jdouble,
    history_capacity: jint,
) -> jlong {
    catch_unwind(AssertUnwindSafe(|| {
        create_engine_handle(design_capacity_mah, history_capacity)
    }))
    .unwrap_or(0)
}

#[allow(unsafe_code)]
#[no_mangle]
pub extern "system" fn Java_com_voltpulse_app_nativebridge_NativeTelemetryBridge_nativeDestroy(
    _env: JNIEnv,
    _class: JClass,
    handle: jlong,
) {
    let _ = catch_unwind(AssertUnwindSafe(|| {
        let _ = destroy_engine_handle(handle);
    }));
}

#[allow(unsafe_code)]
#[no_mangle]
pub extern "system" fn Java_com_voltpulse_app_nativebridge_NativeTelemetryBridge_nativeResetSession(
    _env: JNIEnv,
    _class: JClass,
    handle: jlong,
) {
    let _ = catch_unwind(AssertUnwindSafe(|| {
        let _ = with_engine(handle, |engine| engine.reset_session());
    }));
}

#[allow(unsafe_code)]
#[no_mangle]
pub extern "system" fn Java_com_voltpulse_app_nativebridge_NativeTelemetryBridge_nativeConfigure(
    _env: JNIEnv,
    _class: JClass,
    handle: jlong,
    design_capacity_mah: jdouble,
    eta_target_pct: jint,
    polarity_mode: jint,
) {
    let _ = catch_unwind(AssertUnwindSafe(|| {
        let _ = with_engine(handle, |engine| {
            engine.configure(design_capacity_mah, eta_target_pct, polarity_mode);
        });
    }));
}

#[allow(unsafe_code, clippy::too_many_arguments)]
#[no_mangle]
pub extern "system" fn Java_com_voltpulse_app_nativebridge_NativeTelemetryBridge_nativeIngestAndSample(
    env: JNIEnv,
    _class: JClass,
    handle: jlong,
    timestamp_ms: jlong,
    level_pct: jint,
    is_charging: jboolean,
    is_full: jboolean,
    plugged: jint,
    voltage_mv: jint,
    temp_tenths_c: jint,
    raw_current_now: jlong,
    raw_charge_counter: jlong,
    android_eta_ms: jlong,
    max_charger_ua: jlong,
    max_charger_uv: jlong,
) -> jdoubleArray {
    catch_unwind(AssertUnwindSafe(|| {
        let sample = with_engine(handle, |engine| {
            engine.ingest_and_sample(
                timestamp_ms,
                level_pct,
                is_charging != 0,
                is_full != 0,
                plugged,
                voltage_mv,
                temp_tenths_c,
                raw_current_now,
                raw_charge_counter,
                android_eta_ms,
                max_charger_ua,
                max_charger_uv,
            )
        });
        let Some(values) = sample else {
            return std::ptr::null_mut();
        };
        let Ok(array) = env.new_double_array(values.len() as i32) else {
            return std::ptr::null_mut();
        };
        if env.set_double_array_region(&array, 0, &values).is_err() {
            return std::ptr::null_mut();
        }
        array.into_raw()
    }))
    .unwrap_or(std::ptr::null_mut())
}

#[allow(unsafe_code)]
#[no_mangle]
pub extern "system" fn Java_com_voltpulse_app_nativebridge_NativeTelemetryBridge_nativeGetCpuCores(
    env: JNIEnv,
    _class: JClass,
    handle: jlong,
) -> jintArray {
    catch_unwind(AssertUnwindSafe(|| {
        let cores = with_engine(handle, |engine| engine.get_cpu_cores_flat());
        let Some(values) = cores else {
            return std::ptr::null_mut();
        };
        let Ok(array) = env.new_int_array(values.len() as i32) else {
            return std::ptr::null_mut();
        };
        if !values.is_empty() && env.set_int_array_region(&array, 0, &values).is_err() {
            return std::ptr::null_mut();
        }
        array.into_raw()
    }))
    .unwrap_or(std::ptr::null_mut())
}

#[allow(unsafe_code)]
#[no_mangle]
pub extern "system" fn Java_com_voltpulse_app_nativebridge_NativeTelemetryBridge_nativeGetHistory(
    env: JNIEnv,
    _class: JClass,
    handle: jlong,
    channel: jint,
) -> jfloatArray {
    catch_unwind(AssertUnwindSafe(|| {
        let hist = with_engine(handle, |engine| engine.get_history(channel));
        let Some(values) = hist else {
            return std::ptr::null_mut();
        };
        let Ok(array) = env.new_float_array(values.len() as i32) else {
            return std::ptr::null_mut();
        };
        if !values.is_empty() && env.set_float_array_region(&array, 0, &values).is_err() {
            return std::ptr::null_mut();
        }
        array.into_raw()
    }))
    .unwrap_or(std::ptr::null_mut())
}

#[allow(unsafe_code)]
#[no_mangle]
pub extern "system" fn Java_com_voltpulse_app_nativebridge_NativeTelemetryBridge_nativeEngineVersion(
    env: JNIEnv,
    _class: JClass,
) -> jstring {
    catch_unwind(AssertUnwindSafe(|| {
        let version = format!("VoltPulse Core v1.0 (Rust {})", std::env::consts::ARCH);
        match env.new_string(version) {
            Ok(s) => s.into_raw(),
            Err(_) => std::ptr::null_mut(),
        }
    }))
    .unwrap_or(std::ptr::null_mut())
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn history_capacity_is_clamped_safely() {
        assert_eq!(clamp_history_capacity(-10), DEFAULT_CAPACITY);
        assert_eq!(clamp_history_capacity(0), DEFAULT_CAPACITY);
        assert_eq!(clamp_history_capacity(1), 1);
        assert_eq!(clamp_history_capacity(120), 120);
        assert_eq!(
            clamp_history_capacity(MAX_HISTORY_CAPACITY as i32),
            MAX_HISTORY_CAPACITY
        );
        assert_eq!(clamp_history_capacity(i32::MAX), MAX_HISTORY_CAPACITY);
    }

    #[test]
    fn invalid_and_negative_handles_return_none() {
        assert!(with_engine(0, |_| 1).is_none());
        assert!(with_engine(-42, |_| 1).is_none());
        assert!(with_engine(999_999, |_| 1).is_none());
        assert!(!destroy_engine_handle(0));
        assert!(!destroy_engine_handle(-1));
    }

    #[test]
    fn double_destroy_and_stale_handle_are_safe() {
        let handle = create_engine_handle(5000.0, 10_000);
        assert!(handle > 0);
        assert!(with_engine(handle, |engine| {
            let s =
                engine.ingest_and_sample(1000, 80, true, false, 1, 4200, 320, 2000, 0, -1, 0, 0);
            assert_eq!(s.len(), 32);
        })
        .is_some());

        assert!(destroy_engine_handle(handle));
        assert!(!destroy_engine_handle(handle));
        assert!(with_engine(handle, |_| 1).is_none());
    }
}
