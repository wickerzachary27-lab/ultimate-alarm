package com.ultimatealarm.domain.wake

import com.google.common.truth.Truth.assertThat
import org.junit.Assert.assertThrows
import org.junit.Test
import java.time.Duration
import java.time.Instant

class ExtrasTest {
    private val now = Instant.parse("2026-12-06T20:00:00Z")

    @Test
    fun bedtimeIsAlarmMinusSleepMinusWindDown() {
        val alarm = Instant.parse("2026-12-07T07:00:00Z")
        assertThat(BedtimePlanner.reminderAt(alarm, 8 * 60, now)).isEqualTo(Instant.parse("2026-12-06T22:45:00Z"))
        assertThat(BedtimePlanner.reminderAt(alarm, 60, now)).isEqualTo(Instant.parse("2026-12-07T02:45:00Z")) // clamped to 4 h
        assertThat(BedtimePlanner.reminderAt(alarm, 24 * 60, now)).isNull() // clamped to 12 h → past
        assertThat(BedtimePlanner.reminderAt(null, 480, now)).isNull()
        assertThat(BedtimePlanner.reminderAt(now.plus(Duration.ofHours(3)), 480, now)).isNull()
    }

    @Test
    fun napRange() {
        assertThat(NapPlanner.endsAt(20, now)).isEqualTo(now.plus(Duration.ofMinutes(20)))
        assertThat(NapPlanner.PRESETS.all { it in NapPlanner.MIN_MINUTES..NapPlanner.MAX_MINUTES }).isTrue()
        assertThrows(IllegalArgumentException::class.java) { NapPlanner.endsAt(4, now) }
        assertThrows(IllegalArgumentException::class.java) { NapPlanner.endsAt(91, now) }
    }
}
