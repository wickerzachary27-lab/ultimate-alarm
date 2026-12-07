package com.ultimatealarm.domain.audio

/**
 * Drives the alarm's output fallback chain (R-143): stage 0 is the chosen sound, the last stage is the
 * most basic one (a generated tone). [Output] does the platform work; this class only decides the order.
 * Vibration starts first, so no audio failure can keep it from starting, and nothing here ever throws:
 * if even the last stage fails it is retried later, while vibration keeps going.
 */
class AlarmOutputChain(
    private val stages: Int,
    private val output: Output,
) {
    interface Output {
        fun vibrate()

        /** Starts [stage]; throws if it cannot start. */
        fun play(stage: Int)

        /** Runs [action] again later, off the current call stack. */
        fun retryLater(action: () -> Unit)

        fun failed(
            stage: Int,
            error: Exception,
        ) = Unit
    }

    init {
        require(stages > 0) { "at least one stage" }
    }

    var stage = 0
        private set
    private var stopped = false

    fun start() {
        stopped = false
        stage = 0
        try {
            output.vibrate()
        } catch (e: Exception) {
            report(VIBRATION, e)
        }
        attempt()
    }

    /** The current stage stopped working (error callback or playback watchdog). */
    fun onStageFailed() {
        if (stopped) return
        if (stage < stages - 1) {
            stage++
            attempt()
        } else {
            output.retryLater { attempt() }
        }
    }

    fun stop() {
        stopped = true
    }

    companion object {
        /** Stage number passed to [Output.failed] when vibration could not start. */
        const val VIBRATION = -1
    }

    /** A failure report that fails itself must not keep the next stage from starting. */
    private fun report(
        stage: Int,
        error: Exception,
    ) {
        try {
            output.failed(stage, error)
        } catch (_: Exception) {
            // Reporting is best effort; sound comes first.
        }
    }

    private fun attempt() {
        if (stopped) return
        try {
            output.play(stage)
        } catch (e: Exception) {
            report(stage, e)
            onStageFailed()
        }
    }
}
