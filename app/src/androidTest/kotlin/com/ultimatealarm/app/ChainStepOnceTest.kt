package com.ultimatealarm.app

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.ultimatealarm.app.ring.ChallengeRun
import com.ultimatealarm.app.ring.RingState
import com.ultimatealarm.app.scheduling.AlarmEventKind
import com.ultimatealarm.app.ui.ringing.RingingScreen
import com.ultimatealarm.domain.challenge.ChallengeType
import com.ultimatealarm.domain.challenge.EscapePolicy
import com.ultimatealarm.domain.challenge.ResolvedChallenge
import com.ultimatealarm.domain.model.Alarm
import com.ultimatealarm.domain.schedule.AlarmSchedule
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Instant
import java.time.LocalTime

/**
 * Regression: a step that reported its success twice moved the chain on twice. Two fingers lifted together on the last
 * Memory tile did that, so the next challenge was skipped, or the alarm stopped without it (R-201, ADR-035).
 */
@RunWith(AndroidJUnit4::class)
class ChainStepOnceTest {
    @get:Rule
    val compose = createComposeRule()

    private var completed = 0

    @Test
    fun twoFingersOnTheLastTileMoveTheChainOnOnce() {
        val run = ChallengeRun(listOf(ResolvedChallenge(ChallengeType.MEMORY), ResolvedChallenge(ChallengeType.MATH)))
        show(run)
        liftTwoFingersOnTheLastTile()
        assertThat(run.chain.current?.type).isEqualTo(ChallengeType.MATH)
        assertThat(completed).isEqualTo(0)
    }

    @Test
    fun twoFingersOnTheLastTileOfTheLastStepEndTheRingOnce() {
        val run = ChallengeRun(listOf(ResolvedChallenge(ChallengeType.MEMORY)))
        show(run)
        liftTwoFingersOnTheLastTile()
        assertThat(run.chain.isComplete).isTrue()
        assertThat(completed).isEqualTo(1)
    }

    @Test
    fun aStepThatTheScreenBeforeReportedLateDoesNotBlockTheNextOne() {
        // The phone was turned: the old screen's step succeeds when the new screen already shows the same step.
        val run = ChallengeRun(listOf(ResolvedChallenge(ChallengeType.MATH), ResolvedChallenge(ChallengeType.MEMORY)))
        show(run)
        run.chain.advance(step = 0)
        watchSequence().forEach(::tap)
        assertThat(completed).isEqualTo(1)
    }

    private fun show(run: ChallengeRun) {
        val alarm = Alarm(schedule = AlarmSchedule(LocalTime.of(7, 0)))
        compose.mainClock.autoAdvance = false
        compose.setContent {
            RingingScreen(
                state = RingState(1, AlarmEventKind.MAIN, Instant.now(), alarm = alarm, locked = false),
                run = run,
                escape = EscapePolicy(),
                onInteract = {},
                onChainComplete = { _, _ -> completed++ },
                onSnoozeNoChallenge = {},
                onEscape = {},
            )
        }
    }

    private fun liftTwoFingersOnTheLastTile() {
        val sequence = watchSequence()
        sequence.dropLast(1).forEach(::tap)
        val last = center(sequence.last())
        // Its neighbour in the same row, so both are on the screen.
        val beside = center(if (sequence.last() % SIDE == 0) sequence.last() - 1 else sequence.last() + 1)
        compose.onRoot().performTouchInput {
            down(0, last)
            down(1, beside)
            advanceEventTime(TAP_MS)
            up(0)
            up(1)
        }
        compose.mainClock.advanceTimeBy(FRAME_MS)
    }

    private fun tap(n: Int) {
        compose.onNode(tile(n)).performClick()
        compose.mainClock.advanceTimeBy(FRAME_MS)
    }

    private fun tile(n: Int) = hasContentDescription("Tile $n, row", substring = true)

    private fun center(n: Int) =
        compose
            .onNode(tile(n))
            .fetchSemanticsNode()
            .boundsInRoot.center

    /** The tiles in the order they light up: each one is announced as "Tile n" while it is lit. */
    private fun watchSequence(): List<Int> {
        val seen = mutableListOf<Int>()
        var lit: Int? = null
        repeat(MAX_FRAMES) {
            compose.mainClock.advanceTimeBy(FRAME_MS)
            val now =
                compose
                    .onAllNodesWithText("Tile ", substring = true)
                    .fetchSemanticsNodes()
                    .firstNotNullOfOrNull { node ->
                        node.config
                            .getOrNull(SemanticsProperties.Text)
                            ?.joinToString("")
                            ?.removePrefix("Tile ")
                            ?.toIntOrNull()
                    }
            if (now != null && now != lit) seen += now
            lit = now
            if (compose.onAllNodesWithText("Repeat it").fetchSemanticsNodes().isNotEmpty()) return seen
        }
        error("The sequence never ended: $seen")
    }

    private companion object {
        const val SIDE = 3
        const val FRAME_MS = 48L
        const val TAP_MS = 60L
        const val MAX_FRAMES = 600
    }
}
