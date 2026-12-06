package com.ultimatealarm.app.debug

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import com.ultimatealarm.app.sensors.MotionListener
import com.ultimatealarm.app.sensors.MotionSensors
import com.ultimatealarm.app.ui.theme.UltimateAlarmTheme
import com.ultimatealarm.domain.activity.AccelSample
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDateTime

/**
 * Debug-only recorder for real accelerometer traces (ADR-017, docs/TRACES.md). Not in release builds.
 * `adb shell am start -n com.ultimatealarm.app/.debug.TraceRecorderActivity`
 *
 * Streams the accelerometer through the app's [MotionSensors] (SENSOR_DELAY_GAME, no step sensors, so no
 * extra permission), resamples to 50 Hz and writes `getExternalFilesDir("traces")/<kind>-<timestamp>.csv`
 * in the fixture format ([TraceCsv]). Nothing leaves the device unless pulled with adb.
 */
class TraceRecorderActivity : ComponentActivity() {
    private enum class Phase { IDLE, COUNTDOWN, RECORDING, STOPPED }

    private val raw = ArrayList<AccelSample>()
    private var sensors: MotionSensors? = null
    private var countdownJob: Job? = null

    private var kind by mutableStateOf(TraceKind.WALKING)
    private var phase by mutableStateOf(Phase.IDLE)
    private var countdown by mutableIntStateOf(0)
    private var sampleCount by mutableIntStateOf(0)
    private var durationMs by mutableLongStateOf(0L)
    private var message by mutableStateOf("")

    private val listener =
        object : MotionListener {
            // Delivered on the main thread (registerListener without a Handler).
            override fun onAccel(sample: AccelSample) {
                if (phase != Phase.RECORDING) return
                raw.add(sample)
                sampleCount = raw.size
                durationMs = sample.tMillis - raw.first().tMillis
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { UltimateAlarmTheme { Screen() } }
    }

    override fun onDestroy() {
        stopSensors()
        super.onDestroy()
    }

    private fun start() {
        raw.clear()
        sampleCount = 0
        durationMs = 0
        message = ""
        phase = Phase.COUNTDOWN
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        countdownJob =
            lifecycleScope.launch {
                for (s in COUNTDOWN_SECONDS downTo 1) {
                    countdown = s
                    delay(ONE_SECOND_MS)
                }
                val m = MotionSensors(this@TraceRecorderActivity)
                if (!m.start(listener, steps = null)) {
                    message = "No accelerometer on this device."
                    phase = Phase.IDLE
                    return@launch
                }
                sensors = m
                phase = Phase.RECORDING
            }
    }

    private fun stop() {
        countdownJob?.cancel()
        stopSensors()
        phase = if (raw.size >= 2) Phase.STOPPED else Phase.IDLE
    }

    private fun discard() {
        stop()
        raw.clear()
        sampleCount = 0
        durationMs = 0
        message = "Discarded."
        phase = Phase.IDLE
    }

    private fun save() {
        val csv = TraceCsv.format(TraceCsv.resample(raw.toList()))
        val name = TraceCsv.fileName(kind, LocalDateTime.now())
        lifecycleScope.launch {
            val dir = getExternalFilesDir(TRACES_DIR)
            message =
                if (dir == null) {
                    "External files dir unavailable; nothing written."
                } else {
                    withContext(Dispatchers.IO) {
                        dir.mkdirs()
                        File(dir, name).writeText(csv)
                    }
                    raw.clear()
                    sampleCount = 0
                    durationMs = 0
                    phase = Phase.IDLE
                    "Saved $name\n\nadb pull ${dir.absolutePath}/$name"
                }
        }
    }

    private fun stopSensors() {
        sensors?.stop()
        sensors = null
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    @Composable
    private fun Screen() {
        Surface(Modifier.fillMaxSize()) {
            Column(
                Modifier.padding(16.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("Sensor trace recorder (debug)", style = MaterialTheme.typography.titleLarge)
                TraceKind.entries.forEach { k ->
                    Row(
                        Modifier.selectable(selected = kind == k, enabled = phase == Phase.IDLE, onClick = { kind = k }),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = kind == k, onClick = null, enabled = phase == Phase.IDLE)
                        Text(k.label, Modifier.padding(start = 8.dp))
                    }
                }
                val status =
                    when (phase) {
                        Phase.IDLE -> "Ready"
                        Phase.COUNTDOWN -> "Starting in $countdown s - get into position"
                        Phase.RECORDING -> "Recording"
                        Phase.STOPPED -> "Stopped"
                    }
                Text(status, style = MaterialTheme.typography.titleMedium)
                Text("Samples: $sampleCount   Duration: ${durationMs / 1000}.${durationMs % 1000 / 100} s")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    when (phase) {
                        Phase.IDLE -> Button(onClick = ::start) { Text("Start") }
                        Phase.COUNTDOWN, Phase.RECORDING -> Button(onClick = ::stop) { Text("Stop") }
                        Phase.STOPPED -> Button(onClick = ::save) { Text("Save CSV") }
                    }
                    OutlinedButton(onClick = ::discard, enabled = phase != Phase.IDLE) { Text("Discard") }
                }
                if (message.isNotEmpty()) {
                    SelectionContainer { Text(message, fontFamily = FontFamily.Monospace) }
                }
            }
        }
    }

    private companion object {
        const val TRACES_DIR = "traces"
        const val COUNTDOWN_SECONDS = 5
        const val ONE_SECOND_MS = 1_000L
    }
}
