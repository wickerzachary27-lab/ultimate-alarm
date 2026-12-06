package com.ultimatealarm.domain.color

import com.google.common.truth.Truth.assertThat
import com.ultimatealarm.domain.audio.VolumePolicy
import com.ultimatealarm.domain.challenge.ChallengeInput
import com.ultimatealarm.domain.challenge.Difficulty
import org.junit.Test
import java.time.Instant

/**
 * Regression (challenges-1, R-203): a phone lying still with the camera on a static scene kept the alarm at the
 * engaged 30 % volume forever, because steady-hold progress, auto lock-ins and recognizer results counted as user
 * interaction. Only deliberate user input may count.
 */
class CameraEngagementTest {
    private val target = NamedColor("Tomato red", "#D7322B", Difficulty.EASY)

    @Test
    fun onlyDeliberateUserInputCountsAsEngagement() {
        assertThat(ChallengeInput.entries.filter { it.countsAsEngagement })
            .containsExactly(ChallengeInput.TAP, ChallengeInput.LOCK_IN_TAP, ChallengeInput.TORCH_TOGGLE)
        listOf(
            ChallengeInput.HOLD_PROGRESS,
            ChallengeInput.AUTO_LOCK,
            ChallengeInput.TEXT_RECOGNIZED,
            ChallengeInput.CODE_IN_VIEW,
        ).forEach { assertThat(it.countsAsEngagement).isFalse() }
    }

    @Test
    fun aStillPhoneOnAStaticSceneDoesNotKeepTheAlarmQuiet() {
        val wall = Frames.solid(Rgb(180, 175, 170))
        val engine = ColorHuntEngine(target, 70, antiCheat = false)
        val ringStart = Instant.parse("2026-12-06T07:00:00Z")
        var lastInteraction: Instant? = null
        var t = 0L
        while (t <= 60_000) {
            val reading = engine.onFrame(wall, t)
            val inputs =
                buildList {
                    if (reading.holdProgress > 0) add(ChallengeInput.HOLD_PROGRESS)
                    if (reading.autoLock != null) add(ChallengeInput.AUTO_LOCK)
                }
            if (inputs.any { it.countsAsEngagement }) lastInteraction = ringStart.plusMillis(t)
            t += 100
        }
        // The static scene did produce camera activity (holds and auto lock-ins)…
        assertThat(engine.session.history).isNotEmpty()
        // …but none of it is engagement, so after 60 s the alarm is back at full volume.
        assertThat(lastInteraction).isNull()
        assertThat(VolumePolicy().volume(ringStart, ringStart.plusSeconds(60), lastInteraction)).isEqualTo(1f)
    }
}
