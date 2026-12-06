package com.ultimatealarm.domain.color

/** Synthetic frames for tests; stand-ins for camera fixture images. */
object Frames {
    fun solid(
        rgb: Rgb,
        w: Int = 64,
        h: Int = 48,
    ): Frame = Frame(w, h, IntArray(w * h) { rgb.toArgb() })

    fun of(
        w: Int,
        h: Int,
        color: (x: Int, y: Int) -> Rgb,
    ): Frame = Frame(w, h, IntArray(w * h) { color(it % w, it / w).toArgb() })
}
