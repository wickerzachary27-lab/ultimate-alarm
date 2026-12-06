package com.ultimatealarm.app.scheduling

import android.content.Context
import android.os.SystemClock
import android.provider.Settings

/** Identifies the current boot, so missed rings are handled once per boot (ADR-027). */
object BootId {
    /** Settings.Global.BOOT_COUNT; where a device lacks it, the boot's wall-clock minute (negated, so the two never mix). */
    fun current(context: Context): Long {
        val count = Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT, -1)
        if (count >= 0) return count.toLong()
        val bootedAt = System.currentTimeMillis() - SystemClock.elapsedRealtime()
        return -(bootedAt / MINUTE_MS) - 1
    }

    private const val MINUTE_MS = 60_000L
}
