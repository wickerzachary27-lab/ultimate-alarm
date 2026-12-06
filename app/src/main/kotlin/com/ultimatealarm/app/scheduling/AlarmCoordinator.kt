package com.ultimatealarm.app.scheduling

import com.ultimatealarm.app.core.LocalLog
import com.ultimatealarm.app.data.AlarmRepository
import com.ultimatealarm.domain.model.Alarm
import com.ultimatealarm.domain.schedule.FireKind
import com.ultimatealarm.domain.schedule.NextFireCalculator
import com.ultimatealarm.domain.wake.BedtimePlanner
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Clock
import java.time.Instant

/**
 * Single place that turns stored alarms into AlarmManager entries + the direct-boot mirror (R-120…R-122).
 */
class AlarmCoordinator(
    private val repository: AlarmRepository,
    private val scheduler: AlarmScheduler,
    private val mirror: DirectBootStore,
    private val clockProvider: () -> Clock,
    private val bedtimeSleepMinutes: () -> Int? = { null },
    private val onChanged: () -> Unit = {},
    /** Identifies the current boot ([BootId]); null turns off ringing what a boot missed. */
    private val bootId: () -> Long? = { null },
) {
    private val clock: Clock get() = clockProvider()

    private val mutex = Mutex()

    suspend fun save(alarm: Alarm): Long {
        val id = repository.save(alarm)
        runCatching { mirror.removePendingDismissals(supersededDismissals(mirror.pendingDismissals(), id)) }
            .onFailure { LocalLog.e("PENDING_DISMISS_CLEAR_FAIL", t = it) }
        rescheduleAll("save")
        return id
    }

    suspend fun delete(id: Long) {
        cancelAll(id)
        // A deleted alarm waiting behind another ring must not ring once more afterwards.
        runCatching { mirror.claimQueuedRing(id) }.onFailure { LocalLog.e("RING_QUEUE_CLEAR_FAIL", t = it) }
        // Nor a ring of it that a force-stop cut off: the next ring of another alarm would queue that record.
        runCatching {
            val ringing = mirror.ringing
            if (ringing != null && ringingAfterDelete(ringing, id) == null) mirror.ringing = null
        }.onFailure { LocalLog.e("RINGING_RECORD_CLEAR_FAIL", t = it) }
        repository.delete(id)
        rescheduleAll("delete")
    }

    /** Recomputes every alarm's next events. Safe to call any time; idempotent. */
    suspend fun rescheduleAll(reason: String) =
        mutex.withLock {
            recoverMissedRings()
            val now = Instant.now(clock)
            val zone = clock.zone
            runCatching { applyPendingDismissals() }.onFailure { LocalLog.e("PENDING_DISMISS_FAIL", t = it) }
            val alarms = repository.all()
            runCatching { mirror.wakeCheckMinutes = wakeCheckMinutes(alarms) }.onFailure { LocalLog.e("WAKE_CHECK_MIRROR_FAIL", t = it) }
            val events = mutableListOf<MirroredEvent>()
            for (alarm in alarms) {
                scheduler.cancel(alarm.id, AlarmEventKind.MAIN)
                scheduler.cancel(alarm.id, AlarmEventKind.SNOOZE)
                scheduler.cancel(alarm.id, AlarmEventKind.PRE_ALARM)
                NextFireCalculator.nextFire(alarm.schedule, now, zone)?.let { fire ->
                    val kind = if (fire.kind == FireKind.SNOOZE) AlarmEventKind.SNOOZE else AlarmEventKind.MAIN
                    scheduler.schedule(alarm.id, kind, fire.at)
                    events += MirroredEvent(alarm.id, fire.at.toEpochMilli(), kind, alarm.label)
                }
                NextFireCalculator.nextPreAlarm(alarm.schedule, now, zone)?.let { pre ->
                    scheduler.schedule(alarm.id, AlarmEventKind.PRE_ALARM, pre.at)
                    events += MirroredEvent(alarm.id, pre.at.toEpochMilli(), AlarmEventKind.PRE_ALARM, alarm.label)
                }
            }
            scheduleBedtime(events, now)
            // Re-arm one-offs too: after a time change or an exact-alarm regrant the system may have dropped them.
            // Under the mirror lock, which every one-off cancel also takes, so a one-off cancelled meanwhile
            // (dismiss clearing the rescue, a confirmed wake-up check) is not brought back.
            mirror.locked {
                var keep = emptyList<MirroredEvent>()
                mirror.mutate { current -> (events + retainedOneOffs(current, now.toEpochMilli()).also { keep = it }) }
                keep.forEach { scheduler.schedule(it.alarmId, it.kind, Instant.ofEpochMilli(it.atMillis)) }
            }
            onChanged()
            LocalLog.i("RESCHEDULE", "reason=$reason alarms=${alarms.size} events=${events.size} zone=$zone")
        }

    /**
     * Applies dismissals that could not update their alarm when they happened (a ring before first unlock, or an
     * alarm that did not load in time), so a dismissed one-shot is disabled rather than re-armed (R-101).
     * A failure leaves them pending for the next reschedule.
     */
    private suspend fun applyPendingDismissals() {
        val pending = mirror.pendingDismissals()
        if (pending.isEmpty()) return
        pendingDismissUpdates(repository.all(), pending).forEach { repository.save(it) }
        mirror.removePendingDismissals(pending)
        LocalLog.i("PENDING_DISMISS_APPLIED", "count=${pending.size}")
    }

    /**
     * Re-arms events from the device-protected mirror (before unlock). [ringMissed]: after a boot, a past ringing
     * event was missed while powered off and rings right away rather than never (an alarm is never silently lost).
     */
    fun rescheduleFromMirror(
        reason: String,
        ringMissed: Boolean,
    ) {
        recoverMissedRings()
        val now = Instant.now(clock).toEpochMilli()
        val events = mirror.read()
        mirrorRearm(events, now, ringMissed, MISSED_GRACE_MS, MISSED_MAX_AGE_MS).forEach { (ev, at) ->
            scheduler.schedule(ev.alarmId, ev.kind, Instant.ofEpochMilli(at))
        }
        LocalLog.i("RESCHEDULE_MIRROR", "reason=$reason events=${events.size} ringMissed=$ringMissed")
    }

    /**
     * Once per boot, before anything re-arms: rings what the phone missed while it was off or rebooting
     * (ADR-027). The missed events become a rescue plus queued rings, which a reschedule keeps, whether the
     * user is locked or not; past events in the mirror would otherwise be dropped (unlocked) or have their
     * PendingIntent re-armed for the next occurrence by the unlock's reschedule. A failure is retried by the
     * next reschedule of the same boot.
     */
    private fun recoverMissedRings() {
        val boot = runCatching { bootId() }.getOrNull() ?: return
        runCatching {
            mirror.locked {
                val last = mirror.lastBoot
                if (last == boot) return@locked
                // No boot recorded yet (first run of this version): nothing tells a past event apart from one
                // that already rang, so only record this boot.
                if (last != null) ringMissed()
                mirror.lastBoot = boot
            }
        }.onFailure { LocalLog.e("MISSED_RING_FAIL", t = it) }
    }

    private fun ringMissed() {
        val now = Instant.now(clock).toEpochMilli()
        val ringing = runCatching { mirror.ringing }.getOrNull()
        val kept = ringingAfterBoot(ringing, now, MISSED_MAX_AGE_MS)
        // A ring cut off too long ago is not rung, so it must not be queued by the next ring either.
        if (ringing != null && kept == null) runCatching { mirror.ringing = null }
        val plan = missedRings(mirror.read(), kept, now, MISSED_MAX_AGE_MS) ?: return
        plan.queued.forEach { mirror.enqueueRing(it) }
        val at = now + MISSED_GRACE_MS
        scheduler.schedule(plan.rescueFor, AlarmEventKind.RESCUE, Instant.ofEpochMilli(at))
        // Under the mirror lock (recoverMissedRings), so plan.mirror is still the current mirror.
        mirror.write(
            plan.mirror.filterNot { it.alarmId == plan.rescueFor && it.kind == AlarmEventKind.RESCUE } +
                MirroredEvent(plan.rescueFor, at, AlarmEventKind.RESCUE),
        )
        LocalLog.i("MISSED_RINGS", "rescue=${plan.rescueFor} queued=${plan.queued.map { it.alarmId }}")
    }

    /** A ring ended before first unlock (no reschedule possible): drop the event that rang from the mirror. */
    fun consumeFired(
        alarmId: Long,
        kind: AlarmEventKind,
    ) {
        val now = Instant.now(clock).toEpochMilli()
        mirror.locked { mirror.mutate { consumeFired(it, alarmId, kind, now) } }
        onChanged()
    }

    fun scheduleOneOff(
        alarmId: Long,
        kind: AlarmEventKind,
        at: Instant,
        label: String = "",
    ) {
        mirror.locked {
            scheduler.schedule(alarmId, kind, at)
            mirror.upsert(MirroredEvent(alarmId, at.toEpochMilli(), kind, label))
        }
        onChanged()
    }

    fun cancelOneOff(
        alarmId: Long,
        kind: AlarmEventKind,
    ) {
        mirror.locked {
            scheduler.cancel(alarmId, kind)
            mirror.remove(alarmId, kind)
        }
        onChanged()
    }

    /** Bedtime reminder for the earliest upcoming alarm (R-500). Not mirrored: a missed reminder is not rung later. */
    private fun scheduleBedtime(
        events: List<MirroredEvent>,
        now: Instant,
    ) {
        scheduler.cancel(Bedtime.ID, AlarmEventKind.BEDTIME)
        val sleep = bedtimeSleepMinutes() ?: return
        val next = events.filter { it.kind == AlarmEventKind.MAIN }.minOfOrNull { it.atMillis }?.let(Instant::ofEpochMilli)
        BedtimePlanner.reminderAt(next, sleep, now)?.let { scheduler.schedule(Bedtime.ID, AlarmEventKind.BEDTIME, it) }
    }

    /**
     * Clears every rescue event, whichever alarm armed it, so a finished ring leaves nothing to re-ring.
     * [keep]: the alarm whose rescue was just armed to ring a queued alarm next.
     */
    fun cancelAllRescues(keep: Long? = null) {
        mirror.locked {
            val drop: (MirroredEvent) -> Boolean = { it.kind == AlarmEventKind.RESCUE && it.alarmId != keep }
            mirror.read().filter(drop).forEach { scheduler.cancel(it.alarmId, it.kind) }
            mirror.mutate { events -> events.filterNot(drop) }
        }
        onChanged()
    }

    private fun cancelAll(id: Long) = AlarmEventKind.entries.forEach { cancelOneOff(id, it) }

    private companion object {
        const val MISSED_GRACE_MS = 5_000L

        /** Older missed rings are dropped (see [missedRings]): a phone off all night still rings a morning alarm. */
        const val MISSED_MAX_AGE_MS = 6 * 60 * 60 * 1_000L
    }
}
