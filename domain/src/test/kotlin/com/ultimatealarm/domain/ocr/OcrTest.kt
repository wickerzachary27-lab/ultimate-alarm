package com.ultimatealarm.domain.ocr

import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import com.ultimatealarm.domain.challenge.Difficulty
import com.ultimatealarm.domain.challenge.DifficultyPresets
import org.junit.Test
import kotlin.random.Random

class OcrTest {
    @Test
    fun normalization() {
        assertThat(TextNormalizer.normalize("  Ｈｅｌｌｏ,\tWORLD!!  ﬁne\n")).isEqualTo("hello world fine")
        assertThat(TextNormalizer.words("Café — 2 × Latte")).containsExactly("café", "2", "latte").inOrder()
        assertThat(TextNormalizer.words("…")).isEmpty()
    }

    @Test
    fun levenshtein() {
        assertThat(Similarity.distance("kitten", "sitting")).isEqualTo(3)
        assertThat(Similarity.distance("", "abc")).isEqualTo(3)
        assertThat(Similarity.distance("abc", "")).isEqualTo(3)
        assertThat(Similarity.distance("same", "same")).isEqualTo(0)
        assertThat(Similarity.of("", "")).isEqualTo(1.0)
        assertThat(Similarity.of("abcd", "abcx")).isEqualTo(0.75)
    }

    @Test
    fun registeredTextFoundAmongOtherPrint() {
        val registered = "Organic Whole Milk"
        val seen = "BEST BEFORE 12/03  organic wh0le milk  1 L  Pasteurised"
        val sim = RegisteredTextMatcher.bestSimilarity(registered, seen)
        assertThat(sim).isAtLeast(DifficultyPresets.ocr(Difficulty.HARD).similarity)
        assertThat(RegisteredTextMatcher.bestSimilarity(registered, "orange juice no pulp")).isLessThan(0.6)
        assertThat(RegisteredTextMatcher.bestSimilarity("", "anything")).isEqualTo(0.0)
        assertThat(RegisteredTextMatcher.bestSimilarity("milk", "")).isEqualTo(0.0)
        assertThat(RegisteredTextMatcher.bestSimilarity("milk", "MILK")).isEqualTo(1.0)
    }

    @Test
    fun stabilityNeedsThreeConsecutiveFrames() {
        val t = StabilityTracker(3)
        assertThat(t.update("book")).isNull()
        assertThat(t.update("book")).isNull()
        assertThat(t.progress).isWithin(1e-9).of(2.0 / 3)
        assertThat(t.update(null)).isNull()
        assertThat(t.progress).isEqualTo(0.0)
        t.update("book")
        t.update("cook")
        assertThat(t.update("cook")).isNull()
        assertThat(t.update("cook")).isEqualTo("cook")
        assertThat(t.update("cook")).isEqualTo("cook")
        assertThat(t.progress).isEqualTo(1.0)
    }

    @Test
    fun codeMatching() {
        assertThat(CodeMatcher.matches("4006381333931", 32, "4006381333931", 32)).isTrue()
        assertThat(CodeMatcher.matches("4006381333931", 32, "4006381333931", 64)).isFalse()
        assertThat(CodeMatcher.matches("4006381333931", 32, "4006381333932", 32)).isFalse()
        assertThat(CodeMatcher.matches("x", 1, null, 1)).isFalse()
    }

    @Test
    fun rules() {
        assertThat(WordRule.StartsWith('K').matches("kettle")).isTrue()
        assertThat(WordRule.StartsWith('K').matches("k")).isFalse()
        assertThat(WordRule.StartsWith('K').matches("milk")).isFalse()
        assertThat(WordRule.EndsWith('s').matches("books")).isTrue()
        assertThat(WordRule.EndsWith('s').matches("12s")).isFalse()
        assertThat(WordRule.MinLength(8).matches("toothbrush")).isTrue()
        assertThat(WordRule.MinLength(8).matches("12345678")).isFalse()
        assertThat(WordRule.ContainsDigit(7).matches("1975")).isTrue()
        assertThat(WordRule.ContainsDigit(7).matches("1985")).isFalse()
        assertThat(WordRule.DoubleLetters.matches("coffee")).isTrue()
        assertThat(WordRule.DoubleLetters.matches("tea")).isFalse()
        val combo = WordRule.All(listOf(WordRule.StartsWith('t'), WordRule.MinLength(7)))
        assertThat(combo.matches("toothpaste")).isTrue()
        assertThat(combo.matches("tea")).isFalse()
        assertThat(combo.describe()).isEqualTo("Find a word starting with “T” and with at least 7 letters")
        listOf(
            WordRule.StartsWith('a'),
            WordRule.EndsWith('E'),
            WordRule.MinLength(5),
            WordRule.ContainsDigit(3),
            WordRule.DoubleLetters,
        ).forEach { assertThat(it.describe()).startsWith("Find a") }
    }

    @Test
    fun generatedRulesAreFindableInEverydayText() {
        // Typical kitchen/bathroom print; every generated rule must be satisfiable by some text like this.
        val corpus =
            "Toothpaste fresh mint 75 ml. Coffee beans, dark roast 1000 g. Breakfast cereal with honey. " +
                "Washing liquid; keep away from children. Best before 2029. Organic tomatoes. Shampoo for dry hair. " +
                "Ingredients: water, sugar, wheat flour, yeast, salt. Recycle this bottle. Imported by Gardens Ltd. " +
                "lemon apple banana dish wipes paper bread juice nutrition energy protein 3 4 6 8 9 2"
        val random = Random(7)
        Difficulty.entries.forEach { d ->
            repeat(200) {
                val rule = WordHunt.rule(d, random)
                assertWithMessage(rule.describe()).that(WordHunt.findMatch(rule, corpus, emptyList())).isNotNull()
            }
        }
    }

    @Test
    fun ownUiTextIsIgnored() {
        val rule = WordRule.StartsWith('w')
        val ui = listOf(rule.describe(), "Give up? Emergency escape")
        // The camera sees the phone's own screen: "Find a word starting with W".
        assertThat(WordHunt.findMatch(rule, "Find a word starting with “W”", ui)).isNull()
        assertThat(WordHunt.findMatch(rule, "Find a word starting with W — Washing powder", ui)).isEqualTo("washing")
    }
}
