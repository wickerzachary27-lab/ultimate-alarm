package com.ultimatealarm.domain.challenge

import kotlin.random.Random

/** Built-in motivational sentences for Type-a-phrase (R-361). Plain ASCII so every keyboard can type them. */
object Phrases {
    val all: List<String> =
        listOf(
            "Today is a good day to start",
            "I am awake and ready",
            "Small steps every morning add up",
            "The bed will still be here tonight",
            "Coffee first, then conquer the world",
            "Get up, stretch, and breathe deeply",
            "Every sunrise is a fresh start",
            "I choose to rise and shine",
            "My future self will thank me for getting up now",
            "Discipline is choosing what I want most over what I want now",
            "The best way to predict the future is to get out of bed and create it",
            "Winners wake up early and make every single minute of the morning count",
            "Motivation gets me started but habit is what keeps me going every day",
            "Success is the sum of small efforts repeated day in and day out without fail",
        )

    fun wordCount(phrase: String): Int = phrase.split(' ').count { it.isNotBlank() }

    /** The longest phrases allowed for [maxWords], falling back to all if none fit. */
    fun forMaxWords(maxWords: Int): List<String> = all.filter { wordCount(it) <= maxWords }.ifEmpty { all }

    /** Picks a phrase, preferring the longer ones within the limit so Hard is actually harder. */
    fun pick(
        params: PhraseParams,
        random: Random,
    ): String {
        val fitting = forMaxWords(params.maxWords)
        val longest = fitting.maxOf { wordCount(it) }
        val minWords = (longest - LENGTH_SPREAD).coerceAtLeast(1)
        return fitting.filter { wordCount(it) >= minWords }.random(random)
    }

    private const val LENGTH_SPREAD = 3
}

/**
 * Type-a-phrase (R-361): type the shown sentence exactly. Case-sensitive on Hard. Whitespace runs are
 * collapsed and the ends trimmed, so a double space from the keyboard does not fail. A mismatch is a failed
 * attempt with a hint at the first wrong character; the phrase stays the same (R-204).
 */
class PhraseChallenge(
    private val params: PhraseParams,
    random: Random = Random.Default,
) {
    val phrase: String = Phrases.pick(params, random)

    var state: ChallengeState = ChallengeState(message = "Type the sentence exactly")
        private set

    /** Live progress: how much of the phrase is typed correctly from the start. */
    fun correctPrefix(input: String): Int {
        val a = normalize(input, trimEnd = false)
        val b = normalize(phrase, trimEnd = false)
        var i = 0
        while (i < a.length && i < b.length && same(a[i], b[i])) i++
        return i
    }

    fun progressFor(input: String): Float = correctPrefix(input).toFloat() / normalize(phrase).length

    fun submit(input: String): ChallengeState {
        if (state.isDone) return state
        val typed = normalize(input)
        val target = normalize(phrase)
        state =
            if (typed.length == target.length && typed.indices.all { same(typed[it], target[it]) }) {
                state.succeeded("Good morning!")
            } else {
                val at = correctPrefix(input)
                state.failed(if (typed.isEmpty()) "Type the sentence" else "Mismatch at character ${at + 1}")
            }
        return state
    }

    /**
     * Paste is not allowed (R-361). The UI reports each edit; a single edit that inserts more than
     * [MAX_INSERT] characters is treated as a paste and rejected.
     */
    fun acceptEdit(
        old: String,
        new: String,
    ): Boolean = new.length - old.length <= MAX_INSERT

    private fun same(
        a: Char,
        b: Char,
    ): Boolean = if (params.caseSensitive) a == b else a.equals(b, ignoreCase = true)

    private fun normalize(
        s: String,
        trimEnd: Boolean = true,
    ): String {
        val collapsed = s.replace(WHITESPACE, " ").trimStart()
        return if (trimEnd) collapsed.trimEnd() else collapsed
    }

    companion object {
        /** Autocorrect may replace a whole word at once; anything longer is a paste. */
        const val MAX_INSERT: Int = 12
        private val WHITESPACE = Regex("\\s+")
    }
}
