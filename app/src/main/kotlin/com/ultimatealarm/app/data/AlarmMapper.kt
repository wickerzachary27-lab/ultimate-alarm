package com.ultimatealarm.app.data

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
import kotlinx.serialization.json.Json
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalTime

/** Maps between Room rows and domain [Alarm]. Unknown enum values degrade to safe defaults. */
object AlarmMapper {
    val json: Json =
        Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
            // Not "type": ChallengePlan.Single has a property of that name (see AlarmMapperTest).
            classDiscriminator = "kind"
        }

    fun toDomain(e: AlarmEntity): Alarm =
        Alarm(
            id = e.id,
            schedule =
                AlarmSchedule(
                    time = LocalTime.of(e.hour, e.minute),
                    repeatDays = maskToDays(e.repeatMask),
                    enabled = e.enabled,
                    skipUntil = e.skipUntilMillis?.let(Instant::ofEpochMilli),
                    snoozedUntil = e.snoozedUntilMillis?.let(Instant::ofEpochMilli),
                    preAlarmMinutes = e.preAlarmMinutes,
                ),
            label = e.label,
            difficulty = enumOr(e.difficulty, Difficulty.NORMAL),
            plan =
                runCatching { json.decodeFromString<ChallengePlan>(e.planJson) }
                    .getOrDefault(ChallengePlan.Single(ChallengeType.MATH)),
            backup = enumOr(e.backupChallenge, ChallengeType.MATH),
            snooze = runCatching { json.decodeFromString<SnoozePolicy>(e.snoozeJson) }.getOrDefault(SnoozePolicy()),
            snoozeCount = e.snoozeCount,
            wakeUpCheck =
                runCatching { json.decodeFromString<WakeUpCheckPolicy>(e.wakeUpCheckJson) }
                    .getOrDefault(WakeUpCheckPolicy()),
            rampSeconds = e.rampSeconds.coerceIn(0, Alarm.MAX_RAMP_SECONDS),
            vibration = enumOr(e.vibration, VibrationPattern.STANDARD),
            soundUri = e.soundUri,
            sunrise = e.sunrise,
            registeredText = e.registeredText,
            registeredCode = e.registeredCode?.let { RegisteredCode(it, e.registeredCodeFormat ?: 0) },
            ocrMode = enumOr(e.ocrMode, OcrMode.WORD_HUNT),
            activityMode = enumOr(e.activityMode, ActivityMode.STEPS),
            activitySteps = e.activitySteps?.takeIf { it in Alarm.MIN_STEPS..Alarm.MAX_STEPS },
        )

    fun toEntity(a: Alarm): AlarmEntity =
        AlarmEntity(
            id = a.id,
            hour = a.schedule.time.hour,
            minute = a.schedule.time.minute,
            repeatMask = daysToMask(a.schedule.repeatDays),
            enabled = a.schedule.enabled,
            label = a.label,
            skipUntilMillis = a.schedule.skipUntil?.toEpochMilli(),
            snoozedUntilMillis = a.schedule.snoozedUntil?.toEpochMilli(),
            snoozeCount = a.snoozeCount,
            preAlarmMinutes = a.schedule.preAlarmMinutes,
            sunrise = a.sunrise,
            difficulty = a.difficulty.name,
            planJson = json.encodeToString(ChallengePlan.serializer(), a.plan),
            backupChallenge = a.backup.name,
            snoozeJson = json.encodeToString(SnoozePolicy.serializer(), a.snooze),
            wakeUpCheckJson = json.encodeToString(WakeUpCheckPolicy.serializer(), a.wakeUpCheck),
            rampSeconds = a.rampSeconds,
            vibration = a.vibration.name,
            soundUri = a.soundUri,
            registeredText = a.registeredText,
            registeredCode = a.registeredCode?.value,
            registeredCodeFormat = a.registeredCode?.format,
            ocrMode = a.ocrMode.name,
            activityMode = a.activityMode.name,
            activitySteps = a.activitySteps,
        )

    fun daysToMask(days: Set<DayOfWeek>): Int = days.fold(0) { acc, d -> acc or (1 shl (d.value - 1)) }

    fun maskToDays(mask: Int): Set<DayOfWeek> = DayOfWeek.entries.filter { mask and (1 shl (it.value - 1)) != 0 }.toSet()

    private inline fun <reified T : Enum<T>> enumOr(
        name: String,
        default: T,
    ): T = enumValues<T>().firstOrNull { it.name == name } ?: default
}
