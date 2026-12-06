package com.ultimatealarm.domain.color

/** What the live readout shows for the latest frame (R-302, R-305, R-308). */
data class ColorReading(
    val sample: Rgb,
    val percent: Double,
    val tooDark: Boolean,
    val holdProgress: Double,
)

/** Result of trying to lock in. */
sealed interface LockResult {
    data object NoFrame : LockResult

    data object TooDark : LockResult

    data class Rejected(
        val verdict: CheatVerdict,
    ) : LockResult

    data class Graded(
        val attempt: Attempt,
    ) : LockResult
}

/**
 * Frame-by-frame Color Hunt logic, independent of the camera stack. The adapter feeds frames from the analysis
 * stream; only the latest frame is kept, in memory (R-005).
 *
 * @param antiCheat enable Hard-mode screen and scene-change checks (R-309).
 */
class ColorHuntEngine(
    target: NamedColor,
    passPercent: Int,
    private val antiCheat: Boolean,
    private val hold: SteadyHold = SteadyHold(),
    private val flicker: FlickerDetector = FlickerDetector(),
) {
    val session: ColorHuntSession = ColorHuntSession(target, passPercent)

    private var start: SceneSignature? = null
    private var lastFrame: Frame? = null
    private var lastSample: Rgb? = null
    private var lastLuminance: Double = 0.0

    /** Processes one analysis frame. Call [lockIn] when [ColorReading.holdProgress] reaches 1 or on tap. */
    fun onFrame(
        frame: Frame,
        timeMillis: Long,
    ): ColorReading {
        if (start == null) start = SceneSignature.of(frame)
        val sample = PatchSampler.median(frame)
        val luminance = PatchSampler.meanLuminance(frame)
        flicker.add(ColorConvert.luminance(sample))
        lastFrame = frame
        lastSample = sample
        lastLuminance = luminance
        val tooDark = LightLevel.isTooDark(luminance)
        val progress =
            if (tooDark) {
                hold.reset()
                0.0
            } else {
                hold.update(timeMillis, ColorConvert.toLab(sample))
            }
        return ColorReading(sample, session.preview(sample), tooDark, progress)
    }

    /** Re-baselines the "scene at ring time", e.g. once exposure has been locked after metering. */
    fun markStartScene() {
        start = lastFrame?.let { SceneSignature.of(it) }
    }

    fun lockIn(): LockResult {
        val frame = lastFrame
        val sample = lastSample
        hold.reset()
        val blocked =
            when {
                frame == null || sample == null -> LockResult.NoFrame
                LightLevel.isTooDark(lastLuminance) -> LockResult.TooDark
                antiCheat -> cheatCheck(frame, sample)
                else -> null
            }
        if (blocked != null || sample == null) return blocked ?: LockResult.NoFrame
        return session.lockIn(sample, lastLuminance)?.let { LockResult.Graded(it) } ?: LockResult.TooDark
    }

    private fun cheatCheck(
        frame: Frame,
        sample: Rgb,
    ): LockResult? {
        val baseline = start ?: return LockResult.NoFrame
        val verdict = AntiCheat.check(frame, sample, baseline, flicker)
        return if (verdict == CheatVerdict.OK) null else LockResult.Rejected(verdict)
    }
}
