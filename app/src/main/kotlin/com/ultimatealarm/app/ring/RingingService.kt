package com.ultimatealarm.app.ring

import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import android.os.UserManager
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.ultimatealarm.app.R
import com.ultimatealarm.app.core.LocalLog
import com.ultimatealarm.app.data.AlarmRepository
import com.ultimatealarm.app.data.StatsRecorder
import com.ultimatealarm.app.scheduling.AlarmCoordinator
import com.ultimatealarm.app.scheduling.AlarmEventKind
import com.ultimatealarm.app.scheduling.DirectBootStore
import com.ultimatealarm.app.scheduling.PendingDismiss
import com.ultimatealarm.app.scheduling.RingingRecord
import com.ultimatealarm.app.scheduling.deferredWakeCheckAt
import com.ultimatealarm.app.scheduling.nextQueuedRing
import com.ultimatealarm.domain.audio.VolumePolicy
import com.ultimatealarm.domain.challenge.DismissReason
import com.ultimatealarm.domain.model.Alarm
import com.ultimatealarm.domain.model.RingRecovery
import com.ultimatealarm.domain.model.RingTransitions
import com.ultimatealarm.domain.model.RingWatchdog
import com.ultimatealarm.domain.model.VibrationPattern
import com.ultimatealarm.domain.schedule.WakeUpCheckMachine
import com.ultimatealarm.domain.schedule.WakeUpCheckState
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.time.Duration
import java.time.Instant
import javax.inject.Inject

/**
 * Foreground service that keeps the alarm sounding until a challenge (or the escape) ends it (R-140…R-144).
 * Every step is wrapped: a failure falls back to a more basic mechanism, never to silence.
 */
@AndroidEntryPoint
class RingingService : Service() {
    @Inject lateinit var repository: AlarmRepository

    @Inject lateinit var coordinator: AlarmCoordinator

    @Inject lateinit var mirror: DirectBootStore

