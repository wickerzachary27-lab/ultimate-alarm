package com.ultimatealarm.app.surfaces

import android.content.ComponentName
import android.content.Context
import android.service.quicksettings.TileService
import androidx.glance.appwidget.updateAll
import com.ultimatealarm.app.R
import com.ultimatealarm.app.core.LocalLog
import com.ultimatealarm.app.scheduling.DirectBootStore
import com.ultimatealarm.app.scheduling.nextRinging
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import java.util.Locale

/** Widget and Quick Settings tile showing the next alarm (R-501). Both read the device-protected mirror. */
object NextAlarmSurfaces {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    data class NextAlarm(
        val time: String,
        val detail: String,
    )

    fun next(context: Context): NextAlarm? {
        val ev = nextRinging(DirectBootStore(context).read(), System.currentTimeMillis()) ?: return null
        val zone = ZoneId.systemDefault()
        val at = Instant.ofEpochMilli(ev.atMillis).atZone(zone)
        val time = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).format(at)
        val day = at.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault())
        return NextAlarm(time, listOf(day, ev.label).filter { it.isNotBlank() }.joinToString(" · "))
    }

    fun label(context: Context): String = next(context)?.let { "${it.time} ${it.detail}".trim() } ?: context.getString(R.string.tile_none)

    /** Called after every reschedule. Failures here must never affect scheduling. */
    fun refresh(context: Context) {
        val app = context.applicationContext
        scope.launch {
            runCatching { NextAlarmWidget().updateAll(app) }.onFailure { LocalLog.w("WIDGET_UPDATE_FAIL", it.toString()) }
            runCatching {
                TileService.requestListeningState(app, ComponentName(app, NextAlarmTileService::class.java))
            }.onFailure { LocalLog.w("TILE_UPDATE_FAIL", it.toString()) }
        }
    }
}
