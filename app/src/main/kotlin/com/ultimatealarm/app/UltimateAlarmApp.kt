package com.ultimatealarm.app

import android.app.Application
import com.ultimatealarm.app.core.LocalLog
import com.ultimatealarm.app.ring.Notifications
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class UltimateAlarmApp : Application() {
    override fun onCreate() {
        super.onCreate()
        LocalLog.init(this)
        runCatching { Notifications.ensureChannels(this) }
    }
}
