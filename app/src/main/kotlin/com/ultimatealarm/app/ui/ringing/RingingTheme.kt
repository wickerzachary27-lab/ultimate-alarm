package com.ultimatealarm.app.ui.ringing

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import com.ultimatealarm.app.ui.theme.UltimateAlarmTheme

/**
 * Theme of the ringing screen: always dark, whatever the system setting. The Surface supplies the light content
 * color; without it every Text that does not set its own color is Compose's default black on the dark background.
 */
@Composable
fun RingingTheme(content: @Composable () -> Unit) {
    UltimateAlarmTheme(dark = true) {
        Surface(color = MaterialTheme.colorScheme.background, content = content)
    }
}
