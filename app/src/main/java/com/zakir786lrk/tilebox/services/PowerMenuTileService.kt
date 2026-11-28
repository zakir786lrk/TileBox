package com.zakir786lrk.tilebox.services

import android.app.PendingIntent
import android.content.Intent
import android.graphics.drawable.Icon
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.zakir786lrk.tilebox.PowerMenuActivity
import com.zakir786lrk.tilebox.R
import com.zakir786lrk.tilebox.data.PowerMenuBackend
import com.zakir786lrk.tilebox.data.PreferencesManager
import com.zakir786lrk.tilebox.utils.PowerActionsExecutor

/**
 * Quick Settings tile that opens TileBox's custom Advanced Power Menu dialog.
 */
class PowerMenuTileService : TileService() {

    private lateinit var prefsManager: PreferencesManager

    override fun onCreate() {
        super.onCreate()
        prefsManager = PreferencesManager.getInstance(applicationContext)
    }

    override fun onStartListening() {
        super.onStartListening()
        updateTile()
    }

    override fun onClick() {
        super.onClick()
        if (prefsManager.isPowerMenuRequireUnlockEnabled() && isLocked) {
            unlockAndRun { launchPowerMenu() }
            return
        }
        launchPowerMenu()
    }

    private fun launchPowerMenu() {
        val intent = Intent(this, PowerMenuActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val pendingIntent = PendingIntent.getActivity(
                this,
                REQ_OPEN_POWER_MENU,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            startActivityAndCollapse(pendingIntent)
        } else {
            @Suppress("DEPRECATION", "StartActivityAndCollapseDeprecated")
            startActivityAndCollapse(intent)
        }
    }

    private fun updateTile() {
        val tile = qsTile ?: return
        val preferred = prefsManager.getPowerMenuBackendBlocking()
        val resolved = PowerActionsExecutor.resolveEffectiveBackend(this, preferred)

        tile.state = Tile.STATE_INACTIVE
        tile.label = getString(R.string.tile_label_power_menu)
        tile.icon = Icon.createWithResource(this, R.drawable.ic_power_menu)
        tile.subtitle = when (resolved) {
            PowerMenuBackend.ROOT -> getString(R.string.power_menu_tile_subtitle_root)
            PowerMenuBackend.SHIZUKU -> getString(R.string.power_menu_tile_subtitle_shizuku)
            PowerMenuBackend.ACCESSIBILITY -> getString(R.string.power_menu_tile_subtitle_accessibility)
            PowerMenuBackend.AUTO, null -> getString(R.string.power_menu_tile_subtitle_setup)
        }
        tile.updateTile()
    }

    companion object {
        private const val REQ_OPEN_POWER_MENU = 4001
    }
}
