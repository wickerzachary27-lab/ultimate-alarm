package com.ultimatealarm.app.ui.main

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ultimatealarm.domain.model.Alarm
import com.ultimatealarm.domain.schedule.NextFireCalculator
import kotlinx.coroutines.delay
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlarmListScreen(
    alarms: List<Alarm>,
    missingCritical: List<String>,
    onAdd: () -> Unit,
    onEdit: (Alarm) -> Unit,
    onToggle: (Alarm, Boolean) -> Unit,
    onSkip: (Alarm) -> Unit,
    onUnskip: (Alarm) -> Unit,
    onDelete: (Alarm) -> Unit,
    onTest: () -> Unit,
    onPermissions: () -> Unit,
    onStats: () -> Unit,
    onSettings: () -> Unit,
    onNap: () -> Unit,
) {
    var now by remember { mutableStateOf(Instant.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000)
            now = Instant.now()
        }
    }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Ultimate Alarm") },
                actions = {
                    IconButton(onClick = onNap) { Icon(Icons.Default.Timer, contentDescription = "Nap timer") }
                    IconButton(onClick = onStats) { Icon(Icons.Default.BarChart, contentDescription = "Statistics") }
                    IconButton(onClick = onSettings) { Icon(Icons.Default.Settings, contentDescription = "Settings") }
                },
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onAdd) { Icon(Icons.Default.Add, contentDescription = "Add alarm") }
        },
    ) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (missingCritical.isNotEmpty()) {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                        Column(Modifier.padding(16.dp)) {
                            Text("Alarms may not ring", style = MaterialTheme.typography.titleMedium)
                            Text("Missing: ${missingCritical.joinToString()}")
                            TextButton(onClick = onPermissions) { Text("Fix now") }
                        }
                    }
                }
            }
            item {
                OutlinedButton(onClick = onTest, modifier = Modifier.fillMaxWidth()) { Text("Test my alarm (rings in 10 s)") }
            }
            if (alarms.isEmpty()) {
                item { Text("No alarms yet. Tap + to add one.", modifier = Modifier.padding(24.dp)) }
            }
            items(alarms, key = { it.id }) { alarm ->
                AlarmCard(alarm, now, onEdit, onToggle, onSkip, onUnskip, onDelete)
            }
            item { Spacer(Modifier.padding(40.dp)) }
        }
    }
}

@Composable
private fun AlarmCard(
    alarm: Alarm,
    now: Instant,
    onEdit: (Alarm) -> Unit,
    onToggle: (Alarm, Boolean) -> Unit,
    onSkip: (Alarm) -> Unit,
    onUnskip: (Alarm) -> Unit,
    onDelete: (Alarm) -> Unit,
) {
    val zone = ZoneId.systemDefault()
    val next = NextFireCalculator.nextFire(alarm.schedule, now, zone)
    val time = alarm.schedule.time.format(DateTimeFormatter.ofPattern("HH:mm"))
    Card(onClick = { onEdit(alarm) }, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(time, fontSize = 40.sp)
                    Text(listOf(alarm.label, Format.days(alarm.schedule.repeatDays)).filter { it.isNotBlank() }.joinToString(" · "))
                }
                Switch(
                    checked = alarm.schedule.enabled,
                    onCheckedChange = { onToggle(alarm, it) },
                    modifier = Modifier.semantics { contentDescription = "Alarm at $time enabled" },
                )
            }
            Text(Format.plan(alarm.plan) + " · " + alarm.difficulty.name.lowercase(), style = MaterialTheme.typography.bodyMedium)
            if (next != null) Text(Format.until(Duration.between(now, next.at)), style = MaterialTheme.typography.bodySmall)
            Row {
                if (alarm.schedule.enabled && alarm.schedule.isRepeating) {
                    if (alarm.schedule.skipUntil?.isAfter(now) == true) {
                        TextButton(onClick = { onUnskip(alarm) }) { Text("Undo skip") }
                    } else {
                        TextButton(onClick = { onSkip(alarm) }) { Text("Skip next") }
                    }
                }
                TextButton(onClick = { onDelete(alarm) }) { Text("Delete") }
            }
        }
    }
}
