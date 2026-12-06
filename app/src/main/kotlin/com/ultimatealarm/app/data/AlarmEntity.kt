package com.ultimatealarm.app.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/** Persistent alarm. Complex settings are stored as JSON (see [AlarmMapper]). */
@Entity(tableName = "alarms")
data class AlarmEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val hour: Int,
    val minute: Int,
    /** Bit i set = repeat on ISO day-of-week (i+1). */
    val repeatMask: Int = 0,
    val enabled: Boolean = true,
    val label: String = "",
    val skipUntilMillis: Long? = null,
    val snoozedUntilMillis: Long? = null,
    val snoozeCount: Int = 0,
    val preAlarmMinutes: Int = 0,
    val sunrise: Boolean = false,
    val difficulty: String = "NORMAL",
    val planJson: String,
    val backupChallenge: String = "MATH",
    val snoozeJson: String,
    val wakeUpCheckJson: String,
    val rampSeconds: Int = 30,
    val vibration: String = "STANDARD",
    val soundUri: String? = null,
    val registeredText: String? = null,
    val registeredCode: String? = null,
    val registeredCodeFormat: Int? = null,
    val ocrMode: String = "WORD_HUNT",
    @ColumnInfo(defaultValue = "STEPS") val activityMode: String = "STEPS",
    val activitySteps: Int? = null,
)

/** One ringing, from fire to final dismissal (stats, R-502). */
@Entity(tableName = "wake_events")
data class WakeEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val alarmId: Long,
    val firedAtMillis: Long,
    val dismissedAtMillis: Long? = null,
    val dismissReason: String? = null,
    val challengeMillis: Long? = null,
    val snoozes: Int = 0,
    val challengeTypes: String = "",
    val failures: Int = 0,
    val wakeCheckPassed: Boolean? = null,
)

/** One Color Hunt attempt result (R-310). */
@Entity(tableName = "color_history")
data class ColorHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val atMillis: Long,
    val targetHex: String,
    val targetName: String,
    val sampledHex: String,
    val percent: Int,
    val deltaE: Double,
    val passed: Boolean,
)
