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
        dog.onAnalysis(ok = false)
        assertThat(dog.check(now = 2_000, lastFrameAt = 2_000)).isEqualTo(CameraWatchdog.Status.STALLED)
    }

    @Test
    fun offersTheBackupAfterAWhile() {
        assertThat(dog.offerBackup(now = 1_000 + CameraWatchdog.OFFER_BACKUP_AFTER_MS - 1)).isFalse()
        assertThat(dog.offerBackup(now = 1_000 + CameraWatchdog.OFFER_BACKUP_AFTER_MS)).isTrue()
    }
}
