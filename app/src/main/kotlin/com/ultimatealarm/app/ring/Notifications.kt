package com.ultimatealarm.app.ring

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.net.Uri
import androidx.core.app.NotificationCompat
import com.ultimatealarm.app.MainActivity
import com.ultimatealarm.app.R
import com.ultimatealarm.app.core.LocalLog
import com.ultimatealarm.app.scheduling.AlarmEventKind
import com.ultimatealarm.app.wake.SunriseActivity
import com.ultimatealarm.domain.model.VibrationPattern

object Notifications {
    const val CHANNEL_RINGING = "ringing"
    const val CHANNEL_REMINDERS = "reminders"
    const val CHANNEL_WAKE_CHECK = "wake_check"

    /** Used only when the ringing service could not start: the notification itself must make the noise (R-143). */
    const val CHANNEL_FALLBACK = "ringing_fallback"

    /** Silent but high importance, so its full-screen intent may open the sunrise screen from the background (R-402). */
    const val CHANNEL_SUNRISE = "sunrise"
    const val ID_RINGING = 1001
    const val ID_WAKE_CHECK = 1002
    const val ID_BEDTIME = 1003
    const val ID_FALLBACK = 1004
    const val ID_SUNRISE = 1005

    /** Extras on the fallback's ringing-screen intent: which ring to start if none is running (R-144). */
    const val EXTRA_FALLBACK = "fallback"
    const val EXTRA_ALARM_ID = "alarm_id"
    const val EXTRA_KIND = "kind"

    /**
     * The fallback channel's sound: the bundled alarm tone, never the system default, which the user may have set to
     * "None" (R-143). A channel's sound cannot change after creation, so it must be right the first time.
     */
    fun fallbackSound(context: Context): Uri = Uri.parse("android.resource://${context.packageName}/raw/fallback_alarm")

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
            NotificationChannel(
                CHANNEL_FALLBACK,
                context.getString(R.string.channel_ringing_fallback),
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                val alarmAttributes =
                    AudioAttributes
                        .Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                setSound(fallbackSound(context), alarmAttributes)
                enableVibration(true)
                vibrationPattern = VibrationPattern.STANDARD.timings
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                setBypassDnd(true)
            },
        )
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_SUNRISE, context.getString(R.string.channel_sunrise), NotificationManager.IMPORTANCE_HIGH).apply {
                setSound(null, null)
                enableVibration(false)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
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

    /**
     * Last-resort path when the ringing service could not be started at all (R-143, R-144): nothing else is
     * playing, so the notification sounds on the alarm stream and keeps sounding (insistent) until it is
     * cancelled. Its full-screen intent opens the ringing screen, which starts the ring for [alarmId].
     */
    fun postFallbackFullScreen(
        context: Context,
        title: String,
        alarmId: Long,
        kind: AlarmEventKind,
    ) {
        try {
            ensureChannels(context)
            val open =
                PendingIntent.getActivity(
                    context,
                    ID_FALLBACK,
                    Intent(context, RingingActivity::class.java)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_USER_ACTION)
                        .putExtra(EXTRA_FALLBACK, true)
                        .putExtra(EXTRA_ALARM_ID, alarmId)
                        .putExtra(EXTRA_KIND, kind.name),
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                )
            val n =
                NotificationCompat
                    .Builder(context, CHANNEL_FALLBACK)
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
                    .apply { flags = flags or Notification.FLAG_INSISTENT }
            context.getSystemService(NotificationManager::class.java).notify(ID_FALLBACK, n)
        } catch (e: Exception) {
            LocalLog.e("FALLBACK_NOTIFY_FAIL", t = e)
        }
    }

    /** Silences the insistent fallback once a real ring plays (the ringing service owns the sound from then on). */
    fun cancelFallback(context: Context) {
        runCatching { context.getSystemService(NotificationManager::class.java).cancel(ID_FALLBACK) }
    }

    /** Whether the fallback notification is still showing, i.e. no ring has ended since it was posted. */
    fun fallbackPosted(context: Context): Boolean =
        runCatching {
            context.getSystemService(NotificationManager::class.java).activeNotifications.any { it.id == ID_FALLBACK }
        }.getOrDefault(false)

    /**
     * Pre-alarm notification for a sunrise alarm (R-402). A service may not start an activity from the
     * background (API 29+), so the sunrise screen is opened through this full-screen intent.
     */
    fun sunrise(
        context: Context,
        minutes: Int,
    ): Notification {
        ensureChannels(context)
        val open =
            PendingIntent.getActivity(
                context,
                ID_SUNRISE,
                Intent(context, SunriseActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_USER_ACTION)
                    .putExtra(SunriseActivity.EXTRA_MINUTES, minutes),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
        return NotificationCompat
            .Builder(context, CHANNEL_SUNRISE)
            .setSmallIcon(R.drawable.ic_alarm)
            .setContentTitle(context.getString(R.string.pre_alarm_title))
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            // Not setSilent(true): it groups the notification with GROUP_ALERT_SUMMARY, which also suppresses the
            // full-screen intent (API 33+). The sunrise channel itself has no sound and no vibration.
            .setAutoCancel(true)
            .setFullScreenIntent(open, true)
            .setContentIntent(open)
            .build()
    }
}
