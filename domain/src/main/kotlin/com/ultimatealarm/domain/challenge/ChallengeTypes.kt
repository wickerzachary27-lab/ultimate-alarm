package com.ultimatealarm.domain.challenge

import kotlinx.serialization.Serializable

/** Every challenge the app supports. */
@Serializable
enum class ChallengeType(
    val requirements: Set<Requirement>,
) {
    MATH(emptySet()),
    PHRASE(emptySet()),
    MEMORY(emptySet()),
    SHAKE(setOf(Requirement.ACCELEROMETER)),
    QR_BARCODE(setOf(Requirement.CAMERA, Requirement.REGISTERED_CODE, Requirement.UNLOCKED_STORAGE)),
    COLOR_HUNT(setOf(Requirement.CAMERA, Requirement.UNLOCKED_STORAGE)),
    OCR(setOf(Requirement.CAMERA, Requirement.UNLOCKED_STORAGE)),
    ACTIVITY(setOf(Requirement.STEP_SOURCE)),
}

/** A capability a challenge needs at ring time (R-205). */
@Serializable
enum class Requirement {
    /** Camera hardware present and permission granted. */
    CAMERA,

    /** Accelerometer present. */
    ACCELEROMETER,

    /** Step detector, step counter or accelerometer present, and activity permission granted. */
    STEP_SOURCE,

    /** A code was registered at setup. */
    REGISTERED_CODE,

    /** Registered text exists (only for OCR mode A). */
    REGISTERED_TEXT,

    /** Credential-protected storage is unlocked (false during direct boot). */
    UNLOCKED_STORAGE,
}

/** Difficulty preset per alarm (R-202). */
@Serializable
enum class Difficulty { EASY, NORMAL, HARD }

/** How an alarm chooses its challenge(s) (R-201). */
@Serializable
sealed interface ChallengePlan {
    @Serializable
    data class Single(
        val type: ChallengeType,
    ) : ChallengePlan

    @Serializable
    data class Chain(
        val types: List<ChallengeType>,
    ) : ChallengePlan {
        init {
            require(types.isNotEmpty()) { "Chain needs at least one challenge" }
        }
    }

    @Serializable
    data class RandomOf(
        val types: Set<ChallengeType>,
    ) : ChallengePlan {
        init {
            require(types.isNotEmpty()) { "Random set needs at least one challenge" }
        }
    }
}
