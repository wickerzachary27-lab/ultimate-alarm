package com.ultimatealarm.domain.backup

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
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull
import java.time.DayOfWeek
import java.time.LocalTime

/** File format of a JSON backup (R-503). Field names are a public, versioned contract. */
@Serializable
data class BackupFile(
    val format: String = FORMAT,
    val version: Int = VERSION,
    val exportedAt: String = "",
    val alarms: List<BackupAlarm> = emptyList(),
    val settings: Map<String, String> = emptyMap(),
) {
    companion object {
        const val FORMAT: String = "ultimate-alarm-backup"
        const val VERSION: Int = 1
    }
}

/** An alarm without its database id or transient state (snooze, skip). */
@Serializable
data class BackupAlarm(
    val time: String,
    val days: List<DayOfWeek> = emptyList(),
    val enabled: Boolean = true,
    val preAlarmMinutes: Int = 0,
    val label: String = "",
    val difficulty: Difficulty = Difficulty.NORMAL,
    val plan: ChallengePlan = ChallengePlan.Single(ChallengeType.MATH),
    val backup: ChallengeType = ChallengeType.MATH,
    val snooze: SnoozePolicy = SnoozePolicy(),
    val wakeUpCheck: WakeUpCheckPolicy = WakeUpCheckPolicy(),
    val rampSeconds: Int = 30,
    val vibration: VibrationPattern = VibrationPattern.STANDARD,
    @SerialName("sound") val soundUri: String? = null,
    val sunrise: Boolean = false,
    val registeredText: String? = null,
    val registeredCode: RegisteredCode? = null,
    val ocrMode: OcrMode = OcrMode.WORD_HUNT,
    val activityMode: ActivityMode = ActivityMode.STEPS,
    val activitySteps: Int? = null,
)

/** Result of reading a backup: the alarms that could be restored and how many were rejected. */
data class RestoreResult(
    val alarms: List<Alarm>,
    val settings: Map<String, String>,
    val rejected: Int,
)

class BackupException(
    message: String,
    cause: Throwable? = null,
) : Exception(message, cause)

object BackupCodec {
    private val json =
        Json {
            prettyPrint = true
            ignoreUnknownKeys = true
            encodeDefaults = true
            classDiscriminator = "kind"
        }

    fun encode(
        alarms: List<Alarm>,
        settings: Map<String, String>,
        exportedAt: String,
    ): String =
        json.encodeToString(
            BackupFile.serializer(),
            BackupFile(exportedAt = exportedAt, alarms = alarms.map(::toBackup), settings = settings),
        )

    /**
     * Parses a backup. A file that is not a backup, or from a newer version, throws [BackupException]; single
     * alarms with invalid values (e.g. out-of-range numbers) are skipped and counted, not fatal.
     */
    fun decode(text: String): RestoreResult {
        // Two stages: the envelope must be right, but each alarm is decoded on its own so one bad entry
        // (unknown enum, wrong type, out-of-range value) is skipped and counted instead of failing the import.
        val root =
            try {
                json.parseToJsonElement(text) as? JsonObject
            } catch (e: SerializationException) {
                throw BackupException("Not a valid backup file", e)
            }
        val format = (root?.get("format") as? JsonPrimitive)?.takeIf { it.isString }?.content
        val version = (root?.get("version") as? JsonPrimitive)?.intOrNull ?: BackupFile.VERSION
        val alarms = root?.get("alarms") ?: JsonArray(emptyList())
        val problem =
            when {
                root == null || format != BackupFile.FORMAT -> "Not an Ultimate Alarm backup"
                version > BackupFile.VERSION -> "Backup is from a newer app version"
                alarms !is JsonArray -> "Not a valid backup file"
                else -> null
            }
        if (problem != null || alarms !is JsonArray) throw BackupException(problem ?: "Not a valid backup file")
        val restored =
            alarms.mapNotNull {
                runCatching {
                    fromBackup(
                        json.decodeFromJsonElement(BackupAlarm.serializer(), it),
                    )
                }.getOrNull()
            }
        // Entry by entry: a hand-edited number is read as text; a nested value is skipped without losing the rest.
        val settings =
            (root?.get("settings") as? JsonObject)
                .orEmpty()
                .mapNotNull { (k, v) -> (v as? JsonPrimitive)?.takeIf { it !is JsonNull }?.let { k to it.content } }
                .toMap()
        return RestoreResult(restored, settings, alarms.size - restored.size)
    }

    /** Alarms already present (same schedule, label and challenges) are not imported twice. */
    fun newOnly(
        incoming: List<Alarm>,
        existing: List<Alarm>,
    ): List<Alarm> {
        val keys = existing.map { identity(it) }.toSet()
        return incoming.filter { identity(it) !in keys }.distinctBy { identity(it) }
    }

    private fun identity(a: Alarm) = listOf(a.schedule.time, a.schedule.repeatDays, a.label, a.plan, a.difficulty)

    private fun toBackup(a: Alarm) =
        BackupAlarm(
            time = a.schedule.time.toString(),
            days = a.schedule.repeatDays.sorted(),
            enabled = a.schedule.enabled,
            preAlarmMinutes = a.schedule.preAlarmMinutes,
            label = a.label,
            difficulty = a.difficulty,
            plan = a.plan,
            backup = a.backup,
            snooze = a.snooze,
            wakeUpCheck = a.wakeUpCheck,
            rampSeconds = a.rampSeconds,
            vibration = a.vibration,
            soundUri = a.soundUri,
            sunrise = a.sunrise,
            registeredText = a.registeredText,
            registeredCode = a.registeredCode,
            ocrMode = a.ocrMode,
            activityMode = a.activityMode,
            activitySteps = a.activitySteps,
        )

    private fun fromBackup(b: BackupAlarm) =
        Alarm(
            schedule = AlarmSchedule(LocalTime.parse(b.time), b.days.toSet(), b.enabled, preAlarmMinutes = b.preAlarmMinutes),
            label = b.label,
            difficulty = b.difficulty,
            plan = b.plan,
            backup = b.backup,
            snooze = b.snooze,
            wakeUpCheck = b.wakeUpCheck,
            rampSeconds = b.rampSeconds,
            vibration = b.vibration,
            soundUri = b.soundUri,
            sunrise = b.sunrise,
            registeredText = b.registeredText,
            registeredCode = b.registeredCode,
            ocrMode = b.ocrMode,
            activityMode = b.activityMode,
            activitySteps = b.activitySteps,
        )
}
