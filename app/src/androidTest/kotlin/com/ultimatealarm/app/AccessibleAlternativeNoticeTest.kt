package com.ultimatealarm.app

import androidx.compose.foundation.layout.Box
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.ultimatealarm.app.ui.challenge.ChallengeHost
import com.ultimatealarm.domain.challenge.ChallengeType
import com.ultimatealarm.domain.challenge.ResolvedChallenge
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Regression: the "Accessibility is on" notice and the substitute challenge were both emitted into the ringing
 * screen's Box, so the notice was drawn over the top of the challenge instead of above it.
 */
@RunWith(AndroidJUnit4::class)
class AccessibleAlternativeNoticeTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun noticeSitsAboveTheSubstituteChallenge() {
        compose.setContent {
            // The ringing screen hosts the challenge in a Box.
            Box {
                ChallengeHost(ResolvedChallenge(ChallengeType.SHAKE), 0, alarm = null, onInteract = {}, assistive = true) { }
            }
        }
        val notice = compose.onNodeWithText("Accessibility is on", substring = true).getBoundsInRoot()
        // The substitute (Math) starts with its progress bar.
        val progress = compose.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo)).getBoundsInRoot()
        assertThat(notice.bottom.value).isAtMost(progress.top.value)
    }
}
