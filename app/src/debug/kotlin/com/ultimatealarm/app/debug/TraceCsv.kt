package com.ultimatealarm.app.debug

import com.ultimatealarm.domain.activity.AccelSample
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/** What the person did while recording; [slug] starts the file name. Debug builds only. */
enum class TraceKind(
    val slug: String,
    val label: String,
) {
    WALKING("walking", "Walking"),
    SHAKING("shaking", "Shaking"),
    SQUATS("squats", "Squats"),
    JUMPING_JACKS("jumping-jacks", "Jumping jacks"),
    STILL("still", "Still"),
}

/**
 * Writes accelerometer recordings in exactly the fixture format of `domain/src/test/resources/traces`
 * (ADR-017, `scripts/gen_traces.py`): header `t_ms,x,y,z`, one row per 20 ms (50 Hz) starting at 0,
 * m/s² with gravity included, four decimals, `\n` line endings. Real sensors deliver at an irregular rate,
 * so samples are linearly resampled onto the 20 ms grid first.
 */
object TraceCsv {
    const val HEADER: String = "t_ms,x,y,z"
    const val PERIOD_MS: Long = 20
    private val stamp = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss", Locale.ROOT)

    /** e.g. `walking-20261206-071530.csv`. */
    fun fileName(
        kind: TraceKind,
        at: LocalDateTime,
    ): String = "${kind.slug}-${stamp.format(at)}.csv"

    /**
     * Resamples [raw] (any time base, e.g. ms since boot) onto a grid of [periodMs] starting at 0 ms at the first
     * sample. Out-of-order and duplicate timestamps are dropped. Returns an empty list for fewer than 2 samples.
     */
    fun resample(
        raw: List<AccelSample>,
        periodMs: Long = PERIOD_MS,
    ): List<AccelSample> {
        val sorted = ArrayList<AccelSample>(raw.size)
        raw.forEach { if (sorted.isEmpty() || it.tMillis > sorted.last().tMillis) sorted.add(it) }
        if (sorted.size < 2) return emptyList()
        val t0 = sorted.first().tMillis
        val end = sorted.last().tMillis - t0
        val out = ArrayList<AccelSample>((end / periodMs + 1).toInt())
        var i = 0
        var t = 0L
        while (t <= end) {
            while (sorted[i + 1].tMillis - t0 < t) i++
            val a = sorted[i]
            val b = sorted[i + 1]
            val f = ((t + t0 - a.tMillis).toFloat() / (b.tMillis - a.tMillis)).coerceIn(0f, 1f)
            out.add(AccelSample(t, a.x + f * (b.x - a.x), a.y + f * (b.y - a.y), a.z + f * (b.z - a.z)))
            t += periodMs
        }
        return out
    }

    /** CSV text of already-resampled [samples], header included. */
    fun format(samples: List<AccelSample>): String =
        buildString {
            append(HEADER).append('\n')
            samples.forEach {
                append(it.tMillis)
                append(',').append(String.format(Locale.ROOT, "%.4f", it.x))
                append(',').append(String.format(Locale.ROOT, "%.4f", it.y))
                append(',').append(String.format(Locale.ROOT, "%.4f", it.z))
                append('\n')
            }
        }
}
