package com.ultimatealarm.app.ui.stats

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ultimatealarm.app.ui.extras.ExtrasViewModel
import com.ultimatealarm.app.ui.extras.StatsUi
import com.ultimatealarm.domain.color.Rgb
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/** Wake-up history, streaks, snoozes, escapes and Color Hunt history (R-502). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatsScreen(
    onBack: () -> Unit,
    vm: ExtrasViewModel = hiltViewModel(),
) {
    val stats by vm.stats.collectAsStateWithLifecycle()
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Statistics") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                },
            )
        },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val s = stats
            if (s == null) {
                Text("Loading…")
            } else {
                StatsBody(s)
            }
        }
    }
}

@Composable
private fun StatsBody(s: StatsUi) {
    val w = s.wake
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Tile("Wake-up streak", "${w.currentStreak} d", "best ${w.bestStreak}", Modifier.weight(1f))
        Tile("Wake-ups", "${w.wakeUps}", "${w.viaChallenge} by challenge", Modifier.weight(1f))
    }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Tile("Avg. challenge", w.averageChallengeSeconds?.let { "${it}s" } ?: "–", "${w.failedAttempts} failed tries", Modifier.weight(1f))
        Tile("Snoozes", "${w.snoozes}", "${w.escapes} escapes", Modifier.weight(1f))
    }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Tile("Wake-up checks", "${w.wakeChecksPassed}", "${w.wakeChecksMissed} missed", Modifier.weight(1f))
        Tile("Color streak", "${s.colorStreak.current} d", "best ${s.colorStreak.best}", Modifier.weight(1f))
    }
    Text("Last ${w.lastDays.size} days", style = MaterialTheme.typography.titleMedium)
    val max = (w.lastDays.maxOfOrNull { it.wakeUps + it.snoozes } ?: 0).coerceAtLeast(1)
    Row(
        Modifier.fillMaxWidth().height(96.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        w.lastDays.reversed().forEach { d ->
            val label = "${d.date}: ${d.wakeUps} wake-ups, ${d.snoozes} snoozes, ${d.escapes} escapes"
            Column(
                Modifier.weight(1f).fillMaxHeight().clearAndSetSemantics { contentDescription = label },
                verticalArrangement = Arrangement.Bottom,
            ) {
                val total = d.wakeUps + d.snoozes
                if (d.snoozes > 0) {
                    Box(Modifier.fillMaxWidth().weight(d.snoozes.toFloat() / max).background(MaterialTheme.colorScheme.tertiary))
                }
                if (d.wakeUps > 0) {
                    val color = if (d.escapes > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                    Box(Modifier.fillMaxWidth().weight(d.wakeUps.toFloat() / max).background(color))
                }
                if (total < max) Spacer(Modifier.weight((max - total).toFloat() / max))
            }
        }
    }
    Text("Bars: wake-ups (red if escaped), snoozes on top.", style = MaterialTheme.typography.bodySmall)
    HorizontalDivider()
    Text("Color Hunt history", style = MaterialTheme.typography.titleMedium)
    if (s.colors.isEmpty()) Text("No Color Hunt attempts yet.")
    val fmt = DateTimeFormatter.ofLocalizedDateTime(FormatStyle.SHORT).withZone(ZoneId.systemDefault())
    s.colors.forEach { c ->
        Row(
            Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Swatch(c.targetHex)
            Swatch(c.sampledHex)
            Text("${c.targetName}: ${c.percent}%${if (c.passed) " ✓" else ""}", modifier = Modifier.weight(1f))
            Text(fmt.format(Instant.ofEpochMilli(c.atMillis)), style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun Tile(
    title: String,
    value: String,
    detail: String,
    modifier: Modifier,
) {
    Card(modifier.semantics(mergeDescendants = true) {}) {
        Column(Modifier.padding(12.dp)) {
            Text(title, style = MaterialTheme.typography.labelLarge)
            Text(value, style = MaterialTheme.typography.headlineMedium)
            Text(detail, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun Swatch(hex: String) {
    val argb = runCatching { Rgb.parse(hex).toArgb() }.getOrDefault(0xFF808080.toInt())
    Box(Modifier.size(24.dp).clip(CircleShape).background(Color(argb)))
}
