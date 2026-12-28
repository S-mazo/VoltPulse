# Preserve JNI bridge methods and constants accessed by libvoltpulse_core.so
-keep class com.voltpulse.app.nativebridge.NativeTelemetryBridge { *; }
-keep class com.voltpulse.app.nativebridge.NativeTelemetryBridge$SnapshotIdx { *; }

# Preserve telemetry and customization models
-keep class com.voltpulse.app.model.** { *; }

# Preserve charging foreground service
-keep class com.voltpulse.app.service.ChargingNotificationService { *; }

# PowerProfile is queried optionally via reflection with safe fallback
-dontwarn com.android.internal.os.PowerProfile
