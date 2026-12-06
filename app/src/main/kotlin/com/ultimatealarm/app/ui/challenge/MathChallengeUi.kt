package com.ultimatealarm.app.ui.challenge

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ultimatealarm.domain.challenge.ChallengeState
import com.ultimatealarm.domain.challenge.MathChallenge

/**
 * Math challenge with a large on-screen keypad (also its own accessible alternative, R-207):
 * no system keyboard needed, 64 dp keys, problem announced via a live region.
 */
@Composable
fun MathChallengeUi(
    challenge: MathChallenge,
    onInteract: () -> Unit,
    onSuccess: (failures: Int) -> Unit,
) {
    var input by remember { mutableStateOf("") }
    var state by remember { mutableStateOf(challenge.state) }
    var tick by remember { mutableIntStateOf(0) }
    Column(Modifier.fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        LinearProgressIndicator(progress = { state.progress }, modifier = Modifier.fillMaxWidth())
        Text(
            text = challenge.problem.text + " = ?",
            fontSize = 44.sp,
            fontWeight = FontWeight.Bold,
            modifier =
                Modifier.padding(top = 24.dp).semantics {
                    liveRegion = LiveRegionMode.Polite
                    contentDescription = "Problem: ${challenge.problem.text.replace("×", "times").replace("−", "minus")}"
                },
        )
        Text(
            text = input.ifEmpty { " " },
            fontSize = 40.sp,
            modifier = Modifier.padding(8.dp).semantics { contentDescription = "Your answer: ${input.ifEmpty { "empty" }}" },
        )
        if (state.message.isNotEmpty()) {
            Text(
                state.message,
                color =
                    if (state.status ==
                        ChallengeState.Status.LAST_ATTEMPT_FAILED
                    ) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onBackground
                    },
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
        val rows = listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"), listOf("−", "0", "⌫"))
        rows.forEach { row ->
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { key ->
                    FilledTonalButton(
                        onClick = {
                            onInteract()
                            input =
                                when (key) {
                                    "⌫" -> input.dropLast(1)
                                    "−" -> if (input.startsWith("-")) input.drop(1) else "-$input"
                                    else -> (input + key).take(6)
                                }
                        },
                        modifier =
                            Modifier.weight(1f).height(64.dp).semantics {
                                contentDescription =
                                    when (key) {
                                        "⌫" -> "Delete"
                                        "−" -> "Toggle minus"
                                        else -> key
                                    }
                            },
                    ) { Text(key, fontSize = 26.sp) }
                }
            }
        }
        Button(
            onClick = {
                onInteract()
                state = challenge.submit(input)
                input = ""
                tick++
                if (state.isDone) onSuccess(state.failures)
            },
            enabled = input.isNotEmpty() && input != "-",
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp).height(64.dp),
        ) { Text("Submit", fontSize = 22.sp) }
    }
}
