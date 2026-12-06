package com.ultimatealarm.app.ui.challenge

import android.view.accessibility.AccessibilityManager
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.ultimatealarm.app.camera.CodeFrameScanner
import com.ultimatealarm.app.camera.CodeScan
import com.ultimatealarm.app.camera.FrameScanner
import com.ultimatealarm.app.camera.ScanCamera
import com.ultimatealarm.app.camera.TextFrameScanner
import com.ultimatealarm.app.camera.TextScan
import com.ultimatealarm.app.core.LocalLog
import com.ultimatealarm.domain.challenge.CameraWatchdog
import com.ultimatealarm.domain.challenge.ChallengeInput
import com.ultimatealarm.domain.challenge.Difficulty
import com.ultimatealarm.domain.challenge.DifficultyPresets
import com.ultimatealarm.domain.model.OcrMode
import com.ultimatealarm.domain.model.RegisteredCode
import com.ultimatealarm.domain.ocr.CodeMatcher
import com.ultimatealarm.domain.ocr.RegisteredTextMatcher
import com.ultimatealarm.domain.ocr.StabilityTracker
import com.ultimatealarm.domain.ocr.TextNormalizer
import com.ultimatealarm.domain.ocr.WordHunt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** A running scan camera: its preview, plus state for the torch and the "use the backup" offer. */
class ScanHandle(
    val previewView: PreviewView,
    val camera: ScanCamera,
) {
    var hasFlash by mutableStateOf(false)
    var torch by mutableStateOf(false)
    var offerBackup by mutableStateOf(false)
}

/**
 * Starts [scanner] on a camera bound to this composition. [onError] runs if the camera cannot start, never
 * delivers a frame, stops delivering, or the recognizer keeps failing (R-205), so the user is never stuck.
 */
@Composable
fun rememberScanPreview(
    scanner: FrameScanner,
    onError: (Throwable) -> Unit,
): ScanHandle {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val watchdog = remember { CameraWatchdog(System.currentTimeMillis()) }
    val handle =
        remember {
            ScanHandle(
                PreviewView(context).apply { scaleType = PreviewView.ScaleType.FILL_CENTER },
                ScanCamera(context, owner, scanner) { ok -> watchdog.onAnalysis(ok) },
            )
        }
    DisposableEffect(handle) {
        scope.launch {
            runCatching { handle.camera.start(handle.previewView.surfaceProvider) }
                .onSuccess { handle.hasFlash = handle.camera.hasFlash }
                .onFailure(onError)
        }
        onDispose {
            handle.camera.stop()
            (scanner as? TextFrameScanner)?.close()
            (scanner as? CodeFrameScanner)?.close()
        }
    }
    LaunchedEffect(handle, owner) {
        // Only while started: with the screen off CameraX delivers nothing, and that is not a broken camera.
        owner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            val stall = CameraWatchdog(System.currentTimeMillis())
            while (true) {
                delay(CameraWatchdog.CHECK_INTERVAL_MS)
                val now = System.currentTimeMillis()
                handle.offerBackup = handle.offerBackup || watchdog.offerBackup(now)
                if (watchdog.isFailing() || stall.check(now, handle.camera.lastFrameAt) == CameraWatchdog.Status.STALLED) {
                    LocalLog.w("SCAN_CAMERA", "stalled: no frames or repeated recognizer failures")
                    onError(IllegalStateException("camera stalled"))
                    break
                }
            }
        }
    }
    return handle
}

/** Torch toggle and, after a while, a way out to the backup challenge for text or codes that will not scan. */
@Composable
fun ScanControls(
    handle: ScanHandle,
    onInteract: () -> Unit,
    onBackup: () -> Unit,
) {
    if (handle.hasFlash) {
        OutlinedButton(
            onClick = {
                onInteract()
                handle.torch = !handle.torch
                handle.camera.setTorch(handle.torch)
            },
            modifier = Modifier.fillMaxWidth(),
        ) { Text(if (handle.torch) "Flashlight off" else "Too dark? Flashlight on") }
    }
    if (handle.offerBackup) {
        OutlinedButton(onClick = onBackup, modifier = Modifier.fillMaxWidth()) { Text("Can't scan it? Do the backup challenge instead") }
    }
}

@Composable
private fun isTalkBackOn(): Boolean {
    val context = LocalContext.current
    return remember { context.getSystemService(AccessibilityManager::class.java)?.isTouchExplorationEnabled == true }
}

/**
 * OCR challenge (R-320 … R-325). Mode A re-scans the text registered at setup; mode B is a word hunt. A result must
 * hold for 3 consecutive frames. The app's own on-screen strings are excluded from matches (R-324).
 */
