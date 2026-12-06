package com.ultimatealarm.app.ui.challenge

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ultimatealarm.app.core.LocalLog
import com.ultimatealarm.app.sensors.MotionListener
import com.ultimatealarm.app.sensors.MotionSensors
import com.ultimatealarm.domain.activity.AccelSample
import com.ultimatealarm.domain.activity.RepCounter
import com.ultimatealarm.domain.activity.RepKind
import com.ultimatealarm.domain.activity.ShakeCounter
import com.ultimatealarm.domain.activity.StepChallenge
import com.ultimatealarm.domain.activity.StepRejection
import com.ultimatealarm.domain.challenge.Difficulty
import com.ultimatealarm.domain.challenge.DifficultyPresets
import com.ultimatealarm.domain.model.ActivityMode
import com.ultimatealarm.domain.model.Alarm

/** Large progress ring with a count in the middle (R-344); announced to TalkBack as it changes. */
@Composable
private fun ProgressRing(
    count: Int,
    target: Int,
    unit: String,
) {
    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(16.dp)) {
        CircularProgressIndicator(
            progress = { (count.toFloat() / target).coerceIn(0f, 1f) },
            modifier = Modifier.size(200.dp),
            strokeWidth = 14.dp,
        )
        Text(
            "$count / $target",
            fontSize = 36.sp,
            fontWeight = FontWeight.Bold,
            modifier =
                Modifier.semantics {
                    liveRegion = LiveRegionMode.Polite
                    contentDescription = "$count of $target $unit"
                },
        )
    }
}

/**
 * Activity challenge (R-340 … R-344): steps, squats or jumping jacks. While it is shown the alarm uses the 20 s idle
 * window; every counted movement counts as engagement.
 */
@Suppress("LongMethod")
@Composable
fun ActivityUi(
    alarm: Alarm?,
    difficulty: Difficulty,
    onInteract: () -> Unit,
    onSuccess: (failures: Int) -> Unit,
    onUnavailable: (reason: String) -> Unit,
) {
    val context = LocalContext.current
    val services = LocalChallengeServices.current
    val preset = remember { DifficultyPresets.activity(difficulty) }
    val mode = alarm?.activityMode ?: ActivityMode.STEPS
    val sensors = remember { MotionSensors(context) }
    var count by remember { mutableIntStateOf(0) }
    var message by remember { mutableStateOf<String?>(null) }
    var done by remember { mutableStateOf(false) }
    val target = if (mode == ActivityMode.STEPS) alarm?.activitySteps ?: preset.steps else preset.reps
    val unit =
        when (mode) {
            ActivityMode.STEPS -> "steps"
            ActivityMode.SQUATS -> "squats"
            ActivityMode.JUMPING_JACKS -> "jumping jacks"
        }

    DisposableEffect(Unit) {
        services.setActivityIdleWindow(true)
        val source = sensors.stepSource
        val steps = source?.let { StepChallenge(target.coerceIn(StepChallenge.MIN_STEPS, StepChallenge.MAX_STEPS), it) }
        val reps =
            when (mode) {
                ActivityMode.SQUATS -> RepCounter(RepKind.SQUAT)
                ActivityMode.JUMPING_JACKS -> RepCounter(RepKind.JUMPING_JACK)
                ActivityMode.STEPS -> null
            }

        fun publish(newCount: Int) {
            if (done) return
            if (newCount > count) onInteract()
            count = newCount
            if (count >= target) {
                done = true
                onSuccess(0)
            }
        }

        fun afterStep() {
            val s = steps ?: return
            message =
                when (s.lastRejection) {
                    StepRejection.TOO_FAST -> "Too fast — walk normally."
                    StepRejection.SHAKING -> "That looks like shaking. Walk with the phone."
                    null -> null
                }
            publish(s.steps)
        }
        val listener =
            object : MotionListener {
                override fun onAccel(sample: AccelSample) {
                    if (reps != null) {
                        val counted = reps.add(sample)
                        message = if (reps.lastVetoed) "That looks like shaking. Do the real exercise." else null
                        if (counted) publish(reps.count)
                    } else {
                        val before = steps?.steps
                        steps?.onAccel(sample)
                        if (steps != null && (steps.steps != before || steps.lastRejection != null)) afterStep()
                    }
                }

                override fun onStepDetected(tMillis: Long) {
                    steps?.onStepDetected(tMillis)
                    afterStep()
                }

                override fun onStepCounter(
                    tMillis: Long,
                    total: Float,
                ) {
                    steps?.onStepCounter(tMillis, total)
                    afterStep()
                }
            }
        val started = (reps != null || steps != null) && sensors.start(listener, source)
        if (!started) {
            LocalLog.w("ACTIVITY", "no motion source")
            onUnavailable("no sensor")
        }
        onDispose {
            sensors.stop()
            services.setActivityIdleWindow(false)
        }
    }

    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            when (mode) {
                ActivityMode.STEPS -> "Walk $target steps"
                ActivityMode.SQUATS -> "Do $target squats, phone in hand"
                ActivityMode.JUMPING_JACKS -> "Do $target jumping jacks, phone in a pocket"
            },
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
        )
        ProgressRing(count, target, unit)
        message?.let {
            Text(
                it,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
    }
}

/** Shake challenge (R-362): N back-and-forth shakes above a difficulty-scaled intensity. */
@Composable
fun ShakeUi(
    difficulty: Difficulty,
    onInteract: () -> Unit,
    onSuccess: (failures: Int) -> Unit,
    onUnavailable: (reason: String) -> Unit,
) {
    val context = LocalContext.current
    val params = remember { DifficultyPresets.shake(difficulty) }
    var count by remember { mutableIntStateOf(0) }
    var done by remember { mutableStateOf(false) }
    DisposableEffect(Unit) {
        val sensors = MotionSensors(context)
        val counter = ShakeCounter(params.thresholdG)
        val ok =
            sensors.start(
                object : MotionListener {
                    override fun onAccel(sample: AccelSample) {
                        if (done || !counter.add(sample)) return
                        onInteract()
                        count = counter.count
                        if (count >= params.shakes) {
                            done = true
                            onSuccess(0)
                        }
                    }
                },
            )
        if (!ok) onUnavailable("no accelerometer")
        onDispose { sensors.stop() }
    }
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("Shake the phone hard", fontSize = 24.sp, fontWeight = FontWeight.Bold)
        ProgressRing(count, params.shakes, "shakes")
        Text("Firm back-and-forth shakes count.", style = MaterialTheme.typography.bodyMedium)
    }
}
