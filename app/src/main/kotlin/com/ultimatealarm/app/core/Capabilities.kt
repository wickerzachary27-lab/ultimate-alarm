package com.ultimatealarm.app.core

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorManager
import android.os.Build
import android.os.UserManager
import androidx.core.content.ContextCompat
import com.ultimatealarm.domain.challenge.ChallengeType
import com.ultimatealarm.domain.challenge.Requirement
import com.ultimatealarm.domain.model.Alarm

/** What the device can do right now, for challenge resolution at ring time (R-205). */
object Capabilities {
    /** Challenge types with a shipped implementation. Others resolve to the backup. */
    val implemented: Set<ChallengeType> =
        setOf(
            ChallengeType.MATH,
            ChallengeType.COLOR_HUNT,
            ChallengeType.OCR,
            ChallengeType.QR_BARCODE,
            ChallengeType.ACTIVITY,
            ChallengeType.SHAKE,
            ChallengeType.PHRASE,
            ChallengeType.MEMORY,
        )

    fun available(
        context: Context,
        alarm: Alarm?,
    ): Set<Requirement> {
        val out = mutableSetOf<Requirement>()
        val pm = context.packageManager
        val unlocked = context.getSystemService(UserManager::class.java).isUserUnlocked
        if (unlocked) out += Requirement.UNLOCKED_STORAGE
        if (pm.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY) &&
            granted(context, Manifest.permission.CAMERA)
        ) {
            out += Requirement.CAMERA
        }
        val sensors = context.getSystemService(SensorManager::class.java)
        val accel = sensors?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) != null
        if (accel) out += Requirement.ACCELEROMETER
        val activityGranted = Build.VERSION.SDK_INT < Build.VERSION_CODES.Q || granted(context, Manifest.permission.ACTIVITY_RECOGNITION)
        val stepSensor =
            sensors?.getDefaultSensor(Sensor.TYPE_STEP_DETECTOR) != null || sensors?.getDefaultSensor(Sensor.TYPE_STEP_COUNTER) != null
        if ((stepSensor && activityGranted) || accel) out += Requirement.STEP_SOURCE
        if (alarm?.registeredCode != null) out += Requirement.REGISTERED_CODE
        if (alarm?.registeredText != null) out += Requirement.REGISTERED_TEXT
        return out
    }

    fun granted(
        context: Context,
        permission: String,
    ): Boolean = ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
}
