package com.ultimatealarm.domain.model

import com.google.common.truth.Truth.assertThat
import com.ultimatealarm.domain.schedule.AlarmSchedule
import com.ultimatealarm.domain.schedule.SnoozePolicy
import org.junit.Test
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalTime

class RingTransitionsTest {
    private val now = Instant.parse("2026-03-02T07:00:00Z")
    private val oneShot = Alarm(schedule = AlarmSchedule(LocalTime.of(7, 0)))
    private val daily = Alarm(schedule = AlarmSchedule(LocalTime.of(7, 0), DayOfWeek.entries.toSet()))

    @Test
    fun dismissDisablesOneShotKeepsRepeating() {
        assertThat(RingTransitions.onDismissed(oneShot, now).schedule.enabled).isFalse()
        assertThat(RingTransitions.onDismissed(daily, now).schedule.enabled).isTrue()
    }

    @Test
    fun dismissClearsSnoozeAndConsumedSkip() {
        val a = daily.copy(snoozeCount = 2, schedule = daily.schedule.copy(snoozedUntil = now, skipUntil = now.minusSeconds(1)))
        val d = RingTransitions.onDismissed(a, now)
        assertThat(d.snoozeCount).isEqualTo(0)
        assertThat(d.schedule.snoozedUntil).isNull()
        assertThat(d.schedule.skipUntil).isNull()
        val future = daily.copy(schedule = daily.schedule.copy(skipUntil = now.plusSeconds(60)))
        assertThat(RingTransitions.onDismissed(future, now).schedule.skipUntil).isEqualTo(now.plusSeconds(60))
    }

    @Test
    fun snoozeShrinksAndStopsAtMax() {
        var a = daily.copy(snooze = SnoozePolicy(2, listOf(10, 5)))
        a = RingTransitions.onSnoozed(a, now)!!
        assertThat(a.schedule.snoozedUntil).isEqualTo(now.plusSeconds(600))
        a = RingTransitions.onSnoozed(a, now)!!
        assertThat(a.schedule.snoozedUntil).isEqualTo(now.plusSeconds(300))
        assertThat(RingTransitions.onSnoozed(a, now)).isNull()
        assertThat(RingTransitions.onSnoozed(daily.copy(snooze = SnoozePolicy.NO_SNOOZE), now)).isNull()
    }

    @Test
    fun skipNext() {
        assertThat(RingTransitions.skipNext(daily, now).schedule.skipUntil).isEqualTo(now)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsLongLabel() {
        Alarm(schedule = AlarmSchedule(LocalTime.NOON), label = "x".repeat(61))
    }

    @Test
    fun vibrationPatternsAreWellFormed() {
        VibrationPattern.entries.filter { it != VibrationPattern.NONE }.forEach {
            assertThat(it.timings.size).isAtLeast(2)
            assertThat(it.timings.all { t -> t >= 0 }).isTrue()
        }
    }
}
