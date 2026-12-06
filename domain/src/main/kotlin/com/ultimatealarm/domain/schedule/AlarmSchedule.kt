package com.ultimatealarm.domain.schedule

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalTime

/**
 * The time-related part of an alarm (R-100). Wall-clock semantics: the time is
 * interpreted in whatever zone the device is in when the next fire is computed (ADR-005).
 *
 * @property time local wall-clock time the alarm rings at.
 * @property repeatDays weekdays to repeat on; empty means one-shot.
 * @property skipUntil if set, every occurrence at or before this instant is skipped (skip-next).
 * @property snoozedUntil if set and in the future, the alarm fires at this instant instead.
 */
data class AlarmSchedule(
    val time: LocalTime,
    val repeatDays: Set<DayOfWeek> = emptySet(),
    val enabled: Boolean = true,
    val skipUntil: Instant? = null,
    val snoozedUntil: Instant? = null,
    val preAlarmMinutes: Int = 0,
) {
    init {
        require(time.second == 0 && time.nano == 0) { "Alarm time has minute precision" }
        require(preAlarmMinutes in 0..MAX_PRE_ALARM_MINUTES) { "preAlarmMinutes out of range" }
    }

    val isRepeating: Boolean get() = repeatDays.isNotEmpty()

    companion object {
        const val MAX_PRE_ALARM_MINUTES: Int = 120
    }
}
