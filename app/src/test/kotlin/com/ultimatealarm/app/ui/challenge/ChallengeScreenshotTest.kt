package com.ultimatealarm.app.ui.challenge

import android.app.Application
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.ultimatealarm.app.ui.theme.UltimateAlarmTheme
import com.ultimatealarm.domain.challenge.Difficulty
import com.ultimatealarm.domain.challenge.DifficultyPresets
import com.ultimatealarm.domain.challenge.MathChallenge
import com.ultimatealarm.domain.challenge.MemoryChallenge
import com.ultimatealarm.domain.challenge.PhraseChallenge
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.random.Random

/**
 * Screenshot tests of the challenge screens that run without hardware (ADR-031), at normal and at 200 % font scale
 * (R-207). References live in src/test/screenshots; CI fails on a visual change (verifyRoborazziDebug), and
 * `./gradlew :app:recordRoborazziDebug` records new references after a deliberate change. Seeded challenges keep
 * every run identical. The camera and sensor challenges need hardware and are covered by the device demos.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi", application = Application::class)
class ChallengeScreenshotTest {
    @Test
    fun math() = shoot("math") { MathChallengeUi(MathChallenge(DifficultyPresets.math(Difficulty.NORMAL), Random(1)), {}, {}) }

    @Test
    fun mathLargeFont() =
        shoot("math_font200", fontScale = 2f) {
            MathChallengeUi(MathChallenge(DifficultyPresets.math(Difficulty.NORMAL), Random(1)), {}, {})
        }

    @Test
    fun phrase() = shoot("phrase") { PhraseUi(PhraseChallenge(DifficultyPresets.phrase(Difficulty.NORMAL), Random(1)), {}, {}) }

    @Test
    fun phraseLargeFont() =
        shoot("phrase_font200", fontScale = 2f) {
            PhraseUi(PhraseChallenge(DifficultyPresets.phrase(Difficulty.NORMAL), Random(1)), {}, {})
        }

    @Test
    fun memory() = shoot("memory") { MemoryUi(MemoryChallenge(DifficultyPresets.memory(Difficulty.NORMAL), Random(1)), {}, {}) }

    @Test
    fun mathDark() =
        shoot("math_dark", dark = true) {
            MathChallengeUi(MathChallenge(DifficultyPresets.math(Difficulty.NORMAL), Random(1)), {}, {})
        }

    private fun shoot(
        name: String,
        fontScale: Float = 1f,
        dark: Boolean = false,
        content: @Composable () -> Unit,
    ) {
        captureRoboImage("src/test/screenshots/$name.png") {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                UltimateAlarmTheme(dark = dark) { Surface { content() } }
            }
        }
    }
}
