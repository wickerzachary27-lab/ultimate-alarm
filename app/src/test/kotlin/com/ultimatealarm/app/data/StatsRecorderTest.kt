package com.ultimatealarm.app.data

import com.google.common.truth.Truth.assertThat
import com.ultimatealarm.domain.challenge.DismissReason
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Test
import java.time.Instant

class StatsRecorderTest {
    private class FakeDao : StatsDao {
        val rows = mutableMapOf<Long, WakeEventEntity>()

        override suspend fun insertEvent(event: WakeEventEntity): Long {
            val id = rows.size + 1L
            rows[id] = event.copy(id = id)
            return id
        }

        override suspend fun updateEvent(event: WakeEventEntity) {
            rows[event.id] = event
        }

        override suspend fun event(id: Long) = rows[id]

        override fun observeEvents(): Flow<List<WakeEventEntity>> = flowOf(rows.values.toList())

        override suspend fun events() = rows.values.sortedByDescending { it.firedAtMillis }

        override suspend fun insertColor(entry: ColorHistoryEntity) = Unit

        override fun observeColors(): Flow<List<ColorHistoryEntity>> = flowOf(emptyList())

        override suspend fun colors() = emptyList<ColorHistoryEntity>()
    }

    private val t0 = Instant.parse("2026-12-06T06:00:00Z")

    @Test
    fun anEscapeOnTheWakeCheckReRingIsRecordedOnTheMorningsWakeUp() =
        runBlocking {
            // Regression: the "Are you up?" re-ring had no event, so escaping it left the day counted as good.
            val dao = FakeDao()
            val stats = StatsRecorder(dao)
            val id = stats.ringStarted(7, t0)
            stats.ringEnded(id, t0.plusSeconds(60), DismissReason.CHALLENGE, t0)
            val reRing = stats.wakeCheck(7, passed = false)
            assertThat(reRing).isEqualTo(id)
            stats.snoozed(reRing!!)
            stats.ringEnded(reRing, t0.plusSeconds(400), DismissReason.ESCAPE_LONG_PRESS, t0.plusSeconds(300))
            val row = dao.rows.getValue(id)
            assertThat(dao.rows).hasSize(1)
            assertThat(row.dismissReason).isEqualTo(DismissReason.ESCAPE_LONG_PRESS.name)
            assertThat(row.wakeCheckPassed).isFalse()
            assertThat(row.snoozes).isEqualTo(1)
            assertThat(row.challengeMillis).isEqualTo(60_000) // the morning's challenge time is kept
        }

    @Test
    fun aLaterChallengeNeverHidesAnEarlierEscape() =
        runBlocking {
            val dao = FakeDao()
            val stats = StatsRecorder(dao)
            val id = stats.ringStarted(7, t0)
            stats.ringEnded(id, t0.plusSeconds(60), DismissReason.ESCAPE_TIMEOUT, t0)
            stats.ringEnded(id, t0.plusSeconds(400), DismissReason.CHALLENGE, t0.plusSeconds(300))
            assertThat(dao.rows.getValue(id).dismissReason).isEqualTo(DismissReason.ESCAPE_TIMEOUT.name)
        }

    @Test
    fun noWakeUpToAttachToReturnsNull() =
        runBlocking {
            assertThat(StatsRecorder(FakeDao()).wakeCheck(7, passed = false)).isNull()
        }
}
