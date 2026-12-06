package com.ultimatealarm.domain.challenge

import kotlin.random.Random

/**
 * Memory (R-364): watch a sequence of tiles light up on a grid, then tap them in order. A wrong tap is a
 * failed attempt and restarts with a *new* sequence; it never ends the challenge (R-204).
 */
class MemoryChallenge(
    private val params: MemoryParams,
    private val random: Random = Random.Default,
) {
    enum class Phase { SHOWING, INPUT, DONE }

    val tiles: Int get() = params.gridSize * params.gridSize

    var sequence: List<Int> = newSequence()
        private set
    var phase: Phase = Phase.SHOWING
        private set
    var entered: Int = 0
        private set
    var state: ChallengeState = ChallengeState(message = "Watch the sequence")
        private set

    /** The UI calls this when it has finished showing the sequence. */
    fun shown() {
        if (phase == Phase.SHOWING) {
            phase = Phase.INPUT
            state = state.progressed(0f, "Repeat it")
        }
    }

    /** Replays the same sequence (accessibility / "show again"); counts as nothing. */
    fun replay() {
        if (phase == Phase.INPUT) {
            phase = Phase.SHOWING
            entered = 0
            state = state.progressed(0f, "Watch again")
        }
    }

    fun tap(tile: Int): ChallengeState {
        if (phase != Phase.INPUT) return state
        require(tile in 0 until tiles) { "tile out of range" }
        if (tile == sequence[entered]) {
            entered++
            if (entered == sequence.size) {
                phase = Phase.DONE
                state = state.succeeded("Perfect memory!")
            } else {
                state = state.progressed(entered.toFloat() / sequence.size, "${sequence.size - entered} to go")
            }
        } else {
            state = state.failed("Wrong tile — here is a new sequence")
            sequence = newSequence()
            entered = 0
            phase = Phase.SHOWING
        }
        return state
    }

    /** No tile repeats back-to-back, so every step is visible as a separate flash. */
    private fun newSequence(): List<Int> {
        val out = ArrayList<Int>(params.sequenceLength)
        while (out.size < params.sequenceLength) {
            val next = random.nextInt(tiles)
            if (out.lastOrNull() != next) out += next
        }
        return out
    }
}
