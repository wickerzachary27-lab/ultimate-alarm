package com.ultimatealarm.app.scheduling

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class RingQueueTest {
    @Test
    fun ringsQueueInOrderAndAnAlarmWaitsOnlyOnce() {
        val b = RingingRecord(2, AlarmEventKind.MAIN, 1)
        val c = RingingRecord(3, AlarmEventKind.NAP, 2)
        val queue = enqueueRing(enqueueRing(emptyList(), b), c)
        assertThat(queue).containsExactly(b, c).inOrder()
        assertThat(enqueueRing(queue, RingingRecord(2, AlarmEventKind.SNOOZE, 3))).isEqualTo(queue)
    }

    @Test
    fun theAlarmWhoseRingJustEndedIsNeverRungAgainFromTheQueue() {
        // Regression: if claiming a queued ring failed to store, the alarm that had just rung was offered again.
        val a = RingingRecord(1, AlarmEventKind.MAIN, 1)
        val b = RingingRecord(2, AlarmEventKind.MAIN, 2)
        assertThat(nextQueuedRing(listOf(a, b), finishedId = 1)).isEqualTo(b)
        assertThat(nextQueuedRing(listOf(a), finishedId = 1)).isNull()
        assertThat(nextQueuedRing(listOf(a, b), finishedId = null)).isEqualTo(a)
        assertThat(nextQueuedRing(emptyList(), finishedId = 1)).isNull()
    }
}
