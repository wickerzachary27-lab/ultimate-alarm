package com.ultimatealarm.domain.model

import com.ultimatealarm.domain.challenge.ChallengePlan
import com.ultimatealarm.domain.challenge.ChallengeType
import com.ultimatealarm.domain.challenge.Difficulty
import com.ultimatealarm.domain.schedule.AlarmSchedule
import com.ultimatealarm.domain.schedule.SnoozePolicy
import com.ultimatealarm.domain.schedule.WakeUpCheckPolicy
import kotlinx.serialization.Serializable

/** Vibration pattern choices (R-404). Timings in ms: off, on, off, on … */
@Serializable
enum class VibrationPattern(
    val timings: LongArray,
) {
    NONE(longArrayOf()),
    GENTLE(longArrayOf(0, 200, 1800)),
    STANDARD(longArrayOf(0, 600, 600)),
    HEARTBEAT(longArrayOf(0, 120, 120, 120, 900)),
    INTENSE(longArrayOf(0, 1000, 200)),
}

/** OCR challenge mode (R-320, R-321). */
@Serializable
enum class OcrMode { REGISTERED_TEXT, WORD_HUNT }

/** What the Activity challenge counts (R-340, R-342). */
@Serializable
enum class ActivityMode { STEPS, SQUATS, JUMPING_JACKS }

/** A code registered for the QR/Barcode challenge (R-363). */
@Serializable
data class RegisteredCode(
    val value: String,
    val format: Int,
)

/** The full alarm as the rest of the app sees it. */
data class Alarm(
    val id: Long = 0,
    val schedule: AlarmSchedule,
    val label: String = "",
    val difficulty: Difficulty = Difficulty.NORMAL,
    val plan: ChallengePlan = ChallengePlan.Single(ChallengeType.MATH),
    val backup: ChallengeType = ChallengeType.MATH,
    val snooze: SnoozePolicy = SnoozePolicy(),
    val snoozeCount: Int = 0,
    val wakeUpCheck: WakeUpCheckPolicy = WakeUpCheckPolicy(),
    val rampSeconds: Int = 30,
    val vibration: VibrationPattern = VibrationPattern.STANDARD,
    val soundUri: String? = null,
    val sunrise: Boolean = false,
    val registeredText: String? = null,
    val registeredCode: RegisteredCode? = null,
    val ocrMode: OcrMode = OcrMode.WORD_HUNT,
    val activityMode: ActivityMode = ActivityMode.STEPS,
    /** Custom step target (R-340); null uses the difficulty preset. */
    val activitySteps: Int? = null,
) {
    init {
        require(rampSeconds in 0..MAX_RAMP_SECONDS) { "rampSeconds out of range" }
        require(activitySteps == null || activitySteps in MIN_STEPS..MAX_STEPS) { "activitySteps out of range" }
        require(label.length <= MAX_LABEL) { "label too long" }
    }

    companion object {
        const val MAX_RAMP_SECONDS: Int = 120
        const val MAX_LABEL: Int = 60
        const val MIN_STEPS: Int = 30
        const val MAX_STEPS: Int = 500
    }
}
