package com.ultimatealarm.app.scheduling

/** Kinds of scheduled events. Ordinal participates in PendingIntent request codes: append only. */
enum class AlarmEventKind {
    MAIN,
    SNOOZE,
    PRE_ALARM,
    WAKE_CHECK,
    WAKE_CHECK_DEADLINE,
    TEST,
    ;

    /** Whether this event starts the full ringing flow with a challenge. */
    val rings: Boolean get() = this == MAIN || this == SNOOZE || this == WAKE_CHECK_DEADLINE || this == TEST

    companion object {
        fun requestCode(
            alarmId: Long,
            kind: AlarmEventKind,
        ): Int = (alarmId * entries.size + kind.ordinal).toInt()
    }
}
