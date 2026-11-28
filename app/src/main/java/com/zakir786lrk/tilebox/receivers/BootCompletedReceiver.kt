package com.zakir786lrk.tilebox.receivers

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.zakir786lrk.tilebox.data.PreferencesManager
import com.zakir786lrk.tilebox.services.NetworkMonitoringService
import com.zakir786lrk.tilebox.services.VpnMonitoringService
import com.zakir786lrk.tilebox.utils.CaffeineController
import com.zakir786lrk.tilebox.utils.Constants.BACKGROUND_DETECTION

class BootCompletedReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_MY_PACKAGE_REPLACED) {
            return
        }

        CaffeineController.cleanupStaleState(context)

        if (action != Intent.ACTION_BOOT_COMPLETED) return

        val preferences = PreferencesManager.getInstance(context)

        if (
            preferences.isVpnDetectionEnabled() &&
            preferences.getVpnDetectionMode() == BACKGROUND_DETECTION
        ) {
            VpnMonitoringService.startService(context)
        }

        if (
            preferences.isNetworkTypeDetectionEnabled() &&
            preferences.getNetworkTypeDetectionMode() == BACKGROUND_DETECTION
        ) {
            NetworkMonitoringService.startService(context)
        }
    }
}
