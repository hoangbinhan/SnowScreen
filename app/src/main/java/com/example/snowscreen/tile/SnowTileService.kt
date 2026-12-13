package com.hoangbinhan.snowscreen.tile

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import androidx.core.content.ContextCompat
import com.hoangbinhan.snowscreen.MainActivity
import com.hoangbinhan.snowscreen.analytics.AnalyticsTracker
import com.hoangbinhan.snowscreen.locale.AppLanguages
import com.hoangbinhan.snowscreen.model.SnowPreferences
import com.hoangbinhan.snowscreen.service.EXTRA_SHOW_GUIDE
import com.hoangbinhan.snowscreen.service.SnowService
import com.hoangbinhan.snowscreen.service.putSnowSettings

/**
 * Quick Settings tile: starts and stops the snow without opening the app.
 * Without overlay permission, a tap opens the permission guide instead.
 * Pro gating is enforced by SnowService, so the tile cannot bypass it.
 */
class SnowTileService : TileService() {

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLanguages.wrap(newBase))
    }

    override fun onStartListening() {
        super.onStartListening()
        refreshTile()
    }

    override fun onClick() {
        super.onClick()
        if (!Settings.canDrawOverlays(this)) {
            openPermissionGuide()
            return
        }

        val analytics = AnalyticsTracker(this)
        if (SnowService.isRunning) {
            stopSnow()
            analytics.tileToggled("stop")
        } else {
            startSnow()
            analytics.tileToggled("start")
        }
        refreshTile()
    }

    private fun startSnow() {
        val intent = Intent(this, SnowService::class.java).apply {
            action = SnowService.ACTION_START
            putSnowSettings(SnowPreferences(this@SnowTileService).load())
        }
        ContextCompat.startForegroundService(this, intent)
    }

    private fun stopSnow() {
        val intent = Intent(this, SnowService::class.java).apply {
            action = SnowService.ACTION_STOP
        }
        startService(intent)
    }

    // The Intent overload is only called below API 34; the PendingIntent overload covers 34+.
    @SuppressLint("StartActivityAndCollapseDeprecated")
    private fun openPermissionGuide() {
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            putExtra(EXTRA_SHOW_GUIDE, true)
        }
        // Android 14 (API 34) and later require a PendingIntent for collapsing a tile-started activity.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val pending = PendingIntent.getActivity(
                this, 0, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            startActivityAndCollapse(pending)
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(intent)
        }
    }

    private fun refreshTile() {
        val tile = qsTile ?: return
        tile.state = if (SnowService.isRunning) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.updateTile()
    }
}
