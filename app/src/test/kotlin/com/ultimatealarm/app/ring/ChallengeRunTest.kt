package com.ultimatealarm.app.ring

import com.google.common.truth.Truth.assertThat
import com.ultimatealarm.app.scheduling.AlarmEventKind
import com.ultimatealarm.domain.challenge.ChallengeType
import com.ultimatealarm.domain.challenge.ResolvedChallenge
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
        first.chain.advance()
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
        RingingSession.challengeRun { listOf(ResolvedChallenge(ChallengeType.MATH)) }.chain.advance()
        RingingSession.end()
        RingingSession.begin(ring(2))
        val next = RingingSession.challengeRun { listOf(ResolvedChallenge(ChallengeType.PHRASE)) }
        assertThat(next.steps.map { it.type }).containsExactly(ChallengeType.PHRASE)
        assertThat(next.chain.index).isEqualTo(0)
    }
}
