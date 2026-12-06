package com.ultimatealarm.app.ring

import android.content.Context
import android.os.PowerManager
import com.ultimatealarm.app.core.LocalLog

/** Partial wake lock held only while ringing (R-142). Acquired in the receiver, released when ringing ends. */
object WakeLocks {
    private const val TAG = "UltimateAlarm:ringing"
    private const val MAX_HOLD_MS = 60 * 60 * 1000L

    private var lock: PowerManager.WakeLock? = null

    @Synchronized
    fun acquire(context: Context) {
        try {
            if (lock?.isHeld == true) return
            val pm = context.getSystemService(PowerManager::class.java)
            lock =
                pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, TAG).apply {
                    setReferenceCounted(false)
                    acquire(MAX_HOLD_MS)
                }
        } catch (e: Exception) {
            LocalLog.e("WAKELOCK_FAIL", t = e)
        }
    }

    @Synchronized
    fun release() {
        try {
            lock?.takeIf { it.isHeld }?.release()
        } catch (e: Exception) {
            LocalLog.w("WAKELOCK_RELEASE_FAIL", t = e)
        }
        lock = null
    }

    val isHeld: Boolean @Synchronized get() = lock?.isHeld == true
}
