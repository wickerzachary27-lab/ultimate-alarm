package com.ultimatealarm.domain.audio

import com.google.common.truth.Truth.assertThat
import com.ultimatealarm.domain.testutil.property
import io.kotest.property.Arb
import io.kotest.property.arbitrary.long
import io.kotest.property.arbitrary.orNull
import io.kotest.property.checkAll
import org.junit.Test
import java.time.Duration
import java.time.Instant

class VolumePolicyTest {
    private val t0 = Instant.parse("2026-01-01T07:00:00Z")
    private val p = VolumePolicy()

    @Test
    fun rampsUp() {
        assertThat(p.volume(t0, t0, null)).isWithin(1e-6f).of(0.2f)
        assertThat(p.volume(t0, t0.plusSeconds(15), null)).isWithin(1e-6f).of(0.6f)
        assertThat(p.volume(t0, t0.plusSeconds(30), null)).isEqualTo(1f)
        assertThat(p.volume(t0, t0.minusSeconds(1), null)).isWithin(1e-6f).of(0.2f)
    }

    @Test
    fun quieterWhileEngagedThenFullAfterIdle() {
        val now = t0.plusSeconds(120)
        assertThat(p.volume(t0, now, now.minusSeconds(5))).isEqualTo(0.3f)
        assertThat(p.volume(t0, now, now.minusSeconds(30))).isEqualTo(1f)
        val activity = VolumePolicy.forActivity(p)
        assertThat(activity.volume(t0, now, now.minusSeconds(21))).isEqualTo(1f)
        assertThat(activity.volume(t0, now, now.minusSeconds(19))).isEqualTo(0.3f)
    }

    @Test
    fun noRamp() {
        assertThat(VolumePolicy(rampUp = Duration.ZERO).volume(t0, t0, null)).isEqualTo(1f)
    }

    @Test
    fun neverSilent() =
        property {
            checkAll(Arb.long(-100_000, 100_000), Arb.long(0, 100_000).orNull()) { elapsed, sinceTouch ->
                val now = t0.plusMillis(elapsed)
                val v = p.volume(t0, now, sinceTouch?.let { now.minusMillis(it) })
                assertThat(v).isAtLeast(VolumePolicy.MIN_FRACTION)
                assertThat(v).isAtMost(1f)
            }
        }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsSilentEngaged() {
        VolumePolicy(engagedFraction = 0f)
    }
}
