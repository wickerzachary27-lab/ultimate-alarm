package com.ultimatealarm.domain.model

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.Duration
import java.time.Instant

class RingWatchdogTest {
    @Test
    fun rescueIsAlwaysAheadOfTheNextHeartbeat() {
        val now = Instant.parse("2026-12-06T07:00:00Z")
        val rescue = RingWatchdog.rescueAt(now)
        assertThat(rescue).isEqualTo(now.plus(RingWatchdog.RESCUE_DELAY))
        // A live service re-arms before the rescue can fire, with margin for a slow main thread.
        assertThat(RingWatchdog.HEARTBEAT.plus(Duration.ofSeconds(20))).isLessThan(RingWatchdog.RESCUE_DELAY)
        // A dead one is re-rung within two minutes.
        assertThat(RingWatchdog.RESCUE_DELAY).isAtMost(Duration.ofMinutes(2))
    }
}
