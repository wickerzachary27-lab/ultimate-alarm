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
 * Re-arms alarms after boot, locked boot, clock/zone change, app update, exact-alarm regrant (R-121, R-122), and
 * after an Auto Backup / device-transfer restore ([ACTION_REARM], sent by [RestoreBackupAgent], R-503).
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
        val unlocked = context.getSystemService(UserManager::class.java).isUserUnlocked
        LocalLog.i("RESCHEDULE_TRIGGER", "action=$action unlocked=$unlocked")
        if (!unlocked) {
            coordinator.rescheduleFromMirror(action)
            return
        }
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                coordinator.rescheduleAll(action.substringAfterLast('.'))
            } catch (e: Exception) {
                LocalLog.e("RESCHEDULE_FAIL", t = e)
                coordinator.rescheduleFromMirror("fallback")
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        /** Explicit re-arm request (no intent filter). A re-arm is idempotent, so another sender can do no harm. */
        const val ACTION_REARM = "com.ultimatealarm.app.action.REARM"

        val HANDLED: Set<String> =
            setOf(
                Intent.ACTION_BOOT_COMPLETED,
                Intent.ACTION_LOCKED_BOOT_COMPLETED,
                Intent.ACTION_TIME_CHANGED,
                Intent.ACTION_TIMEZONE_CHANGED,
                Intent.ACTION_MY_PACKAGE_REPLACED,
                AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED,
                ACTION_REARM,
            )
    }
}
