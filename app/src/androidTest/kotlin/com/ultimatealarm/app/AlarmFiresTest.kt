package com.ultimatealarm.app

import android.Manifest
import android.app.AlarmManager
import android.app.UiAutomation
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
import com.ultimatealarm.app.scheduling.PendingDismiss
import com.ultimatealarm.app.scheduling.RingingRecord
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
    private lateinit var ui: UiAutomation

    private fun shell(cmd: String): String =
        ui.executeShellCommand(cmd).use { pfd ->
            android.os.ParcelFileDescriptor
                .AutoCloseInputStream(pfd)
                .bufferedReader()
                .readText()
        }

    @Before
    fun setUp() {
        // Connect before the first ring: below Android 12 this was the first call in tearDown, and it failed at random there.
        ui = instrumentation.uiAutomation
        val pkg = context.packageName
        if (Build.VERSION.SDK_INT >= 33) ui.grantRuntimePermission(pkg, Manifest.permission.POST_NOTIFICATIONS)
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
    fun restartWithoutExtrasResumesTheRingingAlarm() {
        // Regression: a sticky restart (null intent) rang as alarm -1, so dismissing never disabled the real alarm.
        val mirror = DirectBootStore(context)
        mirror.ringing = RingingRecord(-14, AlarmEventKind.TEST, System.currentTimeMillis())
        context.startForegroundService(android.content.Intent(context, RingingService::class.java).setAction(RingingService.ACTION_RING))
        assertThat(waitUntil(30_000) { RingingSession.isRinging }).isTrue()
        assertThat(RingingSession.state.value!!.alarmId).isEqualTo(-14L)
        assertThat(RingingSession.state.value!!.kind).isEqualTo(AlarmEventKind.TEST)
        RingingService.dismiss(context, DismissReason.TEST)
        assertThat(waitUntil(20_000) { !RingingSession.isRinging }).isTrue()
        assertThat(waitUntil(5_000) { mirror.ringing == null }).isTrue()
    }

    @Test
    fun dismissClearsRescuesArmedForAnyAlarm() {
        // Regression: only the current ring's rescue was cleared; one left by an earlier ring re-rang later.
        val mirror = DirectBootStore(context)
        val stale = Instant.now().plusSeconds(3_600)
        scheduler.schedule(-15, AlarmEventKind.RESCUE, stale)
        mirror.upsert(MirroredEvent(-15, stale.toEpochMilli(), AlarmEventKind.RESCUE))
        scheduler.schedule(-16, AlarmEventKind.TEST, Instant.now().plusSeconds(5))
        assertThat(waitUntil(60_000) { RingingSession.isRinging }).isTrue()
        RingingService.dismiss(context, DismissReason.TEST)
        assertThat(waitUntil(20_000) { !RingingSession.isRinging }).isTrue()
        assertThat(waitUntil(5_000) { mirror.read().none { it.kind == AlarmEventKind.RESCUE } }).isTrue()
        val pending = AndroidAlarmScheduler.operationIntent(context, -15, AlarmEventKind.RESCUE, android.app.PendingIntent.FLAG_NO_CREATE)
        assertThat(pending).isNull()
    }

    @Test
    fun concurrentMirrorUpdatesAreNotLost() {
        val mirror = DirectBootStore(context)
        mirror.write(emptyList())
        val threads =
            (0 until 4).map { t ->
                Thread {
                    val own = DirectBootStore(context)
                    repeat(25) { i -> own.upsert(MirroredEvent(-1_000L - t * 100 - i, 1L, AlarmEventKind.TEST)) }
                }
            }
        threads.forEach(Thread::start)
        threads.forEach(Thread::join)
        assertThat(mirror.read()).hasSize(100)
        mirror.write(emptyList())
    }

    @Test
    fun rescheduleReArmsRetainedOneOffs() =
        runBlocking {
            // Regression: one-offs were kept in the mirror but never re-armed after a time change or permission regrant.
            val mirror = DirectBootStore(context)
            val coordinator =
                AlarmCoordinator(AlarmRepository(db.alarmDao()), scheduler, mirror, clockProvider = { Clock.systemDefaultZone() })
            mirror.upsert(MirroredEvent(-17, Instant.now().plusSeconds(3_600).toEpochMilli(), AlarmEventKind.TEST))
            scheduler.cancel(-17, AlarmEventKind.TEST)
            coordinator.rescheduleAll("test")
            val pending = AndroidAlarmScheduler.operationIntent(context, -17, AlarmEventKind.TEST, android.app.PendingIntent.FLAG_NO_CREATE)
            assertThat(pending).isNotNull()
            coordinator.cancelOneOff(-17, AlarmEventKind.TEST)
        }

    @Test
    fun aRescheduleNeverRevivesARescueCancelledMeanwhile() =
        runBlocking {
            // Regression: rescheduleAll re-armed a retained rescue after a concurrent dismiss had cancelled it.
            val mirror = DirectBootStore(context)
            val coordinator =
                AlarmCoordinator(AlarmRepository(db.alarmDao()), scheduler, mirror, clockProvider = { Clock.systemDefaultZone() })
            repeat(30) {
                coordinator.scheduleOneOff(-18, AlarmEventKind.RESCUE, Instant.now().plusSeconds(3_600))
                val resched = Thread { runBlocking { coordinator.rescheduleAll("race") } }
                resched.start()
                coordinator.cancelAllRescues()
                resched.join()
                val pending =
                    AndroidAlarmScheduler.operationIntent(
                        context,
                        -18,
                        AlarmEventKind.RESCUE,
                        android.app.PendingIntent.FLAG_NO_CREATE,
                    )
                val mirrored = mirror.read().any { it.kind == AlarmEventKind.RESCUE }
                // AlarmManager and the mirror must agree, whichever side won.
                assertThat(pending != null).isEqualTo(mirrored)
                coordinator.cancelAllRescues()
            }
        }

    @Test
    fun aDismissalPendingFromALockedRingDisablesTheOneShot() =
        runBlocking {
            // Regression: a one-shot dismissed before first unlock stayed enabled and the unlock reschedule re-armed it.
            val mirror = DirectBootStore(context)
            val repository = AlarmRepository(db.alarmDao())
            val coordinator = AlarmCoordinator(repository, scheduler, mirror, clockProvider = { Clock.systemDefaultZone() })
            val time =
                LocalTime
                    .now()
                    .plusHours(3)
                    .withSecond(0)
                    .withNano(0)
            val id = repository.save(Alarm(schedule = AlarmSchedule(time)))
            mirror.addPendingDismiss(PendingDismiss(id, System.currentTimeMillis()))
            coordinator.rescheduleAll("unlock")
            assertThat(repository.get(id)!!.schedule.enabled).isFalse()
            assertThat(mirror.read().none { it.alarmId == id && it.kind == AlarmEventKind.MAIN }).isTrue()
            assertThat(mirror.pendingDismissals().none { it.alarmId == id }).isTrue()
            coordinator.delete(id)
        }

    @Test
    fun deletingAnAlarmQueuedBehindAnotherRingDropsItsQueuedRing() =
        runBlocking {
            // Regression: an alarm deleted while it waited behind another ring still rang once, then was gone.
            val mirror = DirectBootStore(context)
            val repository = AlarmRepository(db.alarmDao())
            val coordinator = AlarmCoordinator(repository, scheduler, mirror, clockProvider = { Clock.systemDefaultZone() })
            val time =
                LocalTime
                    .now()
                    .plusHours(3)
                    .withSecond(0)
                    .withNano(0)
            val id = repository.save(Alarm(schedule = AlarmSchedule(time)))
            mirror.enqueueRing(RingingRecord(id, AlarmEventKind.MAIN, System.currentTimeMillis()))
            coordinator.scheduleOneOff(id, AlarmEventKind.RESCUE, Instant.now().plusSeconds(3_600))
            coordinator.delete(id)
            assertThat(mirror.queuedRings().none { it.alarmId == id }).isTrue()
            assertThat(rescueArmed(id)).isFalse()
        }

    @Test
    fun aClockChangeWhileLockedDoesNotReRingAPastEvent() {
        // Regression: a MAIN that already rang before unlock was re-armed at now + 5 s by every TIME_SET.
        val mirror = DirectBootStore(context)
        val coordinator =
            AlarmCoordinator(AlarmRepository(db.alarmDao()), scheduler, mirror, clockProvider = { Clock.systemDefaultZone() })
        mirror.upsert(MirroredEvent(-19, Instant.now().minusSeconds(600).toEpochMilli(), AlarmEventKind.MAIN))
        scheduler.cancel(-19, AlarmEventKind.MAIN)
        coordinator.rescheduleFromMirror("time", ringMissed = false)
        val pending = AndroidAlarmScheduler.operationIntent(context, -19, AlarmEventKind.MAIN, android.app.PendingIntent.FLAG_NO_CREATE)
        assertThat(pending).isNull()
        coordinator.consumeFired(-19, AlarmEventKind.MAIN)
        assertThat(mirror.read().none { it.alarmId == -19L }).isTrue()
    }

    /** Runs [block] with a coordinator whose boot id the test controls; restores the mirror's boot record after. */
    private fun withBoots(block: suspend (AlarmCoordinator, DirectBootStore, (Long) -> Unit) -> Unit) =
        runBlocking {
            val mirror = DirectBootStore(context)
            // The mirror is shared device state: start these tests from an empty one, and put it back after.
            val savedBoot = mirror.lastBoot
            val savedEvents = mirror.read()
            val savedRinging = mirror.ringing
            val savedQueue = mirror.queuedRings()

            fun clearMirror() {
                mirror.write(emptyList())
                mirror.ringing = null
                mirror.queuedRings().forEach { mirror.claimQueuedRing(it.alarmId) }
            }
            clearMirror()
            mirror.lastBoot = null // the first reschedule only records the test's boot
            var boot = Long.MIN_VALUE
            val coordinator =
                AlarmCoordinator(
                    AlarmRepository(db.alarmDao()),
                    scheduler,
                    mirror,
                    clockProvider = { Clock.systemDefaultZone() },
                    bootId = { boot },
                )
            try {
                block(coordinator, mirror) { boot = it }
            } finally {
                coordinator.cancelAllRescues()
                listOf(-26L, -27L).forEach { scheduler.cancel(it, AlarmEventKind.MAIN) }
                clearMirror()
                mirror.write(savedEvents)
                mirror.ringing = savedRinging
                savedQueue.forEach { mirror.enqueueRing(it) }
                mirror.lastBoot = savedBoot
            }
        }

    private fun rescueArmed(id: Long): Boolean =
        AndroidAlarmScheduler.operationIntent(context, id, AlarmEventKind.RESCUE, android.app.PendingIntent.FLAG_NO_CREATE) != null &&
            DirectBootStore(context).read().any { it.alarmId == id && it.kind == AlarmEventKind.RESCUE }

    @Test
    fun anAlarmMissedWhileOffRingsAfterAnUnlockedBoot() =
        withBoots { coordinator, mirror, bootIs ->
            // Regression: with the user already unlocked at boot, rescheduleAll re-armed only future events and
            // rewrote the mirror, so an alarm missed while the phone was off never rang.
            bootIs(1)
            coordinator.rescheduleAll("app_start")
            mirror.upsert(MirroredEvent(-26, Instant.now().minusSeconds(600).toEpochMilli(), AlarmEventKind.MAIN))
            bootIs(2)
            coordinator.rescheduleAll("BOOT_COMPLETED")
            assertThat(rescueArmed(-26)).isTrue()
            assertThat(mirror.queuedRings().map { it.alarmId to it.kind }).contains(-26L to AlarmEventKind.MAIN)
            // Once per boot: an event that rang normally in this boot, still past in the mirror, is not rung again
            // by a later reschedule of the same boot.
            coordinator.cancelAllRescues()
            mirror.claimQueuedRing(-26)
            mirror.upsert(MirroredEvent(-26, Instant.now().minusSeconds(60).toEpochMilli(), AlarmEventKind.MAIN))
            coordinator.rescheduleFromMirror("time", ringMissed = false)
            coordinator.rescheduleAll("time")
            assertThat(rescueArmed(-26)).isFalse()
            assertThat(mirror.queuedRings().none { it.alarmId == -26L }).isTrue()
        }

    @Test
    fun aMissedRingArmedBeforeUnlockSurvivesTheUnlockReschedule() =
        withBoots { coordinator, mirror, bootIs ->
            // Regression: LOCKED_BOOT re-armed the missed MAIN at now + 5 s; an unlock within that grace ran
            // rescheduleAll, which re-armed the same MAIN PendingIntent for the next occurrence.
            bootIs(1)
            coordinator.rescheduleFromMirror("record", ringMissed = false)
            mirror.upsert(MirroredEvent(-27, Instant.now().minusSeconds(600).toEpochMilli(), AlarmEventKind.MAIN))
            bootIs(2)
            coordinator.rescheduleFromMirror("LOCKED_BOOT_COMPLETED", ringMissed = true)
            coordinator.rescheduleAll("BOOT_COMPLETED")
            assertThat(rescueArmed(-27)).isTrue()
            assertThat(mirror.queuedRings().map { it.alarmId }).contains(-27L)
        }

    @Test
    fun anAlarmFiringDuringARingRingsAfterIt() {
        // Regression: a second alarm firing while one rang was dropped, skipping its challenge.
        val mirror = DirectBootStore(context)
        scheduler.schedule(-20, AlarmEventKind.TEST, Instant.now().plusSeconds(5))
        assertThat(waitUntil(60_000) { RingingSession.isRinging }).isTrue()
        RingingService.ring(context, -21, AlarmEventKind.TEST)
        assertThat(waitUntil(10_000) { mirror.queuedRings().any { it.alarmId == -21L } }).isTrue()
        assertThat(RingingSession.state.value!!.alarmId).isEqualTo(-20L)
        RingingService.dismiss(context, DismissReason.TEST)
        assertThat(waitUntil(60_000) { RingingSession.state.value?.alarmId == -21L }).isTrue()
        assertThat(RingingSession.state.value!!.kind).isEqualTo(AlarmEventKind.TEST)
        assertThat(mirror.queuedRings().none { it.alarmId == -21L }).isTrue()
        RingingService.dismiss(context, DismissReason.TEST)
        assertThat(waitUntil(20_000) { !RingingSession.isRinging }).isTrue()
    }

    @Test
    fun alarmFiresInDoze() {
        shell("dumpsys battery unplug")
        shell("dumpsys deviceidle force-idle")
        scheduler.schedule(-11, AlarmEventKind.TEST, Instant.now().plusSeconds(20))
        assertThat(waitUntil(90_000) { RingingSession.isRinging }).isTrue()
    }
}
