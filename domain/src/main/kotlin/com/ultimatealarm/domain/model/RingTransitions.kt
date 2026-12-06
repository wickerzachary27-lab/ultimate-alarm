package com.ultimatealarm.domain.model

import java.time.Instant

/** State changes to an [Alarm] when a ringing ends. Pure (R-101, R-104, R-400). */
object RingTransitions {
    /** Final dismissal: clear snooze; one-shot alarms disable themselves; clear consumed skip-next. */
    fun onDismissed(
        alarm: Alarm,
        now: Instant,
    ): Alarm {
        val s = alarm.schedule
        val skip = s.skipUntil?.takeIf { it.isAfter(now) }
        return alarm.copy(
            snoozeCount = 0,
            schedule =
                s.copy(
                    snoozedUntil = null,
                    skipUntil = skip,
                    enabled = s.isRepeating && s.enabled,
                ),
        )
    }

    /**
     * Snooze, if the policy allows another one; otherwise null (the alarm keeps ringing).
     * A snooze always enables the alarm: a dismissed one-shot is disabled, yet its wake-up check
     * can ring it again, and a disabled schedule has no next fire, so the snooze would never ring.
     * The final dismissal disables the one-shot again.
     */
    fun onSnoozed(
        alarm: Alarm,
        now: Instant,
    ): Alarm? {
        val until = alarm.snooze.snoozeUntil(now, alarm.snoozeCount) ?: return null
        return alarm.copy(
            snoozeCount = alarm.snoozeCount + 1,
            schedule = alarm.schedule.copy(snoozedUntil = until, enabled = true),
        )
    }

    /** Skip the next occurrence (user action from the list). */
    fun skipNext(
        alarm: Alarm,
        nextOccurrence: Instant,
    ): Alarm = alarm.copy(schedule = alarm.schedule.copy(skipUntil = nextOccurrence))
}
