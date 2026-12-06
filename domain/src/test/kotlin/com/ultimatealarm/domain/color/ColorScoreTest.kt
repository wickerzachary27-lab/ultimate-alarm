package com.ultimatealarm.domain.color

import com.google.common.truth.Truth.assertThat
import com.ultimatealarm.domain.testutil.property
import io.kotest.property.Arb
import io.kotest.property.arbitrary.int
import io.kotest.property.arbitrary.map
import io.kotest.property.checkAll
import org.junit.Test

class ColorScoreTest {
    @Test
    fun documentedPoints() {
        assertThat(ColorScore.percent(0.0)).isEqualTo(100.0)
        assertThat(ColorScore.percent(5.0)).isWithin(1e-9).of(90.0)
        assertThat(ColorScore.percent(40.0)).isEqualTo(0.0)
        assertThat(ColorScore.percent(100.0)).isEqualTo(0.0)
        // Thresholds from ADR-006.
        assertThat(ColorScore.percent(3.5)).isWithin(1e-9).of(93.0)
        assertThat(ColorScore.percent(6.6)).isAtLeast(85.0)
        assertThat(ColorScore.percent(6.7)).isLessThan(85.0)
        assertThat(ColorScore.percent(11.6)).isAtLeast(70.0)
        assertThat(ColorScore.percent(11.7)).isLessThan(70.0)
    }

    @Test
    fun continuousAtKnee() {
        assertThat(ColorScore.percent(5.0 + 1e-9)).isWithin(1e-6).of(90.0)
    }

    @Test
    fun monotoneAndBounded() =
        property {
            checkAll(Arb.int(0, 60_000).map { it / 1000.0 }, Arb.int(0, 60_000).map { it / 1000.0 }) { a, b ->
                val lo = minOf(a, b)
                val hi = maxOf(a, b)
                assertThat(ColorScore.percent(lo)).isAtLeast(ColorScore.percent(hi))
                assertThat(ColorScore.percent(a)).isIn(
                    com.google.common.collect.Range
                        .closed(0.0, 100.0),
                )
                if (hi < 40) assertThat(ColorScore.percent(hi)).isGreaterThan(0.0)
            }
        }

    @Test
    fun passAndDisplay() {
        assertThat(ColorScore.passes(3.0, 93)).isTrue()
        assertThat(ColorScore.passes(4.0, 93)).isFalse()
        assertThat(ColorScore.displayPercent(3.6)).isEqualTo(92)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsNegative() {
        ColorScore.percent(-1.0)
    }
}
