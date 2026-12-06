package com.ultimatealarm.domain.model

import java.time.Duration
import java.time.Instant

/** What to do when the normal ringing path breaks (R-143, R-144). */
object RingRecovery {
    /** Sooner than [RingWatchdog.RESCUE_DELAY]: nothing has rung properly yet. */
    val SERVICE_RETRY_DELAY: Duration = Duration.ofSeconds(30)

    /**
     * The ringing service could not be started from the alarm broadcast. The receiver posts an audible
     * fallback notification and arms a rescue event at the returned time, so the alarm rings again even if
     * nobody opens the notification. The rescue is cleared when a ring is dismissed (ADR-020).
     */
    fun retryAfterServiceStartFailure(now: Instant): Instant = now.plus(SERVICE_RETRY_DELAY)

    enum class NoSession { FINISH, START_RING }

    /**
     * The ringing screen opened while nothing is ringing. Opened from the fallback notification, which is
     * still posted (so no ring has ended since), it starts the ring itself: the activity is in the
     * foreground, so the service is allowed to start. A stale or re-created screen just closes.
     */
    fun withoutSession(
        fromFallback: Boolean,
        fallbackStillPosted: Boolean,
        recreated: Boolean,
    ): NoSession = if (fromFallback && fallbackStillPosted && !recreated) NoSession.START_RING else NoSession.FINISH
}
