package com.ultimatealarm.domain.wake

/** Pre-alarm rules (R-401): a gentle wake that must never disturb an alarm that is already ringing. */
object PreAlarmPolicy {
    /**
     * Whether a pre-alarm that fires now should play at all. While another alarm rings, its soft sound
     * would mix in and its gentle waveform would replace the ringing alarm's vibration.
     */
    fun shouldPlay(alarmRinging: Boolean): Boolean = !alarmRinging

    /** Whether stopping the pre-alarm may cancel the app's vibration (which may be the ringing alarm's). */
    fun mayCancelVibration(alarmRinging: Boolean): Boolean = !alarmRinging
}
