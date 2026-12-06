package com.ultimatealarm.domain.activity

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class StepChallengeTest {
    @Test
    fun cadenceAboveFourPerSecondIsRejected() {
        val g = CadenceGuard()
        // 6 steps/s for 3 s: once the 2 s window holds more than 8 events, nothing passes.
        val accepted = (0 until 18).count { g.accept(it * 1000L / 6) }
        assertThat(accepted).isEqualTo(8)
        // Normal walking: all pass.
        val w = CadenceGuard()
        assertThat((0 until 20).all { w.accept(it * 550L) }).isTrue()
    }

    @Test
    fun shakeNeedsADirectionReversal() {
        val c = ShakeCounter(1.5f)
        var t = 0L

        fun push(x: Float) = c.add(AccelSample(t, x, 0f, GRAVITY)).also { t += 20 }
        repeat(200) { push(0f) } // settle gravity estimate
        // Two pushes in the same direction are not a shake.
        push(20f)
        repeat(5) { push(0f) }
        push(20f)
        repeat(5) { push(0f) }
        assertThat(c.count).isEqualTo(0)
        push(-20f)
        assertThat(c.count).isEqualTo(1)
    }

    @Test
    fun tooFastStepsAreReportedAndProgressCaps() {
        val c = StepChallenge(30, StepSource.STEP_DETECTOR)
        (0 until 40).forEach { c.onStepDetected(it * 100L) }
        assertThat(c.lastRejection).isEqualTo(StepRejection.TOO_FAST)
        assertThat(c.steps).isLessThan(30)
        (0 until 60).forEach { c.onStepDetected(10_000L + it * 500L) }
        assertThat(c.steps).isEqualTo(30)
        assertThat(c.isComplete).isTrue()
        assertThat(c.progress).isEqualTo(1.0)
        assertThat(c.lastMovementMillis).isEqualTo(10_000L + 59 * 500L)
    }

    @Test
    fun stepCounterUsesDeltasAndCapsBatches() {
        val c = StepChallenge(30, StepSource.STEP_COUNTER)
        c.onStepCounter(0, 10_000f) // baseline only
        assertThat(c.steps).isEqualTo(0)
        c.onStepCounter(600, 10_001f)
        c.onStepCounter(1_200, 10_002f)
        assertThat(c.steps).isEqualTo(2)
        c.onStepCounter(30_000, 10_050f) // a batched burst never credits more than MAX_COUNTER_BATCH
        assertThat(c.steps).isEqualTo(2 + StepChallenge.MAX_COUNTER_BATCH)
        c.onStepCounter(31_000, 5f) // counter reset (reboot) is ignored
        assertThat(c.steps).isEqualTo(2 + StepChallenge.MAX_COUNTER_BATCH)
    }

    @Test
    fun eventsFromOtherSourcesAreIgnored() {
        val c = StepChallenge(30, StepSource.ACCELEROMETER)
        c.onStepDetected(0)
        c.onStepCounter(0, 1f)
        c.onStepCounter(1_000, 2f)
        assertThat(c.steps).isEqualTo(0)
    }

    @Test(expected = IllegalArgumentException::class)
    fun targetBounds() {
        StepChallenge(29, StepSource.STEP_DETECTOR)
    }

    @Test
    fun sampleMagnitude() {
        assertThat(AccelSample(0, 3f, 4f, 0f).magnitude).isEqualTo(5f)
    }
}
