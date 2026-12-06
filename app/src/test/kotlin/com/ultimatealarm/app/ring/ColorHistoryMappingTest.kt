package com.ultimatealarm.app.ring

import com.google.common.truth.Truth.assertThat
import com.ultimatealarm.domain.challenge.Difficulty
import com.ultimatealarm.domain.color.Attempt
import com.ultimatealarm.domain.color.NamedColor
import com.ultimatealarm.domain.color.Rgb
import org.junit.Test
import java.time.Instant

class ColorHistoryMappingTest {
    private val target = NamedColor("Tomato red", "#D7322B", Difficulty.EASY)

    @Test
    fun aTargetShownButNeverAttemptedIsStillRecorded() {
        // Regression: a target abandoned for the backup was not recorded, so it could come back the next morning.
        val row = StatsChallengeServices.entity(target, best = null, at = Instant.ofEpochMilli(5))
        assertThat(row.targetHex).isEqualTo("#D7322B")
        assertThat(row.passed).isFalse()
        assertThat(row.percent).isEqualTo(0)
        assertThat(row.atMillis).isEqualTo(5)
    }

    @Test
    fun anAttemptIsRecordedAsIs() {
        val row = StatsChallengeServices.entity(target, Attempt(Rgb(1, 2, 3), 4.5, 91.0, true), Instant.ofEpochMilli(5))
        assertThat(row.sampledHex).isEqualTo(Rgb(1, 2, 3).hex)
        assertThat(row.percent).isEqualTo(91)
        assertThat(row.passed).isTrue()
    }
}
