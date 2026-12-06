package com.ultimatealarm.app.ui.extras

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ultimatealarm.app.core.LocalLog
import com.ultimatealarm.domain.wake.BedtimePlanner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

/** Bedtime reminder (R-500), JSON backup/restore via the Storage Access Framework (R-503), and permissions. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onPermissions: () -> Unit,
    vm: ExtrasViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val (bedtimeOn, sleepMinutes) = vm.bedtime.collectAsStateWithLifecycle().value
    val message by vm.message.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(message) {
        message?.let {
            snackbar.showSnackbar(it)
            vm.consumeMessage()
        }
    }
    val export =
        rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
            if (uri == null) return@rememberLauncherForActivityResult
            scope.launch {
                val ok =
                    runCatching {
                        val text = vm.exportJson()
                        withContext(Dispatchers.IO) {
                            checkNotNull(context.contentResolver.openOutputStream(uri, "wt")).use { it.write(text.toByteArray()) }
                        }
                    }.onFailure { LocalLog.e("BACKUP_EXPORT_FAIL", t = it) }.isSuccess
                vm.reportExport(ok)
            }
        }
    val import =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri == null) return@rememberLauncherForActivityResult
            scope.launch {
                val text =
                    withContext(Dispatchers.IO) {
                        runCatching {
                            checkNotNull(context.contentResolver.openInputStream(uri)).use { s ->
                                s.readNBytesCompat(MAX_BACKUP_BYTES).decodeToString()
                            }
                        }.getOrNull()
                    }
                if (text == null) vm.reportReadFailure() else vm.importJson(text)
            }
        }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Bedtime reminder", style = MaterialTheme.typography.titleMedium)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Remind me 15 min before I need to sleep", Modifier.weight(1f))
                Switch(checked = bedtimeOn, onCheckedChange = { vm.setBedtime(it, sleepMinutes) })
            }
            val hours = sleepMinutes / MINUTES_PER_HOUR
            val minutes = sleepMinutes % MINUTES_PER_HOUR
            Text("Target sleep: ${hours}h${if (minutes > 0) " ${minutes}m" else ""}")
            Slider(
                value = sleepMinutes.toFloat(),
                onValueChange = { vm.setBedtime(bedtimeOn, (it / STEP).toInt() * STEP) },
                valueRange = BedtimePlanner.MIN_SLEEP_MINUTES.toFloat()..BedtimePlanner.MAX_SLEEP_MINUTES.toFloat(),
                steps = (BedtimePlanner.MAX_SLEEP_MINUTES - BedtimePlanner.MIN_SLEEP_MINUTES) / STEP - 1,
                enabled = bedtimeOn,
                modifier = Modifier.semantics { contentDescription = "Target sleep, $hours hours $minutes minutes" },
            )
            HorizontalDivider()
            Text("Backup", style = MaterialTheme.typography.titleMedium)
            Text(
                "Export your alarms and settings to a JSON file you choose, or import one. " +
                    "Nothing leaves the device unless you move the file.",
                style = MaterialTheme.typography.bodyMedium,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(onClick = { export.launch("ultimate-alarm-${LocalDate.now()}.json") }) { Text("Export") }
                OutlinedButton(onClick = { import.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) }) {
                    Text("Import")
                }
            }
            HorizontalDivider()
            OutlinedButton(onClick = onPermissions, modifier = Modifier.fillMaxWidth()) { Text("Permissions and battery") }
        }
    }
}

/** Reads at most [limit] bytes, so a huge wrong file cannot exhaust memory. */
private fun java.io.InputStream.readNBytesCompat(limit: Int): ByteArray {
    val out = java.io.ByteArrayOutputStream()
    val buf = ByteArray(BUFFER)
    while (out.size() < limit) {
        val n = read(buf, 0, minOf(buf.size, limit - out.size()))
        if (n < 0) break
        out.write(buf, 0, n)
    }
    return out.toByteArray()
}

private const val MAX_BACKUP_BYTES = 2 * 1024 * 1024
private const val BUFFER = 8192
private const val MINUTES_PER_HOUR = 60
private const val STEP = 15
