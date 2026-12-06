package com.ultimatealarm.app.data

import com.ultimatealarm.domain.challenge.DismissReason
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

    suspend fun ringEnded(
        eventId: Long,
        at: Instant,
        reason: DismissReason,
        startedAt: Instant,
    ) {
        dao.event(eventId)?.let {
            dao.updateEvent(
                it.copy(
                    dismissedAtMillis = at.toEpochMilli(),
                    dismissReason = reason.name,
                    challengeMillis = Duration.between(startedAt, at).toMillis(),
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

    suspend fun wakeCheck(
        alarmId: Long,
        passed: Boolean,
    ) {
        dao.events().firstOrNull { it.alarmId == alarmId }?.let { dao.updateEvent(it.copy(wakeCheckPassed = passed)) }
    }

    suspend fun color(entry: ColorHistoryEntity) = dao.insertColor(entry)

    /** Last time each target hex was used (R-307). */
    suspend fun colorLastUsed(): Map<String, Instant> =
        dao
            .colors()
            .groupBy { it.targetHex }
            .mapValues { (_, rows) -> Instant.ofEpochMilli(rows.maxOf { it.atMillis }) }
}
