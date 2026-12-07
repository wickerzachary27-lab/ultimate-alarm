package com.ultimatealarm.app.ui.challenge

import android.accessibilityservice.AccessibilityServiceInfo
import android.view.accessibility.AccessibilityManager
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.ultimatealarm.app.core.LocalLog
import com.ultimatealarm.app.ring.RingingSession
import com.ultimatealarm.domain.challenge.AccessibleAlternatives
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
    assistive: Boolean = rememberAssistiveTechOn(),
    onSuccess: (failures: Int) -> Unit,
) = key(stepIndex) {
    // Each step gets fresh composable state, even when two steps in a chain share a type.
    val difficulty = alarm?.difficulty ?: Difficulty.NORMAL
    // Held by the ring's ChallengeRun too, so re-creating the screen (rotation) keeps the backup (R-205).
    val run = remember { RingingSession.currentRun() }
    var fallback by remember(stepIndex) { mutableStateOf(run?.usesBackup(stepIndex) == true) }

    fun toBackup() {
        fallback = true
        run?.useBackup(stepIndex)
    }
    val chosen = if (fallback) (alarm?.backup ?: ChallengeType.MATH).takeIf { it in BACKUP_SAFE } ?: ChallengeType.MATH else step.type
    // R-200/R-207: with a screen reader or switch access on, a challenge that needs a movement runs its declared
    // accessible alternative instead (still a challenge: never a dismissal).
    val type = AccessibleAlternatives.effectiveType(chosen, assistive)
    // A Column, so the notice sits above the challenge (the ringing screen hosts this in a Box).
    Column(Modifier.fillMaxWidth()) {
        if (type != chosen) {
            LaunchedEffect(stepIndex, chosen) { LocalLog.i("CHALLENGE_ACCESSIBLE", "$chosen -> $type") }
            Text(
                "Accessibility is on: ${chosen.name.lowercase()} is replaced by ${type.name.lowercase()}.",
                color = MaterialTheme.colorScheme.secondary,
            )
        }
        when (type) {
            ChallengeType.COLOR_HUNT ->
                ColorHuntUi(stepIndex, difficulty, assistive, onInteract, onSuccess) { reason ->
                    LocalLog.i("CHALLENGE_FALLBACK", "COLOR_HUNT -> backup ($reason)")
                    toBackup()
                }
            ChallengeType.OCR ->
                OcrUi(alarm?.ocrMode ?: OcrMode.WORD_HUNT, alarm?.registeredText, difficulty, onInteract, onSuccess) { reason ->
                    LocalLog.i("CHALLENGE_FALLBACK", "OCR -> backup ($reason)")
                    toBackup()
                }
            ChallengeType.ACTIVITY ->
                ActivityUi(alarm, difficulty, onInteract, onSuccess) { reason ->
                    LocalLog.i("CHALLENGE_FALLBACK", "ACTIVITY -> backup ($reason)")
                    toBackup()
                }
            ChallengeType.SHAKE ->
                ShakeUi(difficulty, onInteract, onSuccess) { reason ->
                    LocalLog.i("CHALLENGE_FALLBACK", "SHAKE -> backup ($reason)")
                    toBackup()
                }
            ChallengeType.QR_BARCODE ->
                CodeUi(alarm?.registeredCode, onInteract, onSuccess) { reason ->
                    LocalLog.i("CHALLENGE_FALLBACK", "QR_BARCODE -> backup ($reason)")
                    toBackup()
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
}

/** Screen reader (touch exploration) or switch access on: the accessible alternatives apply. */
@Composable
private fun rememberAssistiveTechOn(): Boolean {
    val context = LocalContext.current
    return remember {
        val am = context.getSystemService(AccessibilityManager::class.java)
        am != null &&
            AccessibleAlternatives.assistiveTechOn(
                touchExploration = am.isTouchExplorationEnabled,
                enabledServiceIds =
                    am.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK).mapNotNull { it.id },
            )
    }
}

/** Backups that need no camera or sensor, so switching to them cannot fail the same way. */
private val BACKUP_SAFE = setOf(ChallengeType.MATH, ChallengeType.PHRASE, ChallengeType.MEMORY)