    @Inject lateinit var stats: StatsRecorder

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var player: AlarmPlayer? = null
    private var volumePolicy = VolumePolicy()

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int,
    ): Int {
        val action = intent?.action
        // Always enter the foreground first: required within seconds of startForegroundService().
        goForeground(titleFor(RingingSession.state.value?.alarm))
        when (action) {
            ACTION_DISMISS -> finish(DismissReason.valueOf(intent.getStringExtra(EXTRA_REASON) ?: DismissReason.CHALLENGE.name))
            ACTION_SNOOZE -> snooze()
            else -> startRinging(intent)
        }
        return START_STICKY
    }

    /** Without the foreground, Android 17 mutes the alarm and every version may stop it (R-142, ADR-036). */
    private fun goForeground(title: String) {
        val entered = ringForegroundTypes(Build.VERSION.SDK_INT).any { goForegroundAs(it, title) }
        if (!entered) Notifications.postFallbackFullScreen(this, title)
    }

    private fun goForegroundAs(
        type: Int,
        title: String,
    ): Boolean =
        try {
            ServiceCompat.startForeground(this, Notifications.ID_RINGING, Notifications.ringing(this, title), type)
            true
        } catch (e: Exception) {
            LocalLog.e("FGS_START_FAIL", "type=$type", e)
            false
        }

    private fun startRinging(intent: Intent?) {
        val resumed = resumedRing(intent)
        val alarmId = resumed?.alarmId ?: intent?.getLongExtra(EXTRA_ALARM_ID, NO_ID) ?: NO_ID
        val fired = resumed?.kind ?: kindOf(intent)
        val current = RingingSession.state.value
        if (current != null) return ringWhileRinging(current, alarmId, fired)
        val carried = carriedRing(alarmId, fired, resumed)
        val kind = claimQueued(alarmId, fired, carried)
        val now = Instant.now()
        val locked = !isUnlocked()
        // Start sound immediately with defaults; never wait on storage before making noise.
        val p = AlarmPlayer(this).also { player = it }
        try {
            p.start(null, VibrationPattern.STANDARD)
        } catch (e: Exception) {
            LocalLog.e("PLAYER_START_FAIL", t = e)
        }
        // A resumed ring keeps its start time: the volume stays at full and the challenge time stays honest.
        val startedAt = carried?.let { Instant.ofEpochMilli(it.startedAtMillis) } ?: now
        RingingSession.begin(RingState(alarmId, kind, startedAt, alarm = null, locked = locked))
        LocalLog.i("RING_START", "id=$alarmId kind=$kind locked=$locked resumed=${carried != null}")
        val record = RingingRecord(alarmId, kind, startedAt.toEpochMilli(), carried?.eventId)
        runCatching { mirror.ringing = record }.onFailure { LocalLog.e("RINGING_RECORD_FAIL", t = it) }
        // A fired one-off must not stay mirrored, or the next locked boot would ring it again as "missed".
        if (kind.isOneOff) runCatching { coordinator.cancelOneOff(alarmId, kind) }.onFailure { LocalLog.e("ONE_OFF_CLEAR_FAIL", t = it) }
        watchdog(alarmId)
        scope.launch {
            val alarm = if (locked || alarmId < 0) null else loadAlarm(alarmId)
            if (alarm != null) {
                volumePolicy = VolumePolicy(rampUp = Duration.ofSeconds(alarm.rampSeconds.toLong()))
                if (alarm.soundUri != null || alarm.vibration != VibrationPattern.STANDARD) {
                    p.stop()
                    p.start(alarm.soundUri, alarm.vibration)
                }
                goForeground(titleFor(alarm))
            }
            val eventId = recordStart(record, locked, now)
            RingingSession.update { it.copy(alarm = alarm, eventId = eventId) }
            if (eventId != null && RingingSession.isRinging) runCatching { mirror.ringing = record.copy(eventId = eventId) }
            if (!locked) runCatching { coordinator.rescheduleAll("fired") }
            volumeLoop()
        }
        tryLaunchActivity()
    }

    /**
     * The ring this one carries on: a sticky restart's [resumed] ring, or else the ring a killed process left behind
     * (no sticky restart yet). A rescue of that alarm carries it on; another alarm queues it to ring next.
     */
    private fun carriedRing(
        alarmId: Long,
        fired: AlarmEventKind,
        resumed: RingingRecord?,
    ): RingingRecord? {
        if (resumed != null) return resumed
        val interrupted = runCatching { mirror.ringing }.getOrNull()
        RingStart.displaced(alarmId, interrupted)?.let { other ->
            runCatching { mirror.enqueueRing(other) }.onFailure { LocalLog.e("RING_QUEUE_FAIL", t = it) }
            LocalLog.i("RING_QUEUED", "id=${other.alarmId} kind=${other.kind} interrupted by id=$alarmId")
        }
        return RingStart.carriedOn(alarmId, fired, interrupted)
    }

    /**
     * This alarm is ringing now, so it no longer waits in the queue. A queued ring arrives as a rescue of its alarm:
     * it rings as what it originally was. A carried-on ring keeps its own kind.
     */
    private fun claimQueued(
        alarmId: Long,
        fired: AlarmEventKind,
        carried: RingingRecord?,
    ): AlarmEventKind {
        val queued = runCatching { mirror.claimQueuedRing(alarmId) }.getOrNull()
        return when {
            carried != null -> carried.kind
            fired == AlarmEventKind.RESCUE && queued != null -> queued.kind
            else -> fired
        }
    }

    private fun ringWhileRinging(
        current: RingState,
        alarmId: Long,
        kind: AlarmEventKind,
    ) {
        if (MergedRingPlan.of(current.alarmId, alarmId, kind) == MergedRingPlan.QUEUE) {
            // Another alarm: it rings with its own challenge once this ring ends (never dropped).
            runCatching { mirror.enqueueRing(RingingRecord(alarmId, kind, System.currentTimeMillis())) }
                .onFailure { LocalLog.e("RING_QUEUE_FAIL", t = it) }
            LocalLog.i("RING_QUEUED", "id=$alarmId kind=$kind while ringing id=${current.alarmId}")
        } else {
            LocalLog.i("RING_MERGED", "id=$alarmId kind=$kind while ringing")
        }
    }

    /** Writes the ring to the wake-up history (R-502) and returns the event it belongs to, if any. */
    private suspend fun recordStart(
        record: RingingRecord,
        locked: Boolean,
        now: Instant,
    ): Long? {
        val alarmId = record.alarmId
        val resumedEventId = record.eventId
        return when (RingStatsPlan.of(alarmId, record.kind, locked, resumedEventId)) {
            RingStatsPlan.NEW_EVENT -> runCatching { stats.ringStarted(alarmId, now) }.getOrNull()
            RingStatsPlan.WAKE_CHECK_MISSED -> runCatching { stats.wakeCheck(alarmId, passed = false) }.getOrNull()
            RingStatsPlan.RESUME -> resumedEventId
            RingStatsPlan.NONE -> null
        }
    }

    /** A sticky restart after a kill arrives with a null intent: resume the alarm that was ringing. */
    private fun resumedRing(intent: Intent?): RingingRecord? =
        if (intent?.hasExtra(EXTRA_ALARM_ID) == true) null else runCatching { mirror.ringing }.getOrNull()

    private fun kindOf(intent: Intent?): AlarmEventKind =
        intent?.getStringExtra(EXTRA_KIND)?.let { runCatching { AlarmEventKind.valueOf(it) }.getOrNull() } ?: AlarmEventKind.MAIN

    private suspend fun loadAlarm(id: Long): Alarm? =
        withTimeoutOrNull(LOAD_TIMEOUT_MS) {
            withContext(Dispatchers.IO) { runCatching { repository.get(id) }.getOrNull() }
        }

    private suspend fun volumeLoop() {
        while (scope.isActive) {
            val s = RingingSession.state.value ?: return
            val policy = if (s.activityIdleWindow) VolumePolicy.forActivity(volumePolicy) else volumePolicy
            player?.setVolume(policy.volume(s.startedAt, Instant.now(), s.lastInteraction))
            delay(VOLUME_TICK_MS)
        }
    }

    private fun tryLaunchActivity() {
        try {
            startActivity(
                Intent(this, RingingActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_USER_ACTION),
            )
        } catch (e: Exception) {
            // Background activity starts may be blocked; the full-screen intent covers that case.
            LocalLog.w("ACTIVITY_LAUNCH_BLOCKED", t = e)
        }
    }

    private fun snooze() {
        val s = RingingSession.state.value ?: return stopAndRingNext()
        val alarm = s.alarm
        if (alarm == null) {
            LocalLog.w("SNOOZE_IGNORED", "no alarm loaded")
            return
        }
        scope.launch {
            val now = Instant.now()
            val snoozed = RingTransitions.onSnoozed(alarm, now)
            if (snoozed == null) {
                LocalLog.w("SNOOZE_REFUSED", "id=${alarm.id}")
                RingingSession.restartChallenges()
                return@launch
            }
            val until = snoozed.schedule.snoozedUntil ?: return@launch
            val armed =
                withContext(Dispatchers.IO) {
                    val saved = runCatching { repository.save(snoozed) }.onFailure { LocalLog.e("SNOOZE_SAVE_FAIL", t = it) }.isSuccess
                    val rescheduled = saved && rescheduleForSnooze()
                    when (SnoozeOutcome.of(saved, rescheduled)) {
                        SnoozeOutcome.STOP -> true
                        // Stored but not re-armed: arm the snooze itself, so stopping never leaves nothing armed.
                        SnoozeOutcome.ARM_DIRECT ->
                            runCatching { coordinator.scheduleOneOff(alarm.id, AlarmEventKind.SNOOZE, until, alarm.label) }
                                .onFailure { LocalLog.e("SNOOZE_ARM_FAIL", t = it) }
                                .isSuccess
                        SnoozeOutcome.KEEP_RINGING -> false
                    }
                }
            if (!armed) {
                // Never fall back to silence (R-144): without a snooze armed, the alarm keeps ringing.
                LocalLog.w("SNOOZE_NOT_ARMED", "id=${alarm.id} keeps ringing")
                RingingSession.restartChallenges()
                return@launch
            }
            withContext(Dispatchers.IO) { runCatching { s.eventId?.let { stats.snoozed(it) } } }
            LocalLog.i("SNOOZED", "id=${alarm.id} until=$until")
            stopAndRingNext()
        }
    }

    private suspend fun rescheduleForSnooze(): Boolean =
        runCatching { coordinator.rescheduleAll("snooze") }.onFailure { LocalLog.e("SNOOZE_RESCHEDULE_FAIL", t = it) }.isSuccess

    private fun finish(reason: DismissReason) {
        val s = RingingSession.state.value ?: return stopAndRingNext()
        scope.launch {
            val now = Instant.now()
            withContext(Dispatchers.IO) {
                val locked = ringEndsLocked(s.locked, isUnlocked())
                // The ring may have started before the alarm loaded (locked, slow first open): try again, the ring is over.
                val alarm = s.alarm ?: if (locked || s.alarmId < 0) null else reloadAlarm(s.alarmId)
                val applied =
                    when (RingFinishPlan.of(s.alarmId, alarm != null)) {
                        RingFinishPlan.APPLY -> alarm != null && applyDismiss(alarm, now, reason)
                        RingFinishPlan.DEFER -> false
                        RingFinishPlan.NONE -> true
                    }
                if (!applied) {
                    // Applied by the next unlocked reschedule, so a dismissed one-shot is disabled, not re-armed (R-101).
                    runCatching { mirror.addPendingDismiss(PendingDismiss(s.alarmId, now.toEpochMilli())) }
                        .onFailure { LocalLog.e("PENDING_DISMISS_STORE_FAIL", t = it) }
                    // Not loaded, so applyDismiss did not run: arm the wake-up check from the mirror (R-403).
                    if (alarm == null) armDeferredWakeCheck(s.alarmId, now, reason)
                }
                runCatching { s.eventId?.let { stats.ringEnded(it, now, reason, s.startedAt) } }
                if (locked) {
                    // No reschedule before unlock: drop the event that rang, or a locked boot or clock change re-rings it.
                    runCatching { coordinator.consumeFired(s.alarmId, s.kind) }.onFailure { LocalLog.e("CONSUME_FIRED_FAIL", t = it) }
                } else {
                    runCatching { coordinator.rescheduleAll("dismissed") }
                }
            }
            LocalLog.i("RING_STOP", "id=${s.alarmId} reason=$reason")
            stopAndRingNext()
        }
    }

    /** Disables a one-shot etc. and arms the wake-up check. False when the alarm could not be saved. */
    private suspend fun applyDismiss(
        alarm: Alarm,
        now: Instant,
        reason: DismissReason,
    ): Boolean {
        val saved =
            runCatching { repository.save(RingTransitions.onDismissed(alarm, now)) }
                .onFailure { LocalLog.e("DISMISS_SAVE_FAIL", t = it) }
                .isSuccess
        val check = WakeUpCheckMachine.onDismissed(alarm.wakeUpCheck, now)
        if (check is WakeUpCheckState.Scheduled && reason != DismissReason.TEST) {
            runCatching { coordinator.scheduleOneOff(alarm.id, AlarmEventKind.WAKE_CHECK, check.at, alarm.label) }
                .onFailure { LocalLog.e("WAKE_CHECK_ARM_FAIL", t = it) }
        }
        return saved
    }

    /** The wake-up check of an alarm that could not be loaded (before first unlock), from the mirrored delays. */
    private fun armDeferredWakeCheck(
        alarmId: Long,
        now: Instant,
        reason: DismissReason,
    ) {
        val at = runCatching { deferredWakeCheckAt(mirror.wakeCheckMinutes, alarmId, now, reason) }.getOrNull() ?: return
        runCatching { coordinator.scheduleOneOff(alarmId, AlarmEventKind.WAKE_CHECK, at) }
            .onFailure { LocalLog.e("WAKE_CHECK_ARM_FAIL", t = it) }
        LocalLog.i("WAKE_CHECK_DEFERRED_ARMED", "id=$alarmId at=$at")
    }

    private suspend fun reloadAlarm(id: Long): Alarm? =
        withTimeoutOrNull(RELOAD_TIMEOUT_MS) { runCatching { repository.get(id) }.getOrNull() }

    /**
     * Ends this ring. If another alarm fired meanwhile it was queued: arm it to ring right after, as a rescue of
     * that alarm, so it gets its own ring and challenge (and survives a kill or reboot like any armed event).
     */
    private fun stopAndRingNext() {
        val finishedId = RingingSession.state.value?.alarmId
        // Its ring is over: drop a queue entry it still has (a claim that was not stored), best effort.
        finishedId?.let { id -> runCatching { mirror.claimQueuedRing(id) } }
        val next = runCatching { nextQueuedRing(mirror.queuedRings(), finishedId) }.getOrNull()
        if (next != null) {
            runCatching { coordinator.scheduleOneOff(next.alarmId, AlarmEventKind.RESCUE, Instant.now().plusMillis(QUEUE_GAP_MS)) }
                .onFailure { LocalLog.e("RING_NEXT_ARM_FAIL", t = it) }
            LocalLog.i("RING_NEXT", "id=${next.alarmId} kind=${next.kind}")
        }
        stopEverything(keepRescueFor = next?.alarmId)
    }

    /** Keeps a rescue event armed while ringing so a crash or kill cannot silence the alarm (R-144, ADR-020). */
    private fun watchdog(alarmId: Long) {
        scope.launch {
            while (isActive && RingingSession.isRinging) {
                runCatching { coordinator.scheduleOneOff(alarmId, AlarmEventKind.RESCUE, RingWatchdog.rescueAt(Instant.now())) }
                    .onFailure { LocalLog.e("RESCUE_ARM_FAIL", t = it) }
                delay(RingWatchdog.HEARTBEAT.toMillis())
            }
        }
    }

    private fun stopEverything(keepRescueFor: Long? = null) {
        runCatching { coordinator.cancelAllRescues(keep = keepRescueFor) }.onFailure { LocalLog.e("RESCUE_CLEAR_FAIL", t = it) }
        runCatching { mirror.ringing = null }
        player?.stop()
        player = null
        // Before the session ends: a fallback posted after this ring is over (another alarm's) must not be cancelled.
        getSystemService(NotificationManager::class.java).cancel(Notifications.ID_FALLBACK)
        RingingSession.end()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        WakeLocks.release()
        stopSelf()
    }

    override fun onDestroy() {
        player?.stop()
        scope.cancel()
        RingingSession.state.value?.let(::ringAgain)
        super.onDestroy()
    }

    /**
     * Android stopped this service in mid-ring, but the process lives on, so nothing restarts it. A ring left open here
     * would swallow its own rescue and every later alarm without a sound: end it, and let a rescue carry it on from
     * [DirectBootStore.ringing], as after a killed process (R-144, ADR-036).
     */
    private fun ringAgain(interrupted: RingState) {
        LocalLog.w("SERVICE_DESTROYED_WHILE_RINGING", "id=${interrupted.alarmId}")
        RingingSession.end()
        val at = RingRecovery.retryAfterServiceStopped(Instant.now())
        runCatching { coordinator.scheduleOneOff(interrupted.alarmId, AlarmEventKind.RESCUE, at) }
            .onFailure { LocalLog.e("RESCUE_ARM_FAIL", t = it) }
    }

    private fun isUnlocked(): Boolean = getSystemService(UserManager::class.java).isUserUnlocked

    private fun titleFor(alarm: Alarm?): String = alarm?.label?.takeIf { it.isNotBlank() } ?: getString(R.string.ringing_title)

    companion object {
        const val ACTION_RING = "com.ultimatealarm.app.action.RING"
        const val ACTION_DISMISS = "com.ultimatealarm.app.action.DISMISS"
        const val ACTION_SNOOZE = "com.ultimatealarm.app.action.SNOOZE"
        const val EXTRA_ALARM_ID = "alarm_id"
        const val EXTRA_KIND = "kind"
        const val EXTRA_REASON = "reason"
        const val NO_ID = -1L
        private const val LOAD_TIMEOUT_MS = 2_000L
        private const val RELOAD_TIMEOUT_MS = 10_000L
        private const val QUEUE_GAP_MS = 2_000L
        private const val VOLUME_TICK_MS = 500L

        fun ring(
            context: Context,
            alarmId: Long,
            kind: AlarmEventKind,
        ) {
            ContextCompat.startForegroundService(
                context,
                Intent(context, RingingService::class.java)
                    .setAction(ACTION_RING)
                    .putExtra(EXTRA_ALARM_ID, alarmId)
                    .putExtra(EXTRA_KIND, kind.name),
            )
        }

        fun dismiss(
            context: Context,
            reason: DismissReason,
        ) {
            context.startService(Intent(context, RingingService::class.java).setAction(ACTION_DISMISS).putExtra(EXTRA_REASON, reason.name))
        }

        fun snooze(context: Context) {
            context.startService(Intent(context, RingingService::class.java).setAction(ACTION_SNOOZE))
        }
    }
}
