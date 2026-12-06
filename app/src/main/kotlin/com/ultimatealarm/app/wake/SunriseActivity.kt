package com.ultimatealarm.app.wake

import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.ultimatealarm.app.ring.RingingSession
import com.ultimatealarm.domain.wake.Sunrise
import kotlinx.coroutines.delay

/** Sunrise screen (R-402): brightens from deep red to warm white until the main alarm rings. */
class SunriseActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON)
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val minutes = intent.getIntExtra(EXTRA_MINUTES, DEFAULT_MINUTES).coerceAtLeast(1)
        val totalMs = minutes * 60_000L
        setContent {
            var progress by remember { mutableFloatStateOf(0f) }
            LaunchedEffect(Unit) {
                val start = System.currentTimeMillis()
                while (progress < 1f) {
                    progress = ((System.currentTimeMillis() - start).toFloat() / totalMs).coerceAtMost(1f)
                    window.attributes = window.attributes.apply { screenBrightness = Sunrise.brightnessAt(progress) }
                    if (RingingSession.isRinging) finish()
                    delay(TICK_MS)
                }
            }
            Box(
                Modifier.fillMaxSize().background(Color(Sunrise.colorAt(progress))).semantics {
                    contentDescription = "Sunrise wake-up light"
                },
                contentAlignment = Alignment.Center,
            ) { Text("Good morning", color = Color(0x88FFFFFF)) }
        }
    }

    companion object {
        const val EXTRA_MINUTES = "minutes"
        private const val DEFAULT_MINUTES = 10
        private const val TICK_MS = 1000L
    }
}
