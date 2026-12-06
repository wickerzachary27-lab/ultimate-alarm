package com.ultimatealarm.app.ring

import com.ultimatealarm.app.scheduling.AlarmEventKind

/** What a starting ring writes to the wake-up history (R-502). */
enum class RingStatsPlan {
    /** Nothing: storage is locked, or the ring belongs to no stored alarm (test, nap). */
    NONE,

    /** A new wake-up event row. */
    NEW_EVENT,

    /**
     * The "Are you up?" deadline passed: mark the last wake-up's check as missed and attach this re-ring to that
     * wake-up (an escape or snooze here still counts), rather than adding a new one.
     */
    WAKE_CHECK_MISSED,

    /** A ring resumed after the process was killed: keep writing to the event it already had. */
    RESUME,
    ;

    companion object {
        fun of(
            alarmId: Long,
            kind: AlarmEventKind,
            locked: Boolean,
            resumedEventId: Long? = null,
        ): RingStatsPlan =
            when {
                resumedEventId != null -> RESUME
                locked || alarmId < 0 -> NONE
                kind == AlarmEventKind.WAKE_CHECK_DEADLINE -> WAKE_CHECK_MISSED
                else -> NEW_EVENT
            }
    }
}
