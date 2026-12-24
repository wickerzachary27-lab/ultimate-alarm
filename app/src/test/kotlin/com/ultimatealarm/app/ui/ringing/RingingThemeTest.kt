package com.ultimatealarm.app.ui.ringing

import android.app.Application
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], application = Application::class)
class RingingThemeTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun textWithoutAnExplicitColorIsReadableOnTheDarkRingingScreen() {
        // Regression: RingingActivity applied the dark theme without a Surface, so every Text that did not set its
        // own color (e.g. the math problem) fell back to Compose's default black on the near-black background.
        var content = Color.Unspecified
        var onBackground = Color.Unspecified
        compose.setContent {
            RingingTheme {
                content = LocalContentColor.current
                onBackground = MaterialTheme.colorScheme.onBackground
            }
        }
        compose.waitForIdle()
        assertThat(content).isEqualTo(onBackground)
    }
}
