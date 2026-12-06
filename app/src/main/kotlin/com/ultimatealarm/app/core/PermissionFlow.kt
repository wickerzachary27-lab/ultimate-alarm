package com.ultimatealarm.app.core

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper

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
     * A runtime permission that was asked before and has no rationale to show is permanently denied: the system
     * answers "denied" without a dialog, so the only way forward is the app's settings page.
     */
    fun action(
        runtimePermission: String?,
        askedBefore: Boolean,
        showRationale: Boolean,
    ): PermissionAction =
        when {
            runtimePermission == null -> PermissionAction.OPEN_SETTINGS
            askedBefore && !showRationale -> PermissionAction.OPEN_SETTINGS
            else -> PermissionAction.REQUEST
        }

    /** Remembers which runtime permissions were requested (device-local prefs, not backed up). */
    fun askedBefore(
        context: Context,
        permission: String,
    ): Boolean = prefs(context).getBoolean(permission, false)

    fun markAsked(
        context: Context,
        permission: String,
    ) = prefs(context).edit().putBoolean(permission, true).apply()

    fun activityOf(context: Context): Activity? {
        var c: Context? = context
        while (c is ContextWrapper) {
            if (c is Activity) return c
            c = c.baseContext
        }
        return null
    }

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private const val PREFS = "permissions_asked"
}
