package com.ultimatealarm.domain.stats

import com.google.common.truth.Truth.assertThat
import com.ultimatealarm.domain.challenge.DismissReason
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

class WakeStatsTest {
    private val zone = ZoneId.of("Europe/Berlin")
    private val today = LocalDate.of(2026, 12, 6)

    private fun rec(
        daysAgo: Long,
        reason: DismissReason?,
        millis: Long? = 30_000,
        snoozes: Int = 0,
        failures: Int = 0,
        check: Boolean? = null,
    ) = WakeRecord(
        today
            .minusDays(daysAgo)
            .atTime(LocalTime.of(7, 0))
            .atZone(zone)
            .toInstant(),
        reason,
        millis,
        snoozes,
        failures,
        check,
    )

    @Test
    fun emptyHistory() {
        val s = WakeStats.summarize(emptyList(), today, zone)
        assertThat(s.wakeUps).isEqualTo(0)
        assertThat(s.averageChallengeSeconds).isNull()
        assertThat(s.currentStreak).isEqualTo(0)
        assertThat(s.lastDays).hasSize(WakeStats.HISTORY_DAYS)
    }

    @Test
    fun countsAndAverages() {
        val s =
            WakeStats.summarize(
                listOf(
                    rec(0, DismissReason.CHALLENGE, 20_000, snoozes = 2, failures = 1, check = true),
                    rec(1, DismissReason.CHALLENGE, 40_000, check = false),
                    rec(2, DismissReason.ESCAPE_LONG_PRESS, 90_000),
                    rec(3, DismissReason.TEST),
                    rec(3, null, null, snoozes = 1),
                ),
                today,
                zone,
            )
        assertThat(s.wakeUps).isEqualTo(3)
        assertThat(s.viaChallenge).isEqualTo(2)
        assertThat(s.escapes).isEqualTo(1)
        assertThat(s.snoozes).isEqualTo(3)
        assertThat(s.averageChallengeSeconds).isEqualTo(30)
        assertThat(s.failedAttempts).isEqualTo(1)
        assertThat(s.wakeChecksPassed).isEqualTo(1)
        assertThat(s.wakeChecksMissed).isEqualTo(1)
        assertThat(s.currentStreak).isEqualTo(2)
        assertThat(s.lastDays[0].snoozes).isEqualTo(2)
        assertThat(s.lastDays[2].escapes).isEqualTo(1)
    }

    @Test
    fun streakSurvivesTodayWithoutRingingAndTracksBest() {
        val records =
            listOf(1L, 2L, 3L, 6L, 7L, 8L, 9L, 10L).map { rec(it, DismissReason.CHALLENGE) } +
                rec(5, DismissReason.ESCAPE_TIMEOUT) + rec(5, DismissReason.CHALLENGE)
        val s = WakeStats.summarize(records, today, zone)
        assertThat(s.currentStreak).isEqualTo(3)
        assertThat(s.bestStreak).isEqualTo(5)
    }

    @Test
    fun todayEscapeBreaksStreak() {
        val s = WakeStats.summarize(listOf(rec(0, DismissReason.ESCAPE_TIMEOUT), rec(1, DismissReason.CHALLENGE)), today, zone)
        assertThat(s.currentStreak).isEqualTo(0)
        assertThat(s.bestStreak).isEqualTo(1)
    }

    @Test
    fun daysWithoutAlarmsDoNotBreakTheStreak() {
        // Regression: a weekend with no alarms reset the streak to zero.
        val records = listOf(1L, 2L, 5L, 6L, 7L).map { rec(it, DismissReason.CHALLENGE) }
        val s = WakeStats.summarize(records, today, zone)
        assertThat(s.currentStreak).isEqualTo(5)
        assertThat(s.bestStreak).isEqualTo(5)
    }

    @Test
    fun ringInProgressTodayIsNeutral() {
        // Regression: while today's alarm was still ringing, the streak showed 0.
        val s = WakeStats.summarize(listOf(rec(0, null), rec(1, DismissReason.CHALLENGE), rec(2, DismissReason.CHALLENGE)), today, zone)
        assertThat(s.currentStreak).isEqualTo(2)
    }

    @Test
    fun aDayWithOnlyTestRingsIsNeutral() {
        val s = WakeStats.summarize(listOf(rec(1, DismissReason.TEST), rec(2, DismissReason.CHALLENGE)), today, zone)
        assertThat(s.currentStreak).isEqualTo(1)
    }
}
