package com.ultimatealarm.app.ring

import com.ultimatealarm.app.data.ColorHistoryEntity
import com.ultimatealarm.app.data.StatsRecorder
import com.ultimatealarm.app.ui.challenge.ChallengeServices
import com.ultimatealarm.domain.color.Attempt
import com.ultimatealarm.domain.color.NamedColor
import java.time.Instant

/** Room-backed [ChallengeServices]. Never throws: history is a nicety and must not block waking up. */
class StatsChallengeServices(
    private val stats: StatsRecorder,
) : ChallengeServices {
    override fun setActivityIdleWindow(on: Boolean) = RingingSession.update { it.copy(activityIdleWindow = on) }

    override suspend fun colorHistory(): Map<String, Instant> = runCatching { stats.colorLastUsed() }.getOrDefault(emptyMap())

    override suspend fun recordColor(
        target: NamedColor,
        best: Attempt?,
        at: Instant,
    ) {
        runCatching { stats.color(entity(target, best, at)) }
    }

    companion object {
        /** A target shown but never attempted is still recorded (not passed) so the 7-day no-repeat applies (R-307). */
        fun entity(
            target: NamedColor,
            best: Attempt?,
            at: Instant,
        ) = ColorHistoryEntity(
            atMillis = at.toEpochMilli(),
            targetHex = target.hex,
            targetName = target.name,
            sampledHex = best?.sample?.hex.orEmpty(),
            percent = best?.percent?.toInt() ?: 0,
            deltaE = best?.deltaE ?: NO_ATTEMPT_DELTA_E,
            passed = best?.passed == true,
        )

        private const val NO_ATTEMPT_DELTA_E = 100.0
    }
}
