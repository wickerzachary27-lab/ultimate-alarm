package com.ultimatealarm.app.ui.ringing

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ultimatealarm.app.ring.ChallengeRun
import com.ultimatealarm.app.ring.RingState
import com.ultimatealarm.app.ui.challenge.ChallengeHost
import com.ultimatealarm.domain.challenge.DismissReason
import com.ultimatealarm.domain.challenge.EscapePolicy
import kotlinx.coroutines.delay
import java.time.Duration
import java.time.Instant
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import kotlin.random.Random

@Composable
fun RingingScreen(
    state: RingState,
    run: ChallengeRun,
    escape: EscapePolicy,
    onInteract: () -> Unit,
    onChainComplete: (failures: Int, snoozeMode: Boolean) -> Unit,
    onSnoozeNoChallenge: () -> Unit,
    onEscape: (DismissReason) -> Unit,
) {
    val alarm = state.alarm
    val chain = run.chain
    // Seeded from the ring's ChallengeRun and written back to it, so a re-created screen resumes (R-201).
    var stepIndex by remember { mutableIntStateOf(chain.index) }
    var failures by remember { mutableIntStateOf(run.failures) }
    var snoozeMode by remember { mutableStateOf(run.snoozeMode) }
    var now by remember { mutableStateOf(Instant.now()) }
    var showEscapeMath by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        while (true) {
            now = Instant.now()
            // The screen before this one (the phone was turned) can report its step late: follow the chain (ADR-036).
            stepIndex = chain.index
            delay(1000)
        }
    }
    val snoozeAllowed = alarm != null && alarm.snooze.canSnooze(alarm.snoozeCount)
    Column(
        Modifier
            .fillMaxSize()
            .background(
                MaterialTheme.colorScheme.background,
            ).systemBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm")), fontSize = 64.sp, color = MaterialTheme.colorScheme.onBackground)
        Text(
            alarm?.label?.takeIf { it.isNotBlank() } ?: "Wake up!",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
        )
        if (state.locked) {
            Text(
                "Phone hasn't been unlocked since restart: using the backup challenge.",
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.secondary,
            )
        }
        val current = chain.steps.getOrNull(stepIndex)
        if (chain.steps.size > 1) {
            Text(
                "Challenge ${stepIndex + 1} of ${chain.steps.size}",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            LinearProgressIndicator(progress = { chain.overall(0f) }, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp))
        }
        if (snoozeMode) Text("Complete the challenge to snooze", color = MaterialTheme.colorScheme.secondary)
        current?.substitutedFor?.let {
            Text(
                "${it.name.lowercase().replace('_', ' ')} isn't available right now — using ${current.type.name.lowercase()} instead.",
                color = MaterialTheme.colorScheme.secondary,
                textAlign = TextAlign.Center,
            )
        }
        if (current != null) {
            // The step on the screen now. Read inside the callback, stepIndex could already be the next one.
            val step = stepIndex
            Box(Modifier.fillMaxWidth()) {
                ChallengeHost(current, step, alarm, onInteract) { f ->
                    val moved = chain.advance(step)
                    stepIndex = chain.index
                    if (moved) {
                        failures += f
                        run.failures = failures
                        if (chain.isComplete) onChainComplete(failures, snoozeMode)
                    }
                }
            }
        }
        val stacked = RingingControlsLayout.stacked(LocalDensity.current.fontScale)
        val controls: @Composable (Modifier) -> Unit = { cell ->
            if (snoozeAllowed && !snoozeMode && alarm != null) {
                OutlinedButton(
                    onClick = {
                        onInteract()
                        if (alarm.snooze.challengeToSnooze) {
                            snoozeMode = true
                            run.snoozeMode = true
                        } else {
                            onSnoozeNoChallenge()
                        }
                    },
                    modifier = cell.heightIn(min = RingingControlsLayout.MIN_HEIGHT_DP.dp),
                ) {
                    val len = alarm.snooze.nextLength(alarm.snoozeCount)?.toMinutes()
                    Text(
                        if (alarm.snooze.challengeToSnooze) "Snooze ($len min, challenge)" else "Snooze $len min",
                        textAlign = TextAlign.Center,
                    )
                }
            }
            EscapeButton(escape, state.startedAt, now, cell, onTimeEscape = { onEscape(DismissReason.ESCAPE_TIMEOUT) }) {
                showEscapeMath = true
            }
        }
        // R-207: at large font scales the two controls stack so their labels, countdown and progress all fit.
        if (stacked) {
            Column(Modifier.fillMaxWidth().padding(top = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                controls(Modifier.fillMaxWidth())
            }
        } else {
            Row(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                controls(Modifier.weight(1f))
            }
        }
    }
    if (showEscapeMath) EscapeMathDialog(escape, onDismiss = { showEscapeMath = false }) { onEscape(DismissReason.ESCAPE_LONG_PRESS) }
}

