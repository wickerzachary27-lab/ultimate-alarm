package com.ultimatealarm.domain.schedule

import com.google.common.truth.Truth.assertThat
import com.ultimatealarm.domain.testutil.property
import io.kotest.property.Arb
import io.kotest.property.PropTestConfig
import io.kotest.property.arbitrary.element
import io.kotest.property.arbitrary.int
import io.kotest.property.arbitrary.long
import io.kotest.property.arbitrary.set
import io.kotest.property.checkAll
import org.junit.Test
import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId

/** Property tests for R-108 across zones with DST, half-hour offsets and date-line zones. */
class NextFirePropertyTest {
    private val zones =
        listOf(
            "UTC",
            "America/New_York",
            "Europe/Berlin",
            "Australia/Lord_Howe",
            "Asia/Kolkata",
            "Pacific/Apia",
            "America/Santiago",
            "Europe/London",
            "Asia/Tehran",
            "America/St_Johns",
        ).map { ZoneId.of(it) }

    // 2020-01-01 .. 2035-01-01, covers several leap days.
    private val instants = Arb.long(1_577_836_800L, 2_051_222_400L)
    private val config = PropTestConfig(iterations = 3000)

    @Test
    fun nextOccurrenceInvariants() =
        property {
            checkAll(
                config,
                instants,
                Arb.element(zones),
                Arb.int(0, 23),
                Arb.int(0, 59),
                Arb.set(Arb.element(DayOfWeek.entries), 0..7),
            ) { epoch, zone, h, m, days ->
                val now = Instant.ofEpochSecond(epoch)
                val s = AlarmSchedule(LocalTime.of(h, m), days)
                val next = NextFireCalculator.nextOccurrence(s, now, zone)!!
                assertThat(next).isGreaterThan(now)
                val horizon = if (days.isEmpty()) Duration.ofHours(27) else Duration.ofDays(8)
                assertThat(Duration.between(now, next)).isAtMost(horizon)
                val local = next.atZone(zone)
                if (days.isNotEmpty()) assertThat(local.dayOfWeek).isIn(days)
                val inGap = zone.rules.getTransition(local.toLocalDate().atTime(s.time))?.isGap == true
                if (!inGap) assertThat(local.toLocalTime()).isEqualTo(s.time)
                // No occurrence is missed: asking from just before `next` yields `next` again,
                // and the day before `next` (if it is an alarm day) resolves to an instant <= now.
                assertThat(NextFireCalculator.nextOccurrence(s, next.minusSeconds(1), zone)).isEqualTo(next)
                val dayBefore = local.toLocalDate().minusDays(1)
                if (days.isEmpty() || dayBefore.dayOfWeek in days) {
                    assertThat(NextFireCalculator.resolve(dayBefore, s, zone)).isAtMost(now)
                }
            }
        }

    @Test
    fun skipNextAdvancesPastSkippedOccurrence() =
        property {
            checkAll(config, instants, Arb.element(zones), Arb.int(0, 23), Arb.int(0, 59)) { epoch, zone, h, m ->
                val now = Instant.ofEpochSecond(epoch)
                val s = AlarmSchedule(LocalTime.of(h, m), DayOfWeek.entries.toSet())
                val first = NextFireCalculator.nextOccurrence(s, now, zone)!!
                val skipped = NextFireCalculator.nextOccurrence(s.copy(skipUntil = first), now, zone)!!
                assertThat(skipped).isGreaterThan(first)
                assertThat(skipped).isEqualTo(NextFireCalculator.nextOccurrence(s, first, zone))
            }
        }

    @Test
    fun repeatingSequenceIsStrictlyIncreasing() =
        property {
            checkAll(PropTestConfig(iterations = 300), instants, Arb.element(zones)) { epoch, zone ->
                val s = AlarmSchedule(LocalTime.of(2, 30), setOf(DayOfWeek.SUNDAY, DayOfWeek.WEDNESDAY))
                var t = Instant.ofEpochSecond(epoch)
                repeat(20) {
                    val n = NextFireCalculator.nextOccurrence(s, t, zone)!!
                    assertThat(n).isGreaterThan(t)
                    t = n
                }
            }
        }
}
