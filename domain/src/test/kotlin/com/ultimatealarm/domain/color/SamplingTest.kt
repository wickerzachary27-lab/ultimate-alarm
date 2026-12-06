package com.ultimatealarm.domain.color

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class SamplingTest {
    @Test
    fun medianIgnoresSpecularHighlightsAndNoise() {
        val base = Rgb(200, 40, 40)
        // 24×24 patch; 30 % of pixels are blown-out highlights or black specks.
        val frame =
            Frames.of(64, 48) { x, y ->
                when ((x * 7 + y * 13) % 10) {
                    0, 1 -> Rgb(255, 255, 255)
                    2 -> Rgb(0, 0, 0)
                    else -> base
                }
            }
        assertThat(PatchSampler.median(frame)).isEqualTo(base)
    }

    @Test
    fun samplesTheCentreAndClampsAtEdges() {
        val frame = Frames.of(64, 48) { x, _ -> if (x < 32) Rgb(0, 0, 255) else Rgb(255, 0, 0) }
        assertThat(PatchSampler.median(frame, centerX = 10, centerY = 24)).isEqualTo(Rgb(0, 0, 255))
        assertThat(PatchSampler.median(frame, centerX = 63, centerY = 47)).isEqualTo(Rgb(255, 0, 0))
        assertThat(PatchSampler.median(frame, centerX = 0, centerY = 0, size = 1)).isEqualTo(Rgb(0, 0, 255))
    }

    @Test
    fun medianOfEvenCountTakesLowerMiddle() {
        assertThat(PatchSampler.medianOf(intArrayOf(10, 20, 30, 40))).isEqualTo(20)
        assertThat(PatchSampler.medianOf(intArrayOf(7))).isEqualTo(7)
    }

    @Test
    fun tooDark() {
        val dark = Frames.solid(Rgb(20, 20, 20))
        val lit = Frames.solid(Rgb(120, 110, 100))
        assertThat(LightLevel.isTooDark(PatchSampler.meanLuminance(dark))).isTrue()
        assertThat(LightLevel.isTooDark(PatchSampler.meanLuminance(lit))).isFalse()
    }

    @Test
    fun steadyHoldCompletesAfterHoldAndResetsOnJump() {
        val hold = SteadyHold(holdMillis = 1_500, toleranceDeltaE = 2.0)
        val a = ColorConvert.toLab(Rgb(100, 120, 140))
        val nearA = ColorConvert.toLab(Rgb(101, 120, 140))
        val far = ColorConvert.toLab(Rgb(200, 30, 30))
        assertThat(hold.update(0, a)).isEqualTo(0.0)
        assertThat(hold.update(750, nearA)).isWithin(1e-9).of(0.5)
        assertThat(hold.update(1_500, a)).isEqualTo(1.0)
        assertThat(hold.update(1_600, far)).isEqualTo(0.0)
        assertThat(hold.update(2_000, far)).isWithin(1e-9).of(400.0 / 1_500)
        hold.reset()
        assertThat(hold.update(2_100, far)).isEqualTo(0.0)
        // Time going backwards (clock reset) restarts rather than producing negative progress.
        assertThat(hold.update(10, far)).isEqualTo(0.0)
    }

    @Test
    fun sceneSignatureDistance() {
        val a = SceneSignature.of(Frames.solid(Rgb(200, 200, 200)))
        val b = SceneSignature.of(Frames.solid(Rgb(40, 40, 40)))
        assertThat(a.distance(a)).isEqualTo(0.0)
        assertThat(a.distance(b)).isGreaterThan(40.0)
        val flat = SceneSignature.ofLightness(DoubleArray(64) { 50.0 })
        assertThat(flat.distance(SceneSignature.ofLightness(DoubleArray(64) { 60.0 }))).isWithin(1e-9).of(10.0)
    }

    @Test(expected = IllegalArgumentException::class)
    fun frameSizeMustMatch() {
        Frame(2, 2, IntArray(3))
    }
}
