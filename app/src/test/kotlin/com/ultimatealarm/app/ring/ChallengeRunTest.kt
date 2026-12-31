package com.ultimatealarm.app.ring

import com.google.common.truth.Truth.assertThat
import com.ultimatealarm.app.scheduling.AlarmEventKind
import com.ultimatealarm.domain.challenge.ChallengeType
import com.ultimatealarm.domain.challenge.ResolvedChallenge
import com.ultimatealarm.domain.color.Palette
import org.junit.After
import org.junit.Test
import java.time.Instant

class ChallengeRunTest {
    private fun ring(id: Long) = RingState(id, AlarmEventKind.MAIN, Instant.EPOCH, alarm = null, locked = false)

    @After
    fun tearDown() = RingingSession.end()

    @Test
    fun aRecreatedRingingScreenKeepsTheResolvedChallengesAndProgress() {
        // Regression: rotating the phone re-resolved the plan (RandomOf re-rolled) and restarted the chain.
        RingingSession.begin(ring(1))
        val first = RingingSession.challengeRun { listOf(ResolvedChallenge(ChallengeType.MATH), ResolvedChallenge(ChallengeType.SHAKE)) }
        first.chain.advance(step = 0)
        first.failures = 2
        first.snoozeMode = true
        val again = RingingSession.challengeRun { listOf(ResolvedChallenge(ChallengeType.PHRASE)) }
        assertThat(again).isSameInstanceAs(first)
        assertThat(again.steps.map { it.type }).containsExactly(ChallengeType.MATH, ChallengeType.SHAKE).inOrder()
        assertThat(again.chain.index).isEqualTo(1)
        assertThat(again.failures).isEqualTo(2)
        assertThat(again.snoozeMode).isTrue()
    }

    @Test
    fun aNewRingResolvesAfresh() {
        RingingSession.begin(ring(1))
        RingingSession.challengeRun { listOf(ResolvedChallenge(ChallengeType.MATH)) }.chain.advance(step = 0)
        RingingSession.end()
        RingingSession.begin(ring(2))
        val next = RingingSession.challengeRun { listOf(ResolvedChallenge(ChallengeType.PHRASE)) }
        assertThat(next.steps.map { it.type }).containsExactly(ChallengeType.PHRASE)
        assertThat(next.chain.index).isEqualTo(0)
    }

    @Test
    fun aFailedSnoozeGivesTheSameChallengesBackToSolve() {
        // Regression: a challenge-to-snooze whose snooze could not be stored kept ringing with the chain complete
        // and the Snooze button hidden, and re-creating the screen restored that same dead state.
        RingingSession.begin(ring(1))
        val run = RingingSession.challengeRun { listOf(ResolvedChallenge(ChallengeType.MATH), ResolvedChallenge(ChallengeType.SHAKE)) }
        val generation = RingingSession.runGeneration.value
        run.snoozeMode = true
        run.failures = 1
        run.chain.advance(step = 0)
        run.chain.advance(step = 1)
        assertThat(run.chain.isComplete).isTrue()
        RingingSession.restartChallenges()
        val again = RingingSession.challengeRun { listOf(ResolvedChallenge(ChallengeType.PHRASE)) }
        assertThat(again.steps.map { it.type }).containsExactly(ChallengeType.MATH, ChallengeType.SHAKE).inOrder()
        assertThat(again.chain.index).isEqualTo(0)
        assertThat(again.snoozeMode).isFalse()
        assertThat(again.failures).isEqualTo(1)
        assertThat(RingingSession.runGeneration.value).isGreaterThan(generation)
    }

    @Test
    fun aFailedSnoozeKeepsDismissProgress() {
        // Regression: a failed no-challenge snooze restarted the dismiss chain the user was halfway through.
        RingingSession.begin(ring(1))
        val run = RingingSession.challengeRun { listOf(ResolvedChallenge(ChallengeType.MATH), ResolvedChallenge(ChallengeType.SHAKE)) }
        run.chain.advance(step = 0)
        val generation = RingingSession.runGeneration.value
        RingingSession.restartChallenges()
        assertThat(RingingSession.challengeRun { emptyList() }).isSameInstanceAs(run)
        assertThat(run.chain.index).isEqualTo(1)
        assertThat(RingingSession.runGeneration.value).isEqualTo(generation)
    }

    @Test
    fun aRecreatedScreenGetsTheSameColorHuntTarget() {
        // Regression: rotating the phone during Color Hunt picked a new target, so a user could rotate until an easy
        // colour came up (and every roll used up a slot of the 7-day no-repeat history, R-307).
        RingingSession.begin(ring(1))
        val hunt = ResolvedChallenge(ChallengeType.COLOR_HUNT)
        val run = RingingSession.challengeRun { listOf(hunt, hunt) }
        val (first, second) = Palette.colors
        assertThat(run.colorTarget(0)).isNull()
        assertThat(run.keepColorTarget(0, first)).isEqualTo(first)
        assertThat(RingingSession.currentRun()).isSameInstanceAs(run)
        assertThat(RingingSession.currentRun()!!.keepColorTarget(0, second)).isEqualTo(first)
        assertThat(run.colorTarget(0)).isEqualTo(first)
        assertThat(run.colorTarget(1)).isNull()
    }

    @Test
    fun aRecreatedScreenKeepsTheBackupChallenge() {
        // Regression: after "Too dark? Do the backup challenge" a rotation brought Color Hunt back.
        RingingSession.begin(ring(1))
        val run = RingingSession.challengeRun { listOf(ResolvedChallenge(ChallengeType.COLOR_HUNT)) }
        assertThat(run.usesBackup(0)).isFalse()
        run.useBackup(0)
        assertThat(RingingSession.currentRun()!!.usesBackup(0)).isTrue()
        assertThat(run.usesBackup(1)).isFalse()
    }

    @Test
    fun noRingNoRun() {
        assertThat(RingingSession.currentRun()).isNull()
    }
}
