package com.ultimatealarm.domain.activity

import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import org.junit.Test

/** Detectors on the accelerometer traces in resources/traces (R-342, R-343, R-362); see scripts/gen_traces.py. */
class TraceTest {
    private fun trace(name: String): List<AccelSample> {
        val stream = requireNotNull(javaClass.getResourceAsStream("/traces/$name")) { "missing trace $name" }
        return stream.bufferedReader().readLines().drop(1).map { line ->
            val p = line.split(',')
            AccelSample(p[0].toLong(), p[1].toFloat(), p[2].toFloat(), p[3].toFloat())
        }
    }

    private fun accelSteps(name: String): Int {
        val c = StepChallenge(500, StepSource.ACCELEROMETER)
        trace(name).forEach(c::onAccel)
        return c.steps
    }

    @Test
    fun accelerometerCountsWalkingSteps() {
        assertThat(accelSteps("walk_pocket_60_steps.csv")).isIn(55..62)
        assertThat(accelSteps("walk_hand_40_steps.csv")).isIn(36..42)
    }

    @Test
    fun handShakingAndBouncingDoNotCount() {
        listOf("hand_shake_20s.csv", "hand_shake_slow_20s.csv", "bounce_fast_20s.csv", "still_30s.csv").forEach {
            assertWithMessage(it).that(accelSteps(it)).isAtMost(3)
        }
    }

    @Test
    fun hardwareStepEventsAreVetoedWhileShaking() {
        // A cheating phone's step detector fires at walking pace while the phone is shaken by hand.
        val c = StepChallenge(60, StepSource.STEP_DETECTOR)
        trace("hand_shake_20s.csv").forEach { s ->
            c.onAccel(s)
            if (s.tMillis % 500 == 0L) c.onStepDetected(s.tMillis)
        }
        assertThat(c.steps).isAtMost(3)
        assertThat(c.lastRejection).isEqualTo(StepRejection.SHAKING)
    }

    @Test
    fun hardwareStepEventsCountWhileWalking() {
        val c = StepChallenge(60, StepSource.STEP_DETECTOR)
        trace("walk_pocket_60_steps.csv").forEach { s ->
            c.onAccel(s)
            if (s.tMillis % 560 == 0L) c.onStepDetected(s.tMillis)
        }
        assertThat(c.steps).isAtLeast(50)
    }

    @Test
    fun classifierSeparatesWalkingFromShaking() {
        fun shakingFraction(name: String): Double {
            val k = HandShakeClassifier()
            val flags =
                trace(name)
                    .map {
                        k.add(it)
                        k.isShaking()
                    }.drop(100)
            return flags.count { it }.toDouble() / flags.size
        }
        assertThat(shakingFraction("walk_pocket_60_steps.csv")).isLessThan(0.05)
        assertThat(shakingFraction("walk_hand_40_steps.csv")).isLessThan(0.05)
        assertThat(shakingFraction("hand_shake_20s.csv")).isGreaterThan(0.9)
        assertThat(shakingFraction("hand_shake_slow_20s.csv")).isGreaterThan(0.9)
        assertThat(shakingFraction("bounce_fast_20s.csv")).isGreaterThan(0.9)
        assertThat(shakingFraction("still_30s.csv")).isEqualTo(0.0)
    }

    @Test
    fun knownLimitationJumpingJacksLookLikeShakingInAFifthOfWindowsAndMustNotGetWorse() {
        // Ratchet for a known limitation kept until real traces exist (ADR-028): the classifier flags about 20 % of
        // the synthetic jumping-jack windows as shaking (the arm swing is horizontal). It only vetoes a rep that
        // lands in such a window, so 15 jacks still count. A retune from real traces must not raise it; lower the
        // bound once it drops.
        val k = HandShakeClassifier()
        val flags =
            trace("jumping_jacks_15.csv")
                .map {
                    k.add(it)
                    k.isShaking()
                }.drop(100)
        assertThat(flags.count { it }.toDouble() / flags.size).isLessThan(0.25)
    }

