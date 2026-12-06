package com.ultimatealarm.app.scheduling

import com.google.common.truth.Truth.assertThat
import com.ultimatealarm.domain.model.Alarm
import com.ultimatealarm.domain.schedule.AlarmSchedule
import com.ultimatealarm.domain.schedule.NextFireCalculator
import org.junit.Test
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneOffset

class PendingDismissTest {
    private val dismissedAt = Instant.parse("2026-12-06T07:02:00Z")
    private val oneShot = Alarm(id = 7, schedule = AlarmSchedule(LocalTime.of(7, 0)))
    private val daily = Alarm(id = 8, schedule = AlarmSchedule(LocalTime.of(7, 0), repeatDays = DayOfWeek.entries.toSet()))

    @Test
    fun aOneShotDismissedBeforeUnlockIsDisabledAtTheNextReschedule() {
        // Regression: the one-shot stayed enabled and the unlock reschedule armed it for tomorrow 07:00.
        val updates = pendingDismissUpdates(listOf(oneShot, daily), listOf(PendingDismiss(7, dismissedAt.toEpochMilli())))
        assertThat(updates).hasSize(1)
        val saved = updates.single()
        assertThat(saved.id).isEqualTo(7)
        assertThat(saved.schedule.enabled).isFalse()
        assertThat(NextFireCalculator.nextFire(saved.schedule, dismissedAt.plusSeconds(3_600), ZoneOffset.UTC)).isNull()
    }

    @Test
    fun aRepeatingAlarmStaysEnabledAndLosesItsSnooze() {
        val snoozed = daily.copy(snoozeCount = 2, schedule = daily.schedule.copy(snoozedUntil = dismissedAt.plusSeconds(300)))
        val saved = pendingDismissUpdates(listOf(snoozed), listOf(PendingDismiss(8, dismissedAt.toEpochMilli()))).single()
        assertThat(saved.schedule.enabled).isTrue()
        assertThat(saved.schedule.snoozedUntil).isNull()
        assertThat(saved.snoozeCount).isEqualTo(0)
    }

    @Test
    fun aDismissalForADeletedAlarmChangesNothing() {
        assertThat(pendingDismissUpdates(listOf(daily), listOf(PendingDismiss(99, dismissedAt.toEpochMilli())))).isEmpty()
    }

    @Test
    fun aUsersSaveSupersedesAPendingDismissalOfThatAlarm() {
        // Regression: a dismissal left pending (its apply failed at unlock) later disabled a one-shot the user had
        // just set again, silencing it.
        val mine = PendingDismiss(7, dismissedAt.toEpochMilli())
        val other = PendingDismiss(8, dismissedAt.toEpochMilli())
        val superseded = supersededDismissals(listOf(mine, other), savedId = 7)
        assertThat(superseded).containsExactly(mine)
        assertThat(pendingDismissUpdates(listOf(oneShot), listOf(mine, other) - superseded.toSet())).isEmpty()
    }
}
