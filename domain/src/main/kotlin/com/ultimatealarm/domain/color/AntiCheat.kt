package com.ultimatealarm.domain.color

import kotlin.math.abs

/** Why a Hard-mode lock-in was refused (R-309). */
enum class CheatVerdict { OK, LOOKS_LIKE_SCREEN, FLICKER, SAME_SCENE }

/**
 * Heuristics that make Color Hunt Hard resistant to pointing the camera at a phone or monitor showing the target,
 * or at the bedside table without getting up. They are deliberately conservative: a false "screen" verdict only
 * asks the user to try another object; it never silences or dismisses the alarm.
 */
object AntiCheat {
    /** An emissive patch is much brighter than its surround (the frame's outer border band). */
    const val EMISSIVE_RATIO: Double = 2.5

    /** Mean |Laplacian| / mean lightness above this indicates a pixel grid / moiré pattern. */
    const val MOIRE_THRESHOLD: Double = 0.18

    /** The scene at lock-in must differ from the first frame by at least this many L* units on average. */
    const val SCENE_CHANGE_MIN: Double = 8.0

    fun check(
        frame: Frame,
        patch: Rgb,
        start: SceneSignature,
        flicker: FlickerDetector? = null,
        centerX: Int = frame.width / 2,
        centerY: Int = frame.height / 2,
    ): CheatVerdict {
        val surroundY = surroundLuminance(frame)
        val patchY = ColorConvert.luminance(patch)
        val emissive = surroundY > 0 && patchY / surroundY >= EMISSIVE_RATIO && saturation(patch) > MIN_SATURATION
        if (emissive || moire(frame, centerX, centerY) > MOIRE_THRESHOLD) return CheatVerdict.LOOKS_LIKE_SCREEN
        if (flicker?.isFlickering() == true) return CheatVerdict.FLICKER
        if (SceneSignature.of(frame).distance(start) < SCENE_CHANGE_MIN) return CheatVerdict.SAME_SCENE
        return CheatVerdict.OK
    }

    /**
     * Mean luminance of the outer [BORDER] band of the frame. The centre is excluded because a screen held up to
     * the camera can fill most of it, which would hide how much brighter it is than the room.
     */
    fun surroundLuminance(
        frame: Frame,
        step: Int = 4,
    ): Double {
        val bx = (frame.width * BORDER).toInt()
        val by = (frame.height * BORDER).toInt()
        var sum = 0.0
        var n = 0
        for (y in 0 until frame.height step step) {
            for (x in 0 until frame.width step step) {
                if (x in bx until frame.width - bx && y in by until frame.height - by) continue
                sum += ColorConvert.luminance(Rgb.fromArgb(frame.pixel(x, y)))
                n++
            }
        }
        return if (n == 0) PatchSampler.meanLuminance(frame) else sum / n
    }

    /** HSV-style saturation in 0..1. */
    fun saturation(rgb: Rgb): Double {
        val max = maxOf(rgb.r, rgb.g, rgb.b)
        val min = minOf(rgb.r, rgb.g, rgb.b)
        return if (max == 0) 0.0 else (max - min).toDouble() / max
    }

    /** High-frequency energy of the luminance around the reticle, normalised by its brightness. */
    fun moire(
        frame: Frame,
        centerX: Int,
        centerY: Int,
        size: Int = PatchSampler.DEFAULT_SIZE * 2,
    ): Double {
        val half = size / 2
        val x0 = (centerX - half).coerceIn(1, frame.width - 2)
        val y0 = (centerY - half).coerceIn(1, frame.height - 2)
        val x1 = (centerX + half).coerceIn(x0 + 1, frame.width - 1)
        val y1 = (centerY + half).coerceIn(y0 + 1, frame.height - 1)
        var lap = 0.0
        var lum = 0.0
        var n = 0
        for (y in y0 until y1) {
            for (x in x0 until x1) {
                val c = luma(frame.pixel(x, y))
                val around =
                    luma(frame.pixel(x - 1, y)) + luma(frame.pixel(x + 1, y)) +
                        luma(frame.pixel(x, y - 1)) + luma(frame.pixel(x, y + 1))
                lap += abs(4 * c - around)
                lum += c
                n++
            }
        }
        if (n == 0 || lum == 0.0) return 0.0
        return (lap / n) / (lum / n) / 4
    }

    private fun luma(argb: Int): Double = 0.299 * ((argb shr 16) and 0xFF) + 0.587 * ((argb shr 8) and 0xFF) + 0.114 * (argb and 0xFF)

    private const val MIN_SATURATION = 0.25
    private const val BORDER = 0.15
}

/**
 * Temporal flicker (R-309): PWM-dimmed screens make the patch luminance oscillate frame to frame. Flags when
 * successive differences keep changing sign and are large relative to the mean.
 */
class FlickerDetector(
    private val window: Int = 12,
    private val threshold: Double = 0.06,
) {
    private val values = ArrayDeque<Double>()

    fun add(luminance: Double) {
        values.addLast(luminance)
        while (values.size > window) values.removeFirst()
    }

    fun isFlickering(): Boolean {
        if (values.size < window) return false
        val mean = values.average()
        if (mean <= 0) return false
        val diffs = values.zipWithNext { x, y -> y - x }
        val signFlips = diffs.zipWithNext { x, y -> x * y < 0 }.count { it }
        val energy = diffs.sumOf { abs(it) } / diffs.size / mean
        return signFlips >= (diffs.size - 1) * 2 / 3 && energy > threshold
    }
}
