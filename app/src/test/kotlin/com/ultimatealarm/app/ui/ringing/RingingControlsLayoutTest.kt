package com.ultimatealarm.app.ui.ringing

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.Duration
import java.util.Locale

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

    @Test
    fun countdownUsesAsciiDigitsInEveryLocale() {
        // Regression: seconds were formatted with the default locale, minutes were not, so an Arabic-digit locale
        // showed "1:" followed by Arabic-Indic seconds.
        val before = Locale.getDefault()
        try {
            Locale.setDefault(Locale.forLanguageTag("ar-EG-u-nu-arab"))
            assertThat(RingingControlsLayout.countdown(Duration.ofSeconds(65))).isEqualTo("1:05")
        } finally {
            Locale.setDefault(before)
        }
    }

    @Test
    fun countdownPadsSecondsToTwoDigits() {
        assertThat(RingingControlsLayout.countdown(Duration.ofSeconds(9))).isEqualTo("0:09")
        assertThat(RingingControlsLayout.countdown(Duration.ofMinutes(10))).isEqualTo("10:00")
    }
}
