package com.ultimatealarm.app.camera

import kotlin.math.abs

/**
 * Picks the text to register at setup (R-320): the words the user is aiming at, i.e. whose box centres lie in the
 * middle of the frame, in reading order, capped at [maxWords] so the ring-time match is robust.
 */
object RegistrationText {
    const val MAX_WORDS: Int = 6

    /** Fewer letters/digits than this would match too much at ring time. */
    const val MIN_CHARS: Int = 4
    private const val CENTRAL = 0.25f

    fun fromBoxes(
        boxes: List<TextBox>,
        imageWidth: Int,
        imageHeight: Int,
        maxWords: Int = MAX_WORDS,
    ): String? {
        if (imageWidth <= 0 || imageHeight <= 0) return null
        val cx = imageWidth / 2f
        val cy = imageHeight / 2f
        val central =
            boxes.filter {
                val bx = (it.left + it.right) / 2
                val by = (it.top + it.bottom) / 2
                abs(bx - cx) <= imageWidth * CENTRAL && abs(by - cy) <= imageHeight * CENTRAL && it.text.any(Char::isLetterOrDigit)
            }
        if (central.isEmpty()) return null
        // Nearest words to the centre, then restored to reading order (line by line, left to right).
        val lineHeight =
            central
                .map { it.bottom - it.top }
                .average()
                .toFloat()
                .coerceAtLeast(1f)
        val picked =
            central
                .sortedBy {
                    val dx = (it.left + it.right) / 2 - cx
                    val dy = (it.top + it.bottom) / 2 - cy
                    dx * dx + dy * dy
                }.take(maxWords)
                .sortedWith(compareBy<TextBox> { ((it.top + it.bottom) / 2 / lineHeight).toInt() }.thenBy { it.left })
                .joinToString(" ") { it.text }
        return picked.takeIf { text -> text.count(Char::isLetterOrDigit) >= MIN_CHARS }
    }
}
