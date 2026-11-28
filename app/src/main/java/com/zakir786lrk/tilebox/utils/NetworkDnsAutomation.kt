package com.zakir786lrk.tilebox.utils

import android.content.Context
import android.util.Log
import com.zakir786lrk.tilebox.data.DetectedNetworkState
import com.zakir786lrk.tilebox.data.PreferencesManager
import com.zakir786lrk.tilebox.data.PrivateDnsTarget
import com.zakir786lrk.tilebox.data.WifiNetworkIdentity
import com.zakir786lrk.tilebox.utils.Constants.NETWORK_TYPE_MOBILE
import com.zakir786lrk.tilebox.utils.Constants.NETWORK_TYPE_WIFI

object NetworkDnsAutomation {
    private const val TAG = "NetworkDnsAutomation"

    fun resolveTarget(
        preferencesManager: PreferencesManager,
        networkState: DetectedNetworkState
    ): PrivateDnsTarget? {
        return when (networkState.networkType) {
            NETWORK_TYPE_WIFI -> WifiNetworkRuleUtils.resolveDnsTarget(
                rulesEnabled = preferencesManager.areWifiNetworkRulesEnabled(),
                rules = preferencesManager.getWifiNetworkRules(),
                currentNetwork = WifiNetworkIdentity(
                    ssid = networkState.wifiSsid,
                    bssid = networkState.wifiBssid
                ),
                defaultTarget = PrivateDnsTarget(
                    mode = preferencesManager.getDnsStateOnWifi(),
                    hostname = preferencesManager.getDnsHostnameOnWifi()
                )
            )

            NETWORK_TYPE_MOBILE -> PrivateDnsTarget(
                mode = preferencesManager.getDnsStateOnMobile(),
                hostname = preferencesManager.getDnsHostnameOnMobile()
            )

            else -> null
        }
    }

    fun apply(
        context: Context,
        preferencesManager: PreferencesManager,
        networkState: DetectedNetworkState
    ): Boolean {
        val target = resolveTarget(preferencesManager, networkState) ?: run {
            Log.d(TAG, "No safe DNS target for the current network; DNS settings unchanged")
            return false
        }
        return NetworkTypeDetectionUtils.setPrivateDnsForNetworkType(
            context = context,
            networkType = networkState.networkType,
            dnsMode = target.mode,
            dnsHostname = target.hostname
        )
    }
}
