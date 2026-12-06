package com.ultimatealarm.app.ui.main

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ultimatealarm.app.data.AlarmRepository
import com.ultimatealarm.app.scheduling.AlarmCoordinator
import com.ultimatealarm.app.scheduling.AlarmEventKind
import com.ultimatealarm.domain.model.Alarm
import com.ultimatealarm.domain.model.RingTransitions
import com.ultimatealarm.domain.schedule.NextFireCalculator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject

@HiltViewModel
class MainViewModel
    @Inject
    constructor(
        private val repository: AlarmRepository,
        private val coordinator: AlarmCoordinator,
    ) : ViewModel() {
        val alarms: StateFlow<List<Alarm>> =
            repository.observe().stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(5_000),
                emptyList(),
            )

        fun save(alarm: Alarm) = io { coordinator.save(alarm) }

        fun delete(id: Long) = io { coordinator.delete(id) }

        fun setEnabled(
            alarm: Alarm,
            enabled: Boolean,
        ) = io {
            coordinator.save(
                alarm.copy(snoozeCount = 0, schedule = alarm.schedule.copy(enabled = enabled, snoozedUntil = null, skipUntil = null)),
            )
        }

        fun skipNext(alarm: Alarm) =
            io {
                val next = NextFireCalculator.nextOccurrence(alarm.schedule, Instant.now(), ZoneId.systemDefault()) ?: return@io
                coordinator.save(RingTransitions.skipNext(alarm, next))
            }

        fun clearSkip(alarm: Alarm) = io { coordinator.save(alarm.copy(schedule = alarm.schedule.copy(skipUntil = null))) }

        /** "Test my alarm": rings 10 s from now with the Math challenge (R-504). */
        fun testAlarm(delaySeconds: Long = TEST_DELAY_SECONDS) {
            coordinator.scheduleOneOff(TEST_ALARM_ID, AlarmEventKind.TEST, Instant.now().plusSeconds(delaySeconds), "Test alarm")
        }

        suspend fun load(id: Long): Alarm? = repository.get(id)

        private fun io(block: suspend () -> Unit) {
            viewModelScope.launch(Dispatchers.IO) { block() }
        }

        companion object {
            const val TEST_ALARM_ID: Long = -2
            const val TEST_DELAY_SECONDS: Long = 10
        }
    }
