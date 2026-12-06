package com.ultimatealarm.app.scheduling

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class RestoreRearmTest {
    @Test
    fun theReArmAfterARestoreIsAnAlarmClockWheneverExactAlarmsAreAllowed() {
        // Regression: the re-arm used an inexact alarm, which the NEVER standby bucket of a freshly restored,
        // never-opened app may hold back until the app is opened, after the restored alarms were due.
        assertThat(RestoreRearm.mode(canScheduleExact = true)).isEqualTo(RestoreRearm.Mode.ALARM_CLOCK)
    }

    @Test
    fun withoutExactAlarmsTheReArmFallsBackToInexactRatherThanNothing() {
        assertThat(RestoreRearm.mode(canScheduleExact = false)).isEqualTo(RestoreRearm.Mode.INEXACT)
    }
}
