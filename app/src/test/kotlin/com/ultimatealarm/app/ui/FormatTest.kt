package com.ultimatealarm.app.ui

import com.google.common.truth.Truth.assertThat
import com.ultimatealarm.app.ui.main.Format
import com.ultimatealarm.domain.challenge.ChallengePlan
import com.ultimatealarm.domain.challenge.ChallengeType
import org.junit.Test
import java.time.DayOfWeek
import java.time.Duration

class FormatTest {
    @Test
    fun days() {
        assertThat(Format.days(emptySet())).isEqualTo("Once")
        assertThat(Format.days(DayOfWeek.entries.toSet())).isEqualTo("Every day")
        assertThat(Format.days(setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY))).isEqualTo("Weekends")
        assertThat(Format.days(DayOfWeek.entries.toSet() - setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY))).isEqualTo("Weekdays")
    }

    @Test
    fun until() {
        assertThat(Format.until(Duration.ofMinutes(0))).isEqualTo("in 1 min")
        assertThat(Format.until(Duration.ofMinutes(75))).isEqualTo("in 1 h 15 min")
        assertThat(Format.until(Duration.ofHours(50))).isEqualTo("in 2 d 2 h")
    }

    @Test
    fun plans() {
        ChallengeType.entries.forEach { assertThat(Format.type(it)).isNotEmpty() }
        assertThat(Format.plan(ChallengePlan.Chain(listOf(ChallengeType.MATH, ChallengeType.OCR)))).isEqualTo("Math → OCR")
        assertThat(Format.plan(ChallengePlan.RandomOf(setOf(ChallengeType.MATH)))).isEqualTo("Random: Math")
    }
}
