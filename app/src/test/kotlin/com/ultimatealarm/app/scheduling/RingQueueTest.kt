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
}
