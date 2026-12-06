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
) {
    private val clock: Clock get() = clockProvider()

    private val mutex = Mutex()

    suspend fun save(alarm: Alarm): Long {
        val id = repository.save(alarm)
        rescheduleAll("save")
        return id
    }

    suspend fun delete(id: Long) {
        cancelAll(id)
        repository.delete(id)
        rescheduleAll("delete")
    }

    /** Recomputes every alarm's next events. Safe to call any time; idempotent. */
    suspend fun rescheduleAll(reason: String) =
        mutex.withLock {
            val now = Instant.now(clock)
            val zone = clock.zone
            val alarms = repository.all()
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

    /** Re-arms events from the device-protected mirror (LOCKED_BOOT_COMPLETED, before unlock). */
    fun rescheduleFromMirror(reason: String) {
        val now = Instant.now(clock).toEpochMilli()
        val events = mirror.read()
        events.forEach { ev ->
            // Missed while powered off: ring right away rather than never (an alarm is never silently lost).
            val at = if (ev.atMillis > now) ev.atMillis else now + MISSED_GRACE_MS
            if (ev.kind.rings || ev.atMillis > now) scheduler.schedule(ev.alarmId, ev.kind, Instant.ofEpochMilli(at))
        }
        LocalLog.i("RESCHEDULE_MIRROR", "reason=$reason events=${events.size}")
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

    /** Clears every rescue event, whichever alarm armed it, so a finished ring leaves nothing to re-ring. */
    fun cancelAllRescues() {
        mirror.locked {
            mirror.read().filter { it.kind == AlarmEventKind.RESCUE }.forEach { scheduler.cancel(it.alarmId, it.kind) }
            mirror.mutate { events -> events.filterNot { it.kind == AlarmEventKind.RESCUE } }
        }
        onChanged()
    }

    private fun cancelAll(id: Long) = AlarmEventKind.entries.forEach { cancelOneOff(id, it) }

    private companion object {
        const val MISSED_GRACE_MS = 5_000L
    }
}
