package com.ultimatealarm.app.scheduling

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.ultimatealarm.app.core.LocalLog
import com.ultimatealarm.app.ring.Notifications
import com.ultimatealarm.app.ring.RingingService
import com.ultimatealarm.app.ring.WakeLocks
import com.ultimatealarm.app.wake.PreAlarmService
import com.ultimatealarm.app.wake.WakeCheckNotifier

/**
 * Entry point for every scheduled event. Deliberately not Hilt-injected and does no I/O before
 * starting the ringing service: the fewer steps before sound, the fewer ways to fail (R-144).
 */
class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        if (intent.action != ACTION_FIRE) return
        val alarmId = intent.getLongExtra(EXTRA_ALARM_ID, -1)
        val kind = intent.getStringExtra(EXTRA_KIND)?.let { runCatching { AlarmEventKind.valueOf(it) }.getOrNull() } ?: AlarmEventKind.MAIN
        LocalLog.i("FIRE", "id=$alarmId kind=$kind")
        when (kind) {
            AlarmEventKind.PRE_ALARM -> safely("PRE_ALARM_FAIL") { PreAlarmService.start(context, alarmId) }
            AlarmEventKind.WAKE_CHECK -> safely("WAKE_CHECK_FAIL") { WakeCheckNotifier.ask(context, alarmId) }
            AlarmEventKind.BEDTIME -> safely("BEDTIME_FAIL") { Notifications.bedtime(context) }
            else -> ring(context, alarmId, kind)
        }
    }

    private fun ring(
        context: Context,
        alarmId: Long,
        kind: AlarmEventKind,
    ) {
        WakeLocks.acquire(context)
        if (kind == AlarmEventKind.WAKE_CHECK_DEADLINE) WakeCheckNotifier.cancel(context)
        PreAlarmService.stop(context)
        try {
            RingingService.ring(context, alarmId, kind)
        } catch (e: Exception) {
            // e.g. ForegroundServiceStartNotAllowedException: still get the user's attention.
            LocalLog.e("RING_SERVICE_START_FAIL", "id=$alarmId", e)
            Notifications.postFallbackFullScreen(context, "Alarm")
        }
    }

    private inline fun safely(
        event: String,
        block: () -> Unit,
    ) {
        try {
            block()
        } catch (e: Exception) {
            LocalLog.e(event, t = e)
        }
    }

    companion object {
        const val ACTION_FIRE = "com.ultimatealarm.app.action.FIRE"
        const val EXTRA_ALARM_ID = "alarm_id"
        const val EXTRA_KIND = "kind"
    }
}
