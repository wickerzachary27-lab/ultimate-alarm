package com.ultimatealarm.domain.ocr

import java.text.Normalizer

/** R-325: Unicode NFKC, lowercase, strip punctuation, collapse whitespace. */
object TextNormalizer {
    private val punctuation = Regex("[\\p{P}\\p{S}]")
    private val whitespace = Regex("\\s+")

    fun normalize(text: String): String =
        Normalizer
            .normalize(text, Normalizer.Form.NFKC)
            .lowercase()
            .replace(punctuation, " ")
            .replace(whitespace, " ")
            .trim()

    fun words(text: String): List<String> = normalize(text).split(' ').filter { it.isNotEmpty() }
}

/** Levenshtein distance and normalised similarity in 0..1. */
object Similarity {
    fun distance(
        a: String,
        b: String,
    ): Int {
        if (a == b) return 0
        if (a.isEmpty()) return b.length
        if (b.isEmpty()) return a.length
        var prev = IntArray(b.length + 1) { it }
        var cur = IntArray(b.length + 1)
        for (i in 1..a.length) {
            cur[0] = i
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                cur[j] = minOf(prev[j] + 1, cur[j - 1] + 1, prev[j - 1] + cost)
            }
            val t = prev
            prev = cur
            cur = t
        }
        return prev[b.length]
    }

    fun of(
        a: String,
        b: String,
    ): Double {
        val max = maxOf(a.length, b.length)
        return if (max == 0) 1.0 else 1.0 - distance(a, b).toDouble() / max
    }
}

/**
 * Mode A (R-320): the registered text is usually a part of what the camera sees (a label among other print).
 * Compares it with every run of recognised words of about the same length and returns the best similarity.
 */
object RegisteredTextMatcher {
    fun bestSimilarity(
        registered: String,
        recognized: String,
    ): Double {
        val target = TextNormalizer.normalize(registered)
        val words = TextNormalizer.words(recognized)
        if (target.isEmpty()) return 0.0
        if (words.isEmpty()) return 0.0
        val k = target.count { it == ' ' } + 1
        var best = 0.0
        for (len in maxOf(1, k - 1)..minOf(words.size, k + 1)) {
            for (start in 0..words.size - len) {
                val candidate = words.subList(start, start + len).joinToString(" ")
                best = maxOf(best, Similarity.of(target, candidate))
                if (best == 1.0) return best
            }
        }
        return best
    }
}

/**
 * R-323: a result counts only when the same key (a matched word, or "registered text matched") is seen in
 * [required] consecutive analysed frames. Any frame without it, or with a different key, restarts the count.
 */
class StabilityTracker(
    private val required: Int = 3,
) {
    private var key: String? = null
    private var count = 0

    /** Feeds this frame's key (null = nothing matched). Returns the key once it has been stable long enough. */
    fun update(frameKey: String?): String? {
        if (frameKey == null || frameKey != key) {
            key = frameKey
            count = if (frameKey == null) 0 else 1
        } else {
            count++
        }
        return if (frameKey != null && count >= required) frameKey else null
    }

    /** 0..1 for a progress indicator. */
    val progress: Double get() = (count.toDouble() / required).coerceAtMost(1.0)
}

/** QR/barcode (R-363): the scanned payload and format must equal the registered ones exactly. */
object CodeMatcher {
    fun matches(
        registeredValue: String,
        registeredFormat: Int,
        scannedValue: String?,
        scannedFormat: Int,
    ): Boolean = scannedValue != null && scannedValue == registeredValue && scannedFormat == registeredFormat
}
