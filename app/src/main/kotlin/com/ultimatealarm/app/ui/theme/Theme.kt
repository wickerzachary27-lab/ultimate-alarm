package com.ultimatealarm.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Colors chosen for WCAG AA contrast against their on-colors (R-207).
private val Dark =
    darkColorScheme(
        primary = Color(0xFFFFB86B),
        onPrimary = Color(0xFF3A1F00),
        secondary = Color(0xFF9AD0FF),
        background = Color(0xFF101114),
        surface = Color(0xFF1A1C20),
        onBackground = Color(0xFFF1F1F3),
        onSurface = Color(0xFFF1F1F3),
        error = Color(0xFFFF8A80),
    )

private val Light =
    lightColorScheme(
        primary = Color(0xFF8A4B00),
        onPrimary = Color.White,
        secondary = Color(0xFF00629E),
        background = Color(0xFFFFFBF7),
        surface = Color(0xFFFFFFFF),
        onBackground = Color(0xFF1B1B1F),
        onSurface = Color(0xFF1B1B1F),
        error = Color(0xFFB3261E),
    )

@Composable
fun UltimateAlarmTheme(
    dark: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(colorScheme = if (dark) Dark else Light, content = content)
}
