package com.ultimatealarm.domain.color

import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import com.ultimatealarm.domain.testutil.property
import io.kotest.property.Arb
import io.kotest.property.arbitrary.int
import io.kotest.property.checkAll
import org.junit.Test

/** Sharma, Wu & Dalal (2005), "The CIEDE2000 color-difference formula", Table 1: all 34 pairs (R-304). */
class DeltaE2000Test {
    private val pairs =
        listOf(
            doubleArrayOf(50.0000, 2.6772, -79.7751, 50.0000, 0.0000, -82.7485, 2.0425),
            doubleArrayOf(50.0000, 3.1571, -77.2803, 50.0000, 0.0000, -82.7485, 2.8615),
            doubleArrayOf(50.0000, 2.8361, -74.0200, 50.0000, 0.0000, -82.7485, 3.4412),
            doubleArrayOf(50.0000, -1.3802, -84.2814, 50.0000, 0.0000, -82.7485, 1.0000),
            doubleArrayOf(50.0000, -1.1848, -84.8006, 50.0000, 0.0000, -82.7485, 1.0000),
            doubleArrayOf(50.0000, -0.9009, -85.5211, 50.0000, 0.0000, -82.7485, 1.0000),
            doubleArrayOf(50.0000, 0.0000, 0.0000, 50.0000, -1.0000, 2.0000, 2.3669),
            doubleArrayOf(50.0000, -1.0000, 2.0000, 50.0000, 0.0000, 0.0000, 2.3669),
            doubleArrayOf(50.0000, 2.4900, -0.0010, 50.0000, -2.4900, 0.0009, 7.1792),
            doubleArrayOf(50.0000, 2.4900, -0.0010, 50.0000, -2.4900, 0.0010, 7.1792),
            doubleArrayOf(50.0000, 2.4900, -0.0010, 50.0000, -2.4900, 0.0011, 7.2195),
            doubleArrayOf(50.0000, 2.4900, -0.0010, 50.0000, -2.4900, 0.0012, 7.2195),
            doubleArrayOf(50.0000, -0.0010, 2.4900, 50.0000, 0.0009, -2.4900, 4.8045),
            doubleArrayOf(50.0000, -0.0010, 2.4900, 50.0000, 0.0010, -2.4900, 4.8045),
            doubleArrayOf(50.0000, -0.0010, 2.4900, 50.0000, 0.0011, -2.4900, 4.7461),
            doubleArrayOf(50.0000, 2.5000, 0.0000, 50.0000, 0.0000, -2.5000, 4.3065),
            doubleArrayOf(50.0000, 2.5000, 0.0000, 73.0000, 25.0000, -18.0000, 27.1492),
            doubleArrayOf(50.0000, 2.5000, 0.0000, 61.0000, -5.0000, 29.0000, 22.8977),
            doubleArrayOf(50.0000, 2.5000, 0.0000, 56.0000, -27.0000, -3.0000, 31.9030),
            doubleArrayOf(50.0000, 2.5000, 0.0000, 58.0000, 24.0000, 15.0000, 19.4535),
            doubleArrayOf(50.0000, 2.5000, 0.0000, 50.0000, 3.1736, 0.5854, 1.0000),
            doubleArrayOf(50.0000, 2.5000, 0.0000, 50.0000, 3.2972, 0.0000, 1.0000),
            doubleArrayOf(50.0000, 2.5000, 0.0000, 50.0000, 1.8634, 0.5757, 1.0000),
            doubleArrayOf(50.0000, 2.5000, 0.0000, 50.0000, 3.2592, 0.3350, 1.0000),
            doubleArrayOf(60.2574, -34.0099, 36.2677, 60.4626, -34.1751, 39.4387, 1.2644),
            doubleArrayOf(63.0109, -31.0961, -5.8663, 62.8187, -29.7946, -4.0864, 1.2630),
            doubleArrayOf(61.2901, 3.7196, -5.3901, 61.4292, 2.2480, -4.9620, 1.8731),
            doubleArrayOf(35.0831, -44.1164, 3.7933, 35.0232, -40.0716, 1.5901, 1.8645),
            doubleArrayOf(22.7233, 20.0904, -46.6940, 23.0331, 14.9730, -42.5619, 2.0373),
            doubleArrayOf(36.4612, 47.8580, 18.3852, 36.2715, 50.5065, 21.2231, 1.4146),
            doubleArrayOf(90.8027, -2.0831, 1.4410, 91.1528, -1.6435, 0.0447, 1.4441),
            doubleArrayOf(90.9257, -0.5406, -0.9208, 88.6381, -0.8985, -0.7239, 1.5381),
            doubleArrayOf(6.7747, -0.2908, -2.4247, 5.8714, -0.0985, -2.2286, 0.6377),
            doubleArrayOf(2.0776, 0.0795, -1.1350, 0.9033, -0.0636, -0.5514, 0.9082),
        )

    @Test
    fun sharmaReferencePairs() {
        assertThat(pairs).hasSize(34)
        pairs.forEachIndexed { i, p ->
            val lab1 = Lab(p[0], p[1], p[2])
            val lab2 = Lab(p[3], p[4], p[5])
            val d = DeltaE2000.between(lab1, lab2)
            assertWithMessage("pair ${i + 1}").that(Math.round(d * 10_000) / 10_000.0).isWithin(1e-9).of(p[6])
            // Symmetric.
            assertThat(DeltaE2000.between(lab2, lab1)).isWithin(1e-9).of(d)
        }
    }

    @Test
    fun identityAndSymmetryOnRgb() =
        property {
            checkAll(Arb.int(0, 0xFFFFFF), Arb.int(0, 0xFFFFFF)) { x, y ->
                val a = Rgb.fromArgb(x)
                val b = Rgb.fromArgb(y)
                assertThat(DeltaE2000.between(a, a)).isWithin(1e-9).of(0.0)
                val d = DeltaE2000.between(a, b)
                assertThat(d).isAtLeast(0.0)
                assertThat(DeltaE2000.between(b, a)).isWithin(1e-9).of(d)
            }
        }

    @Test
    fun labOfKnownColors() {
        val white = ColorConvert.toLab(Rgb(255, 255, 255))
        assertThat(white.l).isWithin(0.01).of(100.0)
        assertThat(white.a).isWithin(0.01).of(0.0)
        assertThat(white.b).isWithin(0.01).of(0.0)
        val black = ColorConvert.toLab(Rgb(0, 0, 0))
        assertThat(black.l).isWithin(1e-9).of(0.0)
        val red = ColorConvert.toLab(Rgb(255, 0, 0))
        assertThat(red.l).isWithin(0.05).of(53.24)
        assertThat(red.a).isWithin(0.05).of(80.09)
        assertThat(red.b).isWithin(0.05).of(67.20)
        val darkGrey = ColorConvert.toLab(Rgb(5, 5, 5)) // linear segment of both curves
        assertThat(darkGrey.l).isWithin(0.05).of(1.37)
    }

    @Test
    fun hexRoundTrip() {
        val c = Rgb.parse("#3a7bd5")
        assertThat(c).isEqualTo(Rgb(0x3A, 0x7B, 0xD5))
        assertThat(c.hex).isEqualTo("#3A7BD5")
        assertThat(Rgb.fromArgb(c.toArgb())).isEqualTo(c)
    }

    @Test(expected = IllegalArgumentException::class)
    fun badHex() {
        Rgb.parse("#12345G")
    }

    @Test(expected = IllegalArgumentException::class)
    fun badComponent() {
        Rgb(256, 0, 0)
    }
}
