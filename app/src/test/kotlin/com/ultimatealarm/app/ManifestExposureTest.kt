package com.ultimatealarm.app

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.io.File

/** What other apps can reach: checked on the manifests themselves (the unit tests run in the app module). */
class ManifestExposureTest {
    private fun receiver(
        manifest: String,
        name: String,
    ): String {
        val text = File(manifest).readText()
        return checkNotNull(Regex("""<receiver\s[^>]*android:name="${Regex.escape(name)}"[^>]*>""").find(text)) {
            "no receiver $name in $manifest"
        }.value
    }

    @Test
    fun theReArmReceiverIsNotExported() {
        // Regression: the restore re-arm action was handled by the exported RescheduleReceiver, so any installed
        // app could make it re-arm every alarm (and fill the local log) in a loop.
        assertThat(receiver("src/main/AndroidManifest.xml", ".scheduling.RearmReceiver")).contains("android:exported=\"false\"")
    }

    @Test
    fun theDebugControlReceiverOnlyAnswersAdb() {
        // Regression: in debug and r8Test builds any app could send it "stop" (dismiss without a challenge) or
        // "clear" (delete every alarm). DUMP is held by the adb shell, not by other apps.
        assertThat(receiver("src/debug/AndroidManifest.xml", ".debug.DebugControlReceiver"))
            .contains("android:permission=\"android.permission.DUMP\"")
    }
}
