package com.ultimatealarm.app.scheduling

/** Kinds of scheduled events. Ordinal participates in PendingIntent request codes: append only. */
enum class AlarmEventKind {
    MAIN,
    SNOOZE,
    PRE_ALARM,
    WAKE_CHECK,
    WAKE_CHECK_DEADLINE,
    TEST,
    NAP,
    BEDTIME,
    RESCUE,
    ;

    /** Whether this event starts the full ringing flow with a challenge. */
    val rings: Boolean get() =
        this == MAIN ||
            this == SNOOZE ||
            this == WAKE_CHECK_DEADLINE ||
            this == TEST ||
            this == NAP ||
            this == RESCUE

    /** Scheduled with setAlarmClock (ADR-003). Reminders are not alarms and must not show as the next alarm. */
    val isAlarmClock: Boolean get() = this != BEDTIME

    /** Scheduled outside [AlarmCoordinator.rescheduleAll]'s per-alarm pass, so the mirror must keep them. */
    val isOneOff: Boolean get() = this == WAKE_CHECK || this == WAKE_CHECK_DEADLINE || this == TEST || this == NAP || this == RESCUE

    companion object {
        /** Fixed so that appending a kind never changes existing request codes. */
        const val STRIDE: Int = 16

        fun requestCode(
            alarmId: Long,
            kind: AlarmEventKind,
        ): Int = (alarmId * STRIDE + kind.ordinal).toInt()
    }
}

/** Mirrored one-off events that are still upcoming; everything else is recomputed by a reschedule. */
fun retainedOneOffs(
    mirror: List<MirroredEvent>,
    nowMillis: Long,
): List<MirroredEvent> = mirror.filter { it.kind.isOneOff && it.atMillis > nowMillis }

/** Ids for events that belong to no stored alarm. Negative, so they never collide with Room ids. */
object NapTimer {
    const val ID: Long = -5L
}

object Bedtime {
    const val ID: Long = -6L
}

/** The next event that will actually ring, for the widget and Quick Settings tile (R-501). */
fun nextRinging(
    mirror: List<MirroredEvent>,
    nowMillis: Long,
): MirroredEvent? =
    mirror
        .filter {
            it.kind.rings && it.kind != AlarmEventKind.WAKE_CHECK_DEADLINE && it.kind != AlarmEventKind.RESCUE && it.atMillis > nowMillis
        }.minByOrNull { it.atMillis }
