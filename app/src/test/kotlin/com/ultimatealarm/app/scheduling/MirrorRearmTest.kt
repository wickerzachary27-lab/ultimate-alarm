package com.ultimatealarm.app.scheduling

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class MirrorRearmTest {
    private val now = 1_000_000L
    private val grace = 5_000L
    private val maxAge = 6 * 3_600_000L

    @Test
    fun aPastAlarmIsRungAsMissedAfterABoot() {
        val past = MirroredEvent(7, now - 600_000, AlarmEventKind.MAIN)
        assertThat(mirrorRearm(listOf(past), now, ringMissed = true, graceMillis = grace, maxAgeMillis = maxAge))
            .containsExactly(past to now + grace)
    }

    @Test
    fun aMissedRingOlderThanTheCapIsNotRungAfterABoot() {
        // Regression: after a locked boot, an alarm missed more than 6 h ago (phone off overnight, switched on in the
        // afternoon) rang at boot, although ADR-027 drops such rings; only the unlocked path dropped it.
        val stale = MirroredEvent(7, now - maxAge - 1, AlarmEventKind.MAIN)
        val edge = MirroredEvent(8, now - maxAge, AlarmEventKind.MAIN)
        assertThat(mirrorRearm(listOf(stale, edge), now, ringMissed = true, graceMillis = grace, maxAgeMillis = maxAge))
            .containsExactly(edge to now + grace)
    }

    @Test
    fun aClockOrZoneChangeDoesNotReRingAPastAlarm() {
        // Regression: a MAIN that already rang before first unlock rang again on every TIME_SET while still locked.
        val past = MirroredEvent(7, now - 600_000, AlarmEventKind.MAIN)
        val future = MirroredEvent(8, now + 60_000, AlarmEventKind.MAIN)
        assertThat(mirrorRearm(listOf(past, future), now, ringMissed = false, graceMillis = grace, maxAgeMillis = maxAge))
            .containsExactly(future to future.atMillis)
    }

    @Test
    fun futureRemindersAreKeptAndPastOnesDropped() {
        val pre = MirroredEvent(7, now + 60_000, AlarmEventKind.PRE_ALARM)
        val oldPre = MirroredEvent(7, now - 60_000, AlarmEventKind.WAKE_CHECK)
        assertThat(mirrorRearm(listOf(pre, oldPre), now, ringMissed = true, graceMillis = grace, maxAgeMillis = maxAge))
            .containsExactly(pre to pre.atMillis)
    }

    @Test
    fun aRingEndedWhileLockedConsumesItsFiredEvent() {
        // Regression: a dismissed locked ring stayed mirrored and rang again at the next locked boot or clock change.
        val fired = MirroredEvent(7, now - 60_000, AlarmEventKind.MAIN)
        val other = MirroredEvent(8, now - 60_000, AlarmEventKind.MAIN)
        val upcoming = MirroredEvent(7, now + 60_000, AlarmEventKind.PRE_ALARM)
        assertThat(consumeFired(listOf(fired, other, upcoming), 7, AlarmEventKind.MAIN, now)).containsExactly(other, upcoming)
    }

    @Test
    fun consumingNeverDropsAnUpcomingEvent() {
        val upcoming = MirroredEvent(7, now + 60_000, AlarmEventKind.SNOOZE)
        assertThat(consumeFired(listOf(upcoming), 7, AlarmEventKind.SNOOZE, now)).containsExactly(upcoming)
    }
}
