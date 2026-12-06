package com.ultimatealarm.app.ui.extras

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.ultimatealarm.domain.wake.NapPlanner
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/** One-off nap timer (R-501). The nap rings like an alarm, with the Math challenge. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NapDialog(
    napUntil: Instant?,
    onStart: (Int) -> Unit,
    onCancelNap: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nap timer") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (napUntil != null) {
                    val t = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withZone(ZoneId.systemDefault()).format(napUntil)
                    Text("Nap alarm set for $t.")
                }
                Text("Ring in:")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NapPlanner.PRESETS.forEach { m -> FilledTonalButton(onClick = { onStart(m) }) { Text("$m min") } }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } },
        dismissButton = {
            if (napUntil != null) TextButton(onClick = onCancelNap) { Text("Cancel nap") }
        },
    )
}
