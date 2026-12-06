package com.ultimatealarm.app.ring

import com.ultimatealarm.app.scheduling.AlarmEventKind

/** What a starting ring writes to the wake-up history (R-502). */
enum class RingStatsPlan {
    /** Nothing: storage is locked, or the ring belongs to no stored alarm (test, nap). */
    NONE,

    /** A new wake-up event row. */
    NEW_EVENT,

    /** The "Are you up?" deadline passed: mark the last wake-up's check as missed; this re-ring is not a new wake-up. */
    WAKE_CHECK_MISSED,
    ;

    companion object {
        fun of(
            alarmId: Long,
            kind: AlarmEventKind,
            locked: Boolean,
        ): RingStatsPlan =
            when {
                locked || alarmId < 0 -> NONE
                kind == AlarmEventKind.WAKE_CHECK_DEADLINE -> WAKE_CHECK_MISSED
                else -> NEW_EVENT
            }
    }
}
