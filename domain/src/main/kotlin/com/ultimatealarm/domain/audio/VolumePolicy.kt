package com.ultimatealarm.domain.audio

import java.time.Duration
import java.time.Instant

/**
 * Decides the alarm volume (fraction of the user's alarm volume) at any moment (R-203, R-344, R-404).
 *
 * * Before a challenge starts: ramp from [rampStartFraction] to 1 over [rampUp].
 * * During a challenge: [engagedFraction] while the user interacted within [idleTimeout],
 *   otherwise back to full volume.
 * * Never returns less than [MIN_FRACTION]: an alarm is never silent.
 */
data class VolumePolicy(
    val rampUp: Duration = Duration.ofSeconds(30),
    val rampStartFraction: Float = 0.2f,
    val engagedFraction: Float = 0.3f,
    val idleTimeout: Duration = Duration.ofSeconds(30),
) {
    init {
        require(!rampUp.isNegative) { "rampUp must not be negative" }
        require(rampStartFraction in MIN_FRACTION..1f && engagedFraction in MIN_FRACTION..1f) { "fractions out of range" }
    }

    fun volume(
        ringStartedAt: Instant,
        now: Instant,
        lastInteraction: Instant?,
    ): Float {
        if (lastInteraction != null && Duration.between(lastInteraction, now) < idleTimeout) {
            return engagedFraction
        }
        val ramp = rampFraction(Duration.between(ringStartedAt, now))
        return ramp.coerceIn(MIN_FRACTION, 1f)
    }

    private fun rampFraction(elapsed: Duration): Float {
        if (rampUp.isZero || elapsed >= rampUp) return 1f
        if (elapsed.isNegative) return rampStartFraction
        val t = elapsed.toMillis().toFloat() / rampUp.toMillis()
        return rampStartFraction + (1f - rampStartFraction) * t
    }

    companion object {
        const val MIN_FRACTION: Float = 0.05f

        /** Activity challenge uses a 20 s idle window (R-344). */
        fun forActivity(base: VolumePolicy): VolumePolicy = base.copy(idleTimeout = Duration.ofSeconds(20))
    }
}
