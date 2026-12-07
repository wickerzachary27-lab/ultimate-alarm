package com.ultimatealarm.app.ui.main

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.ultimatealarm.app.camera.CodeFrameScanner
import com.ultimatealarm.app.camera.CodeScan
import com.ultimatealarm.app.camera.RegistrationText
import com.ultimatealarm.app.camera.TextFrameScanner
import com.ultimatealarm.app.camera.TextScan
import com.ultimatealarm.app.core.AppPermission
import com.ultimatealarm.app.core.Capabilities
import com.ultimatealarm.app.core.PermissionAction
import com.ultimatealarm.app.core.PermissionFlow
import com.ultimatealarm.app.core.Permissions
import com.ultimatealarm.app.ui.challenge.ScanPreview
import com.ultimatealarm.app.ui.challenge.rememberScanPreview
import com.ultimatealarm.domain.model.RegisteredCode

enum class ScanKind { TEXT, CODE }

/** Setup-time scanner for OCR mode A text and QR/barcode codes (R-320, R-363). Frames are not stored (R-005). */
@Composable
fun ScanRegistrationDialog(
    kind: ScanKind,
    onText: (String) -> Unit,
    onCode: (RegisteredCode) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val camera = Manifest.permission.CAMERA
    var granted by remember { mutableStateOf(Capabilities.granted(context, camera)) }
    // State, so a denial that becomes permanent turns the button into "Open settings" at once.
    var action by remember { mutableStateOf(PermissionFlow.buttonAction(context, camera)) }
    // Whether the system showed a rationale before the request, so the result can tell a denial it remembers from
    // a dismissed dialog (PermissionFlow.recordsDenial).
    var rationaleBefore by rememberSaveable { mutableStateOf(false) }
    val launcher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
            PermissionFlow.onResult(context, camera, it, rationaleBefore)
            granted = it
            action = PermissionFlow.buttonAction(context, camera)
        }
    LifecycleResumeEffect(Unit) {
        // Back from the settings page: pick up a grant made there.
        granted = Capabilities.granted(context, camera)
        action = PermissionFlow.buttonAction(context, camera)
        onPauseOrDispose { }
    }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    if (kind ==
                        ScanKind.TEXT
                    ) {
                        "Scan text to register"
                    } else {
                        "Scan a QR code or barcode"
                    },
                    style = MaterialTheme.typography.headlineSmall,
                )
                Text(
                    if (kind == ScanKind.TEXT) {
                        "Pick something in another room (a cereal box, a bottle label). Keep the words in the middle of the frame."
                    } else {
                        "Pick a code away from your bed, e.g. on a product in the kitchen."
                    },
                )
                when {
                    !granted ->
                        Button(onClick = {
                            if (action == PermissionAction.REQUEST) {
                                rationaleBefore = PermissionFlow.showRationale(context, camera)
                                launcher.launch(camera)
                            } else {
                                context.startActivity(Permissions.settingsIntent(context, AppPermission.CAMERA))
                            }
                        }) { Text(action.labelFor("camera")) }
                    kind == ScanKind.TEXT -> TextRegistration(onText, onDismiss)
                    else -> CodeRegistration(onCode, onDismiss)
                }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        }
    }
}

@Composable
private fun TextRegistration(
    onText: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var scan by remember { mutableStateOf<TextScan?>(null) }
    var candidate by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    val scanner =
        remember {
            TextFrameScanner {
                scan = it
                candidate = RegistrationText.fromBoxes(it.boxes, it.imageWidth, it.imageHeight)
            }
        }
    val preview = rememberScanPreview(scanner) { error = "The camera is not available." }
    ScanPreview(preview.previewView, scan)
    error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
    val c = candidate
    Text(c?.let { "Reading: “$it”" } ?: "No text in the middle yet.", modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
    Button(
        onClick = {
            if (c != null) {
                onText(c)
                onDismiss()
            }
        },
        enabled = c != null,
        modifier = Modifier.fillMaxWidth(),
    ) { Text("Use this text") }
}

@Composable
private fun CodeRegistration(
    onCode: (RegisteredCode) -> Unit,
    onDismiss: () -> Unit,
) {
    var code by remember { mutableStateOf<CodeScan?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    val scanner = remember { CodeFrameScanner { codes -> codes.firstOrNull()?.let { code = it } } }
    val preview = rememberScanPreview(scanner) { error = "The camera is not available." }
    ScanPreview(preview.previewView, null)
    error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
    val c = code
    Text(
        c?.let { "Found: ${it.value.take(MAX_SHOWN)}" } ?: "Looking for a code…",
        modifier =
            Modifier.semantics {
                liveRegion =
                    LiveRegionMode.Polite
            },
    )
    Button(
        onClick = {
            if (c != null) {
                onCode(RegisteredCode(c.value, c.format))
                onDismiss()
            }
        },
        enabled = c != null,
        modifier = Modifier.fillMaxWidth(),
    ) { Text("Use this code") }
}

private const val MAX_SHOWN = 40
