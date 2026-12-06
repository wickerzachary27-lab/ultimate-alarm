package com.ultimatealarm.app

import android.Manifest
import android.app.PendingIntent
import android.os.Build
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.common.truth.Truth.assertThat
import com.ultimatealarm.app.data.AlarmRepository
import com.ultimatealarm.app.data.AppDatabase
import com.ultimatealarm.app.scheduling.AlarmEventKind
import com.ultimatealarm.app.scheduling.AndroidAlarmScheduler
import com.ultimatealarm.app.scheduling.RestoreRearm
import com.ultimatealarm.domain.model.Alarm
import com.ultimatealarm.domain.schedule.AlarmSchedule
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalTime

/**
 * Regression: alarms restored by Auto Backup / device transfer were never armed. A row written straight into the
 * app's DB (as a restore does, bypassing the coordinator) must be armed by the re-arm the restore hook requests.
 */
@RunWith(AndroidJUnit4::class)
class RestoreRearmTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext

    @Test
    fun reArmAfterRestoreArmsAlarmsWrittenStraightIntoTheDb() = reArmsAfter { context.sendBroadcast(RestoreRearm.intent(context)) }

    @Test
    fun theRestoreHooksAlarmClockReArmFiresAndArmsTheAlarms() = reArmsAfter { RestoreRearm.request(context) }

    private fun reArmsAfter(trigger: () -> Unit) =
        runBlocking {
            if (Build.VERSION.SDK_INT >= 31) {
                instrumentation.uiAutomation
                    .executeShellCommand("appops set ${context.packageName} SCHEDULE_EXACT_ALARM allow")
                    .close()
            }
            if (Build.VERSION.SDK_INT >= 33) {
                instrumentation.uiAutomation.grantRuntimePermission(context.packageName, Manifest.permission.POST_NOTIFICATIONS)
            }
            val db = Room.databaseBuilder(context, AppDatabase::class.java, AppDatabase.NAME).build()
            val repository = AlarmRepository(db.alarmDao())
            val time =
                LocalTime
                    .now()
                    .plusHours(5)
                    .withSecond(0)
                    .withNano(0)
            val id = repository.save(Alarm(schedule = AlarmSchedule(time)))
            val scheduler = AndroidAlarmScheduler(context)
            scheduler.cancel(id, AlarmEventKind.MAIN)

            fun armed() = AndroidAlarmScheduler.operationIntent(context, id, AlarmEventKind.MAIN, PendingIntent.FLAG_NO_CREATE) != null
            assertThat(armed()).isFalse()

            trigger()
            val end = System.currentTimeMillis() + 30_000
            while (!armed() && System.currentTimeMillis() < end) Thread.sleep(250)
            try {
                assertThat(armed()).isTrue()
            } finally {
                scheduler.cancel(id, AlarmEventKind.MAIN)
                repository.delete(id)
                db.close()
            }
        }
}
