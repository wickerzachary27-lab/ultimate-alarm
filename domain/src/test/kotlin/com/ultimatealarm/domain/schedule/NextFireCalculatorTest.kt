package com.ultimatealarm.domain.schedule

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset

class NextFireCalculatorTest {
    private val ny = ZoneId.of("America/New_York")
    private val berlin = ZoneId.of("Europe/Berlin")
    private val utc = ZoneOffset.UTC

    private fun at(
        text: String,
        zone: ZoneId,
    ): Instant = LocalDateTime.parse(text).atZone(zone).toInstant()

    private fun alarm(
        h: Int,
        m: Int,
        vararg days: DayOfWeek,
    ) = AlarmSchedule(LocalTime.of(h, m), days.toSet())

    @Test
    fun oneShotLaterToday() {
        val next = NextFireCalculator.nextOccurrence(alarm(7, 0), at("2026-03-02T06:00", utc), utc)
        assertThat(next).isEqualTo(at("2026-03-02T07:00", utc))
    }

    @Test
    fun oneShotAlreadyPassedGoesToTomorrow() {
        val next = NextFireCalculator.nextOccurrence(alarm(7, 0), at("2026-03-02T07:00", utc), utc)
        assertThat(next).isEqualTo(at("2026-03-03T07:00", utc))
    }

    @Test
    fun disabledHasNoFire() {
        val s = alarm(7, 0).copy(enabled = false)
        assertThat(NextFireCalculator.nextOccurrence(s, Instant.EPOCH, utc)).isNull()
        assertThat(NextFireCalculator.nextFire(s, Instant.EPOCH, utc)).isNull()
    }

    @Test
    fun weekdayRepeatSkipsWeekend() {
        // 2026-03-06 is a Friday.
        val s = alarm(7, 0, DayOfWeek.MONDAY, DayOfWeek.FRIDAY)
        val next = NextFireCalculator.nextOccurrence(s, at("2026-03-06T08:00", utc), utc)
        assertThat(next).isEqualTo(at("2026-03-09T07:00", utc))
    }

    @Test
    fun skipNextSkipsExactlyOne() {
        val s = alarm(7, 0, *DayOfWeek.entries.toTypedArray()).copy(skipUntil = at("2026-03-02T07:00", utc))
        val next = NextFireCalculator.nextOccurrence(s, at("2026-03-02T06:00", utc), utc)
        assertThat(next).isEqualTo(at("2026-03-03T07:00", utc))
    }

    @Test
    fun snoozeWins() {
        val snooze = at("2026-03-02T07:10", utc)
        val s = alarm(7, 0).copy(snoozedUntil = snooze)
        assertThat(NextFireCalculator.nextFire(s, at("2026-03-02T07:01", utc), utc)).isEqualTo(Fire(snooze, FireKind.SNOOZE))
    }

    @Test
    fun expiredSnoozeIgnored() {
        val s = alarm(7, 0).copy(snoozedUntil = at("2026-03-02T05:00", utc))
        val fire = NextFireCalculator.nextFire(s, at("2026-03-02T06:00", utc), utc)
        assertThat(fire).isEqualTo(Fire(at("2026-03-02T07:00", utc), FireKind.MAIN))
    }

    @Test
    fun dstGapFiresAtFirstValidInstant() {
        // US spring forward 2026-03-08 02:00 -> 03:00.
        val next = NextFireCalculator.nextOccurrence(alarm(2, 30), at("2026-03-08T01:00", ny), ny)
        assertThat(next).isEqualTo(LocalDateTime.parse("2026-03-08T03:00").atZone(ny).toInstant())
    }

    @Test
    fun dstOverlapFiresOnceAtEarlierOffset() {
        // US fall back 2026-11-01 02:00 -> 01:00; 01:30 exists twice.
        val first = NextFireCalculator.nextOccurrence(alarm(1, 30), at("2026-11-01T00:00", ny), ny)!!
        assertThat(first).isEqualTo(Instant.parse("2026-11-01T05:30:00Z")) // EDT -4
        val second = NextFireCalculator.nextOccurrence(alarm(1, 30), first, ny)
        assertThat(second).isEqualTo(LocalDateTime.parse("2026-11-02T01:30").atZone(ny).toInstant())
    }

    @Test
    fun timezoneChangeKeepsWallClock() {
        val now = Instant.parse("2026-06-01T03:00:00Z")
        val inNy = NextFireCalculator.nextOccurrence(alarm(7, 0), now, ny)
        val inBerlin = NextFireCalculator.nextOccurrence(alarm(7, 0), now, berlin)
        assertThat(inNy!!.atZone(ny).toLocalTime()).isEqualTo(LocalTime.of(7, 0))
        assertThat(inBerlin!!.atZone(berlin).toLocalTime()).isEqualTo(LocalTime.of(7, 0))
        assertThat(inNy).isNotEqualTo(inBerlin)
    }

    @Test
    fun leapDayRepeat() {
        // 2028-02-29 is a Tuesday.
        val s = alarm(6, 0, DayOfWeek.TUESDAY)
        val next = NextFireCalculator.nextOccurrence(s, at("2028-02-28T12:00", utc), utc)
        assertThat(next).isEqualTo(at("2028-02-29T06:00", utc))
        val after = NextFireCalculator.nextOccurrence(s, next!!, utc)
        assertThat(after).isEqualTo(at("2028-03-07T06:00", utc))
    }

    @Test
    fun yearBoundary() {
        val next = NextFireCalculator.nextOccurrence(alarm(0, 5), at("2026-12-31T23:59", utc), utc)
        assertThat(next).isEqualTo(at("2027-01-01T00:05", utc))
    }

    @Test
    fun preAlarmBeforeMain() {
        val s = alarm(7, 0).copy(preAlarmMinutes = 15)
        val pre = NextFireCalculator.nextPreAlarm(s, at("2026-03-02T06:00", utc), utc)
        assertThat(pre).isEqualTo(Fire(at("2026-03-02T06:45", utc), FireKind.PRE_ALARM))
    }

    @Test
    fun preAlarmInPastIsSkipped() {
        val s = alarm(7, 0).copy(preAlarmMinutes = 15)
        assertThat(NextFireCalculator.nextPreAlarm(s, at("2026-03-02T06:50", utc), utc)).isNull()
    }

    @Test
    fun noPreAlarmWhenZeroOrSnoozed() {
        assertThat(NextFireCalculator.nextPreAlarm(alarm(7, 0), at("2026-03-02T06:00", utc), utc)).isNull()
        val snoozed = alarm(7, 0).copy(preAlarmMinutes = 5, snoozedUntil = at("2026-03-02T06:10", utc))
        assertThat(NextFireCalculator.nextPreAlarm(snoozed, at("2026-03-02T06:00", utc), utc)).isNull()
        val disabled = alarm(7, 0).copy(preAlarmMinutes = 5, enabled = false)
        assertThat(NextFireCalculator.nextPreAlarm(disabled, at("2026-03-02T06:00", utc), utc)).isNull()
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsSeconds() {
        AlarmSchedule(LocalTime.of(7, 0, 30))
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsPreAlarmOutOfRange() {
        AlarmSchedule(LocalTime.of(7, 0), preAlarmMinutes = 500)
    }
}
