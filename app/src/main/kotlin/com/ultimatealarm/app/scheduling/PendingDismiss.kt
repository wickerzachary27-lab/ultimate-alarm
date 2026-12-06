package com.ultimatealarm.app.scheduling

import com.ultimatealarm.domain.model.Alarm
import com.ultimatealarm.domain.model.RingTransitions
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
