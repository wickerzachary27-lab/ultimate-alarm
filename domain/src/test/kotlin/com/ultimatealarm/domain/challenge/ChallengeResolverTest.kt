package com.ultimatealarm.domain.challenge

import com.google.common.truth.Truth.assertThat
import com.ultimatealarm.domain.testutil.property
import com.ultimatealarm.domain.testutil.subsetsOf
import io.kotest.property.Arb
import io.kotest.property.arbitrary.element
import io.kotest.property.arbitrary.list
import io.kotest.property.arbitrary.long
import io.kotest.property.checkAll
import org.junit.Test
import kotlin.random.Random

class ChallengeResolverTest {
    private val all = Requirement.entries.toSet()

    @Test
    fun singleWithAllRequirements() {
        val r = ChallengeResolver.resolve(ChallengePlan.Single(ChallengeType.COLOR_HUNT), all)
        assertThat(r).containsExactly(ResolvedChallenge(ChallengeType.COLOR_HUNT))
    }

    @Test
    fun cameraDeniedFallsBackToBackup() {
        val r = ChallengeResolver.resolve(ChallengePlan.Single(ChallengeType.COLOR_HUNT), all - Requirement.CAMERA, ChallengeType.MEMORY)
        assertThat(r.single().type).isEqualTo(ChallengeType.MEMORY)
        assertThat(r.single().substitutedFor).isEqualTo(ChallengeType.COLOR_HUNT)
        assertThat(r.single().missing).containsExactly(Requirement.CAMERA)
    }

    @Test
    fun unavailableBackupFallsBackToMath() {
        val r = ChallengeResolver.resolve(ChallengePlan.Single(ChallengeType.ACTIVITY), emptySet(), ChallengeType.SHAKE)
        assertThat(r.single().type).isEqualTo(ChallengeType.MATH)
    }

    @Test
    fun unsupportedTypesAreSubstituted() {
        val r =
            ChallengeResolver.resolve(
                ChallengePlan.Single(ChallengeType.OCR),
                all,
                backup = ChallengeType.SHAKE,
                supported = setOf(ChallengeType.MATH),
            )
        assertThat(r.single().type).isEqualTo(ChallengeType.MATH)
        assertThat(r.single().substitutedFor).isEqualTo(ChallengeType.OCR)
    }

    @Test
    fun chainKeepsOrder() {
        val plan = ChallengePlan.Chain(listOf(ChallengeType.MATH, ChallengeType.OCR, ChallengeType.MEMORY))
        assertThat(ChallengeResolver.resolve(plan, all).map { it.type })
            .containsExactly(ChallengeType.MATH, ChallengeType.OCR, ChallengeType.MEMORY)
            .inOrder()
    }

    @Test
    fun randomIsDeterministicWithSeed() {
        val plan = ChallengePlan.RandomOf(ChallengeType.entries.toSet())
        val a = ChallengeResolver.resolve(plan, all, random = Random(42))
        val b = ChallengeResolver.resolve(plan, all, random = Random(42))
        assertThat(a).isEqualTo(b)
    }

    @Test(expected = IllegalArgumentException::class)
    fun emptyChainRejected() {
        ChallengePlan.Chain(emptyList())
    }

    @Test(expected = IllegalArgumentException::class)
    fun emptyRandomRejected() {
        ChallengePlan.RandomOf(emptySet())
    }

    @Test
    fun neverEmptyAndAlwaysRunnable() =
        property {
            checkAll(
                Arb.list(Arb.element(ChallengeType.entries), 1..5),
                subsetsOf(Requirement.entries),
                Arb.element(ChallengeType.entries),
                Arb.long(),
            ) { types, available, backup, seed ->
                for (plan in listOf(ChallengePlan.Chain(types), ChallengePlan.RandomOf(types.toSet()), ChallengePlan.Single(types[0]))) {
                    val r = ChallengeResolver.resolve(plan, available, backup, Random(seed))
                    assertThat(r).isNotEmpty()
                    r.forEach { assertThat(available).containsAtLeastElementsIn(it.type.requirements) }
                }
            }
        }

