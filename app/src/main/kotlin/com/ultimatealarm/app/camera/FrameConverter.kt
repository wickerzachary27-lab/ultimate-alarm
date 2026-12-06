package com.ultimatealarm.app.camera

import com.ultimatealarm.domain.color.Frame
import java.nio.ByteBuffer

/**
 * Converts an RGBA_8888 plane into a domain [Frame]. Pure and JVM-testable. The result lives only in memory and
 * is dropped after analysis; frames are never written anywhere (R-005).
 */
object FrameConverter {
    private const val BYTES_PER_PIXEL = 4

    fun fromRgba(
        buffer: ByteBuffer,
        width: Int,
        height: Int,
        rowStride: Int,
        pixelStride: Int = BYTES_PER_PIXEL,
        reuse: IntArray? = null,
    ): Frame {
        require(rowStride >= width * pixelStride) { "rowStride too small" }
        val out = reuse?.takeIf { it.size == width * height } ?: IntArray(width * height)
        val base = buffer.position()
        for (y in 0 until height) {
            val row = base + y * rowStride
            for (x in 0 until width) {
                val i = row + x * pixelStride
                val r = buffer.get(i).toInt() and 0xFF
                val g = buffer.get(i + 1).toInt() and 0xFF
                val b = buffer.get(i + 2).toInt() and 0xFF
                out[y * width + x] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
            }
        }
        return Frame(width, height, out)
    }
}
