package com.ultimatealarm.app.ui.extras

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ultimatealarm.app.core.LocalLog
import com.ultimatealarm.app.data.AlarmRepository
import com.ultimatealarm.app.data.ColorHistoryEntity
import com.ultimatealarm.app.data.SettingsStore
import com.ultimatealarm.app.data.StatsDao
import com.ultimatealarm.app.scheduling.AlarmCoordinator
import com.ultimatealarm.app.scheduling.AlarmEventKind
import com.ultimatealarm.app.scheduling.DirectBootStore
import com.ultimatealarm.app.scheduling.NapTimer
import com.ultimatealarm.domain.backup.BackupCodec
import com.ultimatealarm.domain.backup.BackupException
import com.ultimatealarm.domain.challenge.DismissReason
import com.ultimatealarm.domain.color.ColorRecord
import com.ultimatealarm.domain.color.ColorStreaks
import com.ultimatealarm.domain.stats.WakeRecord
import com.ultimatealarm.domain.stats.WakeStats
import com.ultimatealarm.domain.stats.WakeSummary
import com.ultimatealarm.domain.wake.NapPlanner
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject

data class StatsUi(
    val wake: WakeSummary,
    val colors: List<ColorHistoryEntity>,
    val colorStreak: ColorStreaks.Streaks,
)

/** Stats (R-502), nap timer (R-501), bedtime (R-500) and JSON backup (R-503). */
@HiltViewModel
class ExtrasViewModel
    @Inject
    constructor(
        private val repository: AlarmRepository,
        private val coordinator: AlarmCoordinator,
        private val mirror: DirectBootStore,
        private val settings: SettingsStore,
        statsDao: StatsDao,
    ) : ViewModel() {
        val stats: StateFlow<StatsUi?> =
            combine(statsDao.observeEvents(), statsDao.observeColors()) { events, colors ->
                val zone = ZoneId.systemDefault()
                val today = LocalDate.now(zone)
                val records =
                    events.map {
                        WakeRecord(
                            Instant.ofEpochMilli(it.firedAtMillis),
                            it.dismissReason?.let { r -> runCatching { DismissReason.valueOf(r) }.getOrNull() },
                            it.challengeMillis,
                            it.snoozes,
                            it.failures,
                            it.wakeCheckPassed,
                        )
                    }
                val colorRecords =
                    colors.map {
                        ColorRecord(
                            Instant.ofEpochMilli(it.atMillis),
                            it.targetHex,
                            it.percent.toDouble(),
                            it.passed,
                        )
                    }
                StatsUi(
                    WakeStats.summarize(records, today, zone),
                    colors.sortedByDescending { it.atMillis }.take(COLOR_ROWS),
                    ColorStreaks.compute(colorRecords, today, zone),
                )
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), null)

        private val _napUntil = MutableStateFlow(currentNap())
        val napUntil: StateFlow<Instant?> = _napUntil

        private val _bedtime = MutableStateFlow(settings.bedtimeEnabled to settings.sleepMinutes)
        val bedtime: StateFlow<Pair<Boolean, Int>> = _bedtime

        private val _message = MutableStateFlow<String?>(null)
        val message: StateFlow<String?> = _message

        fun startNap(minutes: Int) {
            val end = NapPlanner.endsAt(minutes, Instant.now())
            coordinator.scheduleOneOff(NapTimer.ID, AlarmEventKind.NAP, end, "Nap")
            _napUntil.value = end
            LocalLog.i("NAP_SET", "minutes=$minutes")
        }

        fun cancelNap() {
            coordinator.cancelOneOff(NapTimer.ID, AlarmEventKind.NAP)
            _napUntil.value = null
        }

        fun setBedtime(
            enabled: Boolean,
            sleepMinutes: Int,
        ) {
            settings.bedtimeEnabled = enabled
            settings.sleepMinutes = sleepMinutes
            _bedtime.value = settings.bedtimeEnabled to settings.sleepMinutes
            io { coordinator.rescheduleAll("bedtime") }
        }

        suspend fun exportJson(): String =
            withContext(Dispatchers.IO) { BackupCodec.encode(repository.all(), settings.export(), Instant.now().toString()) }

        fun importJson(text: String) =
            io {
                _message.value =
                    try {
                        val result = BackupCodec.decode(text)
                        val fresh = BackupCodec.newOnly(result.alarms, repository.all())
                        fresh.forEach { repository.save(it) }
                        settings.import(result.settings)
                        _bedtime.value = settings.bedtimeEnabled to settings.sleepMinutes
                        coordinator.rescheduleAll("import")
                        val skipped = result.alarms.size - fresh.size
                        buildString {
                            append("Imported ${fresh.size} alarm(s)")
                            if (skipped > 0) append(", $skipped already present")
                            if (result.rejected > 0) append(", ${result.rejected} invalid skipped")
                        }
                    } catch (e: BackupException) {
                        e.message
                    }
            }

        fun reportExport(ok: Boolean) {
            _message.value = if (ok) "Backup saved" else "Could not write the backup"
        }

        fun reportReadFailure() {
            _message.value = "Could not read that file"
        }

        fun consumeMessage() {
            _message.value = null
        }

        private fun currentNap(): Instant? =
            mirror
                .read()
                .firstOrNull { it.alarmId == NapTimer.ID && it.kind == AlarmEventKind.NAP }
                ?.atMillis
                ?.let(Instant::ofEpochMilli)
                ?.takeIf { it.isAfter(Instant.now()) }

        private fun io(block: suspend () -> Unit) {
            viewModelScope.launch(Dispatchers.IO) { block() }
        }

        private companion object {
            const val COLOR_ROWS = 20
            const val STOP_MS = 5_000L
        }
    }
