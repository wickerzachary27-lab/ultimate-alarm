package com.ultimatealarm.domain.model

import com.google.common.truth.Truth.assertThat
import com.ultimatealarm.domain.model.RingRecovery.NoSession
import org.junit.Test
import java.time.Instant

class RingRecoveryTest {
    private val now = Instant.parse("2026-01-01T07:00:00Z")

    @Test
    fun aFailedServiceStartIsRetriedSoon() {
        // Regression: when the ringing service could not start, nothing re-rang the alarm later.
        val at = RingRecovery.retryAfterServiceStartFailure(now)
        assertThat(at).isNotNull()
        assertThat(at!!).isGreaterThan(now)
        assertThat(at).isAtMost(RingWatchdog.rescueAt(now))
    }

    @Test
    fun aRingWhoseServiceWasStoppedComesBackSoonerThanAnyOtherRescue() {
        // Regression: Android stopped the ringing service and the ring stayed silent for good.
        val at = RingRecovery.retryAfterServiceStopped(now)
        assertThat(at).isGreaterThan(now)
        assertThat(at).isLessThan(RingRecovery.retryAfterServiceStartFailure(now))
    }

    @Test
    fun theFallbackScreenStartsTheRingInsteadOfClosing() {
        // Regression: the fallback notification opened a ringing screen that finished at once, silently.
        assertThat(RingRecovery.withoutSession(fromFallback = true, fallbackStillPosted = true, recreated = false))
            .isEqualTo(NoSession.START_RING)
    }

    @Test
    fun aStaleOrRecreatedScreenWithoutARingCloses() {
        assertThat(RingRecovery.withoutSession(fromFallback = false, fallbackStillPosted = true, recreated = false))
            .isEqualTo(NoSession.FINISH)
        assertThat(RingRecovery.withoutSession(fromFallback = true, fallbackStillPosted = false, recreated = false))
            .isEqualTo(NoSession.FINISH)
        assertThat(RingRecovery.withoutSession(fromFallback = true, fallbackStillPosted = true, recreated = true))
            .isEqualTo(NoSession.FINISH)
    }
}
