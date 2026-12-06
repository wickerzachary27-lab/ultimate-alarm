package com.ultimatealarm.app.ui.main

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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.ultimatealarm.app.core.AppPermission
import com.ultimatealarm.app.core.OemGuidance
import com.ultimatealarm.app.core.Permissions

/** Onboarding + settings: each permission with an explanation and a button (R-131, R-504). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PermissionsScreen(
    onBack: (() -> Unit)?,
    onDone: () -> Unit,
    onTest: () -> Unit,
    extra: @Composable () -> Unit = {},
) {
    val context = LocalContext.current
    var refresh by remember { mutableIntStateOf(0) }
    LifecycleResumeEffect(Unit) {
        refresh++
        onPauseOrDispose { }
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { refresh++ }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Set up Ultimate Alarm") },
                navigationIcon = {
                    if (onBack !=
                        null
                    ) {
                        IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                    }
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
            Text("Each permission is explained below. Nothing is ever uploaded: the app has no internet access.")
            AppPermission.entries.forEach { p ->
                val granted = remember(refresh) { Permissions.isGranted(context, p) }
                Card(Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            if (granted) Icons.Default.CheckCircle else Icons.Default.Warning,
                            contentDescription = if (granted) "Granted" else "Not granted",
                            tint = if (granted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                        )
                        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                            Text(p.title, style = MaterialTheme.typography.titleMedium)
                            Text(p.why, style = MaterialTheme.typography.bodyMedium)
                        }
                        if (!granted) {
                            OutlinedButton(onClick = {
                                val runtime = Permissions.runtimePermission(p)
                                if (runtime !=
                                    null
                                ) {
                                    launcher.launch(runtime)
                                } else {
                                    context.startActivity(Permissions.settingsIntent(context, p))
                                }
                            }) { Text("Allow") }
                        }
                    }
                }
            }
            OemGuidance.forManufacturer()?.let {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text("Your phone maker", style = MaterialTheme.typography.titleMedium)
                        Text(it)
                    }
                }
            }
            extra()
            OutlinedButton(onClick = onTest, modifier = Modifier.fillMaxWidth()) { Text("Test my alarm (rings in 10 s)") }
            Button(onClick = onDone, modifier = Modifier.fillMaxWidth()) { Text("Done") }
        }
    }
}
