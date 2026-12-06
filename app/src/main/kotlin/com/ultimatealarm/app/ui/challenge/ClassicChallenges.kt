package com.ultimatealarm.app.ui.challenge

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ultimatealarm.domain.challenge.ChallengeState
import com.ultimatealarm.domain.challenge.MemoryChallenge
import com.ultimatealarm.domain.challenge.PhraseChallenge
import kotlinx.coroutines.delay

/** Type-a-phrase (R-361). Autocorrect is off and pasted text is rejected. */
@Composable
fun PhraseUi(
    challenge: PhraseChallenge,
    onInteract: () -> Unit,
    onSuccess: (failures: Int) -> Unit,
) {
    var input by remember { mutableStateOf("") }
    var state by remember { mutableStateOf(challenge.state) }
    Column(Modifier.fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        LinearProgressIndicator(progress = { challenge.progressFor(input) }, modifier = Modifier.fillMaxWidth())
        Text(
            challenge.phrase,
            fontSize = 26.sp,
            modifier = Modifier.padding(vertical = 24.dp).semantics { contentDescription = "Type: ${challenge.phrase}" },
        )
        OutlinedTextField(
            value = input,
            onValueChange = { new ->
                onInteract()
                if (challenge.acceptEdit(input, new)) input = new
            },
            label = { Text("Type it here") },
            keyboardOptions =
                KeyboardOptions(
                    capitalization = KeyboardCapitalization.None,
                    autoCorrectEnabled = false,
                    keyboardType = KeyboardType.Password,
                ),
            modifier = Modifier.fillMaxWidth(),
        )
        StatusLine(state)
        Button(
            onClick = {
                onInteract()
                state = challenge.submit(input)
                if (state.isDone) onSuccess(state.failures)
            },
            enabled = input.isNotBlank(),
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp).height(64.dp),
        ) { Text("Submit", fontSize = 22.sp) }
    }
}

/**
 * Memory grid (R-364). The sequence flashes one tile at a time; tiles are large buttons with their
 * position announced, and "Show again" replays the sequence at no cost (R-207).
 */
@Composable
fun MemoryUi(
    challenge: MemoryChallenge,
    onInteract: () -> Unit,
    onSuccess: (failures: Int) -> Unit,
) {
    var state by remember { mutableStateOf(challenge.state) }
    var lit by remember { mutableIntStateOf(-1) }
    var round by remember { mutableIntStateOf(0) }
    LaunchedEffect(round) {
        if (challenge.phase != MemoryChallenge.Phase.SHOWING) return@LaunchedEffect
        delay(SHOW_PAUSE_MS)
        challenge.sequence.forEach { tile ->
            lit = tile
            delay(FLASH_MS)
            lit = -1
            delay(GAP_MS)
        }
        challenge.shown()
        state = challenge.state
    }
    val showing = challenge.phase == MemoryChallenge.Phase.SHOWING
    val side = challenge.tiles.let { n -> generateSequence(1) { it + 1 }.first { it * it >= n } }
    Column(Modifier.fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        LinearProgressIndicator(progress = { state.progress }, modifier = Modifier.fillMaxWidth())
        StatusLine(state)
        val announce = if (showing && lit >= 0) "Tile ${lit + 1}" else ""
        Text(announce, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Assertive })
        for (r in 0 until side) {
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (c in 0 until side) {
                    val tile = r * side + c
                    val color =
                        if (tile == lit) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                    Box(
                        Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(color)
                            .semantics {
                                role = Role.Button
                                contentDescription = "Tile ${tile + 1}, row ${r + 1}, column ${c + 1}"
                            }.clickable(enabled = !showing) {
                                onInteract()
                                state = challenge.tap(tile)
                                when {
                                    state.isDone -> onSuccess(state.failures)
                                    challenge.phase == MemoryChallenge.Phase.SHOWING -> round++
                                }
                            },
                    )
                }
            }
        }
        OutlinedButton(
            onClick = {
                onInteract()
                challenge.replay()
                state = challenge.state
                round++
            },
            enabled = !showing,
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp).height(56.dp),
        ) { Text("Show again") }
    }
}

@Composable
private fun StatusLine(state: ChallengeState) {
    if (state.message.isEmpty()) return
    Text(
        state.message,
        color =
            if (state.status == ChallengeState.Status.LAST_ATTEMPT_FAILED) {
                MaterialTheme.colorScheme.error
            } else {
                MaterialTheme.colorScheme.onBackground
            },
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.padding(top = 8.dp).semantics { liveRegion = LiveRegionMode.Polite },
    )
}

private const val SHOW_PAUSE_MS = 700L
private const val FLASH_MS = 600L
private const val GAP_MS = 250L
