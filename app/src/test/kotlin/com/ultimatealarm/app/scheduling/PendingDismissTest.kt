package com.ultimatealarm.app.scheduling

import com.google.common.truth.Truth.assertThat
import com.ultimatealarm.domain.challenge.DismissReason
import com.ultimatealarm.domain.model.Alarm
import com.ultimatealarm.domain.schedule.AlarmSchedule
import com.ultimatealarm.domain.schedule.NextFireCalculator
import com.ultimatealarm.domain.schedule.WakeUpCheckPolicy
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

    @Test
    fun aDismissalBeforeFirstUnlockStillArmsTheWakeUpCheck() {
        // Regression (R-403): a ring dismissed before first unlock could not load its alarm, so no wake-up check
        // was armed and the user could fall back asleep. The delays are mirrored in device-protected storage.
        val checked = daily.copy(wakeUpCheck = WakeUpCheckPolicy(enabled = true, delayMinutes = 10))
        val mirrored = wakeCheckMinutes(listOf(checked, oneShot))
        assertThat(mirrored).containsExactly(8L, 10)
        assertThat(deferredWakeCheckAt(mirrored, 8, dismissedAt, DismissReason.CHALLENGE))
            .isEqualTo(dismissedAt.plusSeconds(600))
        assertThat(deferredWakeCheckAt(mirrored, 8, dismissedAt, DismissReason.ESCAPE_LONG_PRESS))
            .isEqualTo(dismissedAt.plusSeconds(600))
    }

    @Test
    fun noDeferredWakeUpCheckWithoutAPolicyOrForATestRing() {
        val mirrored = mapOf(8L to 5)
        assertThat(deferredWakeCheckAt(mirrored, 7, dismissedAt, DismissReason.CHALLENGE)).isNull()
        assertThat(deferredWakeCheckAt(mirrored, 8, dismissedAt, DismissReason.TEST)).isNull()
        assertThat(deferredWakeCheckAt(emptyMap(), 8, dismissedAt, DismissReason.CHALLENGE)).isNull()
    }

    @Test
    fun aCorruptMirroredDelayIsClampedNotThrown() {
        // Read from storage before unlock: a bad value must never crash the ring's dismissal.
        assertThat(deferredWakeCheckAt(mapOf(8L to 0), 8, dismissedAt, DismissReason.CHALLENGE))
            .isEqualTo(dismissedAt.plusSeconds(60))
        assertThat(deferredWakeCheckAt(mapOf(8L to 999), 8, dismissedAt, DismissReason.CHALLENGE))
            .isEqualTo(dismissedAt.plusSeconds(3_600))
    }
}
