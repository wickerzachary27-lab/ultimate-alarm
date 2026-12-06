package com.ultimatealarm.app.scheduling

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class RescheduleReceiverActionsTest {
    @Test
    fun handlesTheReArmAfterRestoreAction() {
        // Regression: alarms restored by Auto Backup / device transfer were never armed, because none of the
        // handled broadcasts follows an install-time restore.
        assertThat(RearmReceiver.HANDLED).contains("com.ultimatealarm.app.action.REARM")
    }

    @Test
    fun theExportedReceiverHandlesOnlySystemBroadcasts() {
        // Regression: the exported receiver also took the app's own re-arm action, which any app can send.
        assertThat(RescheduleReceiver.HANDLED.filter { it.startsWith("com.ultimatealarm") }).isEmpty()
    }
}
