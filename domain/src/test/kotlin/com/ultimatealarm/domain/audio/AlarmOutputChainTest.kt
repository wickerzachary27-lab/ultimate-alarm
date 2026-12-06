package com.ultimatealarm.domain.audio

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class AlarmOutputChainTest {
    private class Recorder(
        failing: Set<Int>,
    ) : AlarmOutputChain.Output {
        val events = mutableListOf<String>()
        val retries = mutableListOf<() -> Unit>()
        val broken = failing.toMutableSet()

        override fun vibrate() {
            events += "vibrate"
        }

        override fun play(stage: Int) {
            events += "play$stage"
            if (stage in broken) throw IllegalStateException("stage $stage broken")
        }

        override fun retryLater(action: () -> Unit) {
            events += "retry"
            retries += action
        }
    }

    @Test
    fun vibrationStartsBeforeAnySoundIsTried() {
        val out = Recorder(failing = emptySet())
        AlarmOutputChain(4, out).start()
        assertThat(out.events).containsExactly("vibrate", "play0").inOrder()
    }

    @Test
    fun totalAudioFailureStillVibratesAndNeverThrows() {
        // Regression: when the ToneGenerator also failed, the last stage was retried outside any try,
        // the exception escaped start() and vibration never began: a fully silent alarm.
        val out = Recorder(failing = setOf(0, 1, 2, 3))
        AlarmOutputChain(4, out).start()
        assertThat(out.events).contains("vibrate")
        assertThat(out.events).containsAtLeast("play0", "play1", "play2", "play3").inOrder()
        assertThat(out.events.last()).isEqualTo("retry")
    }

    @Test
    fun anAsyncFailureOfTheLastStageNeverThrows() {
        val out = Recorder(failing = emptySet())
        val chain = AlarmOutputChain(2, out)
        chain.start()
        chain.onStageFailed() // stage 0 -> 1
        out.broken += 1
        chain.onStageFailed() // the last stage failed asynchronously: retried later, not thrown
        assertThat(chain.stage).isEqualTo(1)
        assertThat(out.events.last()).isEqualTo("retry")
    }

    @Test
    fun theLastStageIsRetriedUntilItWorks() {
        val out = Recorder(failing = setOf(0, 1))
        val chain = AlarmOutputChain(2, out)
        chain.start()
        assertThat(out.retries).hasSize(1)
        out.retries.removeAt(0)() // still broken: schedules another retry
        assertThat(out.retries).hasSize(1)
        out.broken.clear()
        out.retries.removeAt(0)()
        assertThat(out.events.last()).isEqualTo("play1")
        assertThat(out.retries).isEmpty()
    }

    @Test
    fun aVibratorFailureStillPlaysSound() {
        val failures = mutableListOf<Int>()
        val out =
            object : AlarmOutputChain.Output {
                var played = -1

                override fun vibrate() {
                    throw IllegalStateException("no vibrator")
                }

                override fun play(stage: Int) {
                    played = stage
                }

                override fun retryLater(action: () -> Unit) = Unit

                override fun failed(
                    stage: Int,
                    error: Exception,
                ) {
                    failures += stage
                }
            }
        AlarmOutputChain(1, out).start()
        assertThat(out.played).isEqualTo(0)
        assertThat(failures).containsExactly(AlarmOutputChain.VIBRATION)
    }

    @Test
    fun nothingPlaysAfterStop() {
        val out = Recorder(failing = setOf(0, 1))
        val chain = AlarmOutputChain(2, out)
        chain.start()
        chain.stop()
        val before = out.events.size
        out.retries.toList().forEach { it() }
        chain.onStageFailed()
        assertThat(out.events).hasSize(before)
    }

    @Test
    fun aFailingFailureReportNeverKeepsTheSoundFromStarting() {
        // Regression: AlarmPlayer's failure report indexed its source list with the stage, and the vibration stage
        // is -1: a vibration failure would have thrown out of start() before any sound was tried.
        val out =
            object : AlarmOutputChain.Output {
                val events = mutableListOf<String>()

                override fun vibrate() {
                    throw IllegalStateException("no vibrator")
                }

                override fun play(stage: Int) {
                    events += "play$stage"
                    if (stage == 0) throw IllegalStateException("stage 0 broken")
                }

                override fun retryLater(action: () -> Unit) {
                    events += "retry"
                }

                override fun failed(
                    stage: Int,
                    error: Exception,
                ) {
                    throw IndexOutOfBoundsException("report $stage")
                }
            }
        AlarmOutputChain(2, out).start()
        assertThat(out.events).containsExactly("play0", "play1").inOrder()
    }
}
