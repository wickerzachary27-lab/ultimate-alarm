package com.ultimatealarm.domain.color

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** Outcome of one lock-in attempt. */
data class Attempt(
    val sample: Rgb,
    val deltaE: Double,
    val percent: Double,
    val passed: Boolean,
)

/**
 * One Color Hunt round (R-300 … R-306): unlimited retries, tracks best-so-far. A failed attempt never dismisses
 * or silences the alarm; it only records the score and lets the user try again.
 */
class ColorHuntSession(
    val target: NamedColor,
    val passPercent: Int,
) {
    private val targetLab = ColorConvert.toLab(target.rgb)
    private val attempts = mutableListOf<Attempt>()

    val history: List<Attempt> get() = attempts.toList()
    val best: Attempt? get() = attempts.maxByOrNull { it.percent }
    val passed: Boolean get() = attempts.any { it.passed }

    /** Live preview for the swatch: score without recording an attempt. */
    fun preview(sample: Rgb): Double = ColorScore.percent(DeltaE2000.between(targetLab, ColorConvert.toLab(sample)))

    /** Records an attempt, or returns null when the scene is too dark to grade (R-308). */
    fun lockIn(
        sample: Rgb,
        sceneLuminance: Double = 1.0,
    ): Attempt? {
        if (LightLevel.isTooDark(sceneLuminance)) return null
        val dE = DeltaE2000.between(targetLab, ColorConvert.toLab(sample))
        val pct = ColorScore.percent(dE)
        return Attempt(sample, dE, pct, pct >= passPercent).also { attempts += it }
    }
}

/** One finished Color Hunt, as kept in history (R-310). */
data class ColorRecord(
    val at: Instant,
    val targetHex: String,
    val bestPercent: Double,
    val passed: Boolean,
)

/** Daily streaks of passed hunts (R-310). */
object ColorStreaks {
    data class Streaks(
        val current: Int,
        val best: Int,
    )

    fun compute(
        records: List<ColorRecord>,
        today: LocalDate,
        zone: ZoneId,
    ): Streaks {
        val days = records.filter { it.passed }.map { it.at.atZone(zone).toLocalDate() }.toSortedSet()
        var best = 0
        var run = 0
        var prev: LocalDate? = null
        for (d in days) {
            run = if (prev != null && prev.plusDays(1) == d) run + 1 else 1
            best = maxOf(best, run)
            prev = d
        }
        // The current streak survives until the end of today even if today has no hunt yet.
        var current = 0
        var cursor = if (today in days) today else today.minusDays(1)
        while (cursor in days) {
            current++
            cursor = cursor.minusDays(1)
        }
        return Streaks(current, best)
    }
}
