package com.ultimatealarm.domain.challenge

import kotlin.random.Random

/** One step of the resolved plan, with the reason it was substituted, if any. */
data class ResolvedChallenge(
    val type: ChallengeType,
    val substitutedFor: ChallengeType? = null,
    val missing: Set<Requirement> = emptySet(),
)

/**
 * Turns a [ChallengePlan] into the concrete list of challenges to run at ring time (R-201, R-205).
 * Any challenge whose requirements are not in [available] is replaced by [backup]; if the backup
 * itself is unavailable, Math is used, which has no requirements. Types not in `supported` (not yet
 * implemented on this platform) are treated the same way. Never returns an empty list.
 */
object ChallengeResolver {
    fun resolve(
        plan: ChallengePlan,
        available: Set<Requirement>,
        backup: ChallengeType = ChallengeType.MATH,
        random: Random = Random.Default,
        supported: Set<ChallengeType> = ChallengeType.entries.toSet(),
    ): List<ResolvedChallenge> {
        val wanted =
            when (plan) {
                is ChallengePlan.Single -> listOf(plan.type)
                is ChallengePlan.Chain -> plan.types
                is ChallengePlan.RandomOf -> listOf(plan.types.sortedBy { it.ordinal }.random(random))
            }
        return wanted.map { substitute(it, available, backup, supported) }
    }

    private fun substitute(
        type: ChallengeType,
        available: Set<Requirement>,
        backup: ChallengeType,
        supported: Set<ChallengeType>,
    ): ResolvedChallenge {
        val missing = type.requirements - available
        if (missing.isEmpty() && type in supported) return ResolvedChallenge(type)
        val backupOk = (backup.requirements - available).isEmpty() && backup in supported
        val fallback = if (backupOk) backup else ChallengeType.MATH
        return ResolvedChallenge(fallback, substitutedFor = type, missing = missing)
    }
}
