package com.ultimatealarm.domain.backup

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
import org.junit.Assert.assertThrows
import org.junit.Test
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalTime

class BackupCodecTest {
    private val full =
        Alarm(
            id = 42,
            schedule =
                AlarmSchedule(
                    LocalTime.of(6, 30),
                    setOf(DayOfWeek.MONDAY, DayOfWeek.FRIDAY),
                    enabled = false,
                    snoozedUntil = Instant.EPOCH,
                    preAlarmMinutes = 10,
                ),
            label = "Gym",
            difficulty = Difficulty.HARD,
            plan = ChallengePlan.Chain(listOf(ChallengeType.COLOR_HUNT, ChallengeType.OCR)),
            backup = ChallengeType.MEMORY,
            snooze = SnoozePolicy(1, listOf(5), challengeToSnooze = true),
            snoozeCount = 1,
            wakeUpCheck = WakeUpCheckPolicy(enabled = true, delayMinutes = 3),
            rampSeconds = 90,
            vibration = VibrationPattern.HEARTBEAT,
            soundUri = "content://x",
            sunrise = true,
            registeredText = "Fresh milk",
            registeredCode = RegisteredCode("123", 32),
            ocrMode = OcrMode.REGISTERED_TEXT,
            activityMode = ActivityMode.SQUATS,
            activitySteps = 120,
        )

    @Test
    fun roundTripDropsIdAndTransientState() {
        val text = BackupCodec.encode(listOf(full, Alarm(schedule = AlarmSchedule(LocalTime.NOON))), mapOf("k" to "v"), "now")
        val r = BackupCodec.decode(text)
        assertThat(r.rejected).isEqualTo(0)
        assertThat(r.settings).containsExactly("k", "v")
        val expected = full.copy(id = 0, snoozeCount = 0, schedule = full.schedule.copy(snoozedUntil = null))
        assertThat(r.alarms[0]).isEqualTo(expected)
        assertThat(r.alarms[1].plan).isEqualTo(ChallengePlan.Single(ChallengeType.MATH))
        assertThat(text).contains(""""format": "ultimate-alarm-backup"""")
    }

    @Test
    fun invalidAlarmsAreSkippedUnknownKeysIgnored() {
        val text =
            """
            {"format":"ultimate-alarm-backup","version":1,"future":true,
             "alarms":[{"time":"07:00"},{"time":"07:00:30"},{"time":"08:00","rampSeconds":999},{"time":"nope"}]}
            """.trimIndent()
        val r = BackupCodec.decode(text)
        assertThat(r.alarms).hasSize(1)
        assertThat(r.rejected).isEqualTo(3)
    }

    @Test
    fun rejectsForeignOrNewerFiles() {
        assertThrows(BackupException::class.java) { BackupCodec.decode("not json") }
        assertThrows(BackupException::class.java) { BackupCodec.decode("""{"format":"other"}""") }
        assertThrows(BackupException::class.java) { BackupCodec.decode("""{"format":"ultimate-alarm-backup","version":99}""") }
    }

    @Test
    fun aStructurallyInvalidAlarmIsSkippedNotFatal() {
        // Regression: one alarm with an unknown enum or wrong type rejected the whole file.
        val text =
            """
            {"format":"ultimate-alarm-backup","version":1,
             "alarms":[{"time":"07:00"},{"time":"08:00","difficulty":"IMPOSSIBLE"},{"time":"09:00","days":"MONDAY"},
                       {"time":"10:00","plan":{"kind":"teleport"}},"garbage",{"time":"11:00"}]}
            """.trimIndent()
        val r = BackupCodec.decode(text)
        assertThat(r.alarms.map { it.schedule.time.hour }).containsExactly(7, 11)
        assertThat(r.rejected).isEqualTo(4)
    }

    @Test
    fun oneBadSettingDoesNotDropTheOthers() {
        val text =
            """
            {"format":"ultimate-alarm-backup","version":1,
             "settings":{"bedtime_enabled":"true","sleep_minutes":480,"nested":{"a":1},"list":[1]}}
            """.trimIndent()
        val r = BackupCodec.decode(text)
        assertThat(r.settings).containsExactly("bedtime_enabled", "true", "sleep_minutes", "480")
    }

    @Test
    fun formatIsRequired() {
        // Regression: `{}` decoded as an empty but valid backup because `format` had a default.
        assertThrows(BackupException::class.java) { BackupCodec.decode("{}") }
        assertThrows(BackupException::class.java) { BackupCodec.decode("""{"alarms":[{"time":"07:00"}]}""") }
        assertThrows(BackupException::class.java) { BackupCodec.decode("[]") }
        assertThrows(BackupException::class.java) { BackupCodec.decode("""{"format":"ultimate-alarm-backup","alarms":{}}""") }
    }

    @Test
    fun importSkipsDuplicates() {
        val a = Alarm(schedule = AlarmSchedule(LocalTime.of(7, 0)), label = "A")
        val b = Alarm(schedule = AlarmSchedule(LocalTime.of(8, 0)), label = "B")
        assertThat(BackupCodec.newOnly(listOf(a, b, b), listOf(a.copy(id = 5)))).containsExactly(b)
    }
}
