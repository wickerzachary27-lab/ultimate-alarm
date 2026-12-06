package com.ultimatealarm.app.ui.ringing

/** Layout of the Snooze and Emergency-stop controls on the ringing screen (R-207: 200 % font scale). */
object RingingControlsLayout {
    /** Controls grow from this height with their text; never a fixed height that clips it. */
    const val MIN_HEIGHT_DP = 56

    private const val STACK_FROM_FONT_SCALE = 1.5f

    /** At large font scales each control gets the full width, one above the other. */
    fun stacked(fontScale: Float): Boolean = fontScale >= STACK_FROM_FONT_SCALE
}
