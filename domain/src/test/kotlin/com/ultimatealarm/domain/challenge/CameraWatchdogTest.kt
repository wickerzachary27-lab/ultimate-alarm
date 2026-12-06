package com.ultimatealarm.domain.challenge

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class CameraWatchdogTest {
    private val dog = CameraWatchdog(startedAt = 1_000)

    @Test
    fun noFirstFrameFallsBack() {
        // Regression: a camera that bound but never delivered frames left the user on a black preview forever.
        assertThat(dog.check(now = 5_000, lastFrameAt = 0)).isEqualTo(CameraWatchdog.Status.OK)
        assertThat(dog.check(now = 6_001, lastFrameAt = 0)).isEqualTo(CameraWatchdog.Status.STALLED)
    }

    @Test
    fun framesThatStopFallBack() {
        assertThat(dog.check(now = 9_000, lastFrameAt = 8_000)).isEqualTo(CameraWatchdog.Status.OK)
        assertThat(dog.check(now = 13_001, lastFrameAt = 8_000)).isEqualTo(CameraWatchdog.Status.STALLED)
    }

    @Test
    fun repeatedRecognizerFailuresFallBack() {
        repeat(CameraWatchdog.MAX_CONSECUTIVE_FAILURES - 1) { dog.onAnalysis(ok = false) }
        assertThat(dog.check(now = 2_000, lastFrameAt = 2_000)).isEqualTo(CameraWatchdog.Status.OK)
        dog.onAnalysis(ok = true)
        repeat(CameraWatchdog.MAX_CONSECUTIVE_FAILURES - 1) { dog.onAnalysis(ok = false) }
        assertThat(dog.check(now = 2_000, lastFrameAt = 2_000)).isEqualTo(CameraWatchdog.Status.OK)
        assertThat(dog.isFailing()).isFalse()
        dog.onAnalysis(ok = false)
        assertThat(dog.check(now = 2_000, lastFrameAt = 2_000)).isEqualTo(CameraWatchdog.Status.STALLED)
        assertThat(dog.isFailing()).isTrue()
    }

    @Test
    fun offersTheBackupAfterAWhile() {
        assertThat(dog.offerBackup(now = 1_000 + CameraWatchdog.OFFER_BACKUP_AFTER_MS - 1)).isFalse()
        assertThat(dog.offerBackup(now = 1_000 + CameraWatchdog.OFFER_BACKUP_AFTER_MS)).isTrue()
    }

    @Test
    fun framesFromBeforeARestartDoNotCountAsAStall() {
        // Regression: after the screen was off, the old last-frame time made a fresh watchdog report a stall at once,
        // swapping the camera challenge for the (easier) backup.
        val restarted = CameraWatchdog(startedAt = 20_000)
        assertThat(restarted.check(now = 22_000, lastFrameAt = 8_000)).isEqualTo(CameraWatchdog.Status.OK)
        assertThat(restarted.check(now = 25_001, lastFrameAt = 8_000)).isEqualTo(CameraWatchdog.Status.STALLED)
    }
}
