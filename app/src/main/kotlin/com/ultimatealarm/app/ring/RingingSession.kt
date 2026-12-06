package com.ultimatealarm.app.ring

import com.ultimatealarm.app.scheduling.AlarmEventKind
import com.ultimatealarm.domain.challenge.ChainProgress
import com.ultimatealarm.domain.challenge.ResolvedChallenge
import com.ultimatealarm.domain.color.NamedColor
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

/**
 * The challenges of one ring and the progress made on them (R-201). Held by [RingingSession], not by the
 * activity, so re-creating the ringing screen (rotation, any configuration change) neither restarts a
 * chain nor re-rolls a RandomOf.
 */
class ChallengeRun(
    val steps: List<ResolvedChallenge>,
) {
    val chain = ChainProgress(steps)
    var failures: Int = 0
    var snoozeMode: Boolean = false
    private val colorTargets = mutableMapOf<Int, NamedColor>()
    private val backupSteps = mutableSetOf<Int>()

    /** The Color Hunt target already picked for chain step [step], if any. */
    @Synchronized
    fun colorTarget(step: Int): NamedColor? = colorTargets[step]

    /** Keeps the first target picked for [step]: a re-created screen gets it back instead of a new roll. */
    @Synchronized
    fun keepColorTarget(
        step: Int,
        picked: NamedColor,
    ): NamedColor = colorTargets.getOrPut(step) { picked }

    /** Whether [step] was switched to the backup challenge (camera unusable, too dark, R-205). */
    @Synchronized
    fun usesBackup(step: Int): Boolean = step in backupSteps

    @Synchronized
    fun useBackup(step: Int) {
        backupSteps += step
    }
}

object RingingSession {
    private val _state = MutableStateFlow<RingState?>(null)
    private var run: ChallengeRun? = null
    private val _runGeneration = MutableStateFlow(0)
    val state: StateFlow<RingState?> = _state.asStateFlow()

    /** Bumped when the ring's challenges start over, so the ringing screen picks up the new [ChallengeRun]. */
    val runGeneration: StateFlow<Int> = _runGeneration.asStateFlow()

    val isRinging: Boolean get() = _state.value != null

    @Synchronized
    fun begin(state: RingState) {
        run = null
        _state.value = state
    }

    /** The current ring's challenges, if they were resolved; null when nothing rings. */
    @Synchronized
    fun currentRun(): ChallengeRun? = run

    /** The current ring's challenges; [resolve] picks them once per ring. */
    @Synchronized
    fun challengeRun(resolve: () -> List<ResolvedChallenge>): ChallengeRun = run ?: ChallengeRun(resolve()).also { run = it }

    /**
     * The ring goes on but its finished chain did not end it (a snooze that could not be stored): the same
     * challenges start over, with the Snooze button back, so the user can still end the ring by solving (R-201).
     */
    @Synchronized
    fun restartChallenges() {
        val old = run ?: return
        // Only a finished challenge-to-snooze chain is stuck; any other progress toward dismissing is kept.
        if (!(old.snoozeMode && old.chain.isComplete)) return
        run = ChallengeRun(old.steps).also { it.failures = old.failures }
        _runGeneration.value++
    }

    fun update(transform: (RingState) -> RingState) {
        _state.value = _state.value?.let(transform)
    }

    /** Called on every user interaction with a challenge (R-203). */
    fun touch(now: Instant = Instant.now()) = update { it.copy(lastInteraction = now) }

    @Synchronized
    fun end() {
        run = null
        _state.value = null
    }
}
