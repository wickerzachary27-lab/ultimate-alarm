package com.ultimatealarm.app

import android.media.AudioAttributes
import android.media.AudioManager
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import com.ultimatealarm.app.ring.AlarmPlayer
import com.ultimatealarm.domain.model.VibrationPattern
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith

/** R-143 on a real player: a chosen sound that can't be read is replaced by a real alarm sound, not only by the tone. */
@RunWith(AndroidJUnit4::class)
class SoundFallbackTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext
    private val player = AlarmPlayer(context)

    @After
    fun tearDown() = instrumentation.runOnMainSync { player.stop() }

    private fun activeSource(): String {
        var source = ""
        instrumentation.runOnMainSync { source = player.activeSource }
        return source
    }

    private fun alarmSoundIsPlaying(): Boolean =
        context
            .getSystemService(AudioManager::class.java)
            .activePlaybackConfigurations
            .any { it.audioAttributes.usage == AudioAttributes.USAGE_ALARM }

    @Test
    fun anUnreadableSoundStillPlaysAnAlarmSound() {
        // No app answers to this address.
        instrumentation.runOnMainSync { player.start("content://com.ultimatealarm.missing/sound", VibrationPattern.NONE) }
        val end = System.currentTimeMillis() + 10_000
        while (System.currentTimeMillis() < end && !(activeSource() in REAL_SOUNDS && alarmSoundIsPlaying())) Thread.sleep(250)
        assertThat(activeSource()).isIn(REAL_SOUNDS)
        assertWithMessage("a player with alarm usage").that(alarmSoundIsPlaying()).isTrue()
    }

    private companion object {
        val REAL_SOUNDS = listOf("system", "bundled")
    }
}
