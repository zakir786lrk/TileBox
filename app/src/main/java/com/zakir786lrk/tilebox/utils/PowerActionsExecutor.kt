package com.zakir786lrk.tilebox.utils

import android.content.Context
import android.content.pm.PackageManager
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.zakir786lrk.tilebox.data.PowerMenuAction
import com.zakir786lrk.tilebox.data.PowerMenuBackend
import com.zakir786lrk.tilebox.services.TileBoxAccessibilityService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import rikka.shizuku.Shizuku

sealed interface PowerActionResult {
    data object Success : PowerActionResult
    data class BackendUnavailable(val action: PowerMenuAction) : PowerActionResult
    data class Failed(val detail: String?) : PowerActionResult
}

object PowerActionsExecutor {
    private const val TAG = "PowerActionsExecutor"

    fun isShizukuReady(context: Context): Boolean =
        PermissionUtils.isShizukuAvailableAndReady() &&
            PermissionUtils.checkShizukuPermission(context) == PackageManager.PERMISSION_GRANTED

    fun isAccessibilityActive(context: Context): Boolean =
        TileBoxAccessibilityService.instance != null ||
            TileBoxAccessibilityService.isEnabled(context)

    fun resolveEffectiveBackend(
        context: Context,
        preferred: PowerMenuBackend,
        isRooted: Boolean = PermissionUtils.isDeviceRooted()
    ): PowerMenuBackend? = when (preferred) {
        PowerMenuBackend.ROOT -> if (isRooted) PowerMenuBackend.ROOT else null
        PowerMenuBackend.SHIZUKU -> if (isShizukuReady(context)) PowerMenuBackend.SHIZUKU else null
        PowerMenuBackend.ACCESSIBILITY ->
            if (isAccessibilityActive(context)) PowerMenuBackend.ACCESSIBILITY else null
        PowerMenuBackend.AUTO -> when {
            isRooted -> PowerMenuBackend.ROOT
            isShizukuReady(context) -> PowerMenuBackend.SHIZUKU
            isAccessibilityActive(context) -> PowerMenuBackend.ACCESSIBILITY
            else -> null
        }
    }

    fun canExecuteAction(
        context: Context,
        action: PowerMenuAction,
        preferred: PowerMenuBackend,
        isRooted: Boolean = PermissionUtils.isDeviceRooted()
    ): Boolean {
        val shizukuReady = isShizukuReady(context)
        val accessibilityReady = TileBoxAccessibilityService.instance != null
        return when (preferred) {
            PowerMenuBackend.ROOT -> isRooted && !action.onlyAccessibility()
            PowerMenuBackend.SHIZUKU -> shizukuReady && !action.onlyAccessibility()
            PowerMenuBackend.ACCESSIBILITY -> accessibilityReady && action.supportsAccessibility
            PowerMenuBackend.AUTO -> {
                if (action == PowerMenuAction.SYSTEM_POWER_DIALOG) {
                    accessibilityReady
                } else if (action.supportsAccessibility && accessibilityReady) {
                    true
                } else {
                    isRooted || shizukuReady
                }
            }
        }
    }

    private fun PowerMenuAction.onlyAccessibility(): Boolean =
        this == PowerMenuAction.SYSTEM_POWER_DIALOG

