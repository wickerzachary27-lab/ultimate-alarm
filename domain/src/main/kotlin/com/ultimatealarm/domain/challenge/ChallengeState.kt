package com.ultimatealarm.domain.challenge

/**
 * Observable state of a running challenge (R-200). Failure is never terminal: the user can
 * always retry (R-204), so only [Status.SUCCEEDED] ends a challenge.
 */
data class ChallengeState(
    val progress: Float = 0f,
    val status: Status = Status.ACTIVE,
    val message: String = "",
    val attempts: Int = 0,
    val failures: Int = 0,
) {
    enum class Status { ACTIVE, LAST_ATTEMPT_FAILED, SUCCEEDED }

    val isDone: Boolean get() = status == Status.SUCCEEDED

    fun failed(message: String): ChallengeState =
        copy(status = Status.LAST_ATTEMPT_FAILED, message = message, attempts = attempts + 1, failures = failures + 1)

    fun succeeded(message: String = ""): ChallengeState =
        copy(progress = 1f, status = Status.SUCCEEDED, message = message, attempts = attempts + 1)

    fun progressed(
        progress: Float,
        message: String = this.message,
    ): ChallengeState = copy(progress = progress.coerceIn(0f, 1f), status = if (isDone) status else Status.ACTIVE, message = message)
}

/**
 * Runs a resolved chain in order. The alarm may stop only when [isComplete] is true.
 */
class ChainProgress(
    val steps: List<ResolvedChallenge>,
) {
    init {
        require(steps.isNotEmpty()) { "Chain must not be empty" }
    }

    var index: Int = 0
        private set

    val current: ResolvedChallenge? get() = steps.getOrNull(index)

    val isComplete: Boolean get() = index >= steps.size

    /** Overall progress in 0..1 given the current step's own progress. */
    fun overall(currentProgress: Float): Float = if (isComplete) 1f else (index + currentProgress.coerceIn(0f, 1f)) / steps.size

    /**
     * Step [step] succeeded. True if that moved the chain on. A step can report its success more than once (two fingers
     * lifted together on the last Memory tile); only the first report counts, or the next challenge would be skipped.
     */
    fun advance(step: Int): Boolean {
        if (isComplete || step != index) return false
        index++
        return true
    }
}
