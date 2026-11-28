package com.zakir786lrk.tilebox

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.DeveloperBoard
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SettingsBackupRestore
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import com.zakir786lrk.tilebox.data.PowerMenuAction
import com.zakir786lrk.tilebox.data.PowerMenuBackend
import com.zakir786lrk.tilebox.data.PreferencesManager
import com.zakir786lrk.tilebox.services.PowerMenuTileService
import com.zakir786lrk.tilebox.ui.theme.TileBoxTheme
import com.zakir786lrk.tilebox.utils.PowerActionResult
import com.zakir786lrk.tilebox.utils.PowerActionsExecutor
import kotlinx.coroutines.launch

class PowerMenuActivity : ComponentActivity() {

    private lateinit var prefsManager: PreferencesManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setShowWhenLocked(true)

        prefsManager = PreferencesManager.getInstance(applicationContext)
        val enabledActionIds = prefsManager.getPowerMenuEnabledActionIdsBlocking()
        val actions = PowerMenuAction.entries.filter { enabledActionIds.contains(it.id) }
        val preferredBackend = prefsManager.getPowerMenuBackendBlocking()
        val confirmDestructive = prefsManager.isPowerMenuConfirmDestructiveEnabled()

        setContent {
            TileBoxTheme {
                var pendingConfirmation by remember { mutableStateOf<PowerMenuAction?>(null) }
                var isExecuting by remember { mutableStateOf(false) }

                PowerMenuDialog(
                    actions = actions,
                    preferredBackend = preferredBackend,
                    isExecuting = isExecuting,
                    onDismiss = { finish() },
                    onOpenSettings = { openPowerMenuSettings() },
                    onActionClick = { action ->
                        if (confirmDestructive && action.isDestructive) {
                            pendingConfirmation = action
                        } else {
                            isExecuting = true
                            dispatchPowerAction(action, preferredBackend) {
                                isExecuting = false
                            }
                        }
                    }
                )

                val confirmAction = pendingConfirmation
                if (confirmAction != null) {
                    AlertDialog(
                        onDismissRequest = { pendingConfirmation = null },
                        containerColor = MaterialTheme.colorScheme.surface,
                        title = {
                            Text(
                                text = stringResource(
                                    R.string.power_menu_confirm_title,
                                    powerActionLabel(confirmAction)
                                )
                            )
                        },
                        text = {
                            Text(text = stringResource(R.string.power_menu_confirm_message))
                        },
                        confirmButton = {
                            TextButton(
                                onClick = {
                                    pendingConfirmation = null
                                    isExecuting = true
                                    dispatchPowerAction(confirmAction, preferredBackend) {
                                        isExecuting = false
                                    }
                                }
                            ) {
                                Text(
                                    text = powerActionLabel(confirmAction),
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { pendingConfirmation = null }) {
                                Text(stringResource(R.string.dialog_cancel))
                            }
                        }
                    )
                }
            }
        }
    }

