package com.ultimatealarm.app.ring

import android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
import android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_SYSTEM_EXEMPTED
import com.google.common.truth.Truth.assertThat
import com.ultimatealarm.app.scheduling.AlarmEventKind
import com.ultimatealarm.app.scheduling.RingingRecord
import org.junit.Test

class RingPlansTest {
    @Test
    fun aRingFallsBackToTheAlarmClockTypeOfForegroundService() {
        // Regression: Android 15+ refuses mediaPlayback right after a restart, and the ring went on without the
        // foreground: Android 17 muted it and stopped it.
        assertThat(ringForegroundTypes(sdk = 34))
            .containsExactly(FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK, FOREGROUND_SERVICE_TYPE_SYSTEM_EXEMPTED)
            .inOrder()
        assertThat(ringForegroundTypes(sdk = 37)).isEqualTo(ringForegroundTypes(sdk = 34))
    }

    @Test
    fun olderVersionsAreAskedOnlyForTypesTheyKnow() {
        assertThat(ringForegroundTypes(sdk = 33)).containsExactly(FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
        assertThat(ringForegroundTypes(sdk = 29)).containsExactly(FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
        assertThat(ringForegroundTypes(sdk = 28)).containsExactly(0)
    }

    @Test
    fun aDismissWithoutTheLoadedAlarmIsDeferredNotDropped() {
        // Regression: a one-shot rung before first unlock (or whose load timed out) was never disabled.
        assertThat(RingFinishPlan.of(7, loaded = false)).isEqualTo(RingFinishPlan.DEFER)
        assertThat(RingFinishPlan.of(7, loaded = true)).isEqualTo(RingFinishPlan.APPLY)
    }

    @Test
    fun ringsOfNoStoredAlarmChangeNothing() {
        assertThat(RingFinishPlan.of(-2, loaded = false)).isEqualTo(RingFinishPlan.NONE)
        assertThat(RingFinishPlan.of(-5, loaded = false)).isEqualTo(RingFinishPlan.NONE)
    }

    @Test
    fun anotherAlarmFiringDuringARingIsQueued() {
        // Regression: alarm B firing while A rang was dropped: B's challenge was skipped and one-shot B rang again tomorrow.
        assertThat(MergedRingPlan.of(1, 2, AlarmEventKind.MAIN)).isEqualTo(MergedRingPlan.QUEUE)
        assertThat(MergedRingPlan.of(1, 2, AlarmEventKind.SNOOZE)).isEqualTo(MergedRingPlan.QUEUE)
        assertThat(MergedRingPlan.of(1, -5, AlarmEventKind.NAP)).isEqualTo(MergedRingPlan.QUEUE)
    }

    @Test
    fun theRingingAlarmsOwnEventsAndRescuesMerge() {
        assertThat(MergedRingPlan.of(1, 1, AlarmEventKind.MAIN)).isEqualTo(MergedRingPlan.MERGE)
        assertThat(MergedRingPlan.of(1, 1, AlarmEventKind.RESCUE)).isEqualTo(MergedRingPlan.MERGE)
        // A rescue left by another ring: the current ring already keeps the user's attention.
        assertThat(MergedRingPlan.of(1, 2, AlarmEventKind.RESCUE)).isEqualTo(MergedRingPlan.MERGE)
    }

    @Test
    fun aSnoozeThatCouldNotBeStoredKeepsRinging() {
        // Regression: a failed save still stopped the alarm, with nothing armed at the snooze time.
        assertThat(SnoozeOutcome.of(saved = false, rescheduled = true)).isEqualTo(SnoozeOutcome.KEEP_RINGING)
        assertThat(SnoozeOutcome.of(saved = false, rescheduled = false)).isEqualTo(SnoozeOutcome.KEEP_RINGING)
    }

    @Test
    fun aSnoozeThatWasStoredButNotReArmedIsArmedDirectly() {
        assertThat(SnoozeOutcome.of(saved = true, rescheduled = false)).isEqualTo(SnoozeOutcome.ARM_DIRECT)
        assertThat(SnoozeOutcome.of(saved = true, rescheduled = true)).isEqualTo(SnoozeOutcome.STOP)
    }

    @Test
    fun aLockedRingDismissedAfterAnUnlockIsAppliedNow() {
        // Regression: the user unlocked mid-ring, the unlock reschedule re-armed the one-shot for tomorrow, and the
        // dismissal was only deferred, so it stayed armed until it rang again.
        assertThat(ringEndsLocked(startedLocked = true, unlockedNow = true)).isFalse()
        assertThat(ringEndsLocked(startedLocked = true, unlockedNow = false)).isTrue()
        assertThat(ringEndsLocked(startedLocked = false, unlockedNow = true)).isFalse()
    }

    @Test
    fun aRescueAfterAKillCarriesOnTheInterruptedRingOfItsAlarm() {
        // Regression: after a kill the watchdog's rescue rang as RESCUE, so a locked dismiss consumed only the rescue
        // and left the MAIN event mirrored; a reboot before unlock rang the dismissed alarm again.
        val interrupted = RingingRecord(7, AlarmEventKind.MAIN, startedAtMillis = 1_000, eventId = 3)
        assertThat(RingStart.carriedOn(7, AlarmEventKind.RESCUE, interrupted)).isEqualTo(interrupted)
        assertThat(RingStart.carriedOn(8, AlarmEventKind.RESCUE, interrupted)).isNull()
        assertThat(RingStart.carriedOn(7, AlarmEventKind.MAIN, interrupted)).isNull()
        assertThat(RingStart.carriedOn(7, AlarmEventKind.RESCUE, null)).isNull()
    }

    @Test
    fun anotherAlarmsInterruptedRingIsQueuedNotOverwritten() {
        // Regression: a ring cut short by a kill was overwritten when another alarm started in the new process,
        // and its rescue then merged into that ring: the interrupted alarm never rang again.
        val interrupted = RingingRecord(7, AlarmEventKind.MAIN, startedAtMillis = 1_000)
        assertThat(RingStart.displaced(8, interrupted)).isEqualTo(interrupted)
        assertThat(RingStart.displaced(7, interrupted)).isNull()
        assertThat(RingStart.displaced(8, null)).isNull()
    }
}
