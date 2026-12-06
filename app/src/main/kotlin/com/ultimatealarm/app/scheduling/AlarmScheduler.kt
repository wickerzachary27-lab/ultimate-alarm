package com.ultimatealarm.app.scheduling

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.ultimatealarm.app.MainActivity
import com.ultimatealarm.app.core.LocalLog
import java.time.Instant

/** Thin wrapper over AlarmManager. Alarms only ever use [AlarmManager.setAlarmClock] (ADR-003, R-003). */
interface AlarmScheduler {
    fun canScheduleExact(): Boolean

    fun schedule(
        alarmId: Long,
        kind: AlarmEventKind,
        at: Instant,
    )

    fun cancel(
        alarmId: Long,
        kind: AlarmEventKind,
    )
}

class AndroidAlarmScheduler(
    private val context: Context,
) : AlarmScheduler {
    private val alarmManager = context.getSystemService(AlarmManager::class.java)

    override fun canScheduleExact(): Boolean = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()

    override fun schedule(
        alarmId: Long,
        kind: AlarmEventKind,
        at: Instant,
    ) {
        val operation = operationIntent(context, alarmId, kind, PendingIntent.FLAG_UPDATE_CURRENT) ?: return
        val show =
            PendingIntent.getActivity(
                context,
                0,
                Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
        try {
            if (!kind.isAlarmClock) {
                // A reminder, not an alarm: Doze-tolerant, no exact-alarm permission, not shown as the next alarm.
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at.toEpochMilli(), operation)
                LocalLog.i("SCHEDULE_REMINDER", "id=$alarmId kind=$kind at=$at")
                return
            }
            alarmManager.setAlarmClock(AlarmManager.AlarmClockInfo(at.toEpochMilli(), show), operation)
            LocalLog.i("SCHEDULE", "id=$alarmId kind=$kind at=$at")
        } catch (e: SecurityException) {
            // Exact alarm permission revoked: never fall back to inexact (R-123). UI shows a blocking banner.
            LocalLog.e("SCHEDULE_DENIED", "id=$alarmId kind=$kind", e)
        }
    }

    override fun cancel(
        alarmId: Long,
        kind: AlarmEventKind,
    ) {
        operationIntent(context, alarmId, kind, PendingIntent.FLAG_NO_CREATE)?.let {
            alarmManager.cancel(it)
            it.cancel()
        }
    }

    companion object {
        fun operationIntent(
            context: Context,
            alarmId: Long,
            kind: AlarmEventKind,
            flags: Int,
        ): PendingIntent? {
            val intent =
                Intent(context, AlarmReceiver::class.java)
                    .setAction(AlarmReceiver.ACTION_FIRE)
                    .putExtra(AlarmReceiver.EXTRA_ALARM_ID, alarmId)
                    .putExtra(AlarmReceiver.EXTRA_KIND, kind.name)
            return PendingIntent.getBroadcast(
                context,
                AlarmEventKind.requestCode(alarmId, kind),
                intent,
                flags or PendingIntent.FLAG_IMMUTABLE,
            )
        }
    }
}
