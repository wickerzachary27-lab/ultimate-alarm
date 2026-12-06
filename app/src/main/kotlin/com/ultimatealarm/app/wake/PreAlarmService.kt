package com.ultimatealarm.app.wake

import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.UserManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.ultimatealarm.app.R
import com.ultimatealarm.app.core.LocalLog
import com.ultimatealarm.app.data.AlarmRepository
import com.ultimatealarm.app.ring.AlarmPlayer
import com.ultimatealarm.app.ring.Notifications
import com.ultimatealarm.app.ring.RingingSession
import com.ultimatealarm.domain.model.VibrationPattern
import com.ultimatealarm.domain.wake.PreAlarmPolicy
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

/**
 * Pre-alarm gentle wake (R-401): soft sound + gentle vibration at low volume, auto-stops after
 * 60 s or when the main alarm rings. If the alarm has "sunrise" enabled the sunrise screen opens (R-402).
 */
@AndroidEntryPoint
class PreAlarmService : Service() {
    @Inject lateinit var repository: AlarmRepository

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var player: AlarmPlayer? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int,
    ): Int {
        val n =
            NotificationCompat
                .Builder(this, Notifications.CHANNEL_REMINDERS)
                .setSmallIcon(R.drawable.ic_alarm)
                .setContentTitle(getString(R.string.pre_alarm_title))
                .setSilent(true)
                .build()
        Notifications.ensureChannels(this)
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK else 0
        runCatching { ServiceCompat.startForeground(this, ID, n, type) }.onFailure { LocalLog.e("PRE_ALARM_FGS_FAIL", t = it) }
        val alarmId = intent?.getLongExtra(EXTRA_ALARM_ID, -1) ?: -1
        if (!PreAlarmPolicy.shouldPlay(RingingSession.isRinging)) {
            LocalLog.i("PRE_ALARM_SKIPPED", "id=$alarmId while ringing")
            stopSelf()
            return START_NOT_STICKY
        }
        scope.launch {
            val unlocked = getSystemService(UserManager::class.java).isUserUnlocked
            val alarm = if (unlocked) withContext(Dispatchers.IO) { runCatching { repository.get(alarmId) }.getOrNull() } else null
            if (!PreAlarmPolicy.shouldPlay(RingingSession.isRinging)) {
                LocalLog.i("PRE_ALARM_SKIPPED", "id=$alarmId while ringing")
                stopSelf()
                return@launch
            }
            if (alarm?.sunrise == true) showSunrise(alarm.schedule.preAlarmMinutes)
            player =
                AlarmPlayer(this@PreAlarmService).also {
                    it.start(alarm?.soundUri, alarm?.vibration ?: VibrationPattern.GENTLE, gentle = true)
                    it.setVolume(GENTLE_VOLUME)
                }
            LocalLog.i("PRE_ALARM_START", "id=$alarmId sunrise=${alarm?.sunrise}")
            delay(DURATION_MS)
            stopSelf()
        }
        return START_NOT_STICKY
    }

    /** Opens the sunrise screen (R-402) through a full-screen intent; a plain start is blocked in the background. */
    private fun showSunrise(minutes: Int) {
        try {
            getSystemService(NotificationManager::class.java).notify(Notifications.ID_SUNRISE, Notifications.sunrise(this, minutes))
        } catch (e: Exception) {
            LocalLog.e("SUNRISE_NOTIFY_FAIL", t = e)
        }
        // Also try directly: works while the app is in the foreground, where a full-screen intent only shows a heads-up.
        try {
            startActivity(
                Intent(this, SunriseActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    .putExtra(SunriseActivity.EXTRA_MINUTES, minutes),
            )
        } catch (e: Exception) {
            LocalLog.w("SUNRISE_LAUNCH_BLOCKED", t = e)
        }
    }

    override fun onDestroy() {
        // Never cancel the vibration of an alarm that is ringing now (R-143).
        player?.stop(cancelVibration = PreAlarmPolicy.mayCancelVibration(RingingSession.isRinging))
        runCatching { getSystemService(NotificationManager::class.java).cancel(Notifications.ID_SUNRISE) }
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val ID = 1010
        private const val EXTRA_ALARM_ID = "alarm_id"
        private const val DURATION_MS = 60_000L
        private const val GENTLE_VOLUME = 0.15f

        fun start(
            context: Context,
            alarmId: Long,
        ) {
            ContextCompat.startForegroundService(context, Intent(context, PreAlarmService::class.java).putExtra(EXTRA_ALARM_ID, alarmId))
        }

        fun stop(context: Context) {
            runCatching { context.stopService(Intent(context, PreAlarmService::class.java)) }
        }
    }
}
