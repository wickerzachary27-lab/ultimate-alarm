package com.ultimatealarm.domain.challenge

import java.time.Duration
import java.time.Instant
import kotlin.random.Random

/**
 * Emergency escape (R-206): nobody is ever stuck. Escape becomes available after
 * [availableAfter] of ringing, or immediately via a [longPress] followed by a simple sum.
 */
data class EscapePolicy(
    val availableAfter: Duration = Duration.ofMinutes(15),
    val longPress: Duration = Duration.ofSeconds(3),
) {
    fun timeEscapeAvailable(
        ringStartedAt: Instant,
        now: Instant,
    ): Boolean = !Duration.between(ringStartedAt, now).minus(availableAfter).isNegative

    fun remaining(
        ringStartedAt: Instant,
        now: Instant,
    ): Duration = availableAfter.minus(Duration.between(ringStartedAt, now)).let { if (it.isNegative) Duration.ZERO else it }

    fun longPressSatisfied(pressed: Duration): Boolean = pressed >= longPress

    /** The "simple math problem" gate after a long press. */
    fun escapeProblem(random: Random): MathProblem = MathGenerator.generate(MathLevel.SINGLE_DIGIT_ADD, random)
}

/** How the alarm was finally silenced; logged to stats (R-206, R-502). */
enum class DismissReason { CHALLENGE, ESCAPE_TIMEOUT, ESCAPE_LONG_PRESS, SNOOZE, TEST }
