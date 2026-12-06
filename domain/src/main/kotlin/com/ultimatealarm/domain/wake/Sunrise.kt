package com.ultimatealarm.domain.wake

/**
 * Sunrise screen colors (R-402): deep red → orange → warm white as progress goes 0 → 1, with
 * screen brightness rising from [MIN_BRIGHTNESS] to 1.
 */
object Sunrise {
    const val MIN_BRIGHTNESS: Float = 0.01f

    private val stops =
        listOf(
            0.0f to 0x1A0000,
            0.3f to 0x7A1A00,
            0.6f to 0xE0701A,
            0.85f to 0xFFC27A,
            1.0f to 0xFFF1DC,
        )

    /** ARGB color (opaque) at [progress] in 0..1. */
    fun colorAt(progress: Float): Int {
        val p = progress.coerceIn(0f, 1f)
        val upper = stops.indexOfFirst { it.first >= p }.coerceAtLeast(1)
        val (p0, c0) = stops[upper - 1]
        val (p1, c1) = stops[upper]
        val t = if (p1 == p0) 0f else (p - p0) / (p1 - p0)

        fun ch(
            c: Int,
            shift: Int,
        ) = (c shr shift) and 0xFF

        fun mix(shift: Int) = (ch(c0, shift) + (ch(c1, shift) - ch(c0, shift)) * t).toInt().coerceIn(0, 255)
        return (0xFF shl 24) or (mix(16) shl 16) or (mix(8) shl 8) or mix(0)
    }

    /** Window brightness at [progress]; eased so the start stays dim. */
    fun brightnessAt(progress: Float): Float {
        val p = progress.coerceIn(0f, 1f)
        return (MIN_BRIGHTNESS + (1f - MIN_BRIGHTNESS) * p * p).coerceIn(MIN_BRIGHTNESS, 1f)
    }
}
