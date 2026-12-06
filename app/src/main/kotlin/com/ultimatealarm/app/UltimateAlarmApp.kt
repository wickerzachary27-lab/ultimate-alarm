package com.ultimatealarm.app

import android.app.Application
import android.os.UserManager
import com.ultimatealarm.app.core.LocalLog
import com.ultimatealarm.app.ring.Notifications
import com.ultimatealarm.app.scheduling.AlarmCoordinator
import dagger.Lazy
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class UltimateAlarmApp : Application() {
    // Lazy: the alarms DB lives in credential-protected storage and must not be opened during direct boot.
    @Inject lateinit var coordinator: Lazy<AlarmCoordinator>

    override fun onCreate() {
        super.onCreate()
        LocalLog.init(this)
        runCatching { Notifications.ensureChannels(this) }
        rearmOnStart()
    }

    /**
     * Idempotent re-arm on every start once the user is unlocked. Covers stored alarms that no broadcast re-armed,
     * e.g. a DB restored by Auto Backup / device transfer when the restore hook could not run (R-503, R-120).
     */
    private fun rearmOnStart() {
        if (!getSystemService(UserManager::class.java).isUserUnlocked) return
        CoroutineScope(Dispatchers.IO).launch {
            try {
                coordinator.get().rescheduleAll("app_start")
            } catch (e: Exception) {
                LocalLog.e("RESCHEDULE_FAIL", t = e)
            }
        }
    }
}
