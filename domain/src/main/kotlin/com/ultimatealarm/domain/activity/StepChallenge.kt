package com.ultimatealarm.domain.activity

/** Where step events come from, in priority order (R-341). */
enum class StepSource { STEP_DETECTOR, STEP_COUNTER, ACCELEROMETER }

/** Why a step was not counted. */
enum class StepRejection { TOO_FAST, SHAKING }

/**
 * Activity challenge progress (R-340 … R-344). Hardware or accelerometer step events are counted only if the
 * cadence is plausible and the phone is not being shaken by hand. Accelerometer samples should be fed in every
 * mode so the shake classifier can veto hardware step events too.
 */
class StepChallenge(
    val target: Int,
    private val source: StepSource,
    private val cadence: CadenceGuard = CadenceGuard(),
    private val shake: HandShakeClassifier = HandShakeClassifier(),
    private val accelSteps: AccelStepDetector = AccelStepDetector(),
) {
    init {
        require(target in MIN_STEPS..MAX_STEPS) { "steps must be $MIN_STEPS..$MAX_STEPS" }
    }

    var steps: Int = 0
        private set
    var lastRejection: StepRejection? = null
        private set
    var lastMovementMillis: Long? = null
        private set
    private var lastCounterTotal: Float? = null

    val progress: Double get() = (steps.toDouble() / target).coerceAtMost(1.0)
    val isComplete: Boolean get() = steps >= target

    fun onAccel(s: AccelSample) {
        shake.add(s)
        if (source == StepSource.ACCELEROMETER && accelSteps.add(s)) step(s.tMillis)
    }

    fun onStepDetected(tMillis: Long) {
        if (source == StepSource.STEP_DETECTOR) step(tMillis)
    }

    /** `TYPE_STEP_COUNTER` reports a running total since boot; only deltas count. */
    fun onStepCounter(
        tMillis: Long,
        total: Float,
    ) {
        if (source != StepSource.STEP_COUNTER) return
        val prev = lastCounterTotal
        lastCounterTotal = total
        if (prev == null || total <= prev) return
        repeat((total - prev).toInt().coerceAtMost(MAX_COUNTER_BATCH)) { step(tMillis) }
    }

    private fun step(tMillis: Long) {
        lastMovementMillis = tMillis
        lastRejection =
            when {
                shake.isShaking() -> StepRejection.SHAKING
                !cadence.accept(tMillis) -> StepRejection.TOO_FAST
                else -> null
            }
        if (lastRejection == null && steps < target) steps++
    }

    companion object {
        const val MIN_STEPS: Int = 30
        const val MAX_STEPS: Int = 500

        /** Step counters may batch; never credit more than this per event. */
        const val MAX_COUNTER_BATCH: Int = 8
    }
}
