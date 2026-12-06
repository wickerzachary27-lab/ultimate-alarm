package com.ultimatealarm.app.ui.challenge

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.ultimatealarm.app.core.LocalLog
import com.ultimatealarm.domain.challenge.ChallengeType
import com.ultimatealarm.domain.challenge.Difficulty
import com.ultimatealarm.domain.challenge.DifficultyPresets
import com.ultimatealarm.domain.challenge.MathChallenge
import com.ultimatealarm.domain.challenge.MemoryChallenge
import com.ultimatealarm.domain.challenge.PhraseChallenge
import com.ultimatealarm.domain.challenge.ResolvedChallenge
import com.ultimatealarm.domain.model.Alarm
import com.ultimatealarm.domain.model.OcrMode

/**
 * Renders the UI for one resolved challenge. A challenge that becomes unusable mid-ring (camera error, too dark)
 * is replaced in place by the alarm's backup, so the alarm is never left without a way to be solved (R-205).
 */
@Composable
fun ChallengeHost(
    step: ResolvedChallenge,
    stepIndex: Int,
    alarm: Alarm?,
    onInteract: () -> Unit,
    onSuccess: (failures: Int) -> Unit,
) = key(stepIndex) {
    // Each step gets fresh composable state, even when two steps in a chain share a type.
    val difficulty = alarm?.difficulty ?: Difficulty.NORMAL
    var fallback by remember(stepIndex) { mutableStateOf(false) }
    val type = if (fallback) (alarm?.backup ?: ChallengeType.MATH).takeIf { it in BACKUP_SAFE } ?: ChallengeType.MATH else step.type
    when (type) {
        ChallengeType.COLOR_HUNT ->
            ColorHuntUi(difficulty, onInteract, onSuccess) { reason ->
                LocalLog.i("CHALLENGE_FALLBACK", "COLOR_HUNT -> backup ($reason)")
                fallback = true
            }
        ChallengeType.OCR ->
            OcrUi(alarm?.ocrMode ?: OcrMode.WORD_HUNT, alarm?.registeredText, difficulty, onInteract, onSuccess) { reason ->
                LocalLog.i("CHALLENGE_FALLBACK", "OCR -> backup ($reason)")
                fallback = true
            }
        ChallengeType.ACTIVITY ->
            ActivityUi(alarm, difficulty, onInteract, onSuccess) { reason ->
                LocalLog.i("CHALLENGE_FALLBACK", "ACTIVITY -> backup ($reason)")
                fallback = true
            }
        ChallengeType.SHAKE ->
            ShakeUi(difficulty, onInteract, onSuccess) { reason ->
                LocalLog.i("CHALLENGE_FALLBACK", "SHAKE -> backup ($reason)")
                fallback = true
            }
        ChallengeType.QR_BARCODE ->
            CodeUi(alarm?.registeredCode, onInteract, onSuccess) { reason ->
                LocalLog.i("CHALLENGE_FALLBACK", "QR_BARCODE -> backup ($reason)")
                fallback = true
            }
        ChallengeType.PHRASE -> {
            val c = remember(stepIndex) { PhraseChallenge(DifficultyPresets.phrase(difficulty)) }
            PhraseUi(c, onInteract, onSuccess)
        }
        ChallengeType.MEMORY -> {
            val c = remember(stepIndex) { MemoryChallenge(DifficultyPresets.memory(difficulty)) }
            MemoryUi(c, onInteract, onSuccess)
        }
        else -> {
            // MATH, and any type the resolver could not have produced (it substitutes unsupported types).
            val c = remember(stepIndex, fallback) { MathChallenge(DifficultyPresets.math(difficulty)) }
            MathChallengeUi(c, onInteract, onSuccess)
        }
    }
}

/** Backups that need no camera or sensor, so switching to them cannot fail the same way. */
private val BACKUP_SAFE = setOf(ChallengeType.MATH, ChallengeType.PHRASE, ChallengeType.MEMORY)
