package com.ultimatealarm.app.data

import com.google.common.truth.Truth.assertThat
import com.ultimatealarm.domain.challenge.ChallengePlan
import com.ultimatealarm.domain.challenge.ChallengeType
import com.ultimatealarm.domain.challenge.Difficulty
import com.ultimatealarm.domain.model.ActivityMode
import com.ultimatealarm.domain.model.Alarm
import com.ultimatealarm.domain.model.OcrMode
import com.ultimatealarm.domain.model.RegisteredCode
import com.ultimatealarm.domain.model.VibrationPattern
import com.ultimatealarm.domain.schedule.AlarmSchedule
import com.ultimatealarm.domain.schedule.SnoozePolicy
import com.ultimatealarm.domain.schedule.WakeUpCheckPolicy
import org.junit.Test
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalTime

class AlarmMapperTest {
    @Test
    fun roundTrip() {
        val a =
            Alarm(
                id = 7,
                schedule =
                    AlarmSchedule(
                        LocalTime.of(6, 45),
                        setOf(DayOfWeek.MONDAY, DayOfWeek.SUNDAY),
                        skipUntil = Instant.ofEpochMilli(123_000),
                        snoozedUntil = Instant.ofEpochMilli(456_000),
                        preAlarmMinutes = 10,
                    ),
                label = "Gym",
                difficulty = Difficulty.HARD,
                plan = ChallengePlan.Chain(listOf(ChallengeType.COLOR_HUNT, ChallengeType.MATH)),
                backup = ChallengeType.MEMORY,
                snooze = SnoozePolicy(2, listOf(9, 4), challengeToSnooze = true),
                snoozeCount = 1,
                wakeUpCheck = WakeUpCheckPolicy(enabled = true, delayMinutes = 3),
                rampSeconds = 60,
                vibration = VibrationPattern.HEARTBEAT,
                soundUri = "content://x",
                sunrise = true,
                registeredText = "colgate",
                registeredCode = RegisteredCode("123", 32),
                ocrMode = OcrMode.REGISTERED_TEXT,
            )
        assertThat(AlarmMapper.toDomain(AlarmMapper.toEntity(a))).isEqualTo(a)
    }

    /** Regression: Single's `type` property clashed with the JSON class discriminator, so no alarm could be saved. */
    @Test
    fun everyPlanKindRoundTrips() {
        val plans =
            listOf(
                ChallengePlan.Single(ChallengeType.MATH),
                ChallengePlan.Single(ChallengeType.COLOR_HUNT),
                ChallengePlan.Chain(listOf(ChallengeType.OCR, ChallengeType.MATH)),
                ChallengePlan.RandomOf(setOf(ChallengeType.SHAKE, ChallengeType.MEMORY)),
            )
        plans.forEach { plan ->
            val alarm = Alarm(schedule = AlarmSchedule(LocalTime.of(6, 30)), plan = plan)
            assertThat(AlarmMapper.toDomain(AlarmMapper.toEntity(alarm)).plan).isEqualTo(plan)
        }
    }

    @Test
    fun activitySettingsRoundTripAndDegrade() {
        val a = Alarm(schedule = AlarmSchedule(LocalTime.NOON), activityMode = ActivityMode.SQUATS, activitySteps = 200)
        assertThat(AlarmMapper.toDomain(AlarmMapper.toEntity(a))).isEqualTo(a)
        val bad = AlarmMapper.toEntity(a).copy(activityMode = "CARTWHEELS", activitySteps = 9_999)
        val d = AlarmMapper.toDomain(bad)
        assertThat(d.activityMode).isEqualTo(ActivityMode.STEPS)
        assertThat(d.activitySteps).isNull()
    }

    @Test
    fun corruptValuesDegradeSafely() {
        val e =
            AlarmEntity(hour = 7, minute = 0, planJson = "{bad", snoozeJson = "", wakeUpCheckJson = "x", difficulty = "??", vibration = "?")
        val a = AlarmMapper.toDomain(e)
        assertThat(a.plan).isEqualTo(ChallengePlan.Single(ChallengeType.MATH))
        assertThat(a.difficulty).isEqualTo(Difficulty.NORMAL)
        assertThat(a.snooze).isEqualTo(SnoozePolicy())
    }

    @Test
    fun maskRoundTrip() {
        for (mask in 0 until 128) {
            assertThat(AlarmMapper.daysToMask(AlarmMapper.maskToDays(mask))).isEqualTo(mask)
        }
    }
}
