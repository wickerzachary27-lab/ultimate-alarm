package com.ultimatealarm.domain.ocr

import com.ultimatealarm.domain.challenge.Difficulty
import kotlin.random.Random

/** A word-hunt rule (R-321). [describe] is the text shown to the user; [matches] takes a normalised word. */
sealed interface WordRule {
    fun matches(word: String): Boolean

    fun describe(): String

    data class StartsWith(
        val letter: Char,
    ) : WordRule {
        override fun matches(word: String) = word.length >= MIN_WORD && word.first() == letter.lowercaseChar() && word.any { it.isLetter() }

        override fun describe() = "Find a word starting with “${letter.uppercaseChar()}”"
    }

    data class EndsWith(
        val letter: Char,
    ) : WordRule {
        override fun matches(word: String) = word.length >= MIN_WORD && word.last() == letter.lowercaseChar() && word.all { it.isLetter() }

        override fun describe() = "Find a word ending in “${letter.lowercaseChar()}”"
    }

    data class MinLength(
        val length: Int,
    ) : WordRule {
        override fun matches(word: String) = word.length >= length && word.all { it.isLetter() }

        override fun describe() = "Find a word with at least $length letters"
    }

    data class ContainsDigit(
        val digit: Int,
    ) : WordRule {
        override fun matches(word: String) = word.contains(('0' + digit))

        override fun describe() = "Find a number containing the digit $digit"
    }

    data object DoubleLetters : WordRule {
        override fun matches(word: String) = word.all { it.isLetter() } && word.zipWithNext().any { (a, b) -> a == b }

        override fun describe() = "Find a word with a double letter (like “book”)"
    }

    data class All(
        val rules: List<WordRule>,
    ) : WordRule {
        override fun matches(word: String) = rules.all { it.matches(word) }

        override fun describe() =
            rules.first().describe() + rules.drop(1).joinToString("") { " and " + it.describe().removePrefix("Find a word ") }
    }

    companion object {
        const val MIN_WORD: Int = 2
    }
}

/** Generates findable rules per difficulty and finds matching words in recognised text (R-321, R-324). */
object WordHunt {
    /** Letters that start many common printed words. */
    private const val COMMON_STARTS = "abcdefghilmnoprstw"
    private const val COMMON_ENDS = "estdnry"

    /** Letters that start many *long* printed words (contains, product, recycle, storage, temperature). */
    private const val LONG_STARTS = "cprst"

    fun rule(
        difficulty: Difficulty,
        random: Random = Random.Default,
    ): WordRule {
        fun start() = WordRule.StartsWith(COMMON_STARTS.random(random))

        fun longStart() = WordRule.StartsWith(LONG_STARTS.random(random))
        return when (difficulty) {
            Difficulty.EASY ->
                listOf(start(), WordRule.MinLength(5), WordRule.ContainsDigit(random.nextInt(1, 10))).random(random)
            Difficulty.NORMAL ->
                listOf(
                    WordRule.MinLength(7),
                    WordRule.EndsWith(COMMON_ENDS.random(random)),
                    WordRule.All(listOf(longStart(), WordRule.MinLength(5))),
                ).random(random)
            Difficulty.HARD ->
                listOf(
                    WordRule.MinLength(9),
                    WordRule.DoubleLetters,
                    WordRule.All(listOf(longStart(), WordRule.MinLength(7))),
                ).random(random)
        }
    }

    /**
     * First recognised word that satisfies [rule], ignoring words from the app's own screen ([ownUi]) so that
     * pointing the camera at the rule itself does not count.
     */
    fun findMatch(
        rule: WordRule,
        recognized: String,
        ownUi: Collection<String>,
    ): String? {
        val excluded = ownUi.flatMap { TextNormalizer.words(it) }.toSet()
        return TextNormalizer.words(recognized).firstOrNull { it !in excluded && rule.matches(it) }
    }
}
