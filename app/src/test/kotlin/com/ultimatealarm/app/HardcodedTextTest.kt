package com.ultimatealarm.app

import com.google.common.truth.Truth.assertWithMessage
import org.junit.Test
import java.io.File

/**
 * Localization ratchet (docs/STRINGS.md): UI text written inline in Kotlin may only shrink. New screen text goes to
 * res/values/strings.xml; when inline text moves there, lower [BUDGET] to the new count.
 */
class HardcodedTextTest {
    @Test
    fun inlineUiTextDoesNotGrow() {
        val counts =
            File("src/main/kotlin")
                .walk()
                .filter { it.extension == "kt" }
                .associate { it.path to INLINE_TEXT.findAll(it.readText()).count() }
                .filterValues { it > 0 }
        assertWithMessage("inline UI text per file: $counts; put new text in strings.xml (docs/STRINGS.md)")
            .that(counts.values.sum())
            .isAtMost(BUDGET)
    }

    private companion object {
        const val BUDGET = 95

        /** A string literal with a letter, passed as Compose text, a label, a title or a content description. */
        val INLINE_TEXT = Regex("""\b(?:Text|text|label|contentDescription|title)\s*[(=]\s*"(?:[^"\\$]|\\.)*[A-Za-z]""")
    }
}
