package com.ultimatealarm.domain.color

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class AntiCheatTest {
    private val start = SceneSignature.of(Frames.solid(Rgb(90, 90, 90)))

    @Test
    fun realObjectInNewSceneIsAccepted() {
        val frame = Frames.of(64, 48) { x, y -> if (x in 20..44 && y in 12..36) Rgb(200, 50, 40) else Rgb(170, 160, 150) }
        assertThat(AntiCheat.check(frame, PatchSampler.median(frame), start)).isEqualTo(CheatVerdict.OK)
    }

    @Test
    fun brightSaturatedPatchInDarkRoomLooksLikeScreen() {
        val frame = Frames.of(64, 48) { x, y -> if (x in 16..48 && y in 8..40) Rgb(40, 255, 60) else Rgb(15, 15, 18) }
        assertThat(AntiCheat.check(frame, PatchSampler.median(frame), start)).isEqualTo(CheatVerdict.LOOKS_LIKE_SCREEN)
    }

    @Test
    fun pixelGridMoireLooksLikeScreen() {
        // Sub-pixel stripes: alternating columns, like a close-up of an LCD.
        val frame = Frames.of(64, 48) { x, _ -> if (x % 2 == 0) Rgb(230, 60, 60) else Rgb(60, 20, 20) }
        assertThat(AntiCheat.moire(frame, 32, 24)).isGreaterThan(AntiCheat.MOIRE_THRESHOLD)
        assertThat(AntiCheat.check(frame, PatchSampler.median(frame), start)).isEqualTo(CheatVerdict.LOOKS_LIKE_SCREEN)
        assertThat(AntiCheat.moire(Frames.solid(Rgb(0, 0, 0)), 32, 24)).isEqualTo(0.0)
    }

    @Test
    fun sameSceneAsWhenTheAlarmStartedIsRejected() {
        val frame = Frames.solid(Rgb(92, 90, 88))
        assertThat(AntiCheat.check(frame, PatchSampler.median(frame), start)).isEqualTo(CheatVerdict.SAME_SCENE)
    }

    @Test
    fun flicker() {
        val steady = FlickerDetector(window = 12)
        repeat(12) { steady.add(0.4 + it * 0.001) }
        assertThat(steady.isFlickering()).isFalse()

        val pwm = FlickerDetector(window = 12)
        assertThat(pwm.isFlickering()).isFalse()
        repeat(20) { pwm.add(if (it % 2 == 0) 0.5 else 0.35) }
        assertThat(pwm.isFlickering()).isTrue()

        val frame = Frames.of(64, 48) { x, y -> if (x in 20..44 && y in 12..36) Rgb(200, 50, 40) else Rgb(170, 160, 150) }
        assertThat(AntiCheat.check(frame, PatchSampler.median(frame), start, pwm)).isEqualTo(CheatVerdict.FLICKER)

        val dark = FlickerDetector(window = 3)
        repeat(3) { dark.add(0.0) }
        assertThat(dark.isFlickering()).isFalse()
    }

    @Test
    fun surroundExcludesTheCentre() {
        val frame = Frames.of(64, 48) { x, y -> if (x in 16..47 && y in 12..35) Rgb(255, 255, 255) else Rgb(0, 0, 0) }
        assertThat(AntiCheat.surroundLuminance(frame)).isEqualTo(0.0)
        assertThat(AntiCheat.surroundLuminance(Frames.solid(Rgb(255, 255, 255), 2, 2), step = 8)).isWithin(1e-6).of(1.0)
    }

    @Test
    fun saturation() {
        assertThat(AntiCheat.saturation(Rgb(0, 0, 0))).isEqualTo(0.0)
        assertThat(AntiCheat.saturation(Rgb(255, 0, 0))).isEqualTo(1.0)
        assertThat(AntiCheat.saturation(Rgb(128, 128, 128))).isEqualTo(0.0)
    }
}
