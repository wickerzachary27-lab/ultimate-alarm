package com.ultimatealarm.domain.color

import com.google.common.truth.Truth.assertThat
import org.junit.Test

/** Regression (challenges-5, R-306): the result card shows the score and the ΔE of the attempt. */
class ColorHuntTextTest {
    @Test
    fun gradedResultShowsPercentAndDeltaE() {
        val failed = ColorHuntText.result(LockResult.Graded(Attempt(Rgb(1, 2, 3), 7.44, 62.4, false)), 70)
        assertThat(failed).isEqualTo("Match 62 % · ΔE 7.4 — need 70 %. Try something closer.")
        val passed = ColorHuntText.result(LockResult.Graded(Attempt(Rgb(1, 2, 3), 2.05, 91.0, true)), 85)
        assertThat(passed).isEqualTo("Match 91 % · ΔE 2.1. You're up!")
    }

    @Test
    fun deltaEUsesADotWhateverTheLocale() {
        val previous = java.util.Locale.getDefault()
        try {
            java.util.Locale.setDefault(java.util.Locale.GERMANY)
            assertThat(ColorHuntText.deltaE(12.25)).isEqualTo("ΔE 12.3")
        } finally {
            java.util.Locale.setDefault(previous)
        }
    }

    @Test
    fun otherResults() {
        assertThat(ColorHuntText.result(LockResult.NoFrame, 70)).isEqualTo("Point the camera at something first.")
        assertThat(ColorHuntText.result(LockResult.TooDark, 70))
            .isEqualTo("Too dark to grade. Turn on a light or the flashlight.")
        assertThat(ColorHuntText.result(LockResult.Finished, 70)).isNull()
        assertThat(ColorHuntText.result(LockResult.Rejected(CheatVerdict.SAME_SCENE), 93))
            .isEqualTo("Get up and find it somewhere else — this is where you started.")
        listOf(CheatVerdict.LOOKS_LIKE_SCREEN, CheatVerdict.FLICKER).forEach {
            assertThat(ColorHuntText.result(LockResult.Rejected(it), 93)).isEqualTo("That looks like a screen. Find a real object.")
        }
    }
}
