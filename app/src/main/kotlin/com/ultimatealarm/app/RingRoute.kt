package com.ultimatealarm.app

import android.app.Activity
import android.content.Intent
import com.ultimatealarm.app.ring.RingState
import com.ultimatealarm.app.ring.RingingActivity

/**
 * Opening the app while an alarm rings goes to the ringing screen (R-140, R-206). Without notification permission
 * the full-screen intent is never shown and background activity starts are blocked, so this is the user's way to
 * the challenge and the emergency escape.
 */
object RingRoute {
    fun shouldOpenRinging(state: RingState?): Boolean = state != null

    fun openRinging(activity: Activity) {
        activity.startActivity(Intent(activity, RingingActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
