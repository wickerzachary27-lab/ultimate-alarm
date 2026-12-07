package com.ultimatealarm.domain.challenge

/**
 * The accessible alternative every challenge declares (R-200, R-207). Applied at ring time when assistive tech
 * (a screen reader or switch access) is on. Never removes the challenge: it relaxes or swaps it.
 */
sealed interface AccessibleAlternative {
    /** The challenge is already usable with assistive tech (large keypad, typed input, announced sequence). */
    data object SameChallenge : AccessibleAlternative

    /** Same challenge, with progress and hints spoken through the screen reader. */
    data object SpokenGuidance : AccessibleAlternative

    /** Same challenge with a higher-tolerance parameter set. */
    data class Relaxed(
        val color: ColorParams,
    ) : AccessibleAlternative

    /** The challenge needs a movement the user may not be able to make: run [type] instead. */
    data class Substitute(
        val type: ChallengeType,
    ) : AccessibleAlternative
}

/** R-200 `accessibleAlternative()` for each challenge type. */
fun ChallengeType.accessibleAlternative(): AccessibleAlternative =
    when (this) {
        ChallengeType.MATH, ChallengeType.PHRASE, ChallengeType.MEMORY -> AccessibleAlternative.SameChallenge
        ChallengeType.COLOR_HUNT -> AccessibleAlternative.Relaxed(DifficultyPresets.accessibleColor())
        ChallengeType.OCR, ChallengeType.QR_BARCODE -> AccessibleAlternative.SpokenGuidance
        ChallengeType.SHAKE, ChallengeType.ACTIVITY -> AccessibleAlternative.Substitute(ChallengeType.MATH)
    }

object AccessibleAlternatives {
    /** The type to run for [type]: its substitute when assistive tech is on and the alternative swaps it. */
    fun effectiveType(
        type: ChallengeType,
        assistive: Boolean,
    ): ChallengeType {
        val alt = type.accessibleAlternative()
        return if (assistive && alt is AccessibleAlternative.Substitute) alt.type else type
    }

    /** Color Hunt's parameters: the relaxed alternative whenever assistive tech is on, else the alarm's preset. */
    fun colorParams(
        difficulty: Difficulty,
        assistive: Boolean,
    ): ColorParams {
        val alt = ChallengeType.COLOR_HUNT.accessibleAlternative()
        return if (assistive && alt is AccessibleAlternative.Relaxed) alt.color else DifficultyPresets.color(difficulty)
    }

    /**
     * Whether assistive tech that changes how a challenge can be done is on: touch exploration (TalkBack and other
     * screen readers) or a switch-access service. Other accessibility services (password managers, automation
     * tools) do not count, so they cannot be used to swap a hard challenge for an easier one.
     */
    fun assistiveTechOn(
        touchExploration: Boolean,
        enabledServiceIds: List<String>,
    ): Boolean = touchExploration || enabledServiceIds.any { id -> SWITCH_ACCESS.any { id.contains(it, ignoreCase = true) } }

    /** Switch-access services by id: Google's Switch Access and Samsung's built-in Universal Switch. */
    private val SWITCH_ACCESS = listOf("switchaccess", "universalswitch")
}
