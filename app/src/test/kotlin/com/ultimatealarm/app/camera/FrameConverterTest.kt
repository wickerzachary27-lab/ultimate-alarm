package com.ultimatealarm.app.camera

import com.google.common.truth.Truth.assertThat
import com.ultimatealarm.domain.color.Rgb
import org.junit.Test
import java.nio.ByteBuffer

class FrameConverterTest {
    @Test
    fun honoursRowStridePaddingAndIgnoresAlpha() {
        val w = 3
        val h = 2
        val stride = 16 // 12 bytes of pixels + 4 padding bytes per row
        val buf = ByteBuffer.allocate(stride * h)

        fun put(
            x: Int,
            y: Int,
            r: Int,
            g: Int,
            b: Int,
        ) {
            val i = y * stride + x * 4
            buf
                .put(i, r.toByte())
                .put(i + 1, g.toByte())
                .put(i + 2, b.toByte())
                .put(i + 3, 7)
        }
        put(0, 0, 255, 0, 0)
        put(2, 0, 0, 0, 255)
        put(1, 1, 200, 150, 100)
        for (i in 12 until 16) buf.put(i, 0x55)
        val frame = FrameConverter.fromRgba(buf, w, h, stride)
        assertThat(Rgb.fromArgb(frame.pixel(0, 0))).isEqualTo(Rgb(255, 0, 0))
        assertThat(Rgb.fromArgb(frame.pixel(2, 0))).isEqualTo(Rgb(0, 0, 255))
        assertThat(Rgb.fromArgb(frame.pixel(1, 1))).isEqualTo(Rgb(200, 150, 100))
        assertThat(Rgb.fromArgb(frame.pixel(0, 1))).isEqualTo(Rgb(0, 0, 0))
        assertThat(frame.pixel(0, 0) ushr 24).isEqualTo(0xFF)
    }

    @Test
    fun reusesBufferOfMatchingSize() {
        val reuse = IntArray(4)
        val frame = FrameConverter.fromRgba(ByteBuffer.allocate(16), 2, 2, 8, reuse = reuse)
        assertThat(frame.argb).isSameInstanceAs(reuse)
        assertThat(FrameConverter.fromRgba(ByteBuffer.allocate(16), 2, 2, 8, reuse = IntArray(3)).argb).hasLength(4)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsShortStride() {
        FrameConverter.fromRgba(ByteBuffer.allocate(16), 2, 2, 4)
    }
}
