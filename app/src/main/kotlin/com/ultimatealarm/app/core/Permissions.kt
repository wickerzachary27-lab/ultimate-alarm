package com.ultimatealarm.app.core

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings

/** Everything the onboarding/permissions screen needs (R-130…R-132). Requested at setup, never at ring time. */
enum class AppPermission(
    val title: String,
    val why: String,
) {
    NOTIFICATIONS("Notifications", "Shows the ringing alarm and the “Are you up?” check."),
    EXACT_ALARM("Exact alarms", "Lets the alarm ring at exactly the time you chose, even in battery saver."),
    FULL_SCREEN("Full-screen alarm", "Shows the alarm over the lock screen so you can do the challenge without unlocking."),
    CAMERA("Camera", "Used only during Color Hunt, OCR and QR challenges. Frames are never saved."),
    ACTIVITY("Physical activity", "Counts steps for the Activity challenge."),
    BATTERY("Battery optimisation", "Stops the phone from delaying or killing the alarm."),
}

object Permissions {
    fun isGranted(
        context: Context,
        p: AppPermission,
    ): Boolean =
        when (p) {
            AppPermission.NOTIFICATIONS ->
                Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                    Capabilities.granted(context, Manifest.permission.POST_NOTIFICATIONS)
            AppPermission.EXACT_ALARM ->
                Build.VERSION.SDK_INT < Build.VERSION_CODES.S || context.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()
            AppPermission.FULL_SCREEN ->
                Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE ||
                    context.getSystemService(NotificationManager::class.java).canUseFullScreenIntent()
            AppPermission.CAMERA -> Capabilities.granted(context, Manifest.permission.CAMERA)
            AppPermission.ACTIVITY ->
                Build.VERSION.SDK_INT < Build.VERSION_CODES.Q || Capabilities.granted(context, Manifest.permission.ACTIVITY_RECOGNITION)
            AppPermission.BATTERY ->
                context.getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(context.packageName)
        }

    /** Runtime permission string, if this is a runtime permission on this API level. */
    fun runtimePermission(p: AppPermission): String? =
        when (p) {
            AppPermission.NOTIFICATIONS ->
                if (Build.VERSION.SDK_INT >=
                    Build.VERSION_CODES.TIRAMISU
                ) {
                    Manifest.permission.POST_NOTIFICATIONS
                } else {
                    null
                }
            AppPermission.CAMERA -> Manifest.permission.CAMERA
            AppPermission.ACTIVITY -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) Manifest.permission.ACTIVITY_RECOGNITION else null
            else -> null
        }

    /** Settings screen for permissions that are not runtime dialogs. */
    fun settingsIntent(
        context: Context,
        p: AppPermission,
    ): Intent {
        val pkg = Uri.parse("package:${context.packageName}")
        return when {
            p == AppPermission.EXACT_ALARM && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
                Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, pkg)
            p == AppPermission.FULL_SCREEN && Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE ->
                Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, pkg)
            p == AppPermission.BATTERY -> Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
            p == AppPermission.NOTIFICATIONS ->
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            else -> Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pkg)
        }.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    /** Permissions without which alarms may not ring reliably. */
    val critical: List<AppPermission> = listOf(AppPermission.NOTIFICATIONS, AppPermission.EXACT_ALARM, AppPermission.FULL_SCREEN)
}

/** OEM-specific battery guidance (R-132). */
object OemGuidance {
    fun forManufacturer(manufacturer: String = Build.MANUFACTURER): String? =
        when (manufacturer.lowercase()) {
            "samsung" ->
                "Samsung: Settings → Apps → Ultimate Alarm → Battery → Unrestricted. Also remove it from " +
                    "Settings → Battery → Background usage limits → Sleeping / Deep sleeping apps."
            "xiaomi", "redmi", "poco" ->
                "Xiaomi: Settings → Apps → Manage apps → Ultimate Alarm → enable Autostart, " +
                    "and Battery saver → No restrictions. Lock the app in the recent-apps screen."
            "oneplus" ->
                "OnePlus: Settings → Battery → Battery optimisation → Ultimate Alarm → Don't optimise. " +
                    "Also Settings → Apps → Ultimate Alarm → Battery usage → Allow background activity."
            "huawei", "honor" ->
                "Huawei: Settings → Battery → App launch → Ultimate Alarm → Manage manually, and " +
                    "enable Auto-launch, Secondary launch and Run in background."
            else -> null
        }
}
