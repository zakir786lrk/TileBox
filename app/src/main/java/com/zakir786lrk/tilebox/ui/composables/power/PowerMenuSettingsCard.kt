package com.zakir786lrk.tilebox.ui.composables.power

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.zakir786lrk.tilebox.PowerMenuActivity
import com.zakir786lrk.tilebox.R
import com.zakir786lrk.tilebox.data.PowerMenuAction
import com.zakir786lrk.tilebox.data.PowerMenuBackend
import com.zakir786lrk.tilebox.powerActionLabel
import com.zakir786lrk.tilebox.powerActionSubtitle
import com.zakir786lrk.tilebox.ui.composables.shared.CheckboxItem
import com.zakir786lrk.tilebox.viewmodel.MainViewModel

@Composable
fun PowerMenuSettingsCard(
    viewModel: MainViewModel,
    onOpenPermissionDialog: () -> Unit
) {
    val context = LocalContext.current
    val enabledActionIds by viewModel.powerMenuEnabledActionIds.collectAsState()
    val preferredBackend by viewModel.powerMenuBackend.collectAsState()
    val confirmDestructive by viewModel.powerMenuConfirmDestructive.collectAsState()
    val requireUnlock by viewModel.powerMenuRequireUnlock.collectAsState()

    val isDeviceRooted by viewModel.isDeviceRooted.collectAsState()
    val isShizukuAvailable by viewModel.isShizukuAvailable.collectAsState()
    val appHasShizukuPermission by viewModel.appHasShizukuPermission.collectAsState()
    val isAccessibilityEnabled by viewModel.isAccessibilityServiceEnabled.collectAsState()

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.cardColors(contentColor = MaterialTheme.colorScheme.onSurface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(R.string.setting_title_power_menu),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = stringResource(R.string.power_menu_intro),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.power_menu_status_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = stringResource(
                                R.string.power_menu_status_root,
                                if (isDeviceRooted) stringResource(R.string.status_ready) else stringResource(R.string.status_unavailable)
                            ),
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            text = stringResource(
                                R.string.power_menu_status_shizuku,
                                when {
                                    isShizukuAvailable && appHasShizukuPermission -> stringResource(R.string.status_ready)
                                    isShizukuAvailable -> stringResource(R.string.status_permission_needed)
                                    else -> stringResource(R.string.status_unavailable)
                                }
                            ),
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            text = stringResource(
                                R.string.power_menu_status_accessibility,
                                if (isAccessibilityEnabled) stringResource(R.string.status_ready) else stringResource(R.string.status_disabled)
                            ),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            context.startActivity(Intent(context, PowerMenuActivity::class.java))
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(stringResource(R.string.power_menu_open_preview))
                    }
                    if (!isAccessibilityEnabled) {
                        OutlinedButton(
                            onClick = {
                                runCatching {
                                    context.startActivity(
                                        Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    )
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(stringResource(R.string.power_menu_enable_accessibility))
                        }
                    } else if (!isDeviceRooted && (!isShizukuAvailable || !appHasShizukuPermission)) {
                        OutlinedButton(
                            onClick = onOpenPermissionDialog,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(stringResource(R.string.menu_permission_help))
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider()
                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = stringResource(R.string.power_menu_backend_title),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(bottom = 4.dp)
                )

                val backendOptions = listOf(
                    PowerMenuBackend.AUTO to stringResource(R.string.power_menu_backend_auto_option),
                    PowerMenuBackend.ROOT to stringResource(R.string.power_menu_backend_root_option),
                    PowerMenuBackend.SHIZUKU to stringResource(R.string.power_menu_backend_shizuku_option),
                    PowerMenuBackend.ACCESSIBILITY to stringResource(R.string.power_menu_backend_accessibility_option)
                )

                backendOptions.forEach { (backend, label) ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { viewModel.setPowerMenuBackend(backend) }
                            .padding(vertical = 2.dp)
                    ) {
                        RadioButton(
                            selected = preferredBackend == backend,
                            onClick = { viewModel.setPowerMenuBackend(backend) }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider()
                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = stringResource(R.string.power_menu_visible_actions_title),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(bottom = 4.dp)
                )

                PowerMenuAction.entries.forEach { action ->
                    val checked = enabledActionIds.contains(action.id)
                    CheckboxItem(
                        checked = checked,
                        onCheckedChange = { enabled ->
                            viewModel.setPowerMenuActionEnabled(action.id, enabled)
                        },
                        label = powerActionLabel(action)
                    )
                    Text(
                        text = powerActionSubtitle(action),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 48.dp, bottom = 4.dp)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider()
                Spacer(modifier = Modifier.height(12.dp))

                CheckboxItem(
                    checked = confirmDestructive,
                    onCheckedChange = { viewModel.setPowerMenuConfirmDestructive(it) },
                    label = stringResource(R.string.power_menu_confirm_destructive_setting)
                )
                Text(
                    text = stringResource(R.string.power_menu_confirm_destructive_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 48.dp, bottom = 8.dp)
                )

                CheckboxItem(
                    checked = requireUnlock,
                    onCheckedChange = { viewModel.setPowerMenuRequireUnlock(it) },
                    label = stringResource(R.string.setting_require_unlock)
                )
                Text(
                    text = stringResource(R.string.setting_require_unlock_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 48.dp)
                )
            }
        }
    }
}
