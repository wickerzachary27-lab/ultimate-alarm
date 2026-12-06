package com.ultimatealarm.app.data

import android.content.Context
import com.ultimatealarm.domain.wake.BedtimePlanner

/** App-wide settings (bedtime reminder, R-500). Included in JSON backups as plain key/value pairs (R-503). */
class SettingsStore(
    context: Context,
) {
    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    var bedtimeEnabled: Boolean
        get() = prefs.getBoolean(KEY_BEDTIME, false)
        set(value) = prefs.edit().putBoolean(KEY_BEDTIME, value).apply()

    var sleepMinutes: Int
        get() = prefs.getInt(KEY_SLEEP, BedtimePlanner.DEFAULT_SLEEP_MINUTES)
        set(
        value
        ) = prefs.edit().putInt(KEY_SLEEP, value.coerceIn(BedtimePlanner.MIN_SLEEP_MINUTES, BedtimePlanner.MAX_SLEEP_MINUTES)).apply()

    fun export(): Map<String, String> = mapOf(KEY_BEDTIME to bedtimeEnabled.toString(), KEY_SLEEP to sleepMinutes.toString())

    fun import(values: Map<String, String>) {
        values[KEY_BEDTIME]?.toBooleanStrictOrNull()?.let { bedtimeEnabled = it }
        values[KEY_SLEEP]?.toIntOrNull()?.let { sleepMinutes = it }
    }

    private companion object {
        const val PREFS = "settings"
        const val KEY_BEDTIME = "bedtime_enabled"
        const val KEY_SLEEP = "sleep_minutes"
    }
}
