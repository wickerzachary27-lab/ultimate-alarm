package com.ultimatealarm.app.scheduling

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.ultimatealarm.app.R
import com.ultimatealarm.app.core.LocalLog
import com.ultimatealarm.app.ring.Notifications
import com.ultimatealarm.app.ring.RingingService
import com.ultimatealarm.app.ring.RingingSession
import com.ultimatealarm.app.ring.WakeLocks
import com.ultimatealarm.app.wake.PreAlarmService
import com.ultimatealarm.app.wake.WakeCheckNotifier
import com.ultimatealarm.domain.model.RingRecovery
import com.ultimatealarm.domain.wake.PreAlarmPolicy
import java.time.Instant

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
            AlarmEventKind.PRE_ALARM ->
                if (PreAlarmPolicy.shouldPlay(RingingSession.isRinging)) {
                    safely("PRE_ALARM_FAIL") { PreAlarmService.start(context, alarmId) }
                } else {
                    LocalLog.i("PRE_ALARM_SKIPPED", "id=$alarmId while ringing")
                }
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
            val wasRinging = RingingSession.isRinging
            RingingService.ring(context, alarmId, kind)
            // A rescue after an earlier failed start: the service plays now, so the insistent fallback can stop.
            if (!wasRinging) Notifications.cancelFallback(context)
        } catch (e: Exception) {
            // e.g. ForegroundServiceStartNotAllowedException: still get the user's attention.
            LocalLog.e("RING_SERVICE_START_FAIL", "id=$alarmId", e)
            onServiceStartFailed(context, alarmId, kind)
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

        /**
         * The ringing service could not start, so nothing is playing (R-143, R-144). Post the audible, insistent
         * fallback notification (its full-screen intent starts the ring from the foreground) and arm a rescue
         * event so the alarm rings again even if nobody opens it.
         */
        fun onServiceStartFailed(
            context: Context,
            alarmId: Long,
            kind: AlarmEventKind,
            now: Instant = Instant.now(),
        ) {
            Notifications.postFallbackFullScreen(context, context.getString(R.string.ringing_title), alarmId, kind)
            val at = RingRecovery.retryAfterServiceStartFailure(now)
            try {
                val mirror = DirectBootStore(context)
                mirror.locked {
                    AndroidAlarmScheduler(context).schedule(alarmId, AlarmEventKind.RESCUE, at)
                    mirror.upsert(MirroredEvent(alarmId, at.toEpochMilli(), AlarmEventKind.RESCUE))
                }
                // Queued as what fired: the rescue then rings as that kind (so a locked dismiss consumes the right
                // event), and if another ring is on when it arrives, this alarm still rings after it (ADR-024).
                mirror.enqueueRing(RingingRecord(alarmId, kind, now.toEpochMilli()))
                LocalLog.i("FALLBACK_RESCUE_ARMED", "id=$alarmId at=$at")
            } catch (e: Exception) {
                LocalLog.e("RESCUE_ARM_FAIL", "id=$alarmId", e)
            }
        }
    }
}
