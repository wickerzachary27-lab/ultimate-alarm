package com.ultimatealarm.domain.wake

import java.time.Duration
import java.time.Instant

/** Bedtime reminder (R-500): `nextAlarm − targetSleep − 15 min`, only if still in the future. */
object BedtimePlanner {
    val WIND_DOWN: Duration = Duration.ofMinutes(15)
    const val MIN_SLEEP_MINUTES: Int = 4 * 60
    const val MAX_SLEEP_MINUTES: Int = 12 * 60
    const val DEFAULT_SLEEP_MINUTES: Int = 8 * 60

    fun reminderAt(
        nextAlarm: Instant?,
        sleepMinutes: Int,
        now: Instant,
    ): Instant? {
        if (nextAlarm == null) return null
        val sleep = sleepMinutes.coerceIn(MIN_SLEEP_MINUTES, MAX_SLEEP_MINUTES).toLong()
        val at = nextAlarm.minus(Duration.ofMinutes(sleep)).minus(WIND_DOWN)
        return at.takeIf { it.isAfter(now) }
    }
}

/** One-off nap timer (R-501): 5–90 minutes, rings like a normal alarm. */
object NapPlanner {
    const val MIN_MINUTES: Int = 5
    const val MAX_MINUTES: Int = 90
    val PRESETS: List<Int> = listOf(10, 20, 30, 45, 60, 90)

    fun endsAt(
        minutes: Int,
        now: Instant,
    ): Instant {
        require(minutes in MIN_MINUTES..MAX_MINUTES) { "Nap must be $MIN_MINUTES–$MAX_MINUTES minutes" }
        return now.plus(Duration.ofMinutes(minutes.toLong()))
    }
}
