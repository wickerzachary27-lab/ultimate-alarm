package com.ultimatealarm.app.ui.main

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TimeInput
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import com.ultimatealarm.app.core.Capabilities
import com.ultimatealarm.domain.challenge.ChallengePlan
import com.ultimatealarm.domain.challenge.ChallengeType
import com.ultimatealarm.domain.challenge.Difficulty
import com.ultimatealarm.domain.challenge.DifficultyPresets
import com.ultimatealarm.domain.model.ActivityMode
import com.ultimatealarm.domain.model.Alarm
import com.ultimatealarm.domain.model.OcrMode
import com.ultimatealarm.domain.model.VibrationPattern
import com.ultimatealarm.domain.schedule.AlarmSchedule
import com.ultimatealarm.domain.schedule.SnoozePolicy
import com.ultimatealarm.domain.schedule.WakeUpCheckPolicy
import java.time.DayOfWeek
import java.time.LocalTime
import java.time.format.TextStyle

private enum class PlanMode { SINGLE, CHAIN, RANDOM }

private val snoozePresets = listOf(listOf(10, 7, 5), listOf(5), listOf(10), listOf(15))

/** Registration actions provided by the host (camera screens live elsewhere). */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AlarmEditScreen(
    initial: Alarm?,
    onSave: (Alarm) -> Unit,
    onBack: () -> Unit,
) {
    val base =
        initial
            ?: Alarm(schedule = AlarmSchedule(LocalTime.of(7, 0), DayOfWeek.entries.toSet() - setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY)))
    val time = rememberTimePickerState(base.schedule.time.hour, base.schedule.time.minute, is24Hour = true)
    val locale = LocalConfiguration.current.locales[0]
    var days by remember { mutableStateOf(base.schedule.repeatDays) }
    var label by remember { mutableStateOf(base.label) }
    var scanning by remember { mutableStateOf<ScanKind?>(null) }
    var difficulty by remember { mutableStateOf(base.difficulty) }
    val initialMode =
        when (base.plan) {
            is ChallengePlan.Single -> PlanMode.SINGLE
            is ChallengePlan.Chain -> PlanMode.CHAIN
            is ChallengePlan.RandomOf -> PlanMode.RANDOM
        }
    var mode by remember { mutableStateOf(initialMode) }
    var types by remember {
        mutableStateOf(
            when (val p = base.plan) {
                is ChallengePlan.Single -> listOf(p.type)
                is ChallengePlan.Chain -> p.types
                is ChallengePlan.RandomOf -> p.types.toList()
            },
        )
    }
    var backup by remember { mutableStateOf(base.backup) }
    var maxSnoozes by remember { mutableStateOf(base.snooze.maxSnoozes) }
    var snoozeLengths by remember { mutableStateOf(base.snooze.lengthsMinutes.ifEmpty { listOf(10, 7, 5) }) }
    var challengeToSnooze by remember { mutableStateOf(base.snooze.challengeToSnooze) }
    var preAlarm by remember { mutableStateOf(base.schedule.preAlarmMinutes) }
    var sunrise by remember { mutableStateOf(base.sunrise) }
    var wakeCheck by remember { mutableStateOf(base.wakeUpCheck.enabled) }
    var wakeDelay by remember { mutableStateOf(base.wakeUpCheck.delayMinutes) }
    var ramp by remember { mutableStateOf(base.rampSeconds.toFloat()) }
    var vibration by remember { mutableStateOf(base.vibration) }
    var ocrMode by remember { mutableStateOf(base.ocrMode) }
    var registeredText by remember { mutableStateOf(base.registeredText) }
    var registeredCode by remember { mutableStateOf(base.registeredCode) }
    var activityMode by remember { mutableStateOf(base.activityMode) }
    var activitySteps by remember { mutableStateOf(base.activitySteps) }

    fun build(): Alarm {
        val plan =
            when (mode) {
                PlanMode.SINGLE -> ChallengePlan.Single(types.firstOrNull() ?: ChallengeType.MATH)
                PlanMode.CHAIN -> ChallengePlan.Chain(types.ifEmpty { listOf(ChallengeType.MATH) })
                PlanMode.RANDOM -> ChallengePlan.RandomOf(types.toSet().ifEmpty { setOf(ChallengeType.MATH) })
            }
        return base.copy(
            schedule =
                base.schedule.copy(
                    time = LocalTime.of(time.hour, time.minute),
                    repeatDays = days,
                    enabled = true,
                    preAlarmMinutes = preAlarm,
                    snoozedUntil = null,
                    skipUntil = null,
                ),
            label = label.take(Alarm.MAX_LABEL),
            difficulty = difficulty,
            plan = plan,
            backup = backup,
            snooze = if (maxSnoozes == 0) SnoozePolicy.NO_SNOOZE else SnoozePolicy(maxSnoozes, snoozeLengths, challengeToSnooze),
            snoozeCount = 0,
            wakeUpCheck = WakeUpCheckPolicy(enabled = wakeCheck, delayMinutes = wakeDelay),
            rampSeconds = ramp.toInt(),
            vibration = vibration,
            sunrise = sunrise && preAlarm > 0,
            ocrMode = ocrMode,
            registeredText = registeredText,
            registeredCode = registeredCode,
            activityMode = activityMode,
            activitySteps = activitySteps,
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (initial == null) "New alarm" else "Edit alarm") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                },
            )
        },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TimeInput(state = time)
            Section("Repeat")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                DayOfWeek.entries.forEach { d ->
                    FilterChip(
                        selected = d in days,
                        onClick = { days = if (d in days) days - d else days + d },
                        label = { Text(d.getDisplayName(TextStyle.SHORT, locale)) },
                    )
                }
            }
            OutlinedTextField(label, {
                label = it.take(Alarm.MAX_LABEL)
            }, label = { Text("Label") }, modifier = Modifier.fillMaxWidth(), singleLine = true)

            Section("Challenge")
            Choice(PlanMode.entries, mode, { it.name.lowercase().replaceFirstChar(Char::uppercase) }) {
                mode = it
                if (it == PlanMode.SINGLE) types = types.take(1)
            }
            Text(
                when (mode) {
                    PlanMode.SINGLE -> "Pick one challenge."
                    PlanMode.CHAIN -> "All selected challenges, in the order you pick them."
                    PlanMode.RANDOM -> "One random challenge from your selection."
                },
                style = MaterialTheme.typography.bodySmall,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ChallengeType.entries.filter { it in Capabilities.implemented }.forEach { t ->
                    val idx = types.indexOf(t)
                    FilterChip(
                        selected = idx >= 0,
                        onClick = {
                            types =
                                when {
                                    mode == PlanMode.SINGLE -> listOf(t)
                                    idx >= 0 -> types - t
                                    else -> types + t
                                }
                        },
                        label = { Text(if (mode == PlanMode.CHAIN && idx >= 0) "${idx + 1}. ${Format.type(t)}" else Format.type(t)) },
                    )
                }
            }
            Text("Difficulty")
            Choice(Difficulty.entries, difficulty, { it.name.lowercase().replaceFirstChar(Char::uppercase) }) { difficulty = it }
            Text("Backup if a challenge can't run (no camera, too dark, …)")
            Choice(
                listOf(ChallengeType.MATH, ChallengeType.MEMORY, ChallengeType.PHRASE).filter { it in Capabilities.implemented },
                backup,
                Format::type,
            ) { backup = it }
            if (ChallengeType.ACTIVITY in types) {
                Text("Activity")
                Choice(
                    ActivityMode.entries,
                    activityMode,
                    {
                        when (it) {
                            ActivityMode.STEPS -> "Steps"
                            ActivityMode.SQUATS -> "Squats"
                            ActivityMode.JUMPING_JACKS -> "Jumping jacks"
                        }
                    },
                ) { activityMode = it }
                if (activityMode == ActivityMode.STEPS) {
                    val preset = DifficultyPresets.activity(difficulty).steps
                    val steps = activitySteps ?: preset
                    Text("Steps: $steps" + if (activitySteps == null) " (difficulty preset)" else "")
                    Slider(
                        value = steps.toFloat(),
                        onValueChange = {
                            activitySteps =
                                (it.toInt() / STEP_INCREMENT * STEP_INCREMENT).coerceIn(Alarm.MIN_STEPS, Alarm.MAX_STEPS)
                        },
                        valueRange = Alarm.MIN_STEPS.toFloat()..Alarm.MAX_STEPS.toFloat(),
                    )
                }
            }
            if (ChallengeType.OCR in types) {
                Text("OCR mode")
                Choice(OcrMode.entries, ocrMode, { if (it == OcrMode.WORD_HUNT) "Word hunt" else "Registered text" }) { ocrMode = it }
                if (ocrMode == OcrMode.REGISTERED_TEXT) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(registeredText?.let { "Registered: “$it”" } ?: "No text registered", Modifier.weight(1f))
                        Button(onClick = { scanning = ScanKind.TEXT }) { Text("Scan text") }
                    }
                }
            }
            if (ChallengeType.QR_BARCODE in types) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(registeredCode?.let { "Registered code: ${it.value.take(24)}" } ?: "No code registered", Modifier.weight(1f))
                    Button(onClick = { scanning = ScanKind.CODE }) { Text("Scan code") }
                }
            }

            Section("Snooze")
            Text("Max snoozes: ${if (maxSnoozes == 0) "no snooze" else maxSnoozes}")
            Slider(value = maxSnoozes.toFloat(), onValueChange = { maxSnoozes = it.toInt() }, valueRange = 0f..5f, steps = 4)
            if (maxSnoozes > 0) {
                Choice(snoozePresets, snoozeLengths, { it.joinToString(" → ") + " min" }) { snoozeLengths = it }
                Toggle("Require the challenge to snooze", challengeToSnooze) { challengeToSnooze = it }
            }

            Section("Gentle wake")
            Text("Pre-alarm")
            Choice(listOf(0, 5, 10, 15, 30), preAlarm, { if (it == 0) "Off" else "$it min" }) { preAlarm = it }
            if (preAlarm > 0) Toggle("Sunrise screen during pre-alarm", sunrise) { sunrise = it }
            Text("Volume ramp-up: ${ramp.toInt()} s")
            Slider(value = ramp, onValueChange = { ramp = it }, valueRange = 0f..Alarm.MAX_RAMP_SECONDS.toFloat())
            Text("Vibration")
            Choice(VibrationPattern.entries, vibration, { it.name.lowercase().replaceFirstChar(Char::uppercase) }) { vibration = it }

            Section("Wake-up check")
            Toggle("Ask “Are you up?” after dismissing", wakeCheck) { wakeCheck = it }
            if (wakeCheck) Choice(listOf(3, 5, 10, 15), wakeDelay, { "$it min later" }) { wakeDelay = it }

            scanning?.let { kind ->
                ScanRegistrationDialog(kind, { registeredText = it }, { registeredCode = it }) { scanning = null }
            }
            HorizontalDivider()
            Button(onClick = { onSave(build()) }, modifier = Modifier.fillMaxWidth()) { Text("Save") }
        }
    }
}

@Composable
private fun Section(title: String) {
    Text(
        title,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 8.dp),
    )
}

@Composable
private fun Toggle(
    text: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(text, Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> Choice(
    options: List<T>,
    selected: T,
    label: (T) -> String,
    onSelect: (T) -> Unit,
) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        options.forEach { o -> FilterChip(selected = o == selected, onClick = { onSelect(o) }, label = { Text(label(o)) }) }
    }
}

private const val STEP_INCREMENT = 10
