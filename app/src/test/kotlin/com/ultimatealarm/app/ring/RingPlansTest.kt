package com.ultimatealarm.app.ring

import com.google.common.truth.Truth.assertThat
import com.ultimatealarm.app.scheduling.AlarmEventKind
import org.junit.Test

class RingPlansTest {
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
}