    @Test
    fun chainProgress() {
        val chain = ChainProgress(listOf(ResolvedChallenge(ChallengeType.MATH), ResolvedChallenge(ChallengeType.MEMORY)))
        assertThat(chain.current?.type).isEqualTo(ChallengeType.MATH)
        assertThat(chain.overall(0.5f)).isEqualTo(0.25f)
        assertThat(chain.advance(step = 0)).isTrue()
        assertThat(chain.current?.type).isEqualTo(ChallengeType.MEMORY)
        assertThat(chain.isComplete).isFalse()
        assertThat(chain.advance(step = 1)).isTrue()
        assertThat(chain.isComplete).isTrue()
        assertThat(chain.current).isNull()
        assertThat(chain.overall(0f)).isEqualTo(1f)
    }

    @Test
    fun aStepThatReportsSuccessTwiceMovesTheChainOnOnce() {
        // Regression: two fingers lifted together on the last Memory tile skipped the next challenge.
        val chain = ChainProgress(listOf(ResolvedChallenge(ChallengeType.MEMORY), ResolvedChallenge(ChallengeType.MATH)))
        assertThat(chain.advance(step = 0)).isTrue()
        assertThat(chain.advance(step = 0)).isFalse()
        assertThat(chain.current?.type).isEqualTo(ChallengeType.MATH)
        // The last step's second report ends nothing twice either.
        assertThat(chain.advance(step = 1)).isTrue()
        assertThat(chain.advance(step = 1)).isFalse()
        assertThat(chain.isComplete).isTrue()
    }

    @Test
    fun aStepThatIsNotUpYetCannotMoveTheChainOn() {
        val chain = ChainProgress(listOf(ResolvedChallenge(ChallengeType.MEMORY), ResolvedChallenge(ChallengeType.MATH)))
        assertThat(chain.advance(step = 1)).isFalse()
        assertThat(chain.current?.type).isEqualTo(ChallengeType.MEMORY)
    }

    @Test(expected = IllegalArgumentException::class)
    fun emptyChainProgressRejected() {
        ChainProgress(emptyList())
    }

    @Test
    fun stateTransitions() {
        val s = ChallengeState().progressed(2f, "x")
        assertThat(s.progress).isEqualTo(1f)
        val f = s.failed("no")
        assertThat(f.status).isEqualTo(ChallengeState.Status.LAST_ATTEMPT_FAILED)
        assertThat(f.failures).isEqualTo(1)
        assertThat(f.progressed(0.5f).status).isEqualTo(ChallengeState.Status.ACTIVE)
        val done = f.succeeded()
        assertThat(done.isDone).isTrue()
        assertThat(done.progressed(0.1f).status).isEqualTo(ChallengeState.Status.SUCCEEDED)
    }

    @Test
    fun presetsCoverAllDifficulties() {
        for (d in Difficulty.entries) {
            assertThat(DifficultyPresets.math(d).problems).isAtLeast(3)
            assertThat(DifficultyPresets.phrase(d).maxWords).isAtLeast(6)
            assertThat(DifficultyPresets.shake(d).shakes).isAtLeast(20)
            assertThat(DifficultyPresets.memory(d).sequenceLength).isAtLeast(4)
            assertThat(DifficultyPresets.ocr(d).stableFrames).isEqualTo(3)
            assertThat(DifficultyPresets.activity(d).steps).isIn(30..500)
        }
        assertThat(Difficulty.entries.map { DifficultyPresets.color(it).passPercent }).containsExactly(70, 85, 93).inOrder()
        assertThat(DifficultyPresets.color(Difficulty.HARD).antiCheat).isTrue()
        assertThat(DifficultyPresets.accessibleColor().passPercent).isLessThan(70)
    }
}
