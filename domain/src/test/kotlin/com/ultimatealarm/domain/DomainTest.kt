package com.ultimatealarm.domain

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class DomainTest {
    @Test
    fun name() {
        assertThat(Domain.NAME).isEqualTo("domain")
    }
}
