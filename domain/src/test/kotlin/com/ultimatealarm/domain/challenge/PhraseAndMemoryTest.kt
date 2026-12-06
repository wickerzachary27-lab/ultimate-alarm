package com.ultimatealarm.domain.challenge

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import kotlin.random.Random

class PhraseAndMemoryTest {
    @Test
    fun phraseLengthGrowsWithDifficulty() {
        Difficulty.entries.forEach { d ->
            val p = DifficultyPresets.phrase(d)
            repeat(50) { seed -> assertThat(Phrases.wordCount(Phrases.pick(p, Random(seed)))).isAtMost(p.maxWords) }
        }
        val easy = (0 until 50).map { Phrases.wordCount(Phrases.pick(DifficultyPresets.phrase(Difficulty.EASY), Random(it))) }
        val hard = (0 until 50).map { Phrases.wordCount(Phrases.pick(DifficultyPresets.phrase(Difficulty.HARD), Random(it))) }
        assertThat(hard.average()).isGreaterThan(easy.average() + 4)
        assertThat(Phrases.forMaxWords(1)).isEqualTo(Phrases.all)
    }

    @Test
    fun phraseCaseInsensitiveOnNormalAndToleratesSpaces() {
        val c = PhraseChallenge(DifficultyPresets.phrase(Difficulty.NORMAL), Random(1))
        val typed = "  " + c.phrase.uppercase().replace(" ", "   ") + " "
        assertThat(c.submit(typed).isDone).isTrue()
        assertThat(c.submit("again").isDone).isTrue() // done is sticky
    }

    @Test
    fun phraseCaseSensitiveOnHard() {
        val c = PhraseChallenge(DifficultyPresets.phrase(Difficulty.HARD), Random(2))
        val s = c.submit(c.phrase.lowercase())
        assertThat(s.isDone).isFalse()
        assertThat(s.message).isEqualTo("Mismatch at character 1")
        assertThat(c.submit(c.phrase).isDone).isTrue()
        assertThat(c.state.failures).isEqualTo(1)
    }

    @Test
    fun phraseProgressAndErrors() {
        val c = PhraseChallenge(DifficultyPresets.phrase(Difficulty.EASY), Random(3))
        assertThat(c.progressFor("")).isEqualTo(0f)
        assertThat(c.progressFor(c.phrase)).isEqualTo(1f)
        assertThat(c.correctPrefix(c.phrase.take(5) + "#")).isEqualTo(5)
        assertThat(c.submit("").message).isEqualTo("Type the sentence")
        assertThat(c.submit(c.phrase.dropLast(1)).isDone).isFalse()
        assertThat(c.state.failures).isEqualTo(2)
    }

    @Test
    fun pasteIsRejected() {
        val c = PhraseChallenge(DifficultyPresets.phrase(Difficulty.EASY), Random(4))
        assertThat(c.acceptEdit("", "a")).isTrue()
        assertThat(c.acceptEdit("I am", "I amazing")).isTrue()
        assertThat(c.acceptEdit("", c.phrase)).isFalse()
    }

    @Test
    fun memoryLengthsPerDifficulty() {
        mapOf(Difficulty.EASY to 4, Difficulty.NORMAL to 6, Difficulty.HARD to 8).forEach { (d, n) ->
            val m = MemoryChallenge(DifficultyPresets.memory(d), Random(5))
            assertThat(m.sequence).hasSize(n)
            assertThat(m.tiles).isEqualTo(9)
            assertThat(m.sequence.zipWithNext().none { (a, b) -> a == b }).isTrue()
        }
    }

    @Test
    fun memoryCorrectSequenceSucceeds() {
        val m = MemoryChallenge(DifficultyPresets.memory(Difficulty.NORMAL), Random(6))
        assertThat(m.tap(m.sequence[0]).isDone).isFalse() // ignored while showing
        assertThat(m.entered).isEqualTo(0)
        m.shown()
        assertThat(m.phase).isEqualTo(MemoryChallenge.Phase.INPUT)
        m.sequence.dropLast(1).forEach { assertThat(m.tap(it).isDone).isFalse() }
        assertThat(m.state.progress).isGreaterThan(0.8f)
        assertThat(m.tap(m.sequence.last()).isDone).isTrue()
        assertThat(m.phase).isEqualTo(MemoryChallenge.Phase.DONE)
    }

    @Test
    fun memoryMistakeRestartsWithNewSequence() {
        val m = MemoryChallenge(DifficultyPresets.memory(Difficulty.HARD), Random(7))
        val first = m.sequence
        m.shown()
        m.tap(first[0])
        val wrong = (0 until m.tiles).first { it != first[1] }
        val s = m.tap(wrong)
        assertThat(s.isDone).isFalse()
        assertThat(s.failures).isEqualTo(1)
        assertThat(m.phase).isEqualTo(MemoryChallenge.Phase.SHOWING)
        assertThat(m.entered).isEqualTo(0)
        assertThat(m.sequence).isNotEqualTo(first)
    }

    @Test
    fun memoryReplayKeepsSequence() {
        val m = MemoryChallenge(DifficultyPresets.memory(Difficulty.EASY), Random(8))
        val seq = m.sequence
        m.replay() // no-op while showing
        m.shown()
        m.tap(seq[0])
        m.replay()
        assertThat(m.phase).isEqualTo(MemoryChallenge.Phase.SHOWING)
        assertThat(m.entered).isEqualTo(0)
        assertThat(m.sequence).isEqualTo(seq)
        m.shown()
        m.shown()
        assertThat(m.state.failures).isEqualTo(0)
    }
}
