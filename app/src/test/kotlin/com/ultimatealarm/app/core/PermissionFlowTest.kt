package com.ultimatealarm.app.core

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class PermissionFlowTest {
    private val notifications = "android.permission.POST_NOTIFICATIONS"

    @Test
    fun firstRequestShowsTheSystemDialog() {
        assertThat(PermissionFlow.action(notifications, deniedBefore = false, showRationale = false))
            .isEqualTo(PermissionAction.REQUEST)
    }

    @Test
    fun deniedOnceWithRationaleAsksAgain() {
        assertThat(PermissionFlow.action(notifications, deniedBefore = true, showRationale = true))
            .isEqualTo(PermissionAction.REQUEST)
    }

    @Test
    fun permanentlyDeniedOpensSettingsInsteadOfADeadButton() {
        // Regression: after a permanent denial the launcher returned "denied" at once and the button did nothing.
        assertThat(PermissionFlow.action(notifications, deniedBefore = true, showRationale = false))
            .isEqualTo(PermissionAction.OPEN_SETTINGS)
    }

    @Test
    fun nonRuntimePermissionsAlwaysOpenSettings() {
        assertThat(PermissionFlow.action(null, deniedBefore = false, showRationale = false)).isEqualTo(PermissionAction.OPEN_SETTINGS)
    }

    @Test
    fun buttonLabelSaysWhereItGoes() {
        assertThat(PermissionAction.REQUEST.label).isEqualTo("Allow")
        assertThat(PermissionAction.OPEN_SETTINGS.label).isEqualTo("Open settings")
    }

    @Test
    fun aPermanentlyDeniedCameraButtonSaysOpenSettings() {
        // Regression: the scan registration dialog said "Allow camera" also when its button opened Settings.
        assertThat(PermissionAction.REQUEST.labelFor("camera")).isEqualTo("Allow camera")
        assertThat(PermissionAction.OPEN_SETTINGS.labelFor("camera")).isEqualTo("Open settings")
    }

    @Test
    fun aDismissedDialogRecordsNoDenial() {
        // Regression: "asked" was recorded on request, so backing out of the system dialog (which records no denial
        // and shows no rationale) turned the button into "Open settings" although the dialog would still show.
        assertThat(PermissionFlow.recordsDenial(granted = false, rationaleBefore = false, rationaleAfter = false)).isFalse()
        assertThat(PermissionFlow.action(notifications, deniedBefore = false, showRationale = false))
            .isEqualTo(PermissionAction.REQUEST)
    }

    @Test
    fun aDenialIsRecordedWhenTheSystemRemembersIt() {
        // First denial: the system now shows a rationale.
        assertThat(PermissionFlow.recordsDenial(granted = false, rationaleBefore = false, rationaleAfter = true)).isTrue()
        // Second denial: permanent, no rationale any more.
        assertThat(PermissionFlow.recordsDenial(granted = false, rationaleBefore = true, rationaleAfter = false)).isTrue()
        assertThat(PermissionFlow.recordsDenial(granted = true, rationaleBefore = true, rationaleAfter = false)).isFalse()
    }
}
