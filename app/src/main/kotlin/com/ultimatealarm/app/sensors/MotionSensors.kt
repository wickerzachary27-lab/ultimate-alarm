package com.ultimatealarm.app.sensors

import android.Manifest
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import com.ultimatealarm.app.core.Capabilities
import com.ultimatealarm.domain.activity.AccelSample
import com.ultimatealarm.domain.activity.StepSource

/** Callbacks from [MotionSensors]; all timestamps are milliseconds since boot. */
interface MotionListener {
    fun onAccel(sample: AccelSample) = Unit

    fun onStepDetected(tMillis: Long) = Unit

    fun onStepCounter(
        tMillis: Long,
        total: Float,
    ) = Unit
}

/**
 * Sensor adapter behind the domain detectors (R-341): picks the best step source and always streams the
 * accelerometer (for the hand-shake veto and the shake/rep counters). Unregisters in [stop].
 */
class MotionSensors(
    context: Context,
) {
    private val manager = context.getSystemService(SensorManager::class.java)
    private val stepsAllowed =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.Q || Capabilities.granted(context, Manifest.permission.ACTIVITY_RECOGNITION)
    private var listener: SensorEventListener? = null

    val hasAccelerometer: Boolean get() = manager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) != null

    /** Best available step source, or null if there is no way to count steps. */
    val stepSource: StepSource?
        get() =
            when {
                stepsAllowed && manager?.getDefaultSensor(Sensor.TYPE_STEP_DETECTOR) != null -> StepSource.STEP_DETECTOR
                stepsAllowed && manager?.getDefaultSensor(Sensor.TYPE_STEP_COUNTER) != null -> StepSource.STEP_COUNTER
                hasAccelerometer -> StepSource.ACCELEROMETER
                else -> null
            }

    /** Starts streaming; returns false if the accelerometer is missing (the caller falls back, R-205). */
    fun start(
        target: MotionListener,
        steps: StepSource? = null,
    ): Boolean {
        val m = manager ?: return false
        val accel = m.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) ?: return false
        val l =
            object : SensorEventListener {
                override fun onSensorChanged(e: SensorEvent) {
                    val t = e.timestamp / NANOS_PER_MILLI
                    when (e.sensor.type) {
                        Sensor.TYPE_ACCELEROMETER -> target.onAccel(AccelSample(t, e.values[0], e.values[1], e.values[2]))
                        Sensor.TYPE_STEP_DETECTOR -> target.onStepDetected(t)
                        Sensor.TYPE_STEP_COUNTER -> target.onStepCounter(t, e.values[0])
                    }
                }

                override fun onAccuracyChanged(
                    sensor: Sensor,
                    accuracy: Int,
                ) = Unit
            }
        m.registerListener(l, accel, SensorManager.SENSOR_DELAY_GAME)
        when (steps) {
            StepSource.STEP_DETECTOR -> m.getDefaultSensor(Sensor.TYPE_STEP_DETECTOR)
            StepSource.STEP_COUNTER -> m.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)
            else -> null
        }?.let { m.registerListener(l, it, SensorManager.SENSOR_DELAY_FASTEST) }
        listener = l
        return true
    }

    fun stop() {
        listener?.let { manager?.unregisterListener(it) }
        listener = null
    }

    private companion object {
        const val NANOS_PER_MILLI = 1_000_000L
    }
}
