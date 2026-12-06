package com.ultimatealarm.domain.challenge

import com.google.common.truth.Truth.assertThat
import com.ultimatealarm.domain.testutil.property
import io.kotest.property.Arb
import io.kotest.property.arbitrary.element
import io.kotest.property.arbitrary.long
import io.kotest.property.checkAll
import org.junit.Test
import java.time.Duration
import java.time.Instant
import kotlin.random.Random

class MathChallengeTest {
    @Test
    fun generatedAnswersMatchText() =
        property {
            checkAll(Arb.element(MathLevel.entries), Arb.long()) { level, seed ->
                val p = MathGenerator.generate(level, Random(seed))
                assertThat(eval(p.text)).isEqualTo(p.answer)
                if (level == MathLevel.SINGLE_DIGIT_ADD) assertThat(p.answer).isIn(2..18)
                if (level == MathLevel.TWO_DIGIT_MIXED) assertThat(p.answer).isAtLeast(0)
            }
        }

    /** Tiny evaluator for "a op b [op c op d]" with × precedence. */
    private fun eval(text: String): Int {
        val tokens = text.split(" ")
        val terms = mutableListOf<Int>()
        val ops = mutableListOf<String>()
        var i = 0
        while (i < tokens.size) {
            var v = tokens[i].toInt()
            while (i + 2 < tokens.size && tokens[i + 1] == "×") {
                v *= tokens[i + 2].toInt()
                i += 2
            }
            terms += v
            if (i + 1 < tokens.size) ops += tokens[i + 1]
            i += 2
        }
        var r = terms[0]
        ops.forEachIndexed { k, op -> r = if (op == "+") r + terms[k + 1] else r - terms[k + 1] }
        return r
    }

    @Test
    fun solvesAllProblemsToSucceed() {
        val c = MathChallenge(DifficultyPresets.math(Difficulty.NORMAL), Random(1))
        repeat(2) {
            val s = c.submit(c.problem.answer.toString())
            assertThat(s.isDone).isFalse()
        }
        assertThat(c.submit(" ${c.problem.answer} ").isDone).isTrue()
        // Further input after success is ignored.
        assertThat(c.submit("nonsense").isDone).isTrue()
    }

    @Test
    fun wrongAnswerNeverEndsChallenge() {
        val c = MathChallenge(DifficultyPresets.math(Difficulty.EASY), Random(2))
        repeat(50) { c.submit("-999") }
        assertThat(c.state.isDone).isFalse()
        assertThat(c.state.failures).isEqualTo(50)
        assertThat(c.submit("abc").message).isEqualTo("Enter a number")
    }

    @Test
    fun acceptsUnicodeMinus() {
        val c = MathChallenge(MathParams(1, MathLevel.SINGLE_DIGIT_ADD), Random(3))
        assertThat(c.submit("−1").isDone).isFalse()
        assertThat(c.submit(c.problem.answer.toString()).isDone).isTrue()
    }

    @Test
    fun escapePolicy() {
        val p = EscapePolicy()
        val t0 = Instant.parse("2026-01-01T07:00:00Z")
        assertThat(p.timeEscapeAvailable(t0, t0.plus(Duration.ofMinutes(14)))).isFalse()
        assertThat(p.timeEscapeAvailable(t0, t0.plus(Duration.ofMinutes(15)))).isTrue()
        assertThat(p.remaining(t0, t0.plus(Duration.ofMinutes(10)))).isEqualTo(Duration.ofMinutes(5))
        assertThat(p.remaining(t0, t0.plus(Duration.ofMinutes(20)))).isEqualTo(Duration.ZERO)
        assertThat(p.longPressSatisfied(Duration.ofMillis(2999))).isFalse()
        assertThat(p.longPressSatisfied(Duration.ofSeconds(3))).isTrue()
        assertThat(p.escapeProblem(Random(5)).answer).isIn(2..18)
    }
}
