package com.ultimatealarm.app.core

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class OemGuidanceTest {
    @Test
    fun coversRequiredOems() {
        listOf("samsung", "Xiaomi", "OnePlus", "HUAWEI", "redmi", "honor").forEach {
            assertThat(OemGuidance.forManufacturer(it)).isNotNull()
        }
        assertThat(OemGuidance.forManufacturer("Google")).isNull()
    }
}
