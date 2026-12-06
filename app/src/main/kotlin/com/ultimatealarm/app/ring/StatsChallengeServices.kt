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
        best: Attempt,
        at: Instant,
    ) {
        runCatching {
            stats.color(
                ColorHistoryEntity(
                    atMillis = at.toEpochMilli(),
                    targetHex = target.hex,
                    targetName = target.name,
                    sampledHex = best.sample.hex,
                    percent = best.percent.toInt(),
                    deltaE = best.deltaE,
                    passed = best.passed,
                ),
            )
        }
    }
}
