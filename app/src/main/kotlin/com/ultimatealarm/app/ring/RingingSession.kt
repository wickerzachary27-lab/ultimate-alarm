package com.ultimatealarm.app.ring

import com.ultimatealarm.app.scheduling.AlarmEventKind
import com.ultimatealarm.domain.model.Alarm
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.Instant

/** In-process state shared by [RingingService] and [RingingActivity]. */
data class RingState(
    val alarmId: Long,
    val kind: AlarmEventKind,
    val startedAt: Instant,
    val alarm: Alarm?,
    val locked: Boolean,
    val eventId: Long? = null,
    val lastInteraction: Instant? = null,
    /** Activity challenge uses a 20 s idle window instead of 30 s (R-344). */
    val activityIdleWindow: Boolean = false,
)

object RingingSession {
    private val _state = MutableStateFlow<RingState?>(null)
    val state: StateFlow<RingState?> = _state.asStateFlow()

    val isRinging: Boolean get() = _state.value != null

    fun begin(state: RingState) {
        _state.value = state
    }

    fun update(transform: (RingState) -> RingState) {
        _state.value = _state.value?.let(transform)
    }

    /** Called on every user interaction with a challenge (R-203). */
    fun touch(now: Instant = Instant.now()) = update { it.copy(lastInteraction = now) }

    fun end() {
        _state.value = null
    }
}
