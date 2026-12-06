package com.ultimatealarm.app

import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.common.truth.Truth.assertThat
import com.ultimatealarm.app.data.AppDatabase
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Every schema version migrates to the current one without losing alarms. */
@RunWith(AndroidJUnit4::class)
class MigrationTest {
    @get:Rule
    val helper = MigrationTestHelper(InstrumentationRegistry.getInstrumentation(), AppDatabase::class.java)

    @Test
    fun v1ToV2KeepsAlarmsAndDefaultsActivityMode() {
        helper.createDatabase(DB, 1).use { db ->
            db.execSQL(
                "INSERT INTO alarms (id, hour, minute, repeatMask, enabled, label, snoozeCount, preAlarmMinutes, sunrise, " +
                    "difficulty, planJson, backupChallenge, snoozeJson, wakeUpCheckJson, rampSeconds, vibration, ocrMode) " +
                    "VALUES (7, 6, 45, 31, 1, 'work', 0, 0, 0, 'HARD', '{}', 'MATH', '{}', '{}', 30, 'STANDARD', 'WORD_HUNT')",
            )
        }
        helper.runMigrationsAndValidate(DB, 2, true).use { db ->
            db.query("SELECT hour, minute, label, activityMode, activitySteps FROM alarms WHERE id = 7").use { c ->
                assertThat(c.moveToFirst()).isTrue()
                assertThat(c.getInt(0)).isEqualTo(6)
                assertThat(c.getInt(1)).isEqualTo(45)
                assertThat(c.getString(2)).isEqualTo("work")
                assertThat(c.getString(3)).isEqualTo("STEPS")
                assertThat(c.isNull(4)).isTrue()
            }
        }
    }

    private companion object {
        const val DB = "migration-test.db"
    }
}
