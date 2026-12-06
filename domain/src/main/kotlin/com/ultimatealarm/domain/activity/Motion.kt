package com.ultimatealarm.domain.activity

import kotlin.math.abs
import kotlin.math.sqrt

/** One accelerometer reading in m/s² (device axes, gravity included), as `SensorEvent` delivers it. */
data class AccelSample(
    val tMillis: Long,
    val x: Float,
    val y: Float,
    val z: Float,
) {
    val magnitude: Float get() = sqrt(x * x + y * y + z * z)
}

const val GRAVITY: Float = 9.80665f

/** First-order low-pass filter (exponential smoothing) over a 3-vector, e.g. to track gravity. */
class LowPass3(
    private val alpha: Float,
) {
    var x = 0f
        private set
    var y = 0f
        private set
    var z = 0f
        private set
    private var primed = false

    fun update(s: AccelSample) {
        if (!primed) {
            x = s.x
            y = s.y
            z = s.z
            primed = true
        } else {
            x += alpha * (s.x - x)
            y += alpha * (s.y - y)
            z += alpha * (s.z - z)
        }
    }
}

/**
 * Splits linear acceleration into its component along gravity ("vertical", how the body moves up and down)
 * and the remainder ("horizontal", typical of a phone being shaken by hand).
 */
class GravitySplitter(
    alpha: Float = 0.05f,
) {
    private val gravity = LowPass3(alpha)

    /** Returns (vertical, horizontal magnitude) of the linear acceleration in m/s². */
    fun split(s: AccelSample): Pair<Float, Float> {
        gravity.update(s)
        val gx = gravity.x
        val gy = gravity.y
        val gz = gravity.z
        val gNorm = sqrt(gx * gx + gy * gy + gz * gz).coerceAtLeast(1e-3f)
        val lx = s.x - gx
        val ly = s.y - gy
        val lz = s.z - gz
        val vertical = (lx * gx + ly * gy + lz * gz) / gNorm
        val hx = lx - vertical * gx / gNorm
        val hy = ly - vertical * gy / gNorm
        val hz = lz - vertical * gz / gNorm
        return vertical to sqrt(hx * hx + hy * hy + hz * hz)
    }
}

/**
 * Hand-shake detection (R-343): over a sliding window, a phone shaken by hand shows motion dominated by the
 * non-vertical axes and/or a high frequency (> 3.5 Hz). Walking is dominated by vertical motion at 1.4–2.6 Hz.
 */
class HandShakeClassifier(
    private val windowMillis: Long = 2_000,
) {
    private val splitter = GravitySplitter()
    private val window = ArrayDeque<Triple<Long, Float, Float>>()

    fun add(s: AccelSample) {
        val (v, h) = splitter.split(s)
        window.addLast(Triple(s.tMillis, v, h))
        while (window.isNotEmpty() && s.tMillis - window.first().first > windowMillis) window.removeFirst()
    }

    /** True when the recent motion looks like hand shaking rather than walking. */
    fun isShaking(): Boolean {
        if (window.size < MIN_SAMPLES) return false
        val vRms = sqrt(window.sumOf { (it.second * it.second).toDouble() } / window.size)
        val hRms = sqrt(window.sumOf { (it.third * it.third).toDouble() } / window.size)
        if (vRms + hRms < STILL_RMS) return false
        val spanSec = (window.last().first - window.first().first) / 1000.0
        val vMean = window.sumOf { it.second.toDouble() } / window.size
        var crossings = 0
        var prev = window.first().second - vMean
        for (i in 1 until window.size) {
            val cur = window[i].second - vMean
            if ((prev < 0) != (cur < 0)) crossings++
            prev = cur
        }
        val frequency = if (spanSec > 0) crossings / 2.0 / spanSec else 0.0
        return hRms > vRms * HORIZONTAL_DOMINANCE || frequency > MAX_STEP_HZ
    }

    private companion object {
        const val MIN_SAMPLES = 20
        const val STILL_RMS = 0.6
        const val HORIZONTAL_DOMINANCE = 1.3
        const val MAX_STEP_HZ = 3.5
    }
}

/**
 * R-343: steps are rejected while the observed cadence (all step events, counted or not) exceeds
 * [maxPerSecond] over the last [windowMillis]. Bouncing the phone at 6 Hz therefore earns nothing, not 4 steps/s.
 */
class CadenceGuard(
    private val maxPerSecond: Double = 4.0,
    private val windowMillis: Long = 2_000,
) {
    private val events = ArrayDeque<Long>()

    fun accept(tMillis: Long): Boolean {
        events.addLast(tMillis)
        while (tMillis - events.first() >= windowMillis) events.removeFirst()
        return events.size <= (maxPerSecond * windowMillis / 1000).toInt()
    }
}

/**
 * Accelerometer step detector used when the device has no step sensor (R-341): peaks of the smoothed vertical
 * acceleration above a threshold, at least [minIntervalMillis] apart.
 */
class AccelStepDetector(
    private val thresholdMs2: Float = 1.2f,
    private val minIntervalMillis: Long = 280,
) {
    private val splitter = GravitySplitter()
    private val smooth = LowPass3(0.35f)
    private var prev = 0f
    private var rising = false
    private var lastStep = Long.MIN_VALUE / 2

    /** Returns true when [s] completes a step. */
    fun add(s: AccelSample): Boolean {
        val (v, _) = splitter.split(s)
        smooth.update(AccelSample(s.tMillis, v, 0f, 0f))
        val cur = smooth.x
        var step = false
        val peak = cur < prev && rising && prev > thresholdMs2
        if (peak && s.tMillis - lastStep >= minIntervalMillis) {
            step = true
            lastStep = s.tMillis
        }
        rising = cur > prev
        prev = cur
        return step
    }
}

