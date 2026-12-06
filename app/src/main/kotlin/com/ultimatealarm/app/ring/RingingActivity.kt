package com.ultimatealarm.app.ring

import android.app.KeyguardManager
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.lifecycle.lifecycleScope
import com.ultimatealarm.app.core.Capabilities
import com.ultimatealarm.app.core.LocalLog
import com.ultimatealarm.app.data.StatsRecorder
import com.ultimatealarm.app.scheduling.AlarmEventKind
import com.ultimatealarm.app.ui.challenge.LocalChallengeServices
import com.ultimatealarm.app.ui.ringing.RingingScreen
import com.ultimatealarm.app.ui.theme.UltimateAlarmTheme
import com.ultimatealarm.domain.challenge.ChallengePlan
import com.ultimatealarm.domain.challenge.ChallengeResolver
import com.ultimatealarm.domain.challenge.ChallengeType
import com.ultimatealarm.domain.challenge.DismissReason
import com.ultimatealarm.domain.challenge.EscapePolicy
import com.ultimatealarm.domain.model.RingRecovery
import com.ultimatealarm.domain.model.VibrationPattern
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject

/**
 * Full-screen ringing UI shown over the lock screen (R-140, R-145). The camera can be used without
 * unlocking because the activity runs over the keyguard. Back is disabled; the only ways out are
 * completing the challenge(s), snoozing (if allowed) or the emergency escape (R-206).
 */
@AndroidEntryPoint
class RingingActivity : ComponentActivity() {
    @Inject lateinit var stats: StatsRecorder

    private val escape = EscapePolicy()
    private val challengeServices by lazy { StatsChallengeServices(stats) }

    /** Plays only while the ringing service could not be started from here either (R-143). */
    private var localPlayer: AlarmPlayer? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        showOverLockScreen()
        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() = Unit
            },
        )
        if (RingingSession.state.value == null) {
            val action =
                RingRecovery.withoutSession(
                    fromFallback = intent.getBooleanExtra(Notifications.EXTRA_FALLBACK, false),
                    fallbackStillPosted = Notifications.fallbackPosted(this),
                    recreated = savedInstanceState != null,
                )
            LocalLog.w("RINGING_ACTIVITY_NO_SESSION", "action=$action")
            if (action == RingRecovery.NoSession.FINISH) {
                finish()
                return
            }
            lifecycleScope.launch {
                startRingFromHere()
                show()
            }
        } else {
            show()
        }
    }

    /**
     * The ringing service could not start from the alarm broadcast (R-144). This screen is in the foreground,
     * so the service may start now. Until it does, the screen plays the alarm itself, so it is never silent.
     */
    private suspend fun startRingFromHere() {
        val alarmId = intent.getLongExtra(Notifications.EXTRA_ALARM_ID, RingingService.NO_ID)
        val kind =
            intent.getStringExtra(Notifications.EXTRA_KIND)?.let { runCatching { AlarmEventKind.valueOf(it) }.getOrNull() }
                ?: AlarmEventKind.MAIN
        while (RingingSession.state.value == null) {
            try {
                RingingService.ring(this, alarmId, kind)
            } catch (e: Exception) {
                LocalLog.e("RING_SERVICE_RESTART_FAIL", "id=$alarmId", e)
            }
            val began = withTimeoutOrNull(SERVICE_WAIT_MS) { RingingSession.state.filterNotNull().first() }
            if (began == null && localPlayer == null) {
                LocalLog.w("RINGING_ACTIVITY_LOCAL_PLAYER", "id=$alarmId")
                localPlayer =
                    AlarmPlayer(this).also { p ->
                        runCatching { p.start(null, VibrationPattern.STANDARD) }.onFailure { LocalLog.e("PLAYER_START_FAIL", t = it) }
                    }
            }
        }
        Notifications.cancelFallback(this)
        // The service plays now; its vibration replaced ours, so do not cancel the vibrator.
        localPlayer?.stop(cancelVibration = false)
        localPlayer = null
    }

    private fun show() {
        lifecycleScope.launch {
            // Wait (briefly) for the service to load the alarm so we use its real plan.
            val loaded =
                withTimeoutOrNull(LOAD_WAIT_MS) {
                    RingingSession.state.filter { it == null || it.alarm != null || it.locked || it.alarmId < 0 }.first()
                } ?: RingingSession.state.value
            val s = loaded ?: return@launch finish()
            val alarm = s.alarm
            // Resolved once per ring and kept in the session: re-creating this screen keeps the plan and progress (R-201).
            val run =
                RingingSession.challengeRun {
                    val plan = alarm?.plan ?: ChallengePlan.Single(ChallengeType.MATH)
                    ChallengeResolver
                        .resolve(
                            plan = plan,
                            available = Capabilities.available(this@RingingActivity, alarm),
                            backup = alarm?.backup ?: ChallengeType.MATH,
                            supported = Capabilities.implemented,
                        ).also { steps ->
                            steps.filter { it.substitutedFor != null }.forEach {
                                LocalLog.i("CHALLENGE_FALLBACK", "${it.substitutedFor} -> ${it.type} missing=${it.missing}")
                            }
                        }
                }
            setContent {
                UltimateAlarmTheme(dark = true) {
                    CompositionLocalProvider(LocalChallengeServices provides challengeServices) {
                        // A restarted run (a snooze that could not be stored) gives a fresh screen state.
                        val generation by RingingSession.runGeneration.collectAsState()
                        key(generation) {
                            val current = remember(generation) { RingingSession.challengeRun { run.steps } }
                            RingingScreen(
                                state = s,
                                run = current,
                                escape = escape,
                                onInteract = { RingingSession.touch() },
                                onChainComplete = { failures, snoozeMode ->
                                    complete(current.steps.joinToString(",") { it.type.name }, failures, snoozeMode)
                                },
                                onSnoozeNoChallenge = { RingingService.snooze(this@RingingActivity) },
                                onEscape = { reason -> dismiss(reason) },
                            )
                        }
                    }
                }
            }
        }
        lifecycleScope.launch {
            // Close when ringing ends (dismissed elsewhere, snoozed, or stopped).
            RingingSession.state.filter { it == null }.first()
            finish()
        }
    }

    override fun onDestroy() {
        localPlayer?.stop()
        localPlayer = null
        super.onDestroy()
    }

    private fun complete(
        types: String,
        failures: Int,
        snoozeMode: Boolean,
    ) {
        val s = RingingSession.state.value ?: return
        lifecycleScope.launch(Dispatchers.IO) {
            runCatching { s.eventId?.let { stats.challengeFinished(it, types, failures) } }
        }
        if (snoozeMode) {
            RingingService.snooze(this)
        } else {
            dismiss(if (s.kind == AlarmEventKind.TEST) DismissReason.TEST else DismissReason.CHALLENGE)
        }
    }

    private fun dismiss(reason: DismissReason) {
        LocalLog.i("DISMISS_REQUEST", "reason=$reason")
        RingingService.dismiss(this, reason)
    }

    private fun showOverLockScreen() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON)
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        // Do not request keyguard dismissal: challenges (incl. camera) work over the lock screen.
        getSystemService(KeyguardManager::class.java)
    }

    private companion object {
        const val LOAD_WAIT_MS = 2_500L
        const val SERVICE_WAIT_MS = 3_000L
    }
}
