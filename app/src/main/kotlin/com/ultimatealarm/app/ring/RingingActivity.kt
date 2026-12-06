package com.ultimatealarm.app.ring

import android.app.KeyguardManager
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.lifecycle.lifecycleScope
import com.ultimatealarm.app.core.Capabilities
import com.ultimatealarm.app.core.LocalLog
import com.ultimatealarm.app.data.StatsRecorder
import com.ultimatealarm.app.scheduling.AlarmEventKind
import com.ultimatealarm.app.ui.challenge.LocalChallengeServices
import com.ultimatealarm.app.ui.ringing.RingingScreen
import com.ultimatealarm.app.ui.theme.UltimateAlarmTheme
import com.ultimatealarm.domain.challenge.ChainProgress
import com.ultimatealarm.domain.challenge.ChallengePlan
import com.ultimatealarm.domain.challenge.ChallengeResolver
import com.ultimatealarm.domain.challenge.ChallengeType
import com.ultimatealarm.domain.challenge.DismissReason
import com.ultimatealarm.domain.challenge.EscapePolicy
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        showOverLockScreen()
        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() = Unit
            },
        )
        val session = RingingSession.state.value
        if (session == null) {
            LocalLog.w("RINGING_ACTIVITY_NO_SESSION")
            finish()
            return
        }
        lifecycleScope.launch {
            // Wait (briefly) for the service to load the alarm so we use its real plan.
            val loaded =
                kotlinx.coroutines.withTimeoutOrNull(LOAD_WAIT_MS) {
                    RingingSession.state.filter { it == null || it.alarm != null || it.locked || it.alarmId < 0 }.first()
                } ?: RingingSession.state.value
            val s = loaded ?: return@launch finish()
            val alarm = s.alarm
            val plan = alarm?.plan ?: ChallengePlan.Single(ChallengeType.MATH)
            val steps =
                ChallengeResolver.resolve(
                    plan = plan,
                    available = Capabilities.available(this@RingingActivity, alarm),
                    backup = alarm?.backup ?: ChallengeType.MATH,
                    supported = Capabilities.implemented,
                )
            steps.filter { it.substitutedFor != null }.forEach {
                LocalLog.i("CHALLENGE_FALLBACK", "${it.substitutedFor} -> ${it.type} missing=${it.missing}")
            }
            val chain = ChainProgress(steps)
            setContent {
                UltimateAlarmTheme(dark = true) {
                    CompositionLocalProvider(LocalChallengeServices provides challengeServices) {
                        RingingScreen(
                            state = s,
                            chain = chain,
                            escape = escape,
                            onInteract = { RingingSession.touch() },
                            onChainComplete = { failures, snoozeMode ->
                                complete(steps.joinToString(",") { it.type.name }, failures, snoozeMode)
                            },
                            onSnoozeNoChallenge = { RingingService.snooze(this@RingingActivity) },
                            onEscape = { reason -> dismiss(reason) },
                        )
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
    }
}
