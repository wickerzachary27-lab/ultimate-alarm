package com.ultimatealarm.domain.wake

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class PreAlarmPolicyTest {
    @Test
    fun aPreAlarmNeverPlaysOverARingingAlarm() {
        // Regression: another alarm's pre-alarm replaced the ringing alarm's vibration and, on stop, cancelled it.
        assertThat(PreAlarmPolicy.shouldPlay(alarmRinging = true)).isFalse()
        assertThat(PreAlarmPolicy.shouldPlay(alarmRinging = false)).isTrue()
    }

    @Test
    fun stoppingAPreAlarmLeavesARingingAlarmsVibrationAlone() {
        assertThat(PreAlarmPolicy.mayCancelVibration(alarmRinging = true)).isFalse()
        assertThat(PreAlarmPolicy.mayCancelVibration(alarmRinging = false)).isTrue()
    }
}
