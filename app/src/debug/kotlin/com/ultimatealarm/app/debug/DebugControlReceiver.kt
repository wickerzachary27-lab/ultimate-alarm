package com.ultimatealarm.app.debug

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.ultimatealarm.app.core.LocalLog
import com.ultimatealarm.app.data.AlarmRepository
import com.ultimatealarm.app.ring.RingingService
import com.ultimatealarm.app.scheduling.AlarmCoordinator
import com.ultimatealarm.app.scheduling.AlarmEventKind
import com.ultimatealarm.domain.challenge.DismissReason
import com.ultimatealarm.domain.model.Alarm
import com.ultimatealarm.domain.schedule.AlarmSchedule
import com.ultimatealarm.domain.schedule.NextFireCalculator
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import javax.inject.Inject

/**
 * Debug-only adb control surface for emulator end-to-end tests:
 * `adb shell am broadcast -a com.ultimatealarm.app.debug.CONTROL -p com.ultimatealarm.app --es cmd <cmd> ...`
 *
 * cmd = test (--ei seconds N) | alarm (--ei minutes N [--ez repeat true]) | dump | stop | clear
 */
@AndroidEntryPoint
class DebugControlReceiver : BroadcastReceiver() {
    @Inject lateinit var coordinator: AlarmCoordinator

    @Inject lateinit var repository: AlarmRepository

    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        val cmd = intent.getStringExtra("cmd") ?: return
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                run(context, cmd, intent)
            } catch (e: Exception) {
                LocalLog.e("DEBUG_CMD_FAIL", "cmd=$cmd", e)
            } finally {
                pending.finish()
            }
        }
    }

    private suspend fun run(
        context: Context,
        cmd: String,
        intent: Intent,
    ) {
        when (cmd) {
            "test" -> {
                val seconds = intent.getIntExtra("seconds", 10).toLong()
                coordinator.scheduleOneOff(TEST_ID, AlarmEventKind.TEST, Instant.now().plusSeconds(seconds), "e2e")
                LocalLog.i("DEBUG_TEST_SCHEDULED", "seconds=$seconds")
            }
            "alarm" -> {
                val minutes = intent.getIntExtra("minutes", 2).toLong()
                val time = LocalTime.now().truncatedTo(ChronoUnit.MINUTES).plusMinutes(minutes)
                val days = if (intent.getBooleanExtra("repeat", false)) DayOfWeek.entries.toSet() else emptySet()
                val id = coordinator.save(Alarm(schedule = AlarmSchedule(time, days), label = "e2e"))
                LocalLog.i("DEBUG_ALARM_SAVED", "id=$id time=$time repeat=${days.isNotEmpty()}")
            }
            "dump" -> {
                val zone = ZoneId.systemDefault()
                repository.all().forEach { a ->
                    val next = NextFireCalculator.nextFire(a.schedule, Instant.now(), zone)
                    LocalLog.i("DUMP", "id=${a.id} time=${a.schedule.time} next_local=${next?.at?.atZone(zone)?.toLocalTime()} zone=$zone")
                }
            }
            "stop" -> RingingService.dismiss(context, DismissReason.TEST)
            "clear" -> repository.all().forEach { coordinator.delete(it.id) }
            else -> LocalLog.w("DEBUG_UNKNOWN_CMD", cmd)
        }
    }

    private companion object {
        const val TEST_ID = -3L
    }
}
