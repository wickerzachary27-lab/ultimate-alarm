package com.ultimatealarm.app.ui.challenge

import android.view.accessibility.AccessibilityManager
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.ultimatealarm.app.camera.ColorCamera
import com.ultimatealarm.app.core.LocalLog
import com.ultimatealarm.domain.challenge.CameraWatchdog
import com.ultimatealarm.domain.challenge.Difficulty
import com.ultimatealarm.domain.challenge.DifficultyPresets
import com.ultimatealarm.domain.color.CheatVerdict
import com.ultimatealarm.domain.color.ColorHuntEngine
import com.ultimatealarm.domain.color.ColorReading
import com.ultimatealarm.domain.color.LockResult
import com.ultimatealarm.domain.color.NamedColor
import com.ultimatealarm.domain.color.Palette
import com.ultimatealarm.domain.color.PaletteSelector
import com.ultimatealarm.domain.color.Rgb
import com.ultimatealarm.domain.color.nearest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant

/**
 * Color Hunt (R-300 … R-310). The alarm keeps ringing throughout; a failed attempt only shows the score (R-204).
 * [onUnavailable] switches to the backup challenge when the camera cannot be used or it stays too dark (R-205).
 */
@Composable
fun ColorHuntUi(
    difficulty: Difficulty,
    onInteract: () -> Unit,
    onSuccess: (failures: Int) -> Unit,
    onUnavailable: (reason: String) -> Unit,
) {
    val context = LocalContext.current
    val services = LocalChallengeServices.current
    val accessible =
        remember {
            context.getSystemService(AccessibilityManager::class.java)?.isTouchExplorationEnabled == true
        }
    val params = remember { if (accessible) DifficultyPresets.accessibleColor() else DifficultyPresets.color(difficulty) }
    var target by remember { mutableStateOf<NamedColor?>(null) }
    LaunchedEffect(Unit) {
        val history = withContext(Dispatchers.IO) { runCatching { services.colorHistory() }.getOrDefault(emptyMap()) }
        target = PaletteSelector.pick(difficulty, history, Instant.now())
    }
    val t = target
    if (t == null) {
        Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }
    ColorHuntContent(t, params.passPercent, params.antiCheat, accessible, onInteract, onSuccess, onUnavailable)
}

