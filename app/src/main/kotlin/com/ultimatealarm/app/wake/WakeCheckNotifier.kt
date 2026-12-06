package com.ultimatealarm.app.wake

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.ultimatealarm.app.R
import com.ultimatealarm.app.core.LocalLog
import com.ultimatealarm.app.data.StatsRecorder
import com.ultimatealarm.app.ring.Notifications
import com.ultimatealarm.app.scheduling.AlarmEventKind
import com.ultimatealarm.app.scheduling.AndroidAlarmScheduler
import com.ultimatealarm.app.scheduling.DirectBootStore
import com.ultimatealarm.app.scheduling.MirroredEvent
import com.ultimatealarm.domain.schedule.WakeUpCheckPolicy
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.Instant
import javax.inject.Inject

/** "Are you up?" (R-403). If not confirmed within the window, WAKE_CHECK_DEADLINE re-rings the alarm. */
object WakeCheckNotifier {
    fun ask(
        context: Context,
        alarmId: Long,
    ) {
        val deadline = WakeUpCheckPolicy().reRingAt(Instant.now())
        DirectBootStore(context).apply {
            locked {
                AndroidAlarmScheduler(context).schedule(alarmId, AlarmEventKind.WAKE_CHECK_DEADLINE, deadline)
                remove(alarmId, AlarmEventKind.WAKE_CHECK)
                upsert(MirroredEvent(alarmId, deadline.toEpochMilli(), AlarmEventKind.WAKE_CHECK_DEADLINE))
            }
        }
        Notifications.ensureChannels(context)
        val confirm =
            PendingIntent.getBroadcast(
                context,
                alarmId.toInt(),
                Intent(context, WakeCheckReceiver::class.java).putExtra(WakeCheckReceiver.EXTRA_ALARM_ID, alarmId),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
        val n =
            NotificationCompat
                .Builder(context, Notifications.CHANNEL_WAKE_CHECK)
                .setSmallIcon(R.drawable.ic_alarm)
                .setContentTitle(context.getString(R.string.wake_check_title))
                .setContentText(context.getString(R.string.wake_check_text))
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setTimeoutAfter(WakeUpCheckPolicy().confirmWindow.toMillis())
                .setContentIntent(confirm)
                .addAction(0, context.getString(R.string.wake_check_confirm), confirm)
                .setAutoCancel(true)
                .build()
        runCatching { context.getSystemService(NotificationManager::class.java).notify(Notifications.ID_WAKE_CHECK, n) }
            .onFailure { LocalLog.e("WAKE_CHECK_NOTIFY_FAIL", t = it) }
        LocalLog.i("WAKE_CHECK_ASK", "id=$alarmId deadline=$deadline")
    }

    fun cancel(context: Context) {
        context.getSystemService(NotificationManager::class.java).cancel(Notifications.ID_WAKE_CHECK)
    }
}

@AndroidEntryPoint
class WakeCheckReceiver : BroadcastReceiver() {
    @Inject lateinit var stats: StatsRecorder

    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        val alarmId = intent.getLongExtra(EXTRA_ALARM_ID, -1)
        // Under the mirror lock, so a concurrent reschedule cannot re-arm the deadline just cancelled (ADR-021).
        DirectBootStore(context).let { mirror ->
            mirror.locked {
                AndroidAlarmScheduler(context).cancel(alarmId, AlarmEventKind.WAKE_CHECK_DEADLINE)
                mirror.remove(alarmId, AlarmEventKind.WAKE_CHECK_DEADLINE)
            }
        }
        WakeCheckNotifier.cancel(context)
        LocalLog.i("WAKE_CHECK_CONFIRMED", "id=$alarmId")
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            runCatching { stats.wakeCheck(alarmId, passed = true) }
            pending.finish()
        }
    }

    companion object {
        const val EXTRA_ALARM_ID = "alarm_id"
    }
}