    suspend fun execute(
        context: Context,
        action: PowerMenuAction,
        preferred: PowerMenuBackend
    ): PowerActionResult {
        val accessibilityService = TileBoxAccessibilityService.instance
        if (action == PowerMenuAction.SYSTEM_POWER_DIALOG) {
            return if (accessibilityService != null && accessibilityService.performPowerDialog()) {
                PowerActionResult.Success
            } else {
                PowerActionResult.BackendUnavailable(action)
            }
        }

        if (action.supportsAccessibility &&
            (preferred == PowerMenuBackend.ACCESSIBILITY ||
                (preferred == PowerMenuBackend.AUTO && accessibilityService != null))
        ) {
            if (accessibilityService == null) {
                return PowerActionResult.BackendUnavailable(action)
            }
            val dispatched = when (action) {
                PowerMenuAction.LOCK_SCREEN -> accessibilityService.performLockScreen()
                PowerMenuAction.SCREENSHOT -> {
                    // Delay briefly so the Power Menu dialog finishes closing before capture.
                    Handler(Looper.getMainLooper()).postDelayed({
                        TileBoxAccessibilityService.instance?.performScreenshot()
                    }, 220L)
                    true
                }
                PowerMenuAction.SYSTEM_POWER_DIALOG -> accessibilityService.performPowerDialog()
                else -> false
            }
            return if (dispatched) PowerActionResult.Success else PowerActionResult.Failed(null)
        }

        val command = shellCommandFor(action) ?: return PowerActionResult.BackendUnavailable(action)

        return withContext(Dispatchers.IO) {
            val useRoot = when (preferred) {
                PowerMenuBackend.ROOT -> true
                PowerMenuBackend.SHIZUKU -> false
                PowerMenuBackend.ACCESSIBILITY -> return@withContext PowerActionResult.BackendUnavailable(action)
                PowerMenuBackend.AUTO -> PermissionUtils.isDeviceRooted()
            }

            if (useRoot) {
                if (!PermissionUtils.isDeviceRooted()) {
                    return@withContext PowerActionResult.BackendUnavailable(action)
                }
                executeRootCommand(command)
            } else {
                if (!isShizukuReady(context)) {
                    return@withContext PowerActionResult.BackendUnavailable(action)
                }
                executeShizukuCommand(command)
            }
        }
    }

    private fun shellCommandFor(action: PowerMenuAction): String? = when (action) {
        PowerMenuAction.POWER_OFF -> "svc power shutdown || reboot -p"
        PowerMenuAction.REBOOT -> "svc power reboot || reboot"
        PowerMenuAction.REBOOT_RECOVERY -> "svc power reboot recovery || reboot recovery"
        PowerMenuAction.REBOOT_BOOTLOADER -> "svc power reboot bootloader || reboot bootloader"
        PowerMenuAction.RESTART_SYSTEMUI -> "pkill -f com.android.systemui || killall com.android.systemui"
        PowerMenuAction.SAFE_MODE -> "setprop persist.sys.safemode 1 && (svc power reboot || reboot)"
        PowerMenuAction.LOCK_SCREEN -> "input keyevent 26"
        PowerMenuAction.SCREENSHOT -> "sleep 0.25 && input keyevent 120"
        PowerMenuAction.SYSTEM_POWER_DIALOG -> null
    }

    private suspend fun executeRootCommand(command: String): PowerActionResult = coroutineScope {
        var process: Process? = null
        try {
            process = Runtime.getRuntime().exec(arrayOf("su", "-c", command))
            val errDeferred = async { process.errorStream.bufferedReader().use { it.readText() } }
            process.inputStream.bufferedReader().use { it.readText() }
            val exitCode = process.waitFor()
            if (exitCode == 0) {
                PowerActionResult.Success
            } else {
                val err = errDeferred.await().trim().ifEmpty { "Exit code $exitCode" }
                Log.w(TAG, "Root command failed ($command): $err")
                PowerActionResult.Failed(err)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Root command error", e)
            PowerActionResult.Failed(e.message)
        } finally {
            process?.destroy()
        }
    }

    private suspend fun executeShizukuCommand(command: String): PowerActionResult = coroutineScope {
        try {
            val process = Shizuku.newProcess(arrayOf("sh", "-c", command), null, null)
            val errDeferred = async { process.errorStream.bufferedReader().use { it.readText() } }
            process.inputStream.bufferedReader().use { it.readText() }
            val exitCode = process.waitFor()
            if (exitCode == 0) {
                PowerActionResult.Success
            } else {
                val err = errDeferred.await().trim().ifEmpty { "Exit code $exitCode" }
                Log.w(TAG, "Shizuku command failed ($command): $err")
                PowerActionResult.Failed(err)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Shizuku command error", e)
            PowerActionResult.Failed(e.message)
        }
    }
}
