package com.ultimatealarm.app.ring

import com.google.common.truth.Truth.assertThat
import com.ultimatealarm.app.scheduling.AlarmEventKind
import org.junit.Test

class RingStatsPlanTest {
    @Test
    fun wakeCheckDeadlineRecordsAMissNotANewWakeUp() {
        // Regression: the "Are you up?" re-ring added a second wake-up row and never recorded the missed check.
        assertThat(RingStatsPlan.of(7, AlarmEventKind.WAKE_CHECK_DEADLINE, locked = false)).isEqualTo(RingStatsPlan.WAKE_CHECK_MISSED)
    }

    @Test
    fun ordinaryRingsStartAnEvent() {
        listOf(AlarmEventKind.MAIN, AlarmEventKind.SNOOZE, AlarmEventKind.RESCUE).forEach {
            assertThat(RingStatsPlan.of(7, it, locked = false)).isEqualTo(RingStatsPlan.NEW_EVENT)
        }
    }

    @Test
    fun nothingWhileLockedOrForOneOffs() {
        assertThat(RingStatsPlan.of(7, AlarmEventKind.MAIN, locked = true)).isEqualTo(RingStatsPlan.NONE)
        assertThat(RingStatsPlan.of(-10, AlarmEventKind.TEST, locked = false)).isEqualTo(RingStatsPlan.NONE)
        assertThat(RingStatsPlan.of(-5, AlarmEventKind.NAP, locked = false)).isEqualTo(RingStatsPlan.NONE)
    }

    @Test
    fun aResumedRingKeepsItsEvent() {
        // Regression: a sticky restart added a second, never-ended wake-up row for the same ring.
        assertThat(RingStatsPlan.of(7, AlarmEventKind.MAIN, locked = false, resumedEventId = 42)).isEqualTo(RingStatsPlan.RESUME)
        assertThat(RingStatsPlan.of(7, AlarmEventKind.WAKE_CHECK_DEADLINE, locked = false, resumedEventId = 42))
            .isEqualTo(RingStatsPlan.RESUME)
    }
}
