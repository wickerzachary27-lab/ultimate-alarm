package com.ultimatealarm.domain.color

import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import com.ultimatealarm.domain.challenge.Difficulty
import com.ultimatealarm.domain.challenge.DifficultyPresets
import org.junit.Test
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import kotlin.random.Random

class PaletteAndHuntTest {
    private val now = Instant.parse("2026-12-06T07:00:00Z")

    @Test
    fun paletteIsWellFormedAndDistinct() {
        val colors = Palette.colors
        assertThat(colors.map { it.hex }.toSet()).hasSize(colors.size)
        assertThat(colors.map { it.name }.toSet()).hasSize(colors.size)
        Difficulty.entries.forEach { d -> assertThat(colors.count { it.difficulty == d }).isAtLeast(7) }
        // Distinct enough that a lock-in cannot pass two targets at Easy (70 % ≈ ΔE 11.6) — keep ΔE ≥ 10.
        for (i in colors.indices) {
            for (j in i + 1 until colors.size) {
                assertWithMessage("${colors[i].name} vs ${colors[j].name}")
                    .that(DeltaE2000.between(colors[i].rgb, colors[j].rgb))
                    .isAtLeast(10.0)
            }
        }
    }

    @Test
    fun difficultyIncludesEasierTiers() {
        assertThat(Palette.forDifficulty(Difficulty.EASY).all { it.difficulty == Difficulty.EASY }).isTrue()
        assertThat(Palette.forDifficulty(Difficulty.HARD)).hasSize(Palette.colors.size)
    }

    @Test
    fun noRepeatWithinSevenDays() {
        val history = mutableMapOf<String, Instant>()
        val random = Random(1)
        var t = now
        val easy = Palette.forDifficulty(Difficulty.EASY).size
        // One hunt per day for a year: no hex used twice within 7 days while enough candidates exist.
        repeat(365) {
            val pick = PaletteSelector.pick(Difficulty.EASY, history, t, random)
            history[pick.hex]?.let { last -> assertThat(Duration.between(last, t)).isAtLeast(Duration.ofDays(7)) }
            history[pick.hex] = t
            t = t.plus(Duration.ofDays(1))
        }
        assertThat(history).hasSize(easy)
    }

    @Test
    fun noRepeatWithinSevenDaysAtTwoEasyHuntsADay() {
        // Regression (challenges-4, R-307): two Easy Color Hunts a day (e.g. two alarms, or one snooze re-ring)
        // used to exhaust the 7-color Easy tier by day 4 and repeat a target inside the 7-day window.
        val history = mutableMapOf<String, Instant>()
        val random = Random(7)
        var t = now
        repeat(60) {
            val pick = PaletteSelector.pick(Difficulty.EASY, history, t, random)
            history[pick.hex]?.let { last ->
                assertWithMessage("${pick.name} at $t").that(Duration.between(last, t)).isAtLeast(Duration.ofDays(7))
            }
            history[pick.hex] = t
            t = t.plus(Duration.ofHours(12))
        }
    }

    @Test
    fun beyondTwoHuntsADayATargetRepeatsOnlyAfterEveryOtherColorOfItsTier() {
        // R-307 is best effort above two Easy hunts a day (ADR-028): no finite palette avoids every repeat inside
        // 7 days at any rate. A target may come back after 7 days, or earlier only once every other color of
        // its tier has come up (the least-recently-used fallback), never sooner.
        for (difficulty in Difficulty.entries) {
            val tierSize = Palette.forDifficulty(difficulty).size
            for (huntsPerDay in listOf(1, 3, 6, 24)) {
                val minGap = minOf(tierSize, 7 * huntsPerDay)
                val lastIndex = mutableMapOf<String, Int>()
                val history = mutableMapOf<String, Instant>()
                val random = Random(huntsPerDay)
                var t = now
                repeat(huntsPerDay * 30) { i ->
                    val pick = PaletteSelector.pick(difficulty, history, t, random)
                    lastIndex[pick.hex]?.let { last ->
                        assertWithMessage("$difficulty, $huntsPerDay a day: ${pick.name} at $t").that(i - last).isAtLeast(minGap)
                    }
                    lastIndex[pick.hex] = i
                    history[pick.hex] = t
                    t = t.plus(Duration.ofMinutes(24L * 60 / huntsPerDay))
                }
            }
        }
    }

    @Test
    fun exhaustedPaletteFallsBackToLeastRecentlyUsed() {
        val easy = Palette.forDifficulty(Difficulty.EASY)
        val history = easy.mapIndexed { i, c -> c.hex to now.minus(Duration.ofHours((i + 1).toLong())) }.toMap()
        assertThat(PaletteSelector.pick(Difficulty.EASY, history, now)).isEqualTo(easy.last())
    }

    @Test
    fun sessionRetriesTrackBestAndNeverAutoPass() {
        val target = Palette.colors.first()
        val pass = DifficultyPresets.color(Difficulty.NORMAL).passPercent
        val session = ColorHuntSession(target, pass)
        val miss = session.lockIn(Rgb(30, 90, 200))!!
        assertThat(miss.passed).isFalse()
        assertThat(session.passed).isFalse()
        val close = session.lockIn(Rgb(target.rgb.r - 6, target.rgb.g + 3, target.rgb.b))!!
        assertThat(close.percent).isGreaterThan(miss.percent)
        val worse = session.lockIn(Rgb(120, 120, 120))!!
        assertThat(session.best).isEqualTo(close)
        assertThat(session.history).containsExactly(miss, close, worse).inOrder()
        assertThat(session.preview(target.rgb)).isEqualTo(100.0)
        assertThat(session.lockIn(target.rgb)!!.passed).isTrue()
        assertThat(session.passed).isTrue()
    }

    @Test
    fun tooDarkBlocksLockIn() {
        val session = ColorHuntSession(Palette.colors.first(), 70)
        assertThat(session.lockIn(Palette.colors.first().rgb, sceneLuminance = 0.01)).isNull()
        assertThat(session.history).isEmpty()
    }

    @Test
    fun streaks() {
        val zone: ZoneId = ZoneOffset.UTC

        fun rec(
            day: String,
            passed: Boolean = true,
        ) = ColorRecord(LocalDate.parse(day).atTime(7, 0).toInstant(ZoneOffset.UTC), "#FFFFFF", 90.0, passed)
        val records =
            listOf(
                rec("2026-11-01"),
                rec("2026-11-02"),
                rec("2026-11-03"),
                rec("2026-11-04", passed = false),
                rec("2026-12-04"),
                rec("2026-12-05"),
                rec("2026-12-05"),
            )
        val today = LocalDate.parse("2026-12-06")
        assertThat(ColorStreaks.compute(records, today, zone)).isEqualTo(ColorStreaks.Streaks(current = 2, best = 3))
        assertThat(ColorStreaks.compute(records + rec("2026-12-06"), today, zone).current).isEqualTo(3)
        assertThat(ColorStreaks.compute(records, LocalDate.parse("2026-12-08"), zone).current).isEqualTo(0)
        assertThat(ColorStreaks.compute(emptyList(), today, zone)).isEqualTo(ColorStreaks.Streaks(0, 0))
    }
}