@Composable
private fun EscapeButton(
    escape: EscapePolicy,
    startedAt: Instant,
    now: Instant,
    modifier: Modifier,
    onTimeEscape: () -> Unit,
    onLongPressDone: () -> Unit,
) {
    val timeOk = escape.timeEscapeAvailable(startedAt, now)
    var pressProgress by remember { mutableFloatStateOf(0f) }
    val label = if (timeOk) "Emergency stop" else "Hold 3 s for emergency stop"
    Box(
        modifier
            .heightIn(min = RingingControlsLayout.MIN_HEIGHT_DP.dp)
            .background(MaterialTheme.colorScheme.surface)
            .semantics {
                contentDescription = label
                onLongClick(label = "Emergency stop") {
                    onLongPressDone()
                    true
                }
            }.pointerInput(timeOk) {
                awaitEachGesture {
                    awaitFirstDown()
                    if (timeOk) {
                        waitForUpOrCancellation()?.let { onTimeEscape() }
                        return@awaitEachGesture
                    }
                    val down = System.currentTimeMillis()
                    var done = false
                    while (true) {
                        var ended = false
                        withTimeoutOrNull(POLL_MS) {
                            waitForUpOrCancellation()
                            ended = true
                        }
                        val held = Duration.ofMillis(System.currentTimeMillis() - down)
                        pressProgress = (held.toMillis() / escape.longPress.toMillis().toFloat()).coerceAtMost(1f)
                        if (!done && escape.longPressSatisfied(held)) {
                            done = true
                            onLongPressDone()
                        }
                        if (ended) break
                    }
                    pressProgress = 0f
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Column(Modifier.padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, color = MaterialTheme.colorScheme.onSurface, textAlign = TextAlign.Center)
            if (!timeOk) {
                val left = escape.remaining(startedAt, now)
                Text(
                    "or tap in ${RingingControlsLayout.countdown(left)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            if (pressProgress >
                0f
            ) {
                LinearProgressIndicator(progress = { pressProgress }, modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp))
            }
        }
    }
}

private const val POLL_MS = 50L

@Composable
private fun EscapeMathDialog(
    escape: EscapePolicy,
    onDismiss: () -> Unit,
    onSolved: () -> Unit,
) {
    val problem = remember { escape.escapeProblem(Random.Default) }
    var input by remember { mutableStateOf("") }
    var wrong by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Emergency stop") },
        text = {
            Column {
                Text("Solve to stop the alarm. This is logged in your stats.")
                Text("${problem.text} = ?", fontSize = 32.sp, modifier = Modifier.padding(vertical = 8.dp))
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it.filter(Char::isDigit).take(3) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    label = { Text("Answer") },
                    isError = wrong,
                )
            }
        },
        confirmButton = {
            Button(onClick = { if (input.toIntOrNull() == problem.answer) onSolved() else wrong = true }) { Text("Stop alarm") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
