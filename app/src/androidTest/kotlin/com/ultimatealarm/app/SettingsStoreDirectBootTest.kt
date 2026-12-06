package com.ultimatealarm.app

import android.content.ContextWrapper
import android.content.SharedPreferences
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.common.truth.Truth.assertThat
import com.ultimatealarm.app.data.SettingsStore
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Regression: before first unlock, credential-encrypted SharedPreferences throw IllegalStateException.
 * SettingsStore was built eagerly by the coordinator's provider, so the locked-boot reschedule crashed.
 */
@RunWith(AndroidJUnit4::class)
class SettingsStoreDirectBootTest {
    private val locked =
        object : ContextWrapper(InstrumentationRegistry.getInstrumentation().targetContext) {
            override fun getSharedPreferences(
                name: String?,
                mode: Int,
            ): SharedPreferences = throw IllegalStateException("SharedPreferences in credential encrypted storage are not available")
        }

    @Test
    fun constructingWhileLockedDoesNotThrow() {
        SettingsStore(locked)
    }

    @Test
    fun bedtimeIsOffWhileLocked() {
        assertThat(SettingsStore(locked).bedtimeSleepMinutesOrNull()).isNull()
    }

    @Test
    fun bedtimeReadsWhenUnlocked() {
        val store = SettingsStore(InstrumentationRegistry.getInstrumentation().targetContext)
        store.bedtimeEnabled = true
        store.sleepMinutes = 480
        assertThat(store.bedtimeSleepMinutesOrNull()).isEqualTo(480)
        store.bedtimeEnabled = false
        assertThat(store.bedtimeSleepMinutesOrNull()).isNull()
    }
}
