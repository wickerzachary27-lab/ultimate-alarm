package com.ultimatealarm.app.surfaces

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.ultimatealarm.app.MainActivity
import com.ultimatealarm.app.R

/** Quick Settings tile: shows the next alarm, tap opens the app (R-501). */
class NextAlarmTileService : TileService() {
    override fun onStartListening() {
        val tile = qsTile ?: return
        val next = NextAlarmSurfaces.next(this)
        tile.state = if (next != null) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.label = next?.time ?: getString(R.string.tile_label)
            tile.subtitle = next?.detail ?: getString(R.string.tile_none)
        } else {
            tile.label = NextAlarmSurfaces.label(this)
        }
        tile.contentDescription = NextAlarmSurfaces.label(this)
        tile.updateTile()
    }

    @SuppressLint("StartActivityAndCollapseDeprecated")
    override fun onClick() {
        val intent = Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startActivityAndCollapse(PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_IMMUTABLE))
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(intent)
        }
    }
}
