package com.ultimatealarm.app

import android.Manifest
import android.app.ActivityOptions
import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioManager
import android.os.Build
import android.service.notification.StatusBarNotification
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.common.truth.Truth.assertThat
import com.ultimatealarm.app.ring.Notifications
import com.ultimatealarm.app.ring.RingingService
import com.ultimatealarm.app.ring.RingingSession
import com.ultimatealarm.app.scheduling.AlarmEventKind
import com.ultimatealarm.app.scheduling.AlarmReceiver
import com.ultimatealarm.app.scheduling.AndroidAlarmScheduler
import com.ultimatealarm.app.scheduling.DirectBootStore
import com.ultimatealarm.domain.challenge.DismissReason
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** The paths taken when the normal ringing path breaks (R-143, R-144). */
@RunWith(AndroidJUnit4::class)
class RingFallbackTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext
    private val nm = context.getSystemService(NotificationManager::class.java)

    @Before
    fun setUp() {
        if (Build.VERSION.SDK_INT >= 33) {
            instrumentation.uiAutomation.grantRuntimePermission(context.packageName, Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    @After
    fun tearDown() {
        if (RingingSession.isRinging) RingingService.dismiss(context, DismissReason.TEST)
        waitUntil(20_000) { !RingingSession.isRinging }
        nm.cancel(Notifications.ID_FALLBACK)
        val mirror = DirectBootStore(context)
        mirror.read().filter { it.kind == AlarmEventKind.RESCUE }.forEach { AndroidAlarmScheduler(context).cancel(it.alarmId, it.kind) }
        mirror.mutate { events -> events.filterNot { it.kind == AlarmEventKind.RESCUE } }
        listOf(-21L, -23L, -24L, -25L, -28L, -29L).forEach { mirror.claimQueuedRing(it) }
    }

    /**
     * SystemUI sends the notification's intent on a tap or as a full-screen intent, with the right to start an
     * activity from the background. This test process is in the background, so on API 34+ it must opt in to
     * granting that right, and hold it (the shell's START_ACTIVITIES_FROM_BACKGROUND), as SystemUI does.
     */
    private fun sendAsSystemUi(intent: PendingIntent) {
        if (Build.VERSION.SDK_INT < 34) return intent.send()
        val ui = instrumentation.uiAutomation
        ui.adoptShellPermissionIdentity("android.permission.START_ACTIVITIES_FROM_BACKGROUND")
        try {
            val options =
                ActivityOptions
                    .makeBasic()
                    .setPendingIntentBackgroundActivityStartMode(ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED)
                    .toBundle()
            intent.send(context, 0, null, null, null, null, options)
        } finally {
            ui.dropShellPermissionIdentity()
        }
    }

    /** Posting is asynchronous (slow on API 26 emulators): wait for the system to list it. */
    private fun postedFallback(): StatusBarNotification? {
        waitUntil(10_000) { nm.activeNotifications.any { it.id == Notifications.ID_FALLBACK } }
        return nm.activeNotifications.firstOrNull { it.id == Notifications.ID_FALLBACK }
    }

    private fun waitUntil(
        timeoutMs: Long,
        condition: () -> Boolean,
    ): Boolean {
        val end = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < end) {
            if (condition()) return true
            Thread.sleep(250)
        }
        return condition()
    }

    private fun alarmIsPlaying(): Boolean =
        context.getSystemService(AudioManager::class.java).activePlaybackConfigurations.any {
            it.audioAttributes.usage == AudioAttributes.USAGE_ALARM
        }

    /** Rings [alarmId] and then destroys the service the way Android does with an app it finds idle: the process lives on. */
    private fun ringAndStopTheService(alarmId: Long) {
        RingingService.ring(context, alarmId, AlarmEventKind.TEST)
        assertThat(waitUntil(20_000) { RingingSession.isRinging && alarmIsPlaying() }).isTrue()
        assertThat(context.stopService(Intent(context, RingingService::class.java))).isTrue()
        assertThat(waitUntil(10_000) { !alarmIsPlaying() }).isTrue()
    }

    @Test
    fun aRingWhoseServiceWasStoppedIsHeardAgainSoon() {
        // Regression: the ring still counted as on although nothing played, so its rescue joined it without a sound.
        ringAndStopTheService(-28)
        assertThat(waitUntil(30_000) { alarmIsPlaying() }).isTrue()
        assertThat(RingingSession.state.value?.alarmId).isEqualTo(-28L)
        assertThat(RingingSession.state.value?.kind).isEqualTo(AlarmEventKind.TEST)
    }

    @Test
    fun anotherAlarmIsHeardAfterTheServiceWasStopped() {
        // Regression: every later alarm waited behind the ring that no longer played, so none of them was heard.
        ringAndStopTheService(-28)
        RingingService.ring(context, -29, AlarmEventKind.TEST)
        assertThat(waitUntil(5_000) { alarmIsPlaying() }).isTrue()
        assertThat(RingingSession.state.value?.alarmId).isEqualTo(-29L)
        // The interrupted ring is not lost: it comes back once this one ends.
        assertThat(DirectBootStore(context).queuedRings().map { it.alarmId }).contains(-28L)
    }

    @Test
    fun theFallbackNotificationIsAudibleAndARescueIsArmed() {
        // Regression: the fallback used the silent ringing channel and nothing re-rang the alarm later.
        AlarmReceiver.onServiceStartFailed(context, -21, AlarmEventKind.MAIN)
        val channel = nm.getNotificationChannel(Notifications.CHANNEL_FALLBACK)
        assertThat(channel).isNotNull()
        assertThat(channel.sound).isNotNull()
        assertThat(channel.audioAttributes.usage).isEqualTo(AudioAttributes.USAGE_ALARM)
        assertThat(channel.shouldVibrate()).isTrue()
        val posted = postedFallback()
        assertThat(posted).isNotNull()
        assertThat(posted!!.notification.flags and Notification.FLAG_INSISTENT).isNotEqualTo(0)
        assertThat(DirectBootStore(context).read().any { it.alarmId == -21L && it.kind == AlarmEventKind.RESCUE }).isTrue()
    }

    @Test
    fun theFallbackChannelPlaysTheBundledAlarmSound() {
        // Regression: the channel used the system default alarm sound, which is silent when the user set it to "None".
        Notifications.ensureChannels(context)
        val channel = nm.getNotificationChannel(Notifications.CHANNEL_FALLBACK)
        assertThat(channel.sound).isEqualTo(Notifications.fallbackSound(context))
        assertThat(channel.sound.toString()).isEqualTo("android.resource://${context.packageName}/raw/fallback_alarm")
    }

    @Test
    fun theFallbackRescueRingsAsTheKindThatFired() {
        // Regression: the fallback rescue rang as RESCUE, so a locked dismiss consumed the rescue and left the
        // MAIN event mirrored; a reboot before unlock rang the dismissed alarm again.
        val mirror = DirectBootStore(context)
        AlarmReceiver.onServiceStartFailed(context, -23, AlarmEventKind.MAIN)
        assertThat(mirror.queuedRings().any { it.alarmId == -23L && it.kind == AlarmEventKind.MAIN }).isTrue()
        RingingService.ring(context, -23, AlarmEventKind.RESCUE)
        assertThat(waitUntil(20_000) { RingingSession.state.value?.alarmId == -23L }).isTrue()
        assertThat(RingingSession.state.value!!.kind).isEqualTo(AlarmEventKind.MAIN)
        assertThat(mirror.queuedRings().none { it.alarmId == -23L }).isTrue()
    }

    @Test
    fun aFallbackRescueArrivingDuringAnotherRingStillRingsItsAlarm() {
        // Regression: the rescue of an alarm whose service never started merged into another alarm's ring and was lost.
        RingingService.ring(context, -24, AlarmEventKind.TEST)
        assertThat(waitUntil(20_000) { RingingSession.state.value?.alarmId == -24L }).isTrue()
        AlarmReceiver.onServiceStartFailed(context, -25, AlarmEventKind.MAIN)
        RingingService.ring(context, -25, AlarmEventKind.RESCUE)
        Thread.sleep(2_000)
        assertThat(RingingSession.state.value!!.alarmId).isEqualTo(-24L)
        RingingService.dismiss(context, DismissReason.TEST)
        assertThat(waitUntil(60_000) { RingingSession.state.value?.alarmId == -25L }).isTrue()
        assertThat(RingingSession.state.value!!.kind).isEqualTo(AlarmEventKind.MAIN)
    }

    @Test
    fun theFallbackScreenStartsTheRingInsteadOfClosing() {
        // Regression: the fallback's full-screen intent opened a ringing screen that finished at once, silently.
        assertThat(RingingSession.isRinging).isFalse()
        Notifications.postFallbackFullScreen(context, "Alarm", -22, AlarmEventKind.TEST)
        val posted = postedFallback()
        assertThat(posted).isNotNull()
        sendAsSystemUi(posted!!.notification.contentIntent)
        assertThat(waitUntil(30_000) { RingingSession.isRinging }).isTrue()
        assertThat(RingingSession.state.value!!.alarmId).isEqualTo(-22L)
    }

    @Test
    fun theSunriseNotificationCanOpenTheSunriseScreenFromTheBackground() {
        // Regression: the sunrise screen was started with a plain startActivity, which API 29+ blocks.
        val n = Notifications.sunrise(context, minutes = 10)
        assertThat(n.fullScreenIntent).isNotNull()
        assertThat(nm.getNotificationChannel(n.channelId).importance).isEqualTo(NotificationManager.IMPORTANCE_HIGH)
        // Regression: NotificationCompat.setSilent(true) put it in a "silent" group with GROUP_ALERT_SUMMARY,
        // and SystemUI suppresses the full-screen intent of a group-alert-suppressed child (API 33+).
        assertThat(n.group).isNull()
        assertThat(n.groupAlertBehavior).isNotEqualTo(Notification.GROUP_ALERT_SUMMARY)
        // Silence comes from the channel instead.
        assertThat(nm.getNotificationChannel(n.channelId).sound).isNull()
        assertThat(nm.getNotificationChannel(n.channelId).shouldVibrate()).isFalse()
    }
}
