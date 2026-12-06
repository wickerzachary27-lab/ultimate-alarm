package com.ultimatealarm.domain.color

import kotlin.math.abs

/**
 * A camera frame as packed ARGB pixels (row-major). Exists only in memory and is never persisted (R-005).
 */
class Frame(
    val width: Int,
    val height: Int,
    val argb: IntArray,
) {
    init {
        require(width > 0 && height > 0 && argb.size == width * height) { "Frame size mismatch" }
    }

    fun pixel(
        x: Int,
        y: Int,
    ): Int = argb[y * width + x]
}

/** Reticle sampling (R-301): per-channel median of a square patch, robust against specular highlights and noise. */
object PatchSampler {
    const val DEFAULT_SIZE: Int = 24

    fun median(
        frame: Frame,
        centerX: Int = frame.width / 2,
        centerY: Int = frame.height / 2,
        size: Int = DEFAULT_SIZE,
    ): Rgb {
        require(size > 0)
        val half = size / 2
        val x0 = (centerX - half).coerceIn(0, frame.width - 1)
        val y0 = (centerY - half).coerceIn(0, frame.height - 1)
        val x1 = (x0 + size).coerceAtMost(frame.width)
        val y1 = (y0 + size).coerceAtMost(frame.height)
        val n = (x1 - x0) * (y1 - y0)
        val r = IntArray(n)
        val g = IntArray(n)
        val b = IntArray(n)
        var i = 0
        for (y in y0 until y1) {
            for (x in x0 until x1) {
                val p = frame.pixel(x, y)
                r[i] = (p shr 16) and 0xFF
                g[i] = (p shr 8) and 0xFF
                b[i] = p and 0xFF
                i++
            }
        }
        return Rgb(medianOf(r), medianOf(g), medianOf(b))
    }

    /** Mean relative luminance (0..1) of the whole frame, sampled on a grid for speed. */
    fun meanLuminance(
        frame: Frame,
        step: Int = 8,
    ): Double {
        var sum = 0.0
        var n = 0
        for (y in 0 until frame.height step step) {
            for (x in 0 until frame.width step step) {
                sum += ColorConvert.luminance(Rgb.fromArgb(frame.pixel(x, y)))
                n++
            }
        }
        return sum / n
    }

    /** Median of 0..255 values via counting sort (O(n), no allocation beyond the histogram). */
    internal fun medianOf(values: IntArray): Int {
        val hist = IntArray(256)
        values.forEach { hist[it]++ }
        val target = (values.size - 1) / 2
        var seen = 0
        for (v in 0..255) {
            seen += hist[v]
            if (seen > target) return v
        }
        error("unreachable")
    }
}

/** Lighting checks (R-308): too dark to grade blocks lock-in. */
object LightLevel {
    /** Below this mean luminance colors are unreliable; the UI suggests the flashlight or a lamp. */
    const val TOO_DARK: Double = 0.03

    fun isTooDark(meanLuminance: Double): Boolean = meanLuminance < TOO_DARK
}

/**
 * Lock-in by holding steady (R-305): progress reaches 1 once every successive sample stays within
 * [toleranceDeltaE] of the previous one for [holdMillis]. A larger jump restarts the hold.
 */
class SteadyHold(
    private val holdMillis: Long = 1_500,
    private val toleranceDeltaE: Double = 2.0,
) {
    private var previous: Lab? = null
    private var startedAt: Long = 0

    /** Feeds a sample; returns hold progress in 0..1. */
    fun update(
        timeMillis: Long,
        lab: Lab,
    ): Double {
        val p = previous
        previous = lab
        if (p == null || DeltaE2000.between(p, lab) >= toleranceDeltaE || timeMillis < startedAt) {
            startedAt = timeMillis
            return 0.0
        }
        return ((timeMillis - startedAt).toDouble() / holdMillis).coerceIn(0.0, 1.0)
    }

    fun reset() {
        previous = null
    }
}

/** Coarse 8×8 lightness thumbnail of a frame, used to tell whether the user moved to a different scene (R-309). */
class SceneSignature private constructor(
    private val cells: DoubleArray,
) {
    /** Mean absolute lightness difference (L* units) between two signatures. */
    fun distance(other: SceneSignature): Double = cells.indices.sumOf { abs(cells[it] - other.cells[it]) } / cells.size

    companion object {
        const val GRID: Int = 8

        fun of(frame: Frame): SceneSignature {
            val cells = DoubleArray(GRID * GRID)
            for (gy in 0 until GRID) {
                for (gx in 0 until GRID) {
                    val x = ((gx + 0.5) * frame.width / GRID).toInt().coerceAtMost(frame.width - 1)
                    val y = ((gy + 0.5) * frame.height / GRID).toInt().coerceAtMost(frame.height - 1)
                    cells[gy * GRID + gx] = ColorConvert.toLab(Rgb.fromArgb(frame.pixel(x, y))).l
                }
            }
            return SceneSignature(cells)
        }

        fun ofLightness(cells: DoubleArray): SceneSignature {
            require(cells.size == GRID * GRID)
            return SceneSignature(cells.copyOf())
        }
    }
}
