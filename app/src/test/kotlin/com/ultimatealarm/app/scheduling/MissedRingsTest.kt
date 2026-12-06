package com.ultimatealarm.app.scheduling

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class MissedRingsTest {
    private val now = 100_000_000L
    private val maxAge = 6 * 3_600_000L

    @Test
    fun aRingMissedWhileOffIsQueuedAndRescued() {
        // Regression: a boot with the user already unlocked re-armed only future events, so an alarm
        // missed while the phone was off never rang.
        val missed = MirroredEvent(7, now - 600_000, AlarmEventKind.MAIN)
        val next = MirroredEvent(7, now + 86_400_000, AlarmEventKind.MAIN)
        val plan = missedRings(listOf(missed, next), ringing = null, nowMillis = now, maxAgeMillis = maxAge)!!
        assertThat(plan.rescueFor).isEqualTo(7L)
        assertThat(plan.queued).containsExactly(RingingRecord(7, AlarmEventKind.MAIN, now))
        assertThat(plan.mirror).containsExactly(next)
    }

    @Test
    fun severalMissedAlarmsAllRingOneAfterAnother() {
        val a = MirroredEvent(1, now - 900_000, AlarmEventKind.MAIN)
        val b = MirroredEvent(2, now - 300_000, AlarmEventKind.SNOOZE)
        val plan = missedRings(listOf(b, a), ringing = null, nowMillis = now, maxAgeMillis = maxAge)!!
        assertThat(plan.rescueFor).isEqualTo(1L)
        assertThat(plan.queued)
            .containsExactly(RingingRecord(1, AlarmEventKind.MAIN, now), RingingRecord(2, AlarmEventKind.SNOOZE, now))
            .inOrder()
        assertThat(plan.mirror).isEmpty()
    }

    @Test
    fun aRingCutOffByTheRebootCarriesOnFirst() {
        // The interrupted ring is resumed by its rescue (RingStart.carriedOn); other missed alarms queue behind it.
        val interrupted = RingingRecord(3, AlarmEventKind.MAIN, now - 120_000, eventId = 42)
        val watchdog = MirroredEvent(3, now - 60_000, AlarmEventKind.RESCUE)
        val other = MirroredEvent(4, now - 30_000, AlarmEventKind.MAIN)
        val plan = missedRings(listOf(watchdog, other), ringing = interrupted, nowMillis = now, maxAgeMillis = maxAge)!!
        assertThat(plan.rescueFor).isEqualTo(3L)
        assertThat(plan.queued).containsExactly(RingingRecord(4, AlarmEventKind.MAIN, now))
        assertThat(plan.mirror).isEmpty()
    }

    @Test
    fun anInterruptedRingWithItsRescueStillAheadIsRescuedNow() {
        val interrupted = RingingRecord(3, AlarmEventKind.SNOOZE, now - 10_000)
        val plan = missedRings(emptyList(), ringing = interrupted, nowMillis = now, maxAgeMillis = maxAge)!!
        assertThat(plan.rescueFor).isEqualTo(3L)
        assertThat(plan.queued).isEmpty()
    }

    @Test
    fun theRealKindWinsOverARescueOfTheSameAlarm() {
        val main = MirroredEvent(5, now - 60_000, AlarmEventKind.MAIN)
        val rescue = MirroredEvent(5, now - 120_000, AlarmEventKind.RESCUE)
        val plan = missedRings(listOf(rescue, main), ringing = null, nowMillis = now, maxAgeMillis = maxAge)!!
        assertThat(plan.queued).containsExactly(RingingRecord(5, AlarmEventKind.MAIN, now))
    }

    @Test
    fun eventsThatDoNotRingOrAreStillAheadAreLeftAlone() {
        val pre = MirroredEvent(6, now - 60_000, AlarmEventKind.PRE_ALARM)
        val bedtime = MirroredEvent(Bedtime.ID, now - 60_000, AlarmEventKind.BEDTIME)
        val wakeCheck = MirroredEvent(6, now - 60_000, AlarmEventKind.WAKE_CHECK)
        val future = MirroredEvent(6, now + 60_000, AlarmEventKind.MAIN)
        assertThat(missedRings(listOf(pre, bedtime, wakeCheck, future), ringing = null, nowMillis = now, maxAgeMillis = maxAge)).isNull()
    }

    @Test
    fun ringsMissedLongAgoAreNotRungNow() {
        // A force-stopped app gets no boot broadcast: its first reschedule after a reboot can come days later,
        // when the user opens it. A days-old alarm must not start ringing then.
        val old = MirroredEvent(8, now - maxAge - 1, AlarmEventKind.MAIN)
        val staleRing = RingingRecord(9, AlarmEventKind.MAIN, now - maxAge - 1)
        assertThat(missedRings(listOf(old), staleRing, now, maxAge)).isNull()
        val recent = MirroredEvent(10, now - maxAge, AlarmEventKind.MAIN)
        val plan = missedRings(listOf(old, recent), staleRing, now, maxAge)!!
        assertThat(plan.rescueFor).isEqualTo(10L)
        assertThat(plan.mirror).isEmpty()
    }

    @Test
    fun aRingCutOffLongAgoIsForgottenAtTheNextBoot() {
        // Regression: a ring cut off by a power-off (or force-stop) more than 6 h before the boot was not rung, but
        // its record stayed, so the next ring of another alarm queued it and the old alarm rang afterwards.
        val stale = RingingRecord(3, AlarmEventKind.MAIN, now - maxAge - 1)
        val fresh = RingingRecord(3, AlarmEventKind.MAIN, now - maxAge)
        assertThat(ringingAfterBoot(stale, now, maxAge)).isNull()
        assertThat(ringingAfterBoot(fresh, now, maxAge)).isEqualTo(fresh)
        assertThat(ringingAfterBoot(null, now, maxAge)).isNull()
    }

    @Test
    fun deletingAnAlarmForgetsItsInterruptedRing() {
        // Regression: a deleted alarm whose ring a force-stop cut off was queued by the next alarm and rang again.
        val record = RingingRecord(3, AlarmEventKind.MAIN, now - 60_000)
        assertThat(ringingAfterDelete(record, deletedId = 3)).isNull()
        assertThat(ringingAfterDelete(record, deletedId = 4)).isEqualTo(record)
        assertThat(ringingAfterDelete(null, deletedId = 3)).isNull()
    }
}
