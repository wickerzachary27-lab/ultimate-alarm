package com.ultimatealarm.app.core

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.core.app.ActivityCompat

/** What a permission's button does (R-130, R-131). */
enum class PermissionAction(
    val label: String,
) {
    REQUEST("Allow"),
    OPEN_SETTINGS("Open settings"),
    ;

    /** The button text for [what] (e.g. "camera"): it names the settings page when that is where it goes. */
    fun labelFor(what: String): String = if (this == REQUEST) "$label $what" else label
}

object PermissionFlow {
    /**
     * A runtime permission the system recorded as denied before, with no rationale to show now, is permanently
     * denied: the system answers "denied" without a dialog, so the only way forward is the app's settings page.
     */
    fun action(
        runtimePermission: String?,
        deniedBefore: Boolean,
        showRationale: Boolean,
    ): PermissionAction =
        when {
            runtimePermission == null -> PermissionAction.OPEN_SETTINGS
            deniedBefore && !showRationale -> PermissionAction.OPEN_SETTINGS
            else -> PermissionAction.REQUEST
        }

    /**
     * Whether a request's result is a denial the system remembers: it shows a rationale after a first denial, and
     * had one before a second (permanent) denial. A dialog dismissed with Back or a tap outside records nothing:
     * no rationale before or after, and the next request still shows the dialog.
     */
    fun recordsDenial(
        granted: Boolean,
        rationaleBefore: Boolean,
        rationaleAfter: Boolean,
    ): Boolean = !granted && (rationaleBefore || rationaleAfter)

    /** Whether the system would show a rationale for [permission] now. */
    fun showRationale(
        context: Context,
        permission: String,
    ): Boolean {
        val activity = activityOf(context) ?: return false
        return ActivityCompat.shouldShowRequestPermissionRationale(activity, permission)
    }

    /** Remembers which runtime permissions the system recorded as denied (device-local prefs, not backed up). */
    fun deniedBefore(
        context: Context,
        permission: String,
    ): Boolean = prefs(context).getBoolean(permission, false)

    /** Records the result of a request made when the rationale was [rationaleBefore]. */
    fun onResult(
        context: Context,
        permission: String,
        granted: Boolean,
        rationaleBefore: Boolean,
    ) {
        if (recordsDenial(granted, rationaleBefore, showRationale(context, permission))) {
            prefs(context).edit().putBoolean(permission, true).apply()
        }
    }

    /** Allow, or Open settings once the permission is permanently denied (R-130, R-131). */
    fun buttonAction(
        context: Context,
        runtime: String?,
    ): PermissionAction =
        action(
            runtime,
            deniedBefore = runtime != null && deniedBefore(context, runtime),
            showRationale = runtime != null && showRationale(context, runtime),
        )

    fun activityOf(context: Context): Activity? {
        var c: Context? = context
        while (c is ContextWrapper) {
            if (c is Activity) return c
            c = c.baseContext
        }
        return null
    }

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private const val PREFS = "permissions_denied"
}