@Suppress("LongMethod")
@Composable
fun OcrUi(
    mode: OcrMode,
    registeredText: String?,
    difficulty: Difficulty,
    onInteract: () -> Unit,
    onSuccess: (failures: Int) -> Unit,
    onUnavailable: (reason: String) -> Unit,
) {
    val params = remember { DifficultyPresets.ocr(difficulty) }
    val useRegistered = mode == OcrMode.REGISTERED_TEXT && !registeredText.isNullOrBlank()
    val rule = remember { WordHunt.rule(difficulty) }
    val title = if (useRegistered) "Scan the text you registered" else rule.describe()
    val ownUi = remember(title) { listOf(title, "Hold steady", "Emergency escape", "Snooze", "Wake up") }
    val tracker = remember { StabilityTracker(params.stableFrames) }
    var scan by remember { mutableStateOf<TextScan?>(null) }
    var matched by remember { mutableStateOf<String?>(null) }
    var bestSimilarity by remember { mutableStateOf(0.0) }
    var progress by remember { mutableStateOf(0.0) }
    var done by remember { mutableStateOf(false) }
    val talkBack = isTalkBackOn()

    val scanner =
        remember {
            TextFrameScanner { result ->
                if (done) return@TextFrameScanner
                scan = result
                val key =
                    if (useRegistered) {
                        val sim = RegisteredTextMatcher.bestSimilarity(registeredText, result.text)
                        bestSimilarity = maxOf(bestSimilarity, sim)
                        if (sim >= params.similarity) "registered" else null
                    } else {
                        WordHunt.findMatch(rule, result.text, ownUi)
                    }
                matched = key
                val stable = tracker.update(key)
                progress = tracker.progress
                // Recognized text is camera activity, not user input: it never keeps the alarm quiet (R-203).
                if (ChallengeInput.TEXT_RECOGNIZED.countsAsEngagement && result.text.isNotBlank()) onInteract()
                if (stable != null) {
                    done = true
                    onSuccess(0)
                }
            }
        }
    val handle =
        rememberScanPreview(scanner) {
            LocalLog.w("OCR", "camera unavailable: ${it.javaClass.simpleName}")
            onUnavailable("camera")
        }

    Column(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(title, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        if (useRegistered) Text("“$registeredText”", style = MaterialTheme.typography.bodyLarge)
        ScanPreview(handle.previewView, scan) { box ->
            val words = TextNormalizer.words(box.text)
            matched?.let { m -> m != "registered" && m in words } ?: false
        }
        LinearProgressIndicator(progress = { progress.toFloat() }, modifier = Modifier.fillMaxWidth())
        val status =
            when {
                matched != null -> "Hold steady…"
                useRegistered -> "Best match ${(bestSimilarity * 100).toInt()} % · need ${(params.similarity * 100).toInt()} %"
                else -> "Point the camera at printed text."
            }
        Text(status, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
        if (talkBack) {
            // Spoken feedback alternative (R-207): what the camera currently reads.
            val seen = scan?.let { TextNormalizer.words(it.text).take(SPOKEN_WORDS).joinToString(" ") }.orEmpty()
            Text("Seeing: ${seen.ifBlank { "no text" }}", modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
        }
        ScanControls(handle, onInteract) { onUnavailable("could not scan") }
    }
}

/** QR/barcode challenge (R-363): scan the code registered at setup. Two consecutive frames must agree. */
@Composable
fun CodeUi(
    registered: RegisteredCode?,
    onInteract: () -> Unit,
    onSuccess: (failures: Int) -> Unit,
    onUnavailable: (reason: String) -> Unit,
) {
    if (registered == null) {
        // Not reachable: the resolver requires a registered code. Never leave the user stuck (R-205).
        DisposableEffect(Unit) {
            onUnavailable("no code registered")
            onDispose { }
        }
        return
    }
    val tracker = remember { StabilityTracker(CODE_STABLE_FRAMES) }
    var status by remember { mutableStateOf("Point the camera at the code you registered.") }
    var done by remember { mutableStateOf(false) }
    val scanner =
        remember {
            CodeFrameScanner { codes: List<CodeScan> ->
                if (done) return@CodeFrameScanner
                // A code in view is camera activity, not user input (R-203).
                if (ChallengeInput.CODE_IN_VIEW.countsAsEngagement && codes.isNotEmpty()) onInteract()
                val hit = codes.any { CodeMatcher.matches(registered.value, registered.format, it.value, it.format) }
                status =
                    when {
                        hit -> "Got it — hold steady…"
                        codes.isNotEmpty() -> "That's a different code."
                        else -> "Point the camera at the code you registered."
                    }
                if (tracker.update(if (hit) "code" else null) != null) {
                    done = true
                    onSuccess(0)
                }
            }
        }
    val handle =
        rememberScanPreview(scanner) {
            LocalLog.w("CODE", "camera unavailable: ${it.javaClass.simpleName}")
            onUnavailable("camera")
        }
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text("Scan your code", fontSize = 24.sp, fontWeight = FontWeight.Bold)
        ScanPreview(handle.previewView, null)
        Text(status, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
        ScanControls(handle, onInteract) { onUnavailable("could not scan") }
    }
}

private const val SPOKEN_WORDS = 6
private const val CODE_STABLE_FRAMES = 2
