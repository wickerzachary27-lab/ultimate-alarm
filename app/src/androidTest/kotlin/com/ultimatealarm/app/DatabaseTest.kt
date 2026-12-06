package com.ultimatealarm.app

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.common.truth.Truth.assertThat
import com.ultimatealarm.app.data.AlarmRepository
import com.ultimatealarm.app.data.AppDatabase
import com.ultimatealarm.app.data.StatsRecorder
import com.ultimatealarm.domain.challenge.ChallengePlan
import com.ultimatealarm.domain.challenge.ChallengeType
import com.ultimatealarm.domain.challenge.DismissReason
import com.ultimatealarm.domain.model.Alarm
import com.ultimatealarm.domain.schedule.AlarmSchedule
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.runner.RunWith
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalTime

@RunWith(AndroidJUnit4::class)
class DatabaseTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun saveLoadAndStats() =
        runBlocking {
            val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
            val repo = AlarmRepository(db.alarmDao())
            val alarm =
                Alarm(
                    schedule = AlarmSchedule(LocalTime.of(6, 30), setOf(DayOfWeek.MONDAY)),
                    plan = ChallengePlan.Chain(listOf(ChallengeType.MATH, ChallengeType.MEMORY)),
                )
            val id = repo.save(alarm)
            assertThat(repo.get(id)).isEqualTo(alarm.copy(id = id))
            val stats = StatsRecorder(db.statsDao())
            val t0 = Instant.parse("2026-01-01T07:00:00Z")
            val ev = stats.ringStarted(id, t0)
            stats.snoozed(ev)
            stats.ringEnded(ev, t0.plusSeconds(90), DismissReason.CHALLENGE, t0)
            val row = db.statsDao().event(ev)!!
            assertThat(row.snoozes).isEqualTo(1)
            assertThat(row.challengeMillis).isEqualTo(90_000)
            assertThat(row.dismissReason).isEqualTo("CHALLENGE")
            db.close()
        }
}