    @Test
    fun detectorDefaultsAreTheMotionTuningValues() {
        // A retune changes MotionTuning only: on every trace, default detectors behave exactly like ones built
        // from MotionTuning's values, so no copy of a number is left behind in a detector.
        val all =
            listOf(
                "bounce_3hz_20s.csv",
                "bounce_fast_20s.csv",
                "hand_shake_20s.csv",
                "hand_shake_slow_20s.csv",
                "jumping_jacks_15.csv",
                "shake_40_at_4hz.csv",
                "squats_10.csv",
                "still_30s.csv",
                "walk_hand_40_steps.csv",
                "walk_pocket_60_steps.csv",
            )
        for (name in all) {
            val samples = trace(name)
            for (kind in RepKind.entries) {
                val default = RepCounter(kind)
                val tuned = RepCounter(kind, squatDipMs2 = MotionTuning.SQUAT_DIP_MS2, jackImpactG = MotionTuning.JACK_IMPACT_G)
                samples.forEach {
                    assertWithMessage("$kind on $name at ${it.tMillis}").that(default.add(it)).isEqualTo(tuned.add(it))
                }
            }
            val default = AccelStepDetector()
            val tuned = AccelStepDetector(MotionTuning.STEP_THRESHOLD_MS2, MotionTuning.STEP_MIN_INTERVAL_MS)
            samples.forEach { assertWithMessage("steps on $name at ${it.tMillis}").that(default.add(it)).isEqualTo(tuned.add(it)) }
        }
    }

    @Test
    fun reps() {
        fun count(
            kind: RepKind,
            name: String,
        ): Int {
            val r = RepCounter(kind)
            trace(name).forEach(r::add)
            return r.count
        }
        assertThat(count(RepKind.SQUAT, "squats_10.csv")).isIn(9..11)
        assertThat(count(RepKind.JUMPING_JACK, "jumping_jacks_15.csv")).isIn(14..16)
        assertThat(count(RepKind.SQUAT, "still_30s.csv")).isEqualTo(0)
        assertThat(count(RepKind.JUMPING_JACK, "still_30s.csv")).isEqualTo(0)
        assertThat(count(RepKind.JUMPING_JACK, "walk_pocket_60_steps.csv")).isEqualTo(0)
    }

    @Test
    fun repModesRejectShakingAndBouncing() {
        // Regression (challenges-2, R-343): shaking or bouncing the phone in bed must not earn reps.
        fun count(
            kind: RepKind,
            name: String,
        ): Int {
            val r = RepCounter(kind)
            trace(name).forEach(r::add)
            return r.count
        }
        val cheats = listOf("shake_40_at_4hz.csv", "bounce_fast_20s.csv", "hand_shake_20s.csv", "hand_shake_slow_20s.csv")
        for (kind in RepKind.entries) {
            cheats.forEach { assertWithMessage("$kind on $it").that(count(kind, it)).isEqualTo(0) }
        }
        // Bouncing the phone at 3 Hz is below the shake classifier's step-frequency limit, but no one does three
        // jumping jacks a second: the impact cadence vetoes it (it used to earn 30 jacks in 20 s). Up to 2 slip
        // through while the 2 s cadence window fills.
        RepKind.entries.forEach { assertWithMessage("$it on bounce_3hz").that(count(it, "bounce_3hz_20s.csv")).isAtMost(2) }
        // Walking is not squatting: 60 steps used to earn 30 squats; a few may slip through at walk start/stop.
        assertThat(count(RepKind.SQUAT, "walk_pocket_60_steps.csv")).isEqualTo(0)
        assertThat(count(RepKind.SQUAT, "walk_hand_40_steps.csv")).isAtMost(3)
        // Real exercise still counts.
        assertThat(count(RepKind.SQUAT, "squats_10.csv")).isIn(9..11)
        assertThat(count(RepKind.JUMPING_JACK, "jumping_jacks_15.csv")).isIn(14..16)
    }

    @Test
    fun shakeCounter() {
        fun count(
            threshold: Float,
            name: String,
        ): Int {
            val c = ShakeCounter(threshold)
            trace(name).forEach(c::add)
            return c.count
        }
        // One shake = one back-and-forth.
        assertThat(count(1.6f, "shake_40_at_4hz.csv")).isIn(38..41)
        assertThat(count(2.0f, "shake_40_at_4hz.csv")).isIn(38..41)
        // Hard's threshold is above this trace's amplitude: weak shaking does not count.
        assertThat(count(2.5f, "shake_40_at_4hz.csv")).isEqualTo(0)
        assertThat(count(1.6f, "still_30s.csv")).isEqualTo(0)
        assertThat(count(1.6f, "walk_pocket_60_steps.csv")).isEqualTo(0)
    }
}
