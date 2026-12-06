package com.ultimatealarm.app

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.ultimatealarm.app.ui.challenge.ChallengeHost
import com.ultimatealarm.domain.challenge.ChallengeType
import com.ultimatealarm.domain.challenge.ResolvedChallenge
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Regression: two chain steps of the same type shared composable state, so the second MEMORY step never
 * played its sequence and its tiles stayed disabled; the alarm could then only be escaped.
 */
@RunWith(AndroidJUnit4::class)
class ChainStepStateTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun secondStepOfTheSameTypeStartsFresh() {
        var step by mutableIntStateOf(0)
        compose.mainClock.autoAdvance = false
        compose.setContent {
            ChallengeHost(ResolvedChallenge(ChallengeType.MEMORY), step, alarm = null, onInteract = {}) { }
        }
        compose.mainClock.advanceTimeBy(SHOW_TIME_MS)
        compose.onNodeWithText("Show again").assertIsEnabled()

        step = 1
        compose.mainClock.advanceTimeBy(SHOW_TIME_MS)
        compose.onNodeWithText("Show again").assertIsEnabled()
    }

    private companion object {
        const val SHOW_TIME_MS = 20_000L
    }
}
