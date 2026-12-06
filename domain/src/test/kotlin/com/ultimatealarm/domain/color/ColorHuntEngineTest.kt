package com.ultimatealarm.domain.color

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class ColorHuntEngineTest {
    private val target = NamedColor("Tomato red", "#D7322B", com.ultimatealarm.domain.challenge.Difficulty.EASY)
    private val bedroom = Frames.solid(Rgb(90, 85, 80))
    private val redMug = Frames.of(64, 48) { x, y -> if (x in 16..48 && y in 10..38) Rgb(212, 52, 45) else Rgb(180, 175, 170) }

    @Test
    fun noFrameYet() {
        assertThat(ColorHuntEngine(target, 85, antiCheat = false).lockIn()).isEqualTo(LockResult.NoFrame)
    }

    @Test
    fun holdingSteadyOnTheTargetPasses() {
        val engine = ColorHuntEngine(target, 85, antiCheat = false)
        engine.onFrame(bedroom, 0)
        var reading = engine.onFrame(redMug, 100)
        assertThat(reading.holdProgress).isEqualTo(0.0)
        reading = engine.onFrame(redMug, 1_600)
        assertThat(reading.holdProgress).isEqualTo(1.0)
        assertThat(reading.percent).isGreaterThan(90.0)
        assertThat(reading.tooDark).isFalse()
        val result = reading.autoLock as LockResult.Graded
        assertThat(result.attempt.passed).isTrue()
        assertThat(engine.session.passed).isTrue()
        // Locking resets the hold so the next frame does not immediately lock again.
        assertThat(engine.onFrame(redMug, 1_700).holdProgress).isEqualTo(0.0)
    }

    @Test
    fun aSteadyHoldLocksInExactlyOnce() {
        // Regression: two frames could both report a full hold before the UI locked in, grading twice.
        val engine = ColorHuntEngine(target, 99, antiCheat = false)
        engine.onFrame(bedroom, 0)
        engine.onFrame(redMug, 100)
        val first = engine.onFrame(redMug, 1_600)
        assertThat(first.autoLock).isInstanceOf(LockResult.Graded::class.java)
        val second = engine.onFrame(redMug, 1_650)
        assertThat(second.autoLock).isNull()
        assertThat(second.holdProgress).isLessThan(1.0)
        assertThat(engine.session.history).hasSize(1)
    }

    @Test
    fun noMoreGradingAfterAPass() {
        // Regression: frames kept arriving during the success pause and a second steady hold graded again
        // (on the camera thread, while the UI counted the history).
        val engine = ColorHuntEngine(target, 85, antiCheat = false)
        engine.onFrame(bedroom, 0)
        engine.onFrame(redMug, 100)
        assertThat((engine.onFrame(redMug, 1_600).autoLock as LockResult.Graded).attempt.passed).isTrue()
        engine.onFrame(redMug, 1_700)
        val again = engine.onFrame(redMug, 3_300)
        assertThat(again.autoLock).isNull()
        assertThat(engine.lockIn()).isEqualTo(LockResult.Finished)
        assertThat(engine.session.history).hasSize(1)
    }

    @Test
    fun wrongColorIsGradedButFails() {
        val engine = ColorHuntEngine(target, 85, antiCheat = false)
        engine.onFrame(Frames.solid(Rgb(40, 90, 200)), 0)
        val result = engine.lockIn() as LockResult.Graded
        assertThat(result.attempt.passed).isFalse()
    }

    @Test
    fun darknessBlocksLockInAndHold() {
        val engine = ColorHuntEngine(target, 85, antiCheat = false)
        val dark = Frames.solid(Rgb(18, 10, 10))
        engine.onFrame(dark, 0)
        val reading = engine.onFrame(dark, 2_000)
        assertThat(reading.tooDark).isTrue()
        assertThat(reading.holdProgress).isEqualTo(0.0)
        assertThat(engine.lockIn()).isEqualTo(LockResult.TooDark)
        assertThat(engine.session.history).isEmpty()
    }

    @Test
    fun hardModeRequiresSceneChange() {
        val engine = ColorHuntEngine(target, 93, antiCheat = true)
        engine.onFrame(redMug, 0)
        engine.markStartScene()
        assertThat(engine.lockIn()).isEqualTo(LockResult.Rejected(CheatVerdict.SAME_SCENE))
        engine.onFrame(bedroom, 100)
        engine.markStartScene()
        engine.onFrame(redMug, 200)
        assertThat(engine.lockIn()).isInstanceOf(LockResult.Graded::class.java)
    }

    @Test
    fun hardModeRejectsAPhoneScreen() {
        val engine = ColorHuntEngine(target, 93, antiCheat = true)
        engine.onFrame(bedroom, 0)
        val phone = Frames.of(64, 48) { x, y -> if (x in 16..48 && y in 8..40) Rgb(255, 60, 50) else Rgb(12, 12, 14) }
        engine.onFrame(phone, 100)
        assertThat(engine.lockIn()).isEqualTo(LockResult.Rejected(CheatVerdict.LOOKS_LIKE_SCREEN))
    }

    @Test
    fun markStartSceneBeforeAnyFrameIsHarmless() {
        val engine = ColorHuntEngine(target, 93, antiCheat = true)
        engine.markStartScene()
        engine.onFrame(bedroom, 0)
        assertThat(engine.lockIn()).isEqualTo(LockResult.Rejected(CheatVerdict.SAME_SCENE))
    }

    @Test
    fun nearestPaletteName() {
        assertThat(Palette.nearest(Rgb(215, 52, 45)).name).isEqualTo("Tomato red")
        assertThat(Palette.nearest(Rgb(250, 250, 248)).name).isEqualTo("Snow white")
    }
}
