package com.ultimatealarm.app

import android.Manifest
import android.app.AlarmManager
import android.os.Build
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.common.truth.Truth.assertThat
import com.ultimatealarm.app.data.AlarmRepository
import com.ultimatealarm.app.data.AppDatabase
import com.ultimatealarm.app.ring.RingingService
import com.ultimatealarm.app.ring.RingingSession
import com.ultimatealarm.app.scheduling.AlarmCoordinator
import com.ultimatealarm.app.scheduling.AlarmEventKind
import com.ultimatealarm.app.scheduling.AndroidAlarmScheduler
import com.ultimatealarm.app.scheduling.DirectBootStore
import com.ultimatealarm.app.scheduling.MirroredEvent
import com.ultimatealarm.domain.challenge.DismissReason
import com.ultimatealarm.domain.model.Alarm
import com.ultimatealarm.domain.schedule.AlarmSchedule
import com.ultimatealarm.domain.schedule.NextFireCalculator
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Clock
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId

@RunWith(AndroidJUnit4::class)
class AlarmFiresTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext
    private val scheduler = AndroidAlarmScheduler(context)
    private lateinit var db: AppDatabase

    private fun shell(cmd: String): String =
        instrumentation.uiAutomation.executeShellCommand(cmd).use { pfd ->
            android.os.ParcelFileDescriptor
                .AutoCloseInputStream(pfd)
                .bufferedReader()
                .readText()
        }

    @Before
    fun setUp() {
        val pkg = context.packageName
        if (Build.VERSION.SDK_INT >= 33) instrumentation.uiAutomation.grantRuntimePermission(pkg, Manifest.permission.POST_NOTIFICATIONS)
        if (Build.VERSION.SDK_INT >= 31) shell("appops set $pkg SCHEDULE_EXACT_ALARM allow")
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
    }

    @After
    fun tearDown() {
        if (RingingSession.isRinging) RingingService.dismiss(context, DismissReason.TEST)
        waitUntil(20_000) { !RingingSession.isRinging }
        shell("dumpsys deviceidle unforce")
        shell("dumpsys battery reset")
        db.close()
    }

    private fun waitUntil(
        timeoutMs: Long,
        condition: () -> Boolean,
    ): Boolean {
        val end = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < end) {
            if (condition()) return true
            Thread.sleep(250)
        }
        return condition()
    }

    @Test
    fun savingAnAlarmRegistersAnAlarmClock() =
        runBlocking {
            val coordinator =
                AlarmCoordinator(
                    AlarmRepository(db.alarmDao()),
                    scheduler,
                    DirectBootStore(context),
                    clockProvider = { Clock.systemDefaultZone() },
                )
            val time =
                LocalTime
                    .now()
                    .plusHours(3)
                    .withSecond(0)
                    .withNano(0)
            val id = coordinator.save(Alarm(schedule = AlarmSchedule(time)))
            val expected = NextFireCalculator.nextOccurrence(AlarmSchedule(time), Instant.now(), ZoneId.systemDefault())!!
            val next = context.getSystemService(AlarmManager::class.java).nextAlarmClock
            assertThat(next).isNotNull()
            assertThat(next!!.triggerTime).isEqualTo(expected.toEpochMilli())
            assertThat(DirectBootStore(context).read().map { it.alarmId }).contains(id)
            coordinator.delete(id)
        }

    @Test
    fun alarmFiresAndRingsUntilDismissed() {
        scheduler.schedule(-10, AlarmEventKind.TEST, Instant.now().plusSeconds(5))
        assertThat(waitUntil(60_000) { RingingSession.isRinging }).isTrue()
        Thread.sleep(3_000)
        assertThat(RingingSession.isRinging).isTrue() // keeps ringing without user action
        RingingService.dismiss(context, DismissReason.TEST)
        assertThat(waitUntil(20_000) { !RingingSession.isRinging }).isTrue()
    }

    @Test
    fun rescueIsArmedWhileRingingAndClearedOnDismiss() {
        val mirror = DirectBootStore(context)

        fun rescue() = mirror.read().firstOrNull { it.alarmId == -12L && it.kind == AlarmEventKind.RESCUE }
        scheduler.schedule(-12, AlarmEventKind.TEST, Instant.now().plusSeconds(5))
        assertThat(waitUntil(60_000) { RingingSession.isRinging }).isTrue()
        assertThat(waitUntil(10_000) { rescue() != null }).isTrue()
        assertThat(rescue()!!.atMillis).isGreaterThan(System.currentTimeMillis())
        RingingService.dismiss(context, DismissReason.TEST)
        assertThat(waitUntil(20_000) { !RingingSession.isRinging }).isTrue()
        assertThat(waitUntil(5_000) { rescue() == null }).isTrue()
    }

    @Test
    fun firedOneOffIsClearedFromTheMirror() {
        // Regression: a one-off that rang while locked stayed mirrored and re-rang at the next locked boot.
        val mirror = DirectBootStore(context)
        mirror.upsert(MirroredEvent(-13, Instant.now().plusSeconds(5).toEpochMilli(), AlarmEventKind.TEST))
        scheduler.schedule(-13, AlarmEventKind.TEST, Instant.now().plusSeconds(5))
        assertThat(waitUntil(60_000) { RingingSession.isRinging }).isTrue()
        assertThat(waitUntil(10_000) { mirror.read().none { it.alarmId == -13L && it.kind == AlarmEventKind.TEST } }).isTrue()
    }

    @Test
    fun alarmFiresInDoze() {
        shell("dumpsys battery unplug")
        shell("dumpsys deviceidle force-idle")
        scheduler.schedule(-11, AlarmEventKind.TEST, Instant.now().plusSeconds(20))
        assertThat(waitUntil(90_000) { RingingSession.isRinging }).isTrue()
    }
}
