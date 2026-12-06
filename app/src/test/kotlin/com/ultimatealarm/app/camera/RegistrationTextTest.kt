package com.ultimatealarm.app.camera

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class RegistrationTextTest {
    private fun box(
        text: String,
        x: Float,
        y: Float,
        w: Float = 80f,
        h: Float = 30f,
    ) = TextBox(text, x, y, x + w, y + h)

    @Test
    fun takesCentralWordsInReadingOrder() {
        // 720×1280 frame; label in the middle on two lines, other print near the edges.
        val boxes =
            listOf(
                box("Whole", 330f, 650f),
                box("Organic", 230f, 610f),
                box("Milk", 420f, 650f),
                box("BEST", 20f, 40f),
                box("BEFORE", 120f, 40f),
                box("1L", 600f, 1200f),
                box("—", 340f, 700f),
            )
        assertThat(RegistrationText.fromBoxes(boxes, 720, 1280)).isEqualTo("Organic Whole Milk")
    }

    @Test
    fun capsWordCountKeepingTheNearest() {
        val boxes = (0 until 10).map { i -> box("w$i", 350f + (i - 5) * 30f, 625f, w = 20f) }
        val picked = RegistrationText.fromBoxes(boxes, 720, 1280, maxWords = 3)!!.split(" ")
        assertThat(picked).containsExactly("w4", "w5", "w6").inOrder()
    }

    @Test
    fun nothingCentral() {
        assertThat(RegistrationText.fromBoxes(listOf(box("edge", 0f, 0f)), 720, 1280)).isNull()
        assertThat(RegistrationText.fromBoxes(emptyList(), 0, 0)).isNull()
    }

    @Test
    fun tooLittleTextIsNotRegistered() {
        // Regression: a stray "A" or "1L" registered, and any frame with that glyph passed at ring time.
        assertThat(RegistrationText.fromBoxes(listOf(box("A", 340f, 625f)), 720, 1280)).isNull()
        assertThat(RegistrationText.fromBoxes(listOf(box("1L", 340f, 625f), box("-", 380f, 625f)), 720, 1280)).isNull()
        assertThat(RegistrationText.fromBoxes(listOf(box("MILK", 340f, 625f)), 720, 1280)).isEqualTo("MILK")
    }
}
