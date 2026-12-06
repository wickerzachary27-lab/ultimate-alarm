package com.ultimatealarm.domain.model

import java.time.Duration
import java.time.Instant

/**
 * Crash safety while ringing (R-144). The ringing service keeps a rescue alarm-clock event armed
 * [RESCUE_DELAY] ahead and re-arms it every [HEARTBEAT]. If the process dies, the rescue fires and the alarm
 * rings again; on a clean stop the rescue is cancelled.
 */
object RingWatchdog {
    val HEARTBEAT: Duration = Duration.ofSeconds(60)
    val RESCUE_DELAY: Duration = Duration.ofSeconds(90)

    fun rescueAt(now: Instant): Instant = now.plus(RESCUE_DELAY)
}
