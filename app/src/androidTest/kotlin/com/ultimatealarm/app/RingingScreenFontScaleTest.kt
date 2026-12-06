package com.ultimatealarm.app

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.ultimatealarm.app.ring.RingState
import com.ultimatealarm.app.scheduling.AlarmEventKind
import com.ultimatealarm.app.ui.ringing.RingingScreen
import com.ultimatealarm.domain.challenge.ChainProgress
import com.ultimatealarm.domain.challenge.ChallengeType
import com.ultimatealarm.domain.challenge.EscapePolicy
import com.ultimatealarm.domain.challenge.ResolvedChallenge
import com.ultimatealarm.domain.model.Alarm
import com.ultimatealarm.domain.schedule.AlarmSchedule
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Instant
import java.time.LocalTime

/** Regression (R-207): at 200 % font scale the fixed 56 dp controls clipped the escape countdown and Snooze label. */
@RunWith(AndroidJUnit4::class)
class RingingScreenFontScaleTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun escapeAndSnoozeFitAt200PercentFontScale() {
        val alarm = Alarm(schedule = AlarmSchedule(LocalTime.of(7, 0)))
        val state = RingState(1, AlarmEventKind.MAIN, Instant.now(), alarm = alarm, locked = false)
        compose.setContent {
            val base = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(base.density, fontScale = 2f)) {
                RingingScreen(
                    state = state,
                    chain = ChainProgress(listOf(ResolvedChallenge(ChallengeType.MATH))),
                    escape = EscapePolicy(),
                    onInteract = {},
                    onChainComplete = { _, _ -> },
                    onSnoozeNoChallenge = {},
                    onEscape = {},
                )
            }
        }
        // At 200 % the controls sit below the fold of the scrolling screen: scroll to them before checking.
        compose.onNodeWithText("Snooze", substring = true).performScrollTo().assertIsDisplayed()
        val countdown = compose.onNodeWithText("or tap in", substring = true)
        countdown.performScrollTo().assertIsDisplayed()
        val escapeBounds = compose.onNode(hasContentDescription("Hold 3 s for emergency stop")).getBoundsInRoot()
        val countdownBounds = countdown.getBoundsInRoot()
        assertThat(countdownBounds.bottom.value).isAtMost(escapeBounds.bottom.value)
        assertThat(countdownBounds.top.value).isAtLeast(escapeBounds.top.value)
    }
}
