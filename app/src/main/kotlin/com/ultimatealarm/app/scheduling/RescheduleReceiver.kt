package com.ultimatealarm.app.scheduling

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.UserManager
import com.ultimatealarm.app.core.LocalLog
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Re-arms alarms after boot, locked boot, clock/zone change, app update and exact-alarm regrant (R-121, R-122).
 * Exported for these system broadcasts only, which other apps cannot send; the restore re-arm goes to
 * [RearmReceiver], which is not exported.
 */
@AndroidEntryPoint
class RescheduleReceiver : BroadcastReceiver() {
    @Inject lateinit var coordinator: AlarmCoordinator

    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        val action = intent.action ?: return
        if (action !in HANDLED) return
        // Only a boot can have missed events; after a clock or zone change a past event already rang.
        reschedule(context, coordinator, action, ringMissed = action in BOOTS)
    }

    companion object {
        private val BOOTS: Set<String> = setOf(Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_LOCKED_BOOT_COMPLETED)

        val HANDLED: Set<String> =
            setOf(
                Intent.ACTION_BOOT_COMPLETED,
                Intent.ACTION_LOCKED_BOOT_COMPLETED,
                Intent.ACTION_TIME_CHANGED,
                Intent.ACTION_TIMEZONE_CHANGED,
                Intent.ACTION_MY_PACKAGE_REPLACED,
                AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED,
            )
    }
}

/**
 * Re-arms alarms after an Auto Backup / device-transfer restore ([ACTION_REARM], sent by [RestoreRearm], R-503).
 * Not exported: only the app's own PendingIntent reaches it, so another app cannot make it re-arm every alarm (and
 * write the local log) in a loop.
 */
@AndroidEntryPoint
class RearmReceiver : BroadcastReceiver() {
    @Inject lateinit var coordinator: AlarmCoordinator

    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        val action = intent.action ?: return
        if (action !in HANDLED) return
        reschedule(context, coordinator, action, ringMissed = false)
    }

    companion object {
        const val ACTION_REARM = "com.ultimatealarm.app.action.REARM"

        val HANDLED: Set<String> = setOf(ACTION_REARM)
    }
}

/** Locked: from the device-protected mirror. Unlocked: from Room, falling back to the mirror if that fails. */
private fun BroadcastReceiver.reschedule(
    context: Context,
    coordinator: AlarmCoordinator,
    action: String,
    ringMissed: Boolean,
) {
    val unlocked = context.getSystemService(UserManager::class.java).isUserUnlocked
    LocalLog.i("RESCHEDULE_TRIGGER", "action=$action unlocked=$unlocked")
    if (!unlocked) {
        coordinator.rescheduleFromMirror(action, ringMissed)
        return
    }
    val pending = goAsync()
    CoroutineScope(Dispatchers.IO).launch {
        try {
            coordinator.rescheduleAll(action.substringAfterLast('.'))
        } catch (e: Exception) {
            LocalLog.e("RESCHEDULE_FAIL", t = e)
            coordinator.rescheduleFromMirror("fallback", ringMissed)
        } finally {
            pending.finish()
        }
    }
}
