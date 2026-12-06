package com.ultimatealarm.domain.testutil

import kotlinx.coroutines.runBlocking

/** Runs a kotest-property block from a JUnit4 test, discarding the property context (JUnit needs void). */
fun property(block: suspend () -> Unit) {
    runBlocking { block() }
}
