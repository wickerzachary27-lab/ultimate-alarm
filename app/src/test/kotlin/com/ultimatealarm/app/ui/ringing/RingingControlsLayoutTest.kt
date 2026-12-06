package com.ultimatealarm.app.ui.ringing

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class RingingControlsLayoutTest {
    @Test
    fun largeFontStacksSnoozeAndEscapeVertically() {
        // Regression: at 200 % font scale the side-by-side 56 dp controls clipped the escape label and countdown.
        assertThat(RingingControlsLayout.stacked(fontScale = 2f)).isTrue()
        assertThat(RingingControlsLayout.stacked(fontScale = 1.5f)).isTrue()
    }

    @Test
    fun defaultFontKeepsThemSideBySide() {
        assertThat(RingingControlsLayout.stacked(fontScale = 1f)).isFalse()
        assertThat(RingingControlsLayout.stacked(fontScale = 1.3f)).isFalse()
    }

    @Test
    fun heightIsAMinimumNotAFixedValue() {
        assertThat(RingingControlsLayout.MIN_HEIGHT_DP).isEqualTo(56)
    }
}
