package com.ultimatealarm.domain.wake

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class SunriseTest {
    @Test
    fun endpoints() {
        assertThat(Sunrise.colorAt(0f)).isEqualTo(0xFF1A0000.toInt())
        assertThat(Sunrise.colorAt(1f)).isEqualTo(0xFFFFF1DC.toInt())
        assertThat(Sunrise.colorAt(-1f)).isEqualTo(Sunrise.colorAt(0f))
        assertThat(Sunrise.colorAt(2f)).isEqualTo(Sunrise.colorAt(1f))
    }

    @Test
    fun getsBrighterMonotonically() {
        var lastLum = -1.0
        var lastBright = -1f
        for (i in 0..100) {
            val c = Sunrise.colorAt(i / 100f)
            val lum = 0.2126 * ((c shr 16) and 0xFF) + 0.7152 * ((c shr 8) and 0xFF) + 0.0722 * (c and 0xFF)
            assertThat(lum).isAtLeast(lastLum - 1.0)
            lastLum = lum
            val b = Sunrise.brightnessAt(i / 100f)
            assertThat(b).isAtLeast(lastBright)
            lastBright = b
        }
        assertThat(Sunrise.brightnessAt(0f)).isEqualTo(Sunrise.MIN_BRIGHTNESS)
        assertThat(Sunrise.brightnessAt(1f)).isEqualTo(1f)
    }

    @Test
    fun warmHue() {
        for (i in 0..10) {
            val c = Sunrise.colorAt(i / 10f)
            assertThat((c shr 16) and 0xFF).isAtLeast(c and 0xFF) // red >= blue: always warm
        }
    }
}
