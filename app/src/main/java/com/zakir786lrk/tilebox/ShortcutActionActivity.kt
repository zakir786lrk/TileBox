package com.zakir786lrk.tilebox

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import com.zakir786lrk.tilebox.data.CaffeinePresetEntry
import com.zakir786lrk.tilebox.data.PowerMenuAction
import com.zakir786lrk.tilebox.data.PreferencesManager
import com.zakir786lrk.tilebox.utils.CaffeineController
import com.zakir786lrk.tilebox.utils.Constants.ADB_ENABLED
import com.zakir786lrk.tilebox.utils.Constants.ACTION_CAFFEINE_10M
import com.zakir786lrk.tilebox.utils.Constants.ACTION_CAFFEINE_30M
import com.zakir786lrk.tilebox.utils.Constants.ACTION_CAFFEINE_5M
import com.zakir786lrk.tilebox.utils.Constants.ACTION_CAFFEINE_INFINITE
import com.zakir786lrk.tilebox.utils.Constants.ACTION_CAFFEINE_OFF
import com.zakir786lrk.tilebox.utils.Constants.ACTION_DNS_ADGUARD
import com.zakir786lrk.tilebox.utils.Constants.ACTION_DNS_AUTO
import com.zakir786lrk.tilebox.utils.Constants.ACTION_DNS_CLOUDFLARE
import com.zakir786lrk.tilebox.utils.Constants.ACTION_DNS_CUSTOM
import com.zakir786lrk.tilebox.utils.Constants.ACTION_DNS_OFF
import com.zakir786lrk.tilebox.utils.Constants.ACTION_DNS_QUAD9
import com.zakir786lrk.tilebox.utils.Constants.ACTION_LOCK_SCREEN
import com.zakir786lrk.tilebox.utils.Constants.ACTION_POWER_MENU
import com.zakir786lrk.tilebox.utils.Constants.ACTION_USB_OFF
import com.zakir786lrk.tilebox.utils.Constants.ACTION_USB_ON
import com.zakir786lrk.tilebox.utils.Constants.DNS_MODE_AUTO
import com.zakir786lrk.tilebox.utils.Constants.DNS_MODE_ON
import com.zakir786lrk.tilebox.utils.Constants.EXTRA_DNS_ENTRY_ID
import com.zakir786lrk.tilebox.utils.Constants.PRIVATE_DNS_MODE
import com.zakir786lrk.tilebox.utils.Constants.PRIVATE_DNS_SPECIFIER
import com.zakir786lrk.tilebox.utils.PermissionUtils
import com.zakir786lrk.tilebox.utils.PowerActionResult
import com.zakir786lrk.tilebox.utils.PowerActionsExecutor
import com.zakir786lrk.tilebox.utils.ShortcutUtils
import com.zakir786lrk.tilebox.utils.VpnDetectionUtils
import kotlinx.coroutines.launch

class ShortcutActionActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val action = intent?.action
        if (action == ACTION_LOCK_SCREEN) {
            handleLockScreenAsync(PreferencesManager.getInstance(this))
            return
        }
        handleAction(action)
        finish()
    }

    private fun handleLockScreenAsync(prefsManager: PreferencesManager) {
        if (!isShortcutAllowed(prefsManager, ShortcutUtils.SHORTCUT_ID_LOCK_SCREEN)) {
            finish()
            return
        }
        lifecycleScope.launch {
            val result = PowerActionsExecutor.execute(
                context = this@ShortcutActionActivity,
                action = PowerMenuAction.LOCK_SCREEN,
                preferred = prefsManager.getPowerMenuBackendBlocking()
            )
            if (result !is PowerActionResult.Success) {
                Toast.makeText(
                    applicationContext,
                    R.string.power_menu_accessibility_or_privilege_toast,
                    Toast.LENGTH_LONG
                ).show()
            }
            finish()
        }
    }

    private fun handleAction(action: String?) {
        if (action == null) return
        val prefsManager = PreferencesManager.getInstance(this)

        when (action) {
            ACTION_CAFFEINE_OFF -> {
                if (!isShortcutAllowed(prefsManager, ShortcutUtils.SHORTCUT_ID_CAFFEINE_OFF)) return
                CaffeineController.applyDuration(this, CaffeinePresetEntry.OFF_DURATION)
                Toast.makeText(this, R.string.caffeine_toast_off, Toast.LENGTH_SHORT).show()
                return
            }

            ACTION_CAFFEINE_5M -> {
                if (!isShortcutAllowed(prefsManager, ShortcutUtils.SHORTCUT_ID_CAFFEINE_5M)) return
                CaffeineController.applyDuration(this, 5)
                Toast.makeText(this, getString(R.string.caffeine_toast_timed, 5), Toast.LENGTH_SHORT).show()
                return
            }

            ACTION_CAFFEINE_10M -> {
                if (!isShortcutAllowed(prefsManager, ShortcutUtils.SHORTCUT_ID_CAFFEINE_10M)) return
                CaffeineController.applyDuration(this, 10)
                Toast.makeText(this, getString(R.string.caffeine_toast_timed, 10), Toast.LENGTH_SHORT).show()
                return
            }

            ACTION_CAFFEINE_30M -> {
                if (!isShortcutAllowed(prefsManager, ShortcutUtils.SHORTCUT_ID_CAFFEINE_30M)) return
                CaffeineController.applyDuration(this, 30)
                Toast.makeText(this, getString(R.string.caffeine_toast_timed, 30), Toast.LENGTH_SHORT).show()
                return
            }

            ACTION_CAFFEINE_INFINITE -> {
                if (!isShortcutAllowed(prefsManager, ShortcutUtils.SHORTCUT_ID_CAFFEINE_INFINITE)) return
                CaffeineController.applyDuration(this, CaffeinePresetEntry.INFINITE_DURATION)
                Toast.makeText(this, R.string.caffeine_toast_infinite, Toast.LENGTH_SHORT).show()
                return
            }

            ACTION_POWER_MENU -> {
                if (!isShortcutAllowed(prefsManager, ShortcutUtils.SHORTCUT_ID_POWER_MENU)) return
                startActivity(Intent(this, PowerMenuActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                })
                return
            }
        }

        if (!PermissionUtils.hasWriteSecureSettingsPermission(this)) {
            Toast.makeText(this, R.string.shortcut_toast_permission_missing, Toast.LENGTH_LONG)
                .show()
            startActivity(Intent(this, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            })
            return
        }

        when (action) {
            ACTION_DNS_OFF -> {
                if (!isShortcutAllowed(prefsManager, ShortcutUtils.SHORTCUT_ID_DNS_OFF)) return
                val message = if (VpnDetectionUtils.setPrivateDnsOff(this)) {
                    R.string.shortcut_toast_dns_off
                } else {
                    R.string.shortcut_toast_action_failed
                }
                Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
            }

            ACTION_DNS_AUTO -> {
                if (!isShortcutAllowed(prefsManager, ShortcutUtils.SHORTCUT_ID_DNS_AUTO)) return
                VpnDetectionUtils.restorePrivateDns(this, DNS_MODE_AUTO)
                Toast.makeText(this, R.string.shortcut_toast_dns_auto, Toast.LENGTH_SHORT).show()
            }

            ACTION_DNS_ADGUARD -> {
                if (!isShortcutAllowed(prefsManager, ShortcutUtils.SHORTCUT_ID_DNS_ADGUARD)) return
                setDnsHostname(
                    hostname = "dns.adguard.com",
                    displayName = getString(R.string.shortcut_dns_adguard_short)
                )
            }

            ACTION_DNS_CLOUDFLARE -> {
                if (!isShortcutAllowed(
                        prefsManager,
                        ShortcutUtils.SHORTCUT_ID_DNS_CLOUDFLARE
                    )
                ) return
                setDnsHostname(
                    hostname = "one.one.one.one",
                    displayName = getString(R.string.shortcut_dns_cloudflare_short)
                )
            }

            ACTION_DNS_QUAD9 -> {
                if (!isShortcutAllowed(prefsManager, ShortcutUtils.SHORTCUT_ID_DNS_QUAD9)) return
                setDnsHostname(
                    hostname = "dns.quad9.net",
                    displayName = getString(R.string.shortcut_dns_quad9_short)
                )
            }

            ACTION_DNS_CUSTOM -> {
                val entry = prefsManager.resolveCustomDnsShortcutEntry(
                    intent?.getStringExtra(EXTRA_DNS_ENTRY_ID)
                )
                if (entry == null) {
                    Toast.makeText(
                        this,
                        R.string.shortcut_toast_action_unavailable,
                        Toast.LENGTH_LONG
                    )
                        .show()
                    return
                }
                setDnsHostname(entry.hostname, entry.name)
            }

            ACTION_USB_ON -> {
                if (!isShortcutAllowed(prefsManager, ShortcutUtils.SHORTCUT_ID_USB_ON)) return
                handleUsbDebuggingAction(enable = true)
            }

            ACTION_USB_OFF -> {
                if (!isShortcutAllowed(prefsManager, ShortcutUtils.SHORTCUT_ID_USB_OFF)) return
                handleUsbDebuggingAction(enable = false)
            }
        }
    }

    private fun isShortcutAllowed(
        prefsManager: PreferencesManager,
        shortcutId: String
    ): Boolean {
        if (prefsManager.canExecuteShortcutId(shortcutId)) {
            return true
        }

        Toast.makeText(this, R.string.shortcut_toast_action_disabled, Toast.LENGTH_LONG).show()
        return false
    }

    private fun setDnsHostname(hostname: String, displayName: String) {
        Settings.Global.putString(contentResolver, PRIVATE_DNS_MODE, DNS_MODE_ON)
        Settings.Global.putString(contentResolver, PRIVATE_DNS_SPECIFIER, hostname)
        Toast.makeText(
            this,
            getString(R.string.shortcut_toast_dns_hostname, displayName),
            Toast.LENGTH_SHORT
        ).show()
    }

    private fun handleUsbDebuggingAction(enable: Boolean) {
        if (!PermissionUtils.isDeveloperOptionsEnabled(this)) {
            Toast.makeText(
                this,
                R.string.toast_developer_options_disabled,
                Toast.LENGTH_LONG
            ).show()
            return
        }
        Settings.Global.putInt(contentResolver, ADB_ENABLED, if (enable) 1 else 0)
        Toast.makeText(
            this,
            if (enable) R.string.shortcut_toast_usb_on else R.string.shortcut_toast_usb_off,
            Toast.LENGTH_SHORT
        ).show()
    }
}
