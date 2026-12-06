package com.ultimatealarm.domain.challenge

/**
 * Things that happen on a challenge screen and whether each counts as user engagement for the volume policy
 * (R-203). Only deliberate input from the user does: camera-driven events (steady-hold progress, auto lock-ins,
 * recognized text, a code in view) also happen with the phone lying still, and must never keep the alarm quiet.
 */
enum class ChallengeInput(
    val countsAsEngagement: Boolean,
) {
    /** Any tap or key press on the challenge UI. */
    TAP(true),

    /** The user pressed "Lock in". */
    LOCK_IN_TAP(true),

    /** The user toggled the flashlight. */
    TORCH_TOGGLE(true),

    /** Color Hunt: the sampled color is steady and the hold ring is filling. */
    HOLD_PROGRESS(false),

    /** Color Hunt: a completed steady hold locked in by itself. */
    AUTO_LOCK(false),

    /** OCR: the recognizer read some text. */
    TEXT_RECOGNIZED(false),

    /** QR/barcode: a code is in view. */
    CODE_IN_VIEW(false),
}
