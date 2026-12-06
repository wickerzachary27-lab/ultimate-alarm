package com.ultimatealarm.domain.schedule

import kotlinx.serialization.Serializable
import java.time.Duration
import java.time.Instant

/**
 * Snooze rules (R-400).
 *
 * @property maxSnoozes how many times the user may snooze one ringing; 0 means "no snooze".
 * @property lengthsMinutes snooze lengths in order; the last one repeats (e.g. 10, 7, 5).
 * @property challengeToSnooze if true, snoozing requires completing the alarm's challenge.
 */
@Serializable
data class SnoozePolicy(
    val maxSnoozes: Int = 3,
    val lengthsMinutes: List<Int> = listOf(10, 7, 5),
    val challengeToSnooze: Boolean = false,
) {
    init {
        require(maxSnoozes in 0..MAX_SNOOZES) { "maxSnoozes out of range" }
        require(maxSnoozes == 0 || lengthsMinutes.isNotEmpty()) { "Snooze lengths required" }
        require(lengthsMinutes.all { it in 1..MAX_LENGTH_MINUTES }) { "Snooze length out of range" }
    }

    val snoozeAllowed: Boolean get() = maxSnoozes > 0

    /** Whether another snooze is allowed after [snoozesSoFar] snoozes. */
    fun canSnooze(snoozesSoFar: Int): Boolean = snoozesSoFar < maxSnoozes

    /** Length of the next snooze given [snoozesSoFar] previous snoozes, or null if not allowed. */
    fun nextLength(snoozesSoFar: Int): Duration? {
        if (!canSnooze(snoozesSoFar)) return null
        val idx = snoozesSoFar.coerceAtMost(lengthsMinutes.lastIndex)
        return Duration.ofMinutes(lengthsMinutes[idx].toLong())
    }

    /** Snooze end instant, or null if snoozing is not allowed. */
    fun snoozeUntil(
        now: Instant,
        snoozesSoFar: Int,
    ): Instant? = nextLength(snoozesSoFar)?.let { now.plus(it) }

    companion object {
        const val MAX_SNOOZES: Int = 10
        const val MAX_LENGTH_MINUTES: Int = 60
        val NO_SNOOZE: SnoozePolicy = SnoozePolicy(maxSnoozes = 0, lengthsMinutes = emptyList())
    }
}
