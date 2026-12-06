package com.ultimatealarm.app

import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry
import androidx.test.runner.lifecycle.Stage
import com.google.common.truth.Truth.assertThat
import com.ultimatealarm.app.ring.RingState
import com.ultimatealarm.app.ring.RingingActivity
import com.ultimatealarm.app.ring.RingingSession
import com.ultimatealarm.app.scheduling.AlarmEventKind
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Instant

/**
 * Regression: with notifications denied (API 33+) the full-screen intent never showed and the app had no route
 * to a ringing alarm, so neither its challenge nor the emergency escape could be reached.
 */
@RunWith(AndroidJUnit4::class)
class MainActivityRingRouteTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()

    @After
    fun tearDown() = RingingSession.end()

    private fun ringingActivityResumed(): Boolean {
        var resumed = false
        instrumentation.runOnMainSync {
            resumed = ActivityLifecycleMonitorRegistry.getInstance().getActivitiesInStage(Stage.RESUMED).any { it is RingingActivity }
        }
        return resumed
    }

    @Test
    fun openingTheAppWhileRingingShowsTheRingingScreen() {
        RingingSession.begin(RingState(-30, AlarmEventKind.TEST, Instant.now(), alarm = null, locked = false))
        ActivityScenario.launch(MainActivity::class.java).use {
            val end = System.currentTimeMillis() + 10_000
            while (!ringingActivityResumed() && System.currentTimeMillis() < end) Thread.sleep(200)
            assertThat(ringingActivityResumed()).isTrue()
        }
    }
}
