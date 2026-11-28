package com.zakir786lrk.tilebox.services

import android.graphics.drawable.Icon
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import android.widget.Toast
import com.zakir786lrk.tilebox.R
import com.zakir786lrk.tilebox.data.CaffeinePresetEntry
import com.zakir786lrk.tilebox.data.PreferencesManager
import com.zakir786lrk.tilebox.utils.CaffeineController

/**
 * Multi-toggle Quick Settings tile for Caffeine mode.
 * Cycles through user-selected durations (default: Off -> 1m -> 5m -> 10m -> 30m -> Infinite -> Off).
 */
class CaffeineTileService : TileService() {

    private lateinit var prefsManager: PreferencesManager
    private val handler = Handler(Looper.getMainLooper())
    private var isListening = false

    private val refreshTicker = object : Runnable {
        override fun run() {
            if (!isListening) return
            updateTile()
            val runtime = prefsManager.getCaffeineRuntimeStateBlocking()
            if (runtime.isActive && runtime.durationMinutes > 0) {
                handler.postDelayed(this, 1000L)
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        prefsManager = PreferencesManager.getInstance(applicationContext)
    }

    override fun onStartListening() {
        super.onStartListening()
        isListening = true
        updateTile()
        val runtime = prefsManager.getCaffeineRuntimeStateBlocking()
        if (runtime.isActive && runtime.durationMinutes > 0) {
            handler.removeCallbacks(refreshTicker)
            handler.postDelayed(refreshTicker, 1000L)
        }
    }

    override fun onStopListening() {
        isListening = false
        handler.removeCallbacks(refreshTicker)
        super.onStopListening()
    }

    override fun onClick() {
        super.onClick()
        if (prefsManager.isCaffeineRequireUnlockEnabled() && isLocked) {
            unlockAndRun { performCaffeineCycle() }
            return
        }
        performCaffeineCycle()
    }

    private fun performCaffeineCycle() {
        val cycle = prefsManager.getCaffeineCycleDurationsBlocking()
        if (cycle.isEmpty()) {
            Toast.makeText(this, R.string.toast_no_states_enabled_caffeine, Toast.LENGTH_SHORT).show()
            updateTile()
            return
        }

        val current = prefsManager.getCaffeineRuntimeStateBlocking()
        val nextDuration = CaffeineCyclePolicy.nextDuration(
            isActive = current.isActive,
            currentDurationMinutes = current.durationMinutes,
            cycle = cycle
        ) ?: return

        CaffeineController.applyDuration(applicationContext, nextDuration)

        handler.removeCallbacks(refreshTicker)
        if (nextDuration > 0 && isListening) {
            handler.postDelayed(refreshTicker, 1000L)
        }
        updateTile()
    }

    private fun updateTile() {
        val tile = qsTile ?: return
        val runtime = prefsManager.getCaffeineRuntimeStateBlocking()

        if (!runtime.isActive) {
            tile.state = Tile.STATE_INACTIVE
            tile.label = getString(R.string.tile_label_caffeine)
            tile.subtitle = getString(R.string.off_state)
            tile.icon = Icon.createWithResource(this, R.drawable.ic_caffeine_off)
            tile.updateTile()
            return
        }

        tile.state = Tile.STATE_ACTIVE
        tile.label = getString(R.string.tile_label_caffeine)
        tile.icon = Icon.createWithResource(this, R.drawable.ic_caffeine_on)

        tile.subtitle = when {
            runtime.durationMinutes == CaffeinePresetEntry.INFINITE_DURATION ->
                getString(R.string.caffeine_infinite_label)

            runtime.endTimeElapsedMs > 0L -> {
                val remaining = runtime.endTimeElapsedMs - SystemClock.elapsedRealtime()
                if (remaining > 0L) {
                    CaffeineController.formatRemainingTime(remaining)
                } else {
                    CaffeineController.formatDurationLabel(runtime.durationMinutes)
                }
            }

            else -> CaffeineController.formatDurationLabel(runtime.durationMinutes)
        }
        tile.updateTile()
    }

    override fun onDestroy() {
        isListening = false
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }
}
