package com.ultimatealarm.domain.schedule

import com.google.common.truth.Truth.assertThat
import com.ultimatealarm.domain.testutil.property
import io.kotest.property.Arb
import io.kotest.property.arbitrary.int
import io.kotest.property.arbitrary.list
import io.kotest.property.checkAll
import org.junit.Test
import java.time.Duration
import java.time.Instant

class SnoozeAndWakeUpTest {
    private val t0 = Instant.parse("2026-03-02T07:00:00Z")

    @Test
    fun shrinkingSnoozeLastRepeats() {
        val p = SnoozePolicy(maxSnoozes = 5, lengthsMinutes = listOf(10, 7, 5))
        assertThat((0..4).map { p.nextLength(it)!!.toMinutes() }).containsExactly(10L, 7L, 5L, 5L, 5L).inOrder()
        assertThat(p.nextLength(5)).isNull()
        assertThat(p.snoozeUntil(t0, 0)).isEqualTo(t0.plus(Duration.ofMinutes(10)))
        assertThat(p.snoozeUntil(t0, 5)).isNull()
    }

    @Test
    fun noSnooze() {
        assertThat(SnoozePolicy.NO_SNOOZE.snoozeAllowed).isFalse()
        assertThat(SnoozePolicy.NO_SNOOZE.canSnooze(0)).isFalse()
        assertThat(SnoozePolicy().snoozeAllowed).isTrue()
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsBadLengths() {
        SnoozePolicy(maxSnoozes = 2, lengthsMinutes = listOf(0))
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsMissingLengths() {
        SnoozePolicy(maxSnoozes = 2, lengthsMinutes = emptyList())
    }

    @Test
    fun snoozeCountNeverExceedsMax() =
        property {
            checkAll(Arb.int(0, 10), Arb.list(Arb.int(1, 60), 1..5)) { max, lengths ->
                val p = SnoozePolicy(max, lengths)
                var count = 0
                while (p.canSnooze(count)) {
                    assertThat(p.nextLength(count)!!.toMinutes()).isIn(lengths.map { it.toLong() })
                    count++
                }
                assertThat(count).isEqualTo(max)
            }
        }

    @Test
    fun wakeUpCheckHappyPath() {
        val p = WakeUpCheckPolicy(enabled = true, delayMinutes = 5)
        val s1 = WakeUpCheckMachine.onDismissed(p, t0)
        assertThat(s1).isEqualTo(WakeUpCheckState.Scheduled(t0.plusSeconds(300)))
        val s2 = WakeUpCheckMachine.onCheckDue(p, s1, t0.plusSeconds(300))
        assertThat(s2).isEqualTo(WakeUpCheckState.Asking(t0.plusSeconds(300), t0.plusSeconds(360)))
        assertThat(WakeUpCheckMachine.onDeadline(s2, t0.plusSeconds(359))).isEqualTo(s2)
        assertThat(WakeUpCheckMachine.onConfirmed(s2)).isEqualTo(WakeUpCheckState.Confirmed)
    }

    @Test
    fun wakeUpCheckUnconfirmedReRings() {
        val p = WakeUpCheckPolicy(enabled = true)
        val asking = WakeUpCheckMachine.onCheckDue(p, WakeUpCheckMachine.onDismissed(p, t0), t0.plusSeconds(300))
        assertThat(WakeUpCheckMachine.onDeadline(asking, t0.plusSeconds(360))).isEqualTo(WakeUpCheckState.ReRinging)
        // Late confirmation after re-ring does not cancel it.
        assertThat(WakeUpCheckMachine.onConfirmed(WakeUpCheckState.ReRinging)).isEqualTo(WakeUpCheckState.ReRinging)
    }

    @Test
    fun wakeUpCheckDisabledAndNoOps() {
        val off = WakeUpCheckPolicy(enabled = false)
        assertThat(WakeUpCheckMachine.onDismissed(off, t0)).isEqualTo(WakeUpCheckState.Idle)
        assertThat(WakeUpCheckMachine.onCheckDue(off, WakeUpCheckState.Idle, t0)).isEqualTo(WakeUpCheckState.Idle)
        assertThat(WakeUpCheckMachine.onDeadline(WakeUpCheckState.Idle, t0)).isEqualTo(WakeUpCheckState.Idle)
        assertThat(WakeUpCheckMachine.onConfirmed(WakeUpCheckState.Scheduled(t0))).isEqualTo(WakeUpCheckState.Confirmed)
    }

    @Test(expected = IllegalArgumentException::class)
    fun wakeUpRejectsZeroWindow() {
        WakeUpCheckPolicy(confirmWindowSeconds = 0)
    }
}
