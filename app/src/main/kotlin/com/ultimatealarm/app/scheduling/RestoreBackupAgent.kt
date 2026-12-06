package com.ultimatealarm.app.scheduling

import android.app.AlarmManager
import android.app.PendingIntent
import android.app.backup.BackupAgent
import android.app.backup.BackupDataInput
import android.app.backup.BackupDataOutput
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import com.ultimatealarm.app.core.LocalLog

/**
 * Auto Backup stays a full-data backup (fullBackupOnly, same include rules); this agent only adds a hook after a
 * restore. A restored alarms DB is followed by none of the broadcasts that re-arm alarms, so without this the list
 * shows enabled alarms that AlarmManager never fires (R-503, R-120).
 *
 * The restore runs in a restricted process without the Hilt application, so the agent cannot reschedule itself:
 * it asks [RescheduleReceiver] to do it a few seconds later, in a normal process.
 */
class RestoreBackupAgent : BackupAgent() {
    override fun onRestoreFinished() {
        RestoreRearm.request(this)
    }

    // Key/value backup is unused (fullBackupOnly = true): Auto Backup calls onFullBackup / onRestoreFile instead.
    override fun onBackup(
        oldState: ParcelFileDescriptor?,
        data: BackupDataOutput?,
        newState: ParcelFileDescriptor?,
    ) = Unit

    override fun onRestore(
        data: BackupDataInput?,
        appVersionCode: Int,
        newState: ParcelFileDescriptor?,
    ) = Unit
}

object RestoreRearm {
    private const val REQUEST_CODE = 0x5E57
    private const val DELAY_MS = 5_000L

    /** How the re-arm is requested; see [mode]. */
    enum class Mode { ALARM_CLOCK, INEXACT }

    /**
     * A restored app has never been opened, so it sits in the NEVER standby bucket, which may hold an inexact alarm
     * back until the app is opened: possibly after the restored alarms were due. An alarm clock is never deferred
     * by standby, so it is used whenever exact alarms are allowed; otherwise inexact is still better than nothing
     * (the alarms themselves cannot be armed then either, and the app shows its exact-alarm banner).
     */
    fun mode(canScheduleExact: Boolean): Mode = if (canScheduleExact) Mode.ALARM_CLOCK else Mode.INEXACT

    fun intent(context: Context): Intent =
        Intent(context, RescheduleReceiver::class.java)
            .setAction(RescheduleReceiver.ACTION_REARM)
            .addFlags(Intent.FLAG_INCLUDE_STOPPED_PACKAGES)

    fun request(context: Context) {
        val pending =
            PendingIntent.getBroadcast(
                context,
                REQUEST_CODE,
                intent(context),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
        val alarmManager = context.getSystemService(AlarmManager::class.java)
        val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()
        val armed = mode(canExact) == Mode.ALARM_CLOCK && armAlarmClock(alarmManager, pending)
        if (!armed) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, SystemClock.elapsedRealtime() + DELAY_MS, pending)
        }
        LocalLog.i("RESTORE_REARM_REQUESTED", "exact=$armed")
    }

    private fun armAlarmClock(
        alarmManager: AlarmManager,
        pending: PendingIntent,
    ): Boolean =
        try {
            alarmManager.setAlarmClock(AlarmManager.AlarmClockInfo(System.currentTimeMillis() + DELAY_MS, null), pending)
            true
        } catch (e: SecurityException) {
            LocalLog.e("RESTORE_REARM_EXACT_FAIL", t = e)
            false
        }
}
