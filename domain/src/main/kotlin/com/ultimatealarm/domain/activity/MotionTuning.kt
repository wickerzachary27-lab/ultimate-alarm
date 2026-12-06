package com.ultimatealarm.domain.activity

/**
 * Every motion-detector threshold in one place (R-341, R-342, R-343, R-362). They are tuned on the synthetic
 * traces in `resources/traces` only: a retune from real device traces (docs/TRACES.md) changes this file, and
 * `TraceTest` re-checks every trace, real and synthetic, against it. Known weaknesses waiting for real traces are
 * pinned as ratchets in `TraceTest` (ADR-028).
 */
object MotionTuning {
    /** Gravity low-pass for the vertical/horizontal split ([GravitySplitter]). */
    const val GRAVITY_ALPHA: Float = 0.05f

    /** [HandShakeClassifier] (R-343): sliding window and the minimum samples before it decides. */
    const val SHAKE_WINDOW_MS: Long = 2_000L
    const val SHAKE_MIN_SAMPLES: Int = 20

    /** Below this combined RMS (m/s²) the phone is still, never shaking. */
    const val SHAKE_STILL_RMS: Double = 0.6

    /** Shaking when horizontal RMS exceeds vertical RMS by this factor, or the vertical rate exceeds [SHAKE_MAX_STEP_HZ]. */
    const val SHAKE_HORIZONTAL_DOMINANCE: Double = 1.3
    const val SHAKE_MAX_STEP_HZ: Double = 3.5

    /** [CadenceGuard] (R-343): the 4 steps/s is a SPEC number, change R-343 first. */
    const val CADENCE_MAX_PER_SECOND: Double = 4.0
    const val CADENCE_WINDOW_MS: Long = 2_000L

    /** [AccelStepDetector] (R-341): vertical peak (m/s²), minimum step interval, smoothing. */
    const val STEP_THRESHOLD_MS2: Float = 1.2f
    const val STEP_MIN_INTERVAL_MS: Long = 280L
    const val STEP_SMOOTHING: Float = 0.35f

    /** [ShakeCounter] (R-362); its g threshold comes from `DifficultyPresets.shake`. cos(120°) for the reversal. */
    const val SHAKE_DEBOUNCE_MS: Long = 60L
    const val SHAKE_GRAVITY_ALPHA: Float = 0.02f
    const val SHAKE_OPPOSITE_COS: Float = -0.5f

    /** [RepCounter] (R-342): gravity and smoothing filters. */
    const val REP_GRAVITY_ALPHA: Float = 0.02f
    const val REP_SMOOTHING: Float = 0.15f

    /** Squat: dip/rise level (m/s²), minimum cycle, minimum dip-to-rise time (walking steps are quicker). */
    const val SQUAT_DIP_MS2: Float = 1.0f
    const val SQUAT_MIN_MS: Long = 1_000L
    const val SQUAT_MIN_DESCENT_MS: Long = 350L

    /** Jumping jack: landing impact (g), minimum rep interval, impact cadence limit, impact debounce. */
    const val JACK_IMPACT_G: Float = 1.8f
    const val JACK_MIN_MS: Long = 450L
    const val JACK_MAX_PER_SECOND: Double = 2.0
    const val JACK_IMPACT_DEBOUNCE_MS: Long = 200L
}
