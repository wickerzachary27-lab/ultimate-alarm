package com.ultimatealarm.app.scheduling

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class AlarmEventKindTest {
    @Test
    fun requestCodesDoNotShiftWhenKindsAreAppended() {
        // Regression: codes were alarmId * entries.size + ordinal, so adding a kind re-keyed every pending intent.
        assertThat(AlarmEventKind.requestCode(1, AlarmEventKind.MAIN)).isEqualTo(AlarmEventKind.STRIDE)
        assertThat(AlarmEventKind.requestCode(2, AlarmEventKind.SNOOZE)).isEqualTo(2 * AlarmEventKind.STRIDE + 1)
        assertThat(AlarmEventKind.entries.size).isAtMost(AlarmEventKind.STRIDE)
    }

    @Test
    fun requestCodesAreUnique() {
        val ids = (-5L..200L)
        val codes = ids.flatMap { id -> AlarmEventKind.entries.map { AlarmEventKind.requestCode(id, it) } }
        assertThat(codes.toSet()).hasSize(codes.size)
    }

    @Test
    fun oneOffEventsSurviveReschedule() {
        // Regression: rescheduleAll rewrote the direct-boot mirror keeping only wake-check events, so a nap or
        // test alarm was not re-armed after a reboot before unlock.
        val now = 1_000L
        val mirror =
            listOf(
                MirroredEvent(1, 5_000, AlarmEventKind.MAIN),
                MirroredEvent(1, 5_000, AlarmEventKind.WAKE_CHECK),
                MirroredEvent(NapTimer.ID, 9_000, AlarmEventKind.NAP),
                MirroredEvent(-3, 9_000, AlarmEventKind.TEST),
                MirroredEvent(-3, 500, AlarmEventKind.TEST),
                MirroredEvent(Bedtime.ID, 7_000, AlarmEventKind.BEDTIME),
            )
        val kept = retainedOneOffs(mirror, now)
        assertThat(kept.map { it.kind })
            .containsExactly(AlarmEventKind.WAKE_CHECK, AlarmEventKind.NAP, AlarmEventKind.TEST)
    }

    @Test
    fun onlyRingingKindsRing() {
        assertThat(AlarmEventKind.NAP.rings).isTrue()
        assertThat(AlarmEventKind.BEDTIME.rings).isFalse()
        assertThat(AlarmEventKind.BEDTIME.isAlarmClock).isFalse()
        assertThat(AlarmEventKind.MAIN.isAlarmClock).isTrue()
    }
}

class NextAlarmTest {
    @Test
    fun picksEarliestFutureRingingEvent() {
        val events =
            listOf(
                MirroredEvent(1, 500, AlarmEventKind.MAIN),
                MirroredEvent(2, 9_000, AlarmEventKind.MAIN, "Gym"),
                MirroredEvent(3, 3_000, AlarmEventKind.PRE_ALARM),
                MirroredEvent(Bedtime.ID, 2_000, AlarmEventKind.BEDTIME),
                MirroredEvent(NapTimer.ID, 4_000, AlarmEventKind.NAP, "Nap"),
                MirroredEvent(4, 5_000, AlarmEventKind.WAKE_CHECK),
            )
        assertThat(nextRinging(events, 1_000)?.label).isEqualTo("Nap")
        assertThat(nextRinging(events, 4_000)?.label).isEqualTo("Gym")
        assertThat(nextRinging(events, 9_000)).isNull()
    }
}

class RescueKindTest {
    @Test
    fun rescueRingsAndSurvivesReschedules() {
        assertThat(AlarmEventKind.RESCUE.rings).isTrue()
        assertThat(AlarmEventKind.RESCUE.isAlarmClock).isTrue()
        assertThat(retainedOneOffs(listOf(MirroredEvent(1, 9_000, AlarmEventKind.RESCUE)), 1_000)).hasSize(1)
    }
}
