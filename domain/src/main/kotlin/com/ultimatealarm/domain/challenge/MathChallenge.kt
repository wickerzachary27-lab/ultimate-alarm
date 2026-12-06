package com.ultimatealarm.domain.challenge

import kotlin.random.Random

/** A single arithmetic problem with a canonical text rendering. */
data class MathProblem(
    val text: String,
    val answer: Int,
)

/** Generates problems for each [MathLevel] (R-360). */
object MathGenerator {
    fun generate(
        level: MathLevel,
        random: Random,
    ): MathProblem =
        when (level) {
            MathLevel.SINGLE_DIGIT_ADD -> {
                val a = random.nextInt(1, 10)
                val b = random.nextInt(1, 10)
                MathProblem("$a + $b", a + b)
            }
            MathLevel.TWO_DIGIT_MIXED ->
                when (random.nextInt(3)) {
                    0 -> {
                        val a = random.nextInt(10, 100)
                        val b = random.nextInt(10, 100)
                        MathProblem("$a + $b", a + b)
                    }
                    1 -> {
                        val a = random.nextInt(20, 100)
                        val b = random.nextInt(10, a)
                        MathProblem("$a − $b", a - b)
                    }
                    else -> {
                        val a = random.nextInt(3, 13)
                        val b = random.nextInt(3, 10)
                        MathProblem("$a × $b", a * b)
                    }
                }
            MathLevel.MULTI_STEP -> {
                val a = random.nextInt(6, 20)
                val b = random.nextInt(3, 10)
                val c = random.nextInt(6, 20)
                val d = random.nextInt(3, 10)
                MathProblem("$a × $b + $c × $d", a * b + c * d)
            }
        }
}

/**
 * Math challenge: solve [MathParams.problems] problems in a row. A wrong answer counts as a failed
 * attempt and replaces the problem; it never ends the challenge (R-204).
 */
class MathChallenge(
    private val params: MathParams,
    private val random: Random = Random.Default,
) {
    var problem: MathProblem = MathGenerator.generate(params.level, random)
        private set
    var solved: Int = 0
        private set
    var state: ChallengeState = ChallengeState(message = "Solve ${params.problems} problems")
        private set

    /** Submits raw user input. Returns the new state. */
    fun submit(input: String): ChallengeState {
        if (state.isDone) return state
        val value = input.trim().replace('−', '-').toIntOrNull()
        if (value == problem.answer) {
            solved++
            if (solved >= params.problems) {
                state = state.succeeded("Correct!")
                return state
            }
            state = state.progressed(solved.toFloat() / params.problems, "Correct! ${params.problems - solved} to go")
        } else {
            state = state.failed(if (value == null) "Enter a number" else "Not quite — try this one")
        }
        problem = MathGenerator.generate(params.level, random)
        return state
    }
}