    private fun dispatchPowerAction(
        action: PowerMenuAction,
        preferredBackend: PowerMenuBackend,
        onComplete: () -> Unit
    ) {
        lifecycleScope.launch {
            if (action == PowerMenuAction.SCREENSHOT || action == PowerMenuAction.SYSTEM_POWER_DIALOG) {
                finish()
            }
            val result = PowerActionsExecutor.execute(this@PowerMenuActivity, action, preferredBackend)
            onComplete()
            when (result) {
                PowerActionResult.Success -> {
                    if (!isFinishing) finish()
                }
                is PowerActionResult.BackendUnavailable -> {
                    val isAccessibilityOnly =
                        result.action == PowerMenuAction.SYSTEM_POWER_DIALOG
                    val messageRes = if (isAccessibilityOnly) {
                        R.string.power_menu_accessibility_required_toast
                    } else {
                        R.string.power_menu_privilege_required_toast
                    }
                    Toast.makeText(applicationContext, messageRes, Toast.LENGTH_LONG).show()
                    if (isAccessibilityOnly) {
                        runCatching {
                            startActivity(
                                Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        }
                    }
                }
                is PowerActionResult.Failed -> {
                    val detail = result.detail
                    val msg = if (detail.isNullOrBlank()) {
                        getString(R.string.power_menu_action_failed)
                    } else {
                        getString(R.string.power_menu_action_failed_detail, detail)
                    }
                    Toast.makeText(applicationContext, msg, Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun openPowerMenuSettings() {
        startActivity(
            Intent(this, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                putExtra(Intent.EXTRA_COMPONENT_NAME, PowerMenuTileService::class.java.name)
            }
        )
        finish()
    }

    @Composable
    private fun PowerMenuDialog(
        actions: List<PowerMenuAction>,
        preferredBackend: PowerMenuBackend,
        isExecuting: Boolean,
        onDismiss: () -> Unit,
        onOpenSettings: () -> Unit,
        onActionClick: (PowerMenuAction) -> Unit
    ) {
        val activeBackend = remember(preferredBackend) {
            PowerActionsExecutor.resolveEffectiveBackend(this, preferredBackend)
        }

        AlertDialog(
            onDismissRequest = onDismiss,
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurface,
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.tile_label_power_menu),
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = when (activeBackend) {
                                PowerMenuBackend.ROOT -> stringResource(R.string.power_menu_backend_root)
                                PowerMenuBackend.SHIZUKU -> stringResource(R.string.power_menu_backend_shizuku)
                                PowerMenuBackend.ACCESSIBILITY -> stringResource(R.string.power_menu_backend_accessibility)
                                PowerMenuBackend.AUTO, null -> stringResource(R.string.power_menu_backend_none)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(
                            imageVector = Icons.Filled.Settings,
                            contentDescription = stringResource(R.string.menu_settings)
                        )
                    }
                }
            },
            text = {
                if (actions.isEmpty()) {
                    Text(stringResource(R.string.power_menu_no_actions_enabled))
                } else {
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 420.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(actions, key = { it.id }) { action ->
                            val enabled = !isExecuting && PowerActionsExecutor.canExecuteAction(
                                context = this@PowerMenuActivity,
                                action = action,
                                preferred = preferredBackend
                            )
                            FilledTonalButton(
                                onClick = { onActionClick(action) },
                                enabled = enabled,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Icon(
                                        imageVector = powerActionIcon(action),
                                        contentDescription = null,
                                        modifier = Modifier.size(22.dp),
                                        tint = if (action.isDestructive && enabled) {
                                            MaterialTheme.colorScheme.error
                                        } else {
                                            MaterialTheme.colorScheme.primary
                                        }
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = powerActionLabel(action),
                                            style = MaterialTheme.typography.bodyLarge
                                        )
                                        Text(
                                            text = powerActionSubtitle(action),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.dialog_close))
                }
            }
        )
    }
}

@Composable
internal fun powerActionLabel(action: PowerMenuAction): String = when (action) {
    PowerMenuAction.POWER_OFF -> stringResource(R.string.power_action_power_off)
    PowerMenuAction.REBOOT -> stringResource(R.string.power_action_reboot)
    PowerMenuAction.REBOOT_RECOVERY -> stringResource(R.string.power_action_recovery)
    PowerMenuAction.REBOOT_BOOTLOADER -> stringResource(R.string.power_action_bootloader)
    PowerMenuAction.RESTART_SYSTEMUI -> stringResource(R.string.power_action_restart_systemui)
    PowerMenuAction.SAFE_MODE -> stringResource(R.string.power_action_safe_mode)
    PowerMenuAction.LOCK_SCREEN -> stringResource(R.string.power_action_lock_screen)
    PowerMenuAction.SCREENSHOT -> stringResource(R.string.power_action_screenshot)
    PowerMenuAction.SYSTEM_POWER_DIALOG -> stringResource(R.string.power_action_system_dialog)
}

@Composable
internal fun powerActionSubtitle(action: PowerMenuAction): String = when (action) {
    PowerMenuAction.POWER_OFF -> stringResource(R.string.power_action_desc_root_shizuku)
    PowerMenuAction.REBOOT -> stringResource(R.string.power_action_desc_root_shizuku)
    PowerMenuAction.REBOOT_RECOVERY -> stringResource(R.string.power_action_desc_root_shizuku)
    PowerMenuAction.REBOOT_BOOTLOADER -> stringResource(R.string.power_action_desc_root_shizuku)
    PowerMenuAction.RESTART_SYSTEMUI -> stringResource(R.string.power_action_desc_root_shizuku)
    PowerMenuAction.SAFE_MODE -> stringResource(R.string.power_action_desc_root_shizuku)
    PowerMenuAction.LOCK_SCREEN -> stringResource(R.string.power_action_desc_accessibility_or_shell)
    PowerMenuAction.SCREENSHOT -> stringResource(R.string.power_action_desc_accessibility_or_shell)
    PowerMenuAction.SYSTEM_POWER_DIALOG -> stringResource(R.string.power_action_desc_accessibility_only)
}

internal fun powerActionIcon(action: PowerMenuAction): ImageVector = when (action) {
    PowerMenuAction.POWER_OFF -> Icons.Filled.PowerSettingsNew
    PowerMenuAction.REBOOT -> Icons.Filled.RestartAlt
    PowerMenuAction.REBOOT_RECOVERY -> Icons.Filled.SettingsBackupRestore
    PowerMenuAction.REBOOT_BOOTLOADER -> Icons.Filled.DeveloperBoard
    PowerMenuAction.RESTART_SYSTEMUI -> Icons.Filled.Refresh
    PowerMenuAction.SAFE_MODE -> Icons.Filled.Shield
    PowerMenuAction.LOCK_SCREEN -> Icons.Filled.Lock
    PowerMenuAction.SCREENSHOT -> Icons.Filled.CameraAlt
    PowerMenuAction.SYSTEM_POWER_DIALOG -> Icons.Filled.Build
}
