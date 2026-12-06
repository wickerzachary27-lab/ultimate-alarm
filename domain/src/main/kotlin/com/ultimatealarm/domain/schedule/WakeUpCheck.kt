package com.ultimatealarm.domain.schedule

import kotlinx.serialization.Serializable
import java.time.Duration
import java.time.Instant

/**
 * Wake-up check (R-403): [delayMinutes] after dismissal ask "Are you up?"; if the user does not
 * confirm within [confirmWindowSeconds], the alarm rings again with its challenge.
 */
@Serializable
data class WakeUpCheckPolicy(
    val enabled: Boolean = false,
    val delayMinutes: Int = 5,
    val confirmWindowSeconds: Int = 60,
) {
    init {
        require(delayMinutes in 1..60) { "delayMinutes out of range" }
        require(confirmWindowSeconds in 10..600) { "confirmWindowSeconds out of range" }
    }

    val confirmWindow: Duration get() = Duration.ofSeconds(confirmWindowSeconds.toLong())

    /** When to show the check after a dismissal at [dismissedAt]; null when disabled. */
    fun checkAt(dismissedAt: Instant): Instant? = if (enabled) dismissedAt.plus(Duration.ofMinutes(delayMinutes.toLong())) else null

    /** When to re-ring if the check shown at [shownAt] is not confirmed. */
    fun reRingAt(shownAt: Instant): Instant = shownAt.plus(confirmWindow)
}

/** State machine for one wake-up check. */
sealed interface WakeUpCheckState {
    data object Idle : WakeUpCheckState

    data class Scheduled(
        val at: Instant,
    ) : WakeUpCheckState

    data class Asking(
        val shownAt: Instant,
        val deadline: Instant,
    ) : WakeUpCheckState

    data object Confirmed : WakeUpCheckState

    data object ReRinging : WakeUpCheckState
}

/** Transitions for [WakeUpCheckState]. Pure; the app maps them to notifications and alarms. */
object WakeUpCheckMachine {
    fun onDismissed(
        policy: WakeUpCheckPolicy,
        at: Instant,
    ): WakeUpCheckState = policy.checkAt(at)?.let { WakeUpCheckState.Scheduled(it) } ?: WakeUpCheckState.Idle

    fun onCheckDue(
        policy: WakeUpCheckPolicy,
        state: WakeUpCheckState,
        now: Instant,
    ): WakeUpCheckState =
        when (state) {
            is WakeUpCheckState.Scheduled -> WakeUpCheckState.Asking(now, policy.reRingAt(now))
            else -> state
        }

    fun onConfirmed(state: WakeUpCheckState): WakeUpCheckState =
        when (state) {
            is WakeUpCheckState.Asking, is WakeUpCheckState.Scheduled -> WakeUpCheckState.Confirmed
            else -> state
        }

    fun onDeadline(
        state: WakeUpCheckState,
        now: Instant,
    ): WakeUpCheckState =
        when (state) {
            is WakeUpCheckState.Asking -> if (!now.isBefore(state.deadline)) WakeUpCheckState.ReRinging else state
            else -> state
        }
}
