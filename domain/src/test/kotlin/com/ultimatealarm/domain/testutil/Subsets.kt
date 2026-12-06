package com.ultimatealarm.domain.testutil

import io.kotest.property.Arb
import io.kotest.property.arbitrary.int
import io.kotest.property.arbitrary.map

/**
 * Every subset of [universe] via a bitmask. Unlike `Arb.set(Arb.element(...))`, this never throws when the
 * requested size approaches the universe size (kotest gives up after too many duplicate draws).
 */
fun <T> subsetsOf(universe: List<T>): Arb<Set<T>> {
    require(universe.size in 1..30)
    return Arb.int(0, (1 shl universe.size) - 1).map { mask -> universe.filterIndexed { i, _ -> mask and (1 shl i) != 0 }.toSet() }
}
