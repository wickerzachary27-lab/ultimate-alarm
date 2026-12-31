package com.ultimatealarm.app.ring

import android.content.pm.ServiceInfo
import android.os.Build
import com.ultimatealarm.app.scheduling.AlarmEventKind
import com.ultimatealarm.app.scheduling.RingingRecord

/**
 * The foreground service types a ring asks Android [sdk] for, one after the other until one is accepted (ADR-036).
 * `mediaPlayback` says what the service does, but Android 15+ refuses it for a while after a restart.
 * `systemExempted` is Android's own type for alarm clocks (API 34+) and is accepted then too.
 */
fun ringForegroundTypes(sdk: Int): List<Int> =
    when {
        sdk >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE ->
            listOf(ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK, ServiceInfo.FOREGROUND_SERVICE_TYPE_SYSTEM_EXEMPTED)
        sdk >= Build.VERSION_CODES.Q -> listOf(ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
        else -> listOf(0)
    }

/** What a finishing ring does to its stored alarm (R-101). */
enum class RingFinishPlan {
    /** The ring belongs to no stored alarm (test, nap). */
    NONE,

    /** Apply the dismissal to the loaded alarm now. */
    APPLY,

    /** The alarm is not loaded (locked storage, slow load): record the dismissal for the next unlocked reschedule. */
    DEFER,
    ;

    companion object {
        fun of(
            alarmId: Long,
            loaded: Boolean,
        ): RingFinishPlan =
            when {
                loaded -> APPLY
                alarmId < 0 -> NONE
                else -> DEFER
            }
    }
}

/** What a ring that fires while another one is ringing does. */
enum class MergedRingPlan {
    /** Covered by the current ring: its own alarm firing again, or a rescue (which only exists to keep a ring going). */
    MERGE,

    /** Another alarm: ring it, with its own challenge, once the current ring ends. */
    QUEUE,
    ;

    companion object {
        fun of(
            currentAlarmId: Long,
            incomingAlarmId: Long,
            incomingKind: AlarmEventKind,
        ): MergedRingPlan = if (incomingAlarmId == currentAlarmId || incomingKind == AlarmEventKind.RESCUE) MERGE else QUEUE
    }
}

/** How a snooze ends, given whether storing it and re-arming worked. Never silence without a snooze armed (R-104, R-144). */
enum class SnoozeOutcome {
    /** Stored and re-armed: stop ringing. */
    STOP,

    /** Stored, but the reschedule failed: arm the snooze event directly, then stop. */
    ARM_DIRECT,

    /** Not stored: a later reschedule would drop the snooze, so refuse it and keep ringing. */
    KEEP_RINGING,
    ;

    companion object {
        fun of(
            saved: Boolean,
            rescheduled: Boolean,
        ): SnoozeOutcome =
            when {
                !saved -> KEEP_RINGING
                !rescheduled -> ARM_DIRECT
                else -> STOP
            }
    }
}

/**
 * Whether a ring ends before first unlock. A ring that started locked can end after the user unlocked mid-ring;
 * the unlock's reschedule then already re-armed the still-enabled alarm, so the dismissal must be applied now,
 * not left for a later reschedule (which might only come when that alarm fires again).
 */
fun ringEndsLocked(
    startedLocked: Boolean,
    unlockedNow: Boolean,
): Boolean = startedLocked && !unlockedNow

/** How a ring that starts with nothing ringing in this process treats the ring a killed process left behind. */
object RingStart {
    /**
     * A rescue of the alarm whose ring was cut short carries that ring on: same kind (so a locked dismiss consumes
     * the event that rang), start time and history event.
     */
    fun carriedOn(
        alarmId: Long,
        fired: AlarmEventKind,
        interrupted: RingingRecord?,
    ): RingingRecord? = interrupted?.takeIf { fired == AlarmEventKind.RESCUE && it.alarmId == alarmId }

    /** Another alarm's interrupted ring: queue it to ring after this one instead of overwriting it (never lost). */
    fun displaced(
        alarmId: Long,
        interrupted: RingingRecord?,
    ): RingingRecord? = interrupted?.takeIf { it.alarmId != alarmId }
}
