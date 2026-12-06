package com.ultimatealarm.domain.testutil

import com.google.common.truth.Truth.assertThat
import io.kotest.property.RandomSource
import org.junit.Test
import java.time.DayOfWeek

/** Regression: Arb.set over all 7 weekdays threw IllegalStateException on CI when it drew a size-7 target. */
class SubsetsTest {
    @Test
    fun coversEverySubsetIncludingFullAndEmptyWithoutThrowing() {
        val seen =
            subsetsOf(DayOfWeek.entries)
                .samples(RandomSource.seeded(42))
                .take(5_000)
                .map { it.value }
                .toSet()
        assertThat(seen).hasSize(128)
        assertThat(seen).contains(DayOfWeek.entries.toSet())
        assertThat(seen).contains(emptySet<DayOfWeek>())
    }
}
