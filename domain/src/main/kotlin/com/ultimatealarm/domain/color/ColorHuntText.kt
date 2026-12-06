package com.ultimatealarm.domain.color

import java.util.Locale

/** User-facing Color Hunt result text, kept out of the UI so it can be unit-tested (R-306). */
object ColorHuntText {
    /** "ΔE 7.4": always one decimal with a dot, independent of the device locale. */
    fun deltaE(value: Double): String = "ΔE " + String.format(Locale.ROOT, "%.1f", value)

    /** Message for the result card after a lock-in, or null when there is nothing to show. */
    fun result(
        result: LockResult,
        passPercent: Int,
    ): String? =
        when (result) {
            LockResult.NoFrame -> "Point the camera at something first."
            LockResult.TooDark -> "Too dark to grade. Turn on a light or the flashlight."
            LockResult.Finished -> null
            is LockResult.Rejected ->
                when (result.verdict) {
                    CheatVerdict.SAME_SCENE -> "Get up and find it somewhere else — this is where you started."
                    else -> "That looks like a screen. Find a real object."
                }
            is LockResult.Graded -> {
                val a = result.attempt
                val score = "Match ${a.percent.toInt()} % · ${deltaE(a.deltaE)}"
                if (a.passed) "$score. You're up!" else "$score — need $passPercent %. Try something closer."
            }
        }
}
