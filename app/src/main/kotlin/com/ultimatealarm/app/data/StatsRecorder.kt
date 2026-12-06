package com.ultimatealarm.app.data

import com.ultimatealarm.domain.challenge.DismissReason
import com.ultimatealarm.domain.stats.isEscape
import java.time.Duration
import java.time.Instant

/** Writes wake-up history rows (R-502). */
class StatsRecorder(
    private val dao: StatsDao,
) {
    suspend fun ringStarted(
        alarmId: Long,
        at: Instant,
    ): Long = dao.insertEvent(WakeEventEntity(alarmId = alarmId, firedAtMillis = at.toEpochMilli()))

    suspend fun snoozed(eventId: Long) {
        dao.event(eventId)?.let { dao.updateEvent(it.copy(snoozes = it.snoozes + 1)) }
    }

    /**
     * Records how a ring ended. The same row can end twice (the "Are you up?" re-ring attaches to the morning's
     * wake-up): an escape is never overwritten by a later challenge, and the first challenge time is kept.
     */
    suspend fun ringEnded(
        eventId: Long,
        at: Instant,
        reason: DismissReason,
        startedAt: Instant,
    ) {
        dao.event(eventId)?.let {
            val escapedBefore = it.dismissReason?.let { r -> runCatching { DismissReason.valueOf(r).isEscape }.getOrNull() } == true
            dao.updateEvent(
                it.copy(
                    dismissedAtMillis = at.toEpochMilli(),
                    dismissReason = if (escapedBefore) it.dismissReason else reason.name,
                    challengeMillis = it.challengeMillis ?: Duration.between(startedAt, at).toMillis(),
                ),
            )
        }
    }

    suspend fun challengeFinished(
        eventId: Long,
        types: String,
        failures: Int,
    ) {
        dao.event(eventId)?.let { dao.updateEvent(it.copy(challengeTypes = types, failures = failures)) }
    }

    /** Marks the alarm's latest wake-up as checked or missed; returns that event's id so a re-ring can attach to it. */
    suspend fun wakeCheck(
        alarmId: Long,
        passed: Boolean,
    ): Long? =
        dao.events().firstOrNull { it.alarmId == alarmId }?.let {
            dao.updateEvent(it.copy(wakeCheckPassed = passed))
            it.id
        }

    suspend fun color(entry: ColorHistoryEntity) = dao.insertColor(entry)

    /** Last time each target hex was used (R-307). */
    suspend fun colorLastUsed(): Map<String, Instant> =
        dao
            .colors()
            .groupBy { it.targetHex }
            .mapValues { (_, rows) -> Instant.ofEpochMilli(rows.maxOf { it.atMillis }) }
}
