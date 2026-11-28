package com.zakir786lrk.tilebox.utils

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.provider.Settings
import android.service.quicksettings.TileService
import android.util.Log
import androidx.core.content.ContextCompat
import com.zakir786lrk.tilebox.data.CaffeinePresetEntry
import com.zakir786lrk.tilebox.data.PreferencesManager
import com.zakir786lrk.tilebox.services.CaffeineService
import com.zakir786lrk.tilebox.services.CaffeineTileService

object CaffeineController {
    private const val TAG = "CaffeineController"

    fun applyDuration(context: Context, durationMinutes: Int) {
        val appContext = context.applicationContext
        val prefs = PreferencesManager.getInstance(appContext)

        if (durationMinutes == CaffeinePresetEntry.OFF_DURATION) {
            prefs.setCaffeineRuntimeState(
                isActive = false,
                durationMinutes = CaffeinePresetEntry.OFF_DURATION,
                endTimeElapsedMs = 0L
            )
            if (CaffeineService.isRunning) {
                val stopIntent = Intent(appContext, CaffeineService::class.java).apply {
                    action = Constants.ACTION_CAFFEINE_STOP
                }
                runCatching { appContext.startService(stopIntent) }
                    .onFailure { Log.w(TAG, "Failed to send stop action to CaffeineService", it) }
            } else {
                restoreSavedScreenTimeoutIfNeeded(appContext, prefs)
            }
            requestTileUpdate(appContext)
            return
        }

        val endTime = if (durationMinutes > 0) {
            SystemClock.elapsedRealtime() + durationMinutes * 60_000L
        } else {
            0L
        }
        prefs.setCaffeineRuntimeState(
            isActive = true,
            durationMinutes = durationMinutes,
            endTimeElapsedMs = endTime
        )

        val startIntent = Intent(appContext, CaffeineService::class.java).apply {
            action = Constants.ACTION_CAFFEINE_START
            putExtra(Constants.EXTRA_CAFFEINE_DURATION_MINUTES, durationMinutes)
        }
        ContextCompat.startForegroundService(appContext, startIntent)
        requestTileUpdate(appContext)
    }

    fun extendSession(context: Context) {
        val appContext = context.applicationContext
        if (!CaffeineService.isRunning) return
        val extendIntent = Intent(appContext, CaffeineService::class.java).apply {
            action = Constants.ACTION_CAFFEINE_EXTEND
        }
        runCatching { appContext.startService(extendIntent) }
            .onFailure { Log.w(TAG, "Failed to extend Caffeine session", it) }
    }

    fun cleanupStaleState(context: Context) {
        val appContext = context.applicationContext
        val prefs = PreferencesManager.getInstance(appContext)
        restoreSavedScreenTimeoutIfNeeded(appContext, prefs)
        if (prefs.getCaffeineRuntimeStateBlocking().isActive) {
            prefs.setCaffeineRuntimeState(
                isActive = false,
                durationMinutes = CaffeinePresetEntry.OFF_DURATION,
                endTimeElapsedMs = 0L
            )
        }
        requestTileUpdate(appContext)
    }

    fun restoreSavedScreenTimeoutIfNeeded(context: Context, prefs: PreferencesManager) {
        val savedTimeout = prefs.getCaffeineSavedOriginalTimeout() ?: return
        if (Settings.System.canWrite(context)) {
            runCatching {
                Settings.System.putInt(
                    context.contentResolver,
                    Settings.System.SCREEN_OFF_TIMEOUT,
                    savedTimeout
                )
            }.onFailure { Log.w(TAG, "Unable to restore original screen timeout", it) }
        }
        prefs.setCaffeineSavedOriginalTimeout(null)
    }

    fun requestTileUpdate(context: Context) {
        runCatching {
            TileService.requestListeningState(
                context.applicationContext,
                ComponentName(context.applicationContext, CaffeineTileService::class.java)
            )
        }
    }

    fun formatDurationLabel(durationMinutes: Int): String = when {
        durationMinutes == CaffeinePresetEntry.OFF_DURATION -> "Off"
        durationMinutes == CaffeinePresetEntry.INFINITE_DURATION -> "Infinite"
        durationMinutes >= 60 && durationMinutes % 60 == 0 -> "${durationMinutes / 60}h"
        else -> "${durationMinutes}m"
    }

    fun formatRemainingTime(remainingMs: Long): String {
        val totalSeconds = (remainingMs.coerceAtLeast(0L) + 999L) / 1000L
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return if (hours > 0) {
            String.format("%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format("%02d:%02d", minutes, seconds)
        }
    }
}