/**
 * Shake counter (R-362): one shake is one back-and-forth, i.e. a linear-acceleration peak above [thresholdG]
 * followed by a peak of at least the same strength in the opposite direction. Peaks are debounced with hysteresis
 * (the signal must fall below half the threshold between them), so the count does not depend on shaking speed.
 */
class ShakeCounter(
    private val thresholdG: Float,
    private val debounceMillis: Long = 60,
) {
    private val gravity = LowPass3(0.02f)
    private var armed = true
    private var last = Long.MIN_VALUE / 2
    private var pending: FloatArray? = null
    var count = 0
        private set

    fun add(s: AccelSample): Boolean {
        gravity.update(s)
        val lx = s.x - gravity.x
        val ly = s.y - gravity.y
        val lz = s.z - gravity.z
        val norm = sqrt(lx * lx + ly * ly + lz * lz)
        val g = norm / GRAVITY
        if (!armed && g < thresholdG / 2) armed = true
        if (!armed || g <= thresholdG || s.tMillis - last < debounceMillis) return false
        armed = false
        last = s.tMillis
        val dir = floatArrayOf(lx / norm, ly / norm, lz / norm)
        val p = pending
        if (p != null && p[0] * dir[0] + p[1] * dir[1] + p[2] * dir[2] < OPPOSITE) {
            pending = null
            count++
            return true
        }
        pending = dir
        return false
    }

    private companion object {
        /** cos(120°): the second peak must point roughly the other way. */
        const val OPPOSITE = -0.5f
    }
}

/** Kind of repetition for the optional rep modes (R-342). */
enum class RepKind { SQUAT, JUMPING_JACK }

/**
 * Rep counter on accelerometer traces (R-342).
 * - Squat: slow vertical cycle; a rep is a dip below −[squatDipMs2] followed by a rise above +[squatDipMs2]
 *   of the smoothed vertical acceleration, at least 350 ms from dip to rise (walking steps are quicker), cycles ≥ 1 s.
 * - Jumping jack: landing impacts; magnitude spikes above [jackImpactG] g at least 450 ms apart.
 * Anti-cheat (R-343): a candidate rep is vetoed ([lastVetoed]) while [HandShakeClassifier] reports hand shaking or
 * fast bouncing, so shaking the phone in bed earns nothing. Jumping jacks are also vetoed while impacts come faster
 * than 2 a second (a [CadenceGuard] over all impacts, counted or not): bouncing the phone at
 * 2.5–3.5 Hz passes the shake classifier but is faster than anyone does jumping jacks.
 */
class RepCounter(
    private val kind: RepKind,
    private val squatDipMs2: Float = 1.0f,
    private val jackImpactG: Float = 1.8f,
) {
    private val splitter = GravitySplitter(alpha = 0.02f)
    private val smooth = LowPass3(0.15f)
    private val shake = HandShakeClassifier()
    private val jackCadence = CadenceGuard(maxPerSecond = JACK_MAX_PER_SECOND)
    private var aboveImpact = false
    private var lastImpact = Long.MIN_VALUE / 2
    private var jackTooFast = false
    private var dipped = false
    private var dipStart = 0L
    private var lastRep = Long.MIN_VALUE / 2
    var count = 0
        private set

    /** True when the last candidate rep was vetoed because the phone was being shaken or bounced (R-343). */
    var lastVetoed = false
        private set

    fun add(s: AccelSample): Boolean {
        shake.add(s)
        val candidate =
            when (kind) {
                RepKind.SQUAT -> squat(s)
                RepKind.JUMPING_JACK -> jack(s)
            }
        if (candidate) lastVetoed = shake.isShaking() || (kind == RepKind.JUMPING_JACK && jackTooFast)
        val rep = candidate && !lastVetoed
        if (rep) {
            count++
            lastRep = s.tMillis
        }
        return rep
    }

    private fun squat(s: AccelSample): Boolean {
        val (v, _) = splitter.split(s)
        smooth.update(AccelSample(s.tMillis, v, 0f, 0f))
        val cur = smooth.x
        if (cur < -squatDipMs2 && !dipped) {
            dipped = true
            dipStart = s.tMillis
        }
        if (!dipped || cur <= squatDipMs2) return false
        // A squat's descent is slow; a walking step goes from dip to push-off in a fraction of a second, and
        // such a quick cycle is discarded rather than carried over into the next one.
        dipped = false
        return s.tMillis - dipStart >= SQUAT_MIN_DESCENT_MS && s.tMillis - lastRep >= SQUAT_MIN_MS
    }

    private fun jack(s: AccelSample): Boolean {
        val above = abs(s.magnitude / GRAVITY) > jackImpactG
        // Each impact is one cadence event; ringing within IMPACT_DEBOUNCE_MS of the last one is the same landing.
        if (above && !aboveImpact && s.tMillis - lastImpact >= IMPACT_DEBOUNCE_MS) {
            lastImpact = s.tMillis
            jackTooFast = !jackCadence.accept(s.tMillis)
        }
        aboveImpact = above
        return above && s.tMillis - lastRep >= JACK_MIN_MS
    }

    private companion object {
        const val SQUAT_MIN_MS = 1_000L
        const val SQUAT_MIN_DESCENT_MS = 350L
        const val JACK_MIN_MS = 450L
        const val JACK_MAX_PER_SECOND = 2.0
        const val IMPACT_DEBOUNCE_MS = 200L
    }
}
