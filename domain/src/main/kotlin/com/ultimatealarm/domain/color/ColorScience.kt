package com.ultimatealarm.domain.color

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cbrt
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/** 8-bit sRGB color. */
data class Rgb(
    val r: Int,
    val g: Int,
    val b: Int,
) {
    init {
        require(r in 0..255 && g in 0..255 && b in 0..255) { "RGB components must be 0..255" }
    }

    val hex: String get() = "#%02X%02X%02X".format(r, g, b)

    fun toArgb(): Int = (0xFF shl 24) or (r shl 16) or (g shl 8) or b

    companion object {
        fun fromArgb(argb: Int): Rgb = Rgb((argb shr 16) and 0xFF, (argb shr 8) and 0xFF, argb and 0xFF)

        fun parse(hex: String): Rgb {
            val h = hex.removePrefix("#")
            require(h.length == 6 && h.all { it.isDigit() || it.lowercaseChar() in 'a'..'f' }) { "Expected #RRGGBB: $hex" }
            return Rgb(h.substring(0, 2).toInt(16), h.substring(2, 4).toInt(16), h.substring(4, 6).toInt(16))
        }
    }
}

/** CIELAB color (D65 reference white). */
data class Lab(
    val l: Double,
    val a: Double,
    val b: Double,
) {
    val chroma: Double get() = hypot(a, b)
}

/** sRGB → CIE XYZ (D65) → CIELAB (R-303). */
object ColorConvert {
    private const val XN = 0.95047
    private const val YN = 1.00000
    private const val ZN = 1.08883
    private const val EPSILON = 216.0 / 24389.0
    private const val KAPPA = 24389.0 / 27.0

    /** sRGB gamma decoding (IEC 61966-2-1). */
    fun linearize(channel: Int): Double {
        val c = channel / 255.0
        return if (c <= 0.04045) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
    }

    /** Relative luminance Y in 0..1. */
    fun luminance(rgb: Rgb): Double = 0.2126729 * linearize(rgb.r) + 0.7151522 * linearize(rgb.g) + 0.0721750 * linearize(rgb.b)

    fun toLab(rgb: Rgb): Lab {
        val r = linearize(rgb.r)
        val g = linearize(rgb.g)
        val b = linearize(rgb.b)
        val x = 0.4124564 * r + 0.3575761 * g + 0.1804375 * b
        val y = 0.2126729 * r + 0.7151522 * g + 0.0721750 * b
        val z = 0.0193339 * r + 0.1191920 * g + 0.9503041 * b
        val fx = f(x / XN)
        val fy = f(y / YN)
        val fz = f(z / ZN)
        return Lab(116 * fy - 16, 500 * (fx - fy), 200 * (fy - fz))
    }

    private fun f(t: Double): Double = if (t > EPSILON) cbrt(t) else (KAPPA * t + 16) / 116
}

/**
 * CIEDE2000 color difference (Sharma, Wu & Dalal 2005) with kL = kC = kH = 1 (R-303, R-304).
 */
object DeltaE2000 {
    private val POW25_7 = 25.0.pow(7)

    fun between(
        lab1: Lab,
        lab2: Lab,
    ): Double {
        val c1 = lab1.chroma
        val c2 = lab2.chroma
        val cBar = (c1 + c2) / 2
        val cBar7 = cBar.pow(7)
        val g = 0.5 * (1 - sqrt(cBar7 / (cBar7 + POW25_7)))
        val a1p = (1 + g) * lab1.a
        val a2p = (1 + g) * lab2.a
        val c1p = hypot(a1p, lab1.b)
        val c2p = hypot(a2p, lab2.b)
        val h1p = hueDeg(lab1.b, a1p)
        val h2p = hueDeg(lab2.b, a2p)

        val dLp = lab2.l - lab1.l
        val dCp = c2p - c1p
        val dhp =
            when {
                c1p * c2p == 0.0 -> 0.0
                abs(h2p - h1p) <= 180 -> h2p - h1p
                h2p - h1p > 180 -> h2p - h1p - 360
                else -> h2p - h1p + 360
            }
        val dHp = 2 * sqrt(c1p * c2p) * sin(Math.toRadians(dhp / 2))

        val lBarP = (lab1.l + lab2.l) / 2
        val cBarP = (c1p + c2p) / 2
        val hBarP =
            when {
                c1p * c2p == 0.0 -> h1p + h2p
                abs(h1p - h2p) <= 180 -> (h1p + h2p) / 2
                h1p + h2p < 360 -> (h1p + h2p + 360) / 2
                else -> (h1p + h2p - 360) / 2
            }
        val t = 1 - 0.17 * cosDeg(hBarP - 30) + 0.24 * cosDeg(2 * hBarP) + 0.32 * cosDeg(3 * hBarP + 6) - 0.20 * cosDeg(4 * hBarP - 63)
        val dTheta = 30 * exp(-((hBarP - 275) / 25).pow(2))
        val cBarP7 = cBarP.pow(7)
        val rc = 2 * sqrt(cBarP7 / (cBarP7 + POW25_7))
        val lMinus50Sq = (lBarP - 50).pow(2)
        val sl = 1 + (0.015 * lMinus50Sq) / sqrt(20 + lMinus50Sq)
        val sc = 1 + 0.045 * cBarP
        val sh = 1 + 0.015 * cBarP * t
        val rt = -sin(Math.toRadians(2 * dTheta)) * rc
        val lTerm = dLp / sl
        val cTerm = dCp / sc
        val hTerm = dHp / sh
        return sqrt(lTerm * lTerm + cTerm * cTerm + hTerm * hTerm + rt * cTerm * hTerm)
    }

    fun between(
        rgb1: Rgb,
        rgb2: Rgb,
    ): Double = between(ColorConvert.toLab(rgb1), ColorConvert.toLab(rgb2))

    private fun hueDeg(
        b: Double,
        ap: Double,
    ): Double {
        if (b == 0.0 && ap == 0.0) return 0.0
        val h = Math.toDegrees(atan2(b, ap))
        return if (h < 0) h + 360 else h
    }

    private fun cosDeg(deg: Double): Double = cos(Math.toRadians(deg))
}

/**
 * Maps ΔE to a 0–100 match score (ADR-006): `100 − 2ΔE` up to ΔE 5, then `90·((40 − ΔE)/35)^1.2`, 0 from ΔE 40.
 */
object ColorScore {
    const val KNEE: Double = 5.0
    const val ZERO_AT: Double = 40.0
    private const val EXPONENT = 1.2

    fun percent(deltaE: Double): Double {
        require(deltaE >= 0 && !deltaE.isNaN()) { "ΔE must be non-negative" }
        return when {
            deltaE <= KNEE -> 100 - 2 * deltaE
            deltaE >= ZERO_AT -> 0.0
            else -> 90 * ((ZERO_AT - deltaE) / (ZERO_AT - KNEE)).pow(EXPONENT)
        }
    }

    /** Integer percentage shown in the UI (floor, so the display never overstates a match). */
    fun displayPercent(deltaE: Double): Int = percent(deltaE).toInt()

    fun passes(
        deltaE: Double,
        passPercent: Int,
    ): Boolean = percent(deltaE) >= passPercent
}
