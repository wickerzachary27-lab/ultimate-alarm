package com.ultimatealarm.domain.stats

import com.ultimatealarm.domain.challenge.DismissReason
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** One ringing as the stats see it (R-502). */
data class WakeRecord(
    val firedAt: Instant,
    val reason: DismissReason?,
    val challengeMillis: Long?,
    val snoozes: Int,
    val failures: Int,
    val wakeCheckPassed: Boolean?,
)

data class WakeSummary(
    val wakeUps: Int,
    val viaChallenge: Int,
    val escapes: Int,
    val snoozes: Int,
    val averageChallengeSeconds: Long?,
    val failedAttempts: Int,
    val wakeChecksPassed: Int,
    val wakeChecksMissed: Int,
    val currentStreak: Int,
    val bestStreak: Int,
    val lastDays: List<DayEntry>,
)

data class DayEntry(
    val date: LocalDate,
    val wakeUps: Int,
    val escapes: Int,
    val snoozes: Int,
)

/**
 * Aggregates wake-up history. A *good day* has at least one challenge dismissal and no escape; the streak
 * counts consecutive good days ending today (or yesterday, if today has no ringing yet). Test rings are ignored.
 */
object WakeStats {
    const val HISTORY_DAYS: Int = 14

    fun summarize(
        records: List<WakeRecord>,
        today: LocalDate,
        zone: ZoneId,
    ): WakeSummary {
        val real = records.filter { it.reason != DismissReason.TEST }
        val finished = real.filter { it.reason != null }
        val escapes = finished.count { it.reason!!.isEscape }
        val viaChallenge = finished.filter { it.reason == DismissReason.CHALLENGE }
        val times = viaChallenge.mapNotNull { it.challengeMillis }
        val byDay = real.groupBy { it.firedAt.atZone(zone).toLocalDate() }
        val good =
            byDay
                .filterValues { day -> day.any { it.reason == DismissReason.CHALLENGE } && day.none { it.reason?.isEscape == true } }
                .keys
        val (current, best) = streaks(good, byDay.keys, today)
        return WakeSummary(
            wakeUps = finished.size,
            viaChallenge = viaChallenge.size,
            escapes = escapes,
            snoozes = real.sumOf { it.snoozes },
            averageChallengeSeconds = if (times.isEmpty()) null else times.average().toLong() / MILLIS,
            failedAttempts = real.sumOf { it.failures },
            wakeChecksPassed = real.count { it.wakeCheckPassed == true },
            wakeChecksMissed = real.count { it.wakeCheckPassed == false },
            currentStreak = current,
            bestStreak = best,
            lastDays =
                (0 until HISTORY_DAYS).map { back ->
                    val d = today.minusDays(back.toLong())
                    val day = byDay[d].orEmpty()
                    DayEntry(d, day.count { it.reason != null }, day.count { it.reason?.isEscape == true }, day.sumOf { it.snoozes })
                },
        )
    }

    private fun streaks(
        good: Set<LocalDate>,
        active: Set<LocalDate>,
        today: LocalDate,
    ): Pair<Int, Int> {
        var best = 0
        var run = 0
        var prev: LocalDate? = null
        for (d in good.sorted()) {
            run = if (prev != null && prev.plusDays(1) == d) run + 1 else 1
            best = maxOf(best, run)
            prev = d
        }
        // Today without any ringing yet does not break the streak.
        var cursor = if (today in active) today else today.minusDays(1)
        var current = 0
        while (cursor in good) {
            current++
            cursor = cursor.minusDays(1)
        }
        return current to best
    }

    private const val MILLIS = 1000
}

val DismissReason.isEscape: Boolean get() = this == DismissReason.ESCAPE_TIMEOUT || this == DismissReason.ESCAPE_LONG_PRESS
