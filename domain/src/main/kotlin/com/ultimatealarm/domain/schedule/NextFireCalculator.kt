package com.ultimatealarm.domain.schedule

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

/** What kind of event an upcoming fire is. */
enum class FireKind { MAIN, SNOOZE, PRE_ALARM }

/** An upcoming event for one alarm. */
data class Fire(
    val at: Instant,
    val kind: FireKind,
)

/**
 * Computes when an alarm fires next (R-101 … R-109). Pure and deterministic.
 */
object NextFireCalculator {
    /** Safety bound: a repeating alarm always has an occurrence within 7 days, plus skip-next. */
    private const val MAX_DAYS_SEARCHED = 15L

    /**
     * Next main occurrence strictly after [now] in [zone], honouring repeat days and skip-next,
     * ignoring snooze. Returns null when the alarm is disabled.
     */
    fun nextOccurrence(
        schedule: AlarmSchedule,
        now: Instant,
        zone: ZoneId,
    ): Instant? {
        if (!schedule.enabled) return null
        val today = now.atZone(zone).toLocalDate()
        for (offset in 0..MAX_DAYS_SEARCHED) {
            val date = today.plusDays(offset)
            if (schedule.isRepeating && date.dayOfWeek !in schedule.repeatDays) continue
            val candidate = resolve(date, schedule, zone)
            if (!candidate.isAfter(now)) continue
            val skip = schedule.skipUntil
            if (skip != null && !candidate.isAfter(skip)) continue
            return candidate
        }
        return null
    }

    /**
     * Next event of any kind: an active snooze wins (R-104), even on a disabled alarm (a snoozed wake-up check
     * ring of a dismissed one-shot or of an alarm switched off; switching off clears the snooze); otherwise the
     * main occurrence, none when disabled.
     */
    fun nextFire(
        schedule: AlarmSchedule,
        now: Instant,
        zone: ZoneId,
    ): Fire? {
        val snooze = schedule.snoozedUntil
        if (snooze != null && snooze.isAfter(now)) return Fire(snooze, FireKind.SNOOZE)
        return nextOccurrence(schedule, now, zone)?.let { Fire(it, FireKind.MAIN) }
    }

    /**
     * Pre-alarm instant for the next main occurrence, if configured and still in the future (R-109).
     */
    fun nextPreAlarm(
        schedule: AlarmSchedule,
        now: Instant,
        zone: ZoneId,
    ): Fire? {
        if (schedule.preAlarmMinutes == 0) return null
        val snooze = schedule.snoozedUntil
        if (snooze != null && snooze.isAfter(now)) return null
        val main = nextOccurrence(schedule, now, zone) ?: return null
        val pre = main.minusSeconds(schedule.preAlarmMinutes * SECONDS_PER_MINUTE)
        return if (pre.isAfter(now)) Fire(pre, FireKind.PRE_ALARM) else null
    }

    /**
     * Resolves a local date + alarm time to an instant. DST gap → shifted forward past the gap
     * (first valid instant, R-105); overlap → earlier offset (R-106).
     */
    internal fun resolve(
        date: LocalDate,
        schedule: AlarmSchedule,
        zone: ZoneId,
    ): Instant {
        val local = date.atTime(schedule.time)
        val rules = zone.rules
        val transition = rules.getTransition(local)
        return if (transition != null && transition.isGap) {
            transition.instant
        } else {
            ZonedDateTime.ofLocal(local, zone, null).withEarlierOffsetAtOverlap().toInstant()
        }
    }

    private const val SECONDS_PER_MINUTE = 60L
}
