package com.ultimatealarm.app.scheduling

import android.app.AlarmManager
import android.app.PendingIntent
import android.app.backup.BackupAgent
import android.app.backup.BackupDataInput
import android.app.backup.BackupDataOutput
import android.content.Context
import android.content.Intent
import android.os.ParcelFileDescriptor
import android.os.SystemClock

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

    fun intent(context: Context): Intent =
        Intent(context, RescheduleReceiver::class.java)
            .setAction(RescheduleReceiver.ACTION_REARM)
            .addFlags(Intent.FLAG_INCLUDE_STOPPED_PACKAGES)

    /** Inexact is enough: this only has to run before the first restored alarm is due, not at an exact time. */
    fun request(context: Context) {
        val pending =
            PendingIntent.getBroadcast(
                context,
                REQUEST_CODE,
                intent(context),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
        context
            .getSystemService(AlarmManager::class.java)
            .setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, SystemClock.elapsedRealtime() + DELAY_MS, pending)
    }
}
