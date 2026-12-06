package com.ultimatealarm.app.scheduling

import com.ultimatealarm.domain.challenge.DismissReason
import com.ultimatealarm.domain.model.Alarm
import com.ultimatealarm.domain.model.RingTransitions
import com.ultimatealarm.domain.schedule.WakeUpCheckPolicy
import kotlinx.serialization.Serializable
import java.time.Instant

/**
 * A dismissal whose alarm could not be updated when it happened: the ring ran before first unlock, or the alarm
 * did not load in time. Kept in device-protected storage and applied by the next unlocked reschedule (R-101).
 */
@Serializable
data class PendingDismiss(
    val alarmId: Long,
    val dismissedAtMillis: Long,
)

/** The stored alarms to save so that every pending dismissal is applied. */
fun pendingDismissUpdates(
    alarms: List<Alarm>,
    pending: List<PendingDismiss>,
): List<Alarm> =
    pending.mapNotNull { p ->
        alarms.firstOrNull { it.id == p.alarmId }?.let { RingTransitions.onDismissed(it, Instant.ofEpochMilli(p.dismissedAtMillis)) }
    }

/**
 * The pending dismissals a user's save of [savedId] supersedes: what they just set must not be disabled by an
 * older dismissal applied afterwards (an alarm is never silenced behind the user's back).
 */
fun supersededDismissals(
    pending: List<PendingDismiss>,
    savedId: Long,
): List<PendingDismiss> = pending.filter { it.alarmId == savedId }

/**
 * The wake-up check delay (minutes) of every alarm that has one. Mirrored into device-protected storage on each
 * reschedule, so a dismissal before first unlock, when the alarm itself cannot be read, still arms it (R-403).
 */
fun wakeCheckMinutes(alarms: List<Alarm>): Map<Long, Int> =
    alarms.filter { it.wakeUpCheck.enabled }.associate { it.id to it.wakeUpCheck.delayMinutes }

/**
 * When to ask "Are you up?" after a dismissal whose alarm could not be loaded, from the mirrored delays; null when
 * the alarm has no check or the ring was a test. A corrupt stored delay is clamped, never thrown.
 */
fun deferredWakeCheckAt(
    minutesByAlarm: Map<Long, Int>,
    alarmId: Long,
    dismissedAt: Instant,
    reason: DismissReason,
): Instant? =
    minutesByAlarm[alarmId]
        ?.takeIf { reason != DismissReason.TEST }
        ?.let { WakeUpCheckPolicy(enabled = true, delayMinutes = it.coerceIn(MIN_DELAY, MAX_DELAY)).checkAt(dismissedAt) }

private const val MIN_DELAY = 1
private const val MAX_DELAY = 60
