package com.ultimatealarm.app.ui.challenge

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.ultimatealarm.domain.challenge.ChallengeType
import com.ultimatealarm.domain.challenge.Difficulty
import com.ultimatealarm.domain.challenge.DifficultyPresets
import com.ultimatealarm.domain.challenge.MathChallenge
import com.ultimatealarm.domain.challenge.ResolvedChallenge
import com.ultimatealarm.domain.model.Alarm

/** Renders the UI for one resolved challenge. [key] changes force a fresh instance. */
@Composable
fun ChallengeHost(
    step: ResolvedChallenge,
    stepIndex: Int,
    alarm: Alarm?,
    onInteract: () -> Unit,
    onSuccess: (failures: Int) -> Unit,
) {
    val difficulty = alarm?.difficulty ?: Difficulty.NORMAL
    when (step.type) {
        ChallengeType.MATH -> {
            val c = remember(stepIndex) { MathChallenge(DifficultyPresets.math(difficulty)) }
            MathChallengeUi(c, onInteract, onSuccess)
        }
        else -> {
            // Not reachable: the resolver substitutes unsupported types (see Capabilities.implemented).
            val c = remember(stepIndex) { MathChallenge(DifficultyPresets.math(difficulty)) }
            MathChallengeUi(c, onInteract, onSuccess)
        }
    }
}
