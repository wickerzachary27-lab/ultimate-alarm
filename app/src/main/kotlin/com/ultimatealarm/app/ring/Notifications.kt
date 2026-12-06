package com.ultimatealarm.app.ring

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.ultimatealarm.app.MainActivity
import com.ultimatealarm.app.R
import com.ultimatealarm.app.core.LocalLog

object Notifications {
    const val CHANNEL_RINGING = "ringing"
    const val CHANNEL_REMINDERS = "reminders"
    const val CHANNEL_WAKE_CHECK = "wake_check"
    const val ID_RINGING = 1001
    const val ID_WAKE_CHECK = 1002
    const val ID_BEDTIME = 1003
    const val ID_FALLBACK = 1004

    fun ensureChannels(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_RINGING, context.getString(R.string.channel_ringing), NotificationManager.IMPORTANCE_HIGH).apply {
                setSound(null, null) // Sound is played by AlarmPlayer on the alarm stream.
                enableVibration(false)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                setBypassDnd(true)
            },
        )
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_WAKE_CHECK, context.getString(R.string.channel_wake_check), NotificationManager.IMPORTANCE_HIGH),
        )
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_REMINDERS, context.getString(R.string.channel_reminders), NotificationManager.IMPORTANCE_DEFAULT),
        )
    }

    fun ringingActivityIntent(context: Context): PendingIntent =
        PendingIntent.getActivity(
            context,
            ID_RINGING,
            Intent(context, RingingActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_USER_ACTION),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

    fun ringing(
        context: Context,
        title: String,
    ): Notification {
        ensureChannels(context)
        val open = ringingActivityIntent(context)
        return NotificationCompat
            .Builder(context, CHANNEL_RINGING)
            .setSmallIcon(R.drawable.ic_alarm)
            .setContentTitle(title)
            .setContentText(context.getString(R.string.ringing_tap_to_dismiss))
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setFullScreenIntent(open, true)
            .setContentIntent(open)
            .build()
    }

    /** Bedtime reminder (R-500); tapping opens the app. */
    fun bedtime(context: Context) {
        ensureChannels(context)
        val open =
            PendingIntent.getActivity(
                context,
                ID_BEDTIME,
                Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
        val n =
            NotificationCompat
                .Builder(context, CHANNEL_REMINDERS)
                .setSmallIcon(R.drawable.ic_alarm)
                .setContentTitle(context.getString(R.string.bedtime_title))
                .setContentText(context.getString(R.string.bedtime_text))
                .setContentIntent(open)
                .setAutoCancel(true)
                .build()
        try {
            context.getSystemService(NotificationManager::class.java).notify(ID_BEDTIME, n)
        } catch (e: SecurityException) {
            LocalLog.e("BEDTIME_NOTIFY_DENIED", t = e)
        }
    }

    /** Last-resort path when the foreground service could not start (R-144). */
    fun postFallbackFullScreen(
        context: Context,
        title: String,
    ) {
        try {
            context.getSystemService(NotificationManager::class.java).notify(ID_FALLBACK, ringing(context, title))
        } catch (e: Exception) {
            LocalLog.e("FALLBACK_NOTIFY_FAIL", t = e)
        }
    }
}
