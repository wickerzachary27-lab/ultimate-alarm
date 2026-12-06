package com.ultimatealarm.app.ui.challenge

import androidx.compose.runtime.staticCompositionLocalOf
import com.ultimatealarm.domain.color.Attempt
import com.ultimatealarm.domain.color.NamedColor
import java.time.Instant

/** Data access challenges need at ring time. Failures must never block a challenge, so implementations swallow errors. */
interface ChallengeServices {
    /** When each target hex was last used (R-307). */
    suspend fun colorHistory(): Map<String, Instant>

    /** Stores a finished or abandoned Color Hunt (R-307, R-310); [best] is null if nothing was locked in. */
    suspend fun recordColor(
        target: NamedColor,
        best: Attempt?,
        at: Instant,
    )

    /** The Activity challenge uses a 20 s idle window for the volume (R-344). */
    fun setActivityIdleWindow(on: Boolean) = Unit

    object None : ChallengeServices {
        override suspend fun colorHistory(): Map<String, Instant> = emptyMap()

        override suspend fun recordColor(
            target: NamedColor,
            best: Attempt?,
            at: Instant,
        ) = Unit
    }
}

val LocalChallengeServices = staticCompositionLocalOf<ChallengeServices> { ChallengeServices.None }
