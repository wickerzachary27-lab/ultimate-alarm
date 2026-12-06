package com.ultimatealarm.app

import com.google.common.truth.Truth.assertThat
import com.ultimatealarm.app.ring.RingState
import com.ultimatealarm.app.scheduling.AlarmEventKind
import org.junit.Test
import java.time.Instant

class RingRouteTest {
    @Test
    fun openingTheAppWhileAnAlarmRingsGoesToTheRingingScreen() {
        // Regression: with notifications denied the full-screen intent never showed and the app had no way back
        // to the ringing screen, so neither the challenge nor the emergency escape could be reached.
        val ringing = RingState(1, AlarmEventKind.MAIN, Instant.EPOCH, alarm = null, locked = false)
        assertThat(RingRoute.shouldOpenRinging(ringing)).isTrue()
    }

    @Test
    fun noRingNoRedirect() {
        assertThat(RingRoute.shouldOpenRinging(null)).isFalse()
    }
}