@Suppress("LongMethod", "CyclomaticComplexMethod", "LongParameterList")
@Composable
private fun ColorHuntContent(
    target: NamedColor,
    passPercent: Int,
    antiCheat: Boolean,
    accessible: Boolean,
    onInteract: () -> Unit,
    onSuccess: (failures: Int) -> Unit,
    onUnavailable: (reason: String) -> Unit,
) {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val services = LocalChallengeServices.current
    val scope = rememberCoroutineScope()
    val engine = remember(target) { ColorHuntEngine(target, passPercent, antiCheat) }
    var reading by remember { mutableStateOf<ColorReading?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    var torch by remember { mutableStateOf(false) }
    var darkSince by remember { mutableStateOf<Long?>(null) }
    var done by remember { mutableStateOf(false) }
    var lastEngaged by remember { mutableStateOf(0L) }
    val previewView = remember { PreviewView(context).apply { scaleType = PreviewView.ScaleType.FILL_CENTER } }

    fun handle(result: LockResult) {
        onInteract()
        when (result) {
            LockResult.NoFrame -> message = "Point the camera at something first."
            LockResult.TooDark -> message = "Too dark to grade. Turn on a light or the flashlight."
            LockResult.Finished -> Unit
            is LockResult.Rejected ->
                message =
                    when (result.verdict) {
                        CheatVerdict.SAME_SCENE -> "Get up and find it somewhere else — this is where you started."
                        else -> "That looks like a screen. Find a real object."
                    }
            is LockResult.Graded -> {
                val a = result.attempt
                val pct = a.percent.toInt()
                message =
                    if (a.passed) "Match $pct %. You're up!" else "Match $pct % — need $passPercent %. Try something closer."
                if (a.passed && !done) {
                    done = true
                    scope.launch {
                        val best = synchronized(engine) { engine.session.best } ?: a
                        withContext(Dispatchers.IO) { runCatching { services.recordColor(target, best, Instant.now()) } }
                        delay(RESULT_PAUSE_MS)
                        onSuccess(synchronized(engine) { engine.session.history }.count { !it.passed })
                    }
                }
            }
        }
    }

    val camera =
        remember {
            ColorCamera(context, owner) { frame, time ->
                val r = synchronized(engine) { engine.onFrame(frame, time) }
                scope.launch {
                    if (done) return@launch
                    reading = r
                    darkSince = if (r.tooDark) darkSince ?: time else null
                    if (r.holdProgress > 0 && time - lastEngaged > ENGAGE_INTERVAL_MS) {
                        lastEngaged = time
                        onInteract()
                    }
                    r.autoLock?.let(::handle)
                }
            }
        }
    DisposableEffect(camera) {
        scope.launch {
            runCatching { camera.start(previewView.surfaceProvider) }
                .onSuccess {
                    delay(ColorCamera.METERING_MILLIS)
                    camera.setExposureLocked(true)
                    synchronized(engine) { engine.markStartScene() }
                }.onFailure {
                    LocalLog.w("COLOR_HUNT", "camera unavailable: ${it.javaClass.simpleName}")
                    onUnavailable("camera")
                }
        }
        onDispose {
            camera.stop()
            if (!done) {
                // Abandoned (backup, escape, snooze): still record the target so it is not repeated tomorrow (R-307).
                val best = synchronized(engine) { engine.session.best }
                CoroutineScope(
                    SupervisorJob() + Dispatchers.IO,
                ).launch { runCatching { services.recordColor(target, best, Instant.now()) } }
            }
        }
    }
    LaunchedEffect(camera, owner) {
        // A camera that binds but never (or no longer) delivers frames must not leave a black preview (R-205).
        // Only while started: with the screen off CameraX delivers nothing, and that is not a broken camera.
        owner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            val watchdog = CameraWatchdog(System.currentTimeMillis())
            while (!done) {
                delay(CameraWatchdog.CHECK_INTERVAL_MS)
                if (watchdog.check(System.currentTimeMillis(), camera.lastFrameAt) == CameraWatchdog.Status.STALLED) {
                    LocalLog.w("COLOR_HUNT", "camera stalled")
                    onUnavailable("camera stalled")
                    break
                }
            }
        }
    }
    val tooDarkTooLong = darkSince?.let { System.currentTimeMillis() - it > DARK_FALLBACK_MS } == true

    Column(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier =
                Modifier.semantics(mergeDescendants = true) {
                    contentDescription = "Find something ${target.name}. Color ${target.hex.drop(1).chunked(2).joinToString(" ")}."
                },
        ) {
            Swatch(target.rgb, 56)
            Column(Modifier.padding(start = 12.dp)) {
                Text("Find: ${target.name}", fontSize = 24.sp, fontWeight = FontWeight.Bold)
                Text(target.hex, style = MaterialTheme.typography.bodyLarge)
            }
        }
        Box(
            Modifier.fillMaxWidth().aspectRatio(1f).background(Color.Black, RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center,
        ) {
            AndroidView(factory = { previewView }, modifier = Modifier.fillMaxSize())
            Reticle(reading?.holdProgress ?: 0.0)
        }
        val r = reading
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Swatch(r?.sample ?: Rgb(0, 0, 0), 40)
            val pct = r?.percent?.toInt() ?: 0
            val near = r?.let { Palette.nearest(it.sample).name }
            Text(
                "Match $pct %",
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                modifier =
                    Modifier.semantics {
                        if (accessible) liveRegion = LiveRegionMode.Polite
                        contentDescription = "Match $pct percent" + (near?.let { ", close to $it" } ?: "")
                    },
            )
            FilledTonalIconToggleButton(
                checked = torch,
                onCheckedChange = {
                    onInteract()
                    torch = it
                    camera.setExposureLocked(false)
                    camera.setTorch(it)
                    scope.launch {
                        delay(ColorCamera.METERING_MILLIS)
                        camera.setExposureLocked(true)
                    }
                },
                modifier = Modifier.size(56.dp),
            ) {
                Icon(
                    if (torch) Icons.Filled.FlashOff else Icons.Filled.FlashOn,
                    contentDescription = if (torch) "Flashlight off" else "Flashlight on",
                )
            }
        }
        val best = synchronized(engine) { engine.session.best }
        Text("Best so far: ${best?.percent?.toInt() ?: 0} % · need $passPercent %", style = MaterialTheme.typography.bodyMedium)
        LinearProgressIndicator(progress = {
            ((best?.percent ?: 0.0) / passPercent).toFloat().coerceIn(0f, 1f)
        }, modifier = Modifier.fillMaxWidth())
        if (r?.tooDark == true) {
            Text("Too dark to grade — turn on a light or the flashlight.", color = MaterialTheme.colorScheme.error)
        }
        message?.let {
            ResultCard(
                target,
                synchronized(engine) { engine.session.history }
                    .lastOrNull()
                    ?.sample,
                it,
            )
        }
        Button(
            onClick = { handle(synchronized(engine) { engine.lockIn() }) },
            enabled = r != null && !r.tooDark && !done,
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
        ) { Text("Lock in", fontSize = 20.sp) }
        if (tooDarkTooLong) {
            OutlinedButton(onClick = { onUnavailable("too dark") }, modifier = Modifier.fillMaxWidth()) {
                Text("Too dark? Do the backup challenge instead")
            }
        }
    }
}

@Composable
private fun ResultCard(
    target: NamedColor,
    sample: Rgb?,
    message: String,
) {
    Card(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Swatch(target.rgb, 32)
            sample?.let { Swatch(it, 32) }
            Text(message, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
        }
    }
}

@Composable
private fun Swatch(
    rgb: Rgb,
    sizeDp: Int,
) {
    Box(
        Modifier
            .size(sizeDp.dp)
            .background(Color(rgb.toArgb()), RoundedCornerShape(8.dp))
            .border(2.dp, Color.White, RoundedCornerShape(8.dp)),
    )
}

/**
 * Square reticle at the centre of the preview showing exactly the sampled 24×24 analysis pixels (R-301): in
 * portrait the analysis image's short side (240 px) spans the square preview's width under FILL_CENTER.
 * Fills clockwise as the steady-hold progresses (R-305).
 */
@Composable
private fun Reticle(progress: Double) {
    Canvas(Modifier.fillMaxSize()) {
        val side = size.minDimension * RETICLE_FRACTION
        val stroke = 3.dp.toPx()
        val topLeft = Offset((size.width - side) / 2, (size.height - side) / 2)
        drawRect(Color.White, topLeft = topLeft, size = Size(side, side), style = Stroke(stroke))
        if (progress > 0) {
            val pad = stroke * 3
            drawArc(
                color = Color(0xFF7CFFB2),
                startAngle = -90f,
                sweepAngle = (360 * progress).toFloat(),
                useCenter = false,
                topLeft = Offset(topLeft.x - pad, topLeft.y - pad),
                size = Size(side + pad * 2, side + pad * 2),
                style = Stroke(stroke),
            )
        }
    }
}

private const val RETICLE_FRACTION = 24f / 240f
private const val RESULT_PAUSE_MS = 1_200L
private const val ENGAGE_INTERVAL_MS = 1_000L
private const val DARK_FALLBACK_MS = 20_000L
