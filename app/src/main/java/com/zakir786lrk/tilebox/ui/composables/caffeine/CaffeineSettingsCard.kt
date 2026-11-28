package com.zakir786lrk.tilebox.ui.composables.caffeine

import android.content.Intent
import android.net.Uri
import android.os.SystemClock
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.zakir786lrk.tilebox.R
import com.zakir786lrk.tilebox.data.CaffeinePresetEntry
import com.zakir786lrk.tilebox.ui.composables.shared.CheckboxItem
import com.zakir786lrk.tilebox.utils.CaffeineController
import com.zakir786lrk.tilebox.viewmodel.MainViewModel
import kotlinx.coroutines.delay

@Composable
fun CaffeineSettingsCard(viewModel: MainViewModel) {
    val context = LocalContext.current
    val toggleOff by viewModel.caffeineToggleOff.collectAsState()
    val includeInfinite by viewModel.caffeineIncludeInfinite.collectAsState()
    val presets by viewModel.caffeinePresets.collectAsState()
    val useAlternateMode by viewModel.caffeineUseAlternateMode.collectAsState()
    val stopOnScreenOff by viewModel.caffeineStopOnScreenOff.collectAsState()
    val requireUnlock by viewModel.caffeineRequireUnlock.collectAsState()
    val runtimeState by viewModel.caffeineRuntimeState.collectAsState()
    val canWriteSettings = remember(useAlternateMode, runtimeState) {
        Settings.System.canWrite(context)
    }

    var showAddDurationDialog by remember { mutableStateOf(false) }
    var nowElapsedMs by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }

    LaunchedEffect(runtimeState.isActive, runtimeState.endTimeElapsedMs) {
        while (runtimeState.isActive && runtimeState.durationMinutes > 0) {
            nowElapsedMs = SystemClock.elapsedRealtime()
            delay(1000L)
        }
    }

    val activeCycleCount = (if (toggleOff) 1 else 0) +
        presets.count { it.isSelectedForCycle } +
        (if (includeInfinite) 1 else 0)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.cardColors(contentColor = MaterialTheme.colorScheme.onSurface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(R.string.setting_title_caffeine),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            Text(
                text = stringResource(R.string.setting_desc_tile_cycles),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
            ) {
                if (runtimeState.isActive) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer
                        )
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            val statusText = if (runtimeState.durationMinutes == CaffeinePresetEntry.INFINITE_DURATION) {
                                stringResource(R.string.caffeine_status_active_infinite)
                            } else {
                                val remaining = (runtimeState.endTimeElapsedMs - nowElapsedMs).coerceAtLeast(0L)
                                stringResource(
                                    R.string.caffeine_status_active_timed,
                                    CaffeineController.formatRemainingTime(remaining)
                                )
                            }
                            Text(
                                text = statusText,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { viewModel.setCaffeineDuration(context, CaffeinePresetEntry.OFF_DURATION) }
                                ) {
                                    Text(stringResource(R.string.caffeine_action_stop))
                                }
                                if (runtimeState.durationMinutes > 0) {
                                    OutlinedButton(
                                        onClick = { viewModel.extendCaffeineSession(context) }
                                    ) {
                                        Text(stringResource(R.string.caffeine_action_extend))
                                    }
                                }
                            }
                        }
                    }
                }

                CaffeineCycleRow(
                    checked = toggleOff,
                    onCheckedChange = { viewModel.setCaffeineToggleOff(it) },
                    label = stringResource(R.string.off_state),
                    isActive = !runtimeState.isActive,
                    onSetActive = {
                        viewModel.setCaffeineDuration(context, CaffeinePresetEntry.OFF_DURATION)
                    }
                )

                presets.forEach { preset ->
                    val isPresetActive = runtimeState.isActive &&
                        runtimeState.durationMinutes == preset.durationMinutes
                    CaffeineCycleRow(
                        checked = preset.isSelectedForCycle,
                        onCheckedChange = { selected ->
                            viewModel.setCaffeinePresetSelected(preset.durationMinutes, selected)
                        },
                        label = stringResource(R.string.caffeine_duration_minutes_label, preset.durationMinutes),
                        isActive = isPresetActive,
                        onSetActive = {
                            viewModel.setCaffeineDuration(context, preset.durationMinutes)
                        },
                        onDelete = if (!preset.isPredefined) {
                            { viewModel.deleteCustomCaffeinePreset(preset.durationMinutes) }
                        } else {
                            null
                        }
                    )
                }

                CaffeineCycleRow(
                    checked = includeInfinite,
                    onCheckedChange = { viewModel.setCaffeineIncludeInfinite(it) },
                    label = stringResource(R.string.caffeine_infinite_option_label),
                    isActive = runtimeState.isActive &&
                        runtimeState.durationMinutes == CaffeinePresetEntry.INFINITE_DURATION,
                    onSetActive = {
                        viewModel.setCaffeineDuration(context, CaffeinePresetEntry.INFINITE_DURATION)
                    }
                )

                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { showAddDurationDialog = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.caffeine_add_custom_duration))
                }

                if (activeCycleCount == 0) {
                    Text(
                        text = stringResource(R.string.warning_at_least_one_caffeine_option),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider()
                Spacer(modifier = Modifier.height(16.dp))

                CheckboxItem(
                    checked = stopOnScreenOff,
                    onCheckedChange = { viewModel.setCaffeineStopOnScreenOff(it) },
                    label = stringResource(R.string.caffeine_stop_on_screen_off)
                )
                Text(
                    text = stringResource(R.string.caffeine_stop_on_screen_off_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 48.dp, bottom = 8.dp)
                )

                CheckboxItem(
                    checked = useAlternateMode,
                    onCheckedChange = { viewModel.setCaffeineUseAlternateMode(it) },
                    label = stringResource(R.string.caffeine_alternate_mode)
                )
                Text(
                    text = stringResource(R.string.caffeine_alternate_mode_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 48.dp, bottom = 8.dp)
                )

                if (useAlternateMode && !canWriteSettings) {
                    OutlinedButton(
                        onClick = {
                            val intent = Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS).apply {
                                data = Uri.parse("package:${context.packageName}")
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            runCatching { context.startActivity(intent) }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 48.dp, bottom = 8.dp)
                    ) {
                        Text(stringResource(R.string.caffeine_grant_write_settings))
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider()
                Spacer(modifier = Modifier.height(8.dp))

                CheckboxItem(
                    checked = requireUnlock,
                    onCheckedChange = { viewModel.setCaffeineRequireUnlock(it) },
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

    if (showAddDurationDialog) {
        AddCaffeineDurationDialog(
            onDismiss = { showAddDurationDialog = false },
            onAdd = { minutes ->
                viewModel.addCustomCaffeinePreset(minutes)
                showAddDurationDialog = false
            }
        )
    }
}

@Composable
private fun CaffeineCycleRow(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    label: String,
    isActive: Boolean,
    onSetActive: () -> Unit,
    onDelete: (() -> Unit)? = null
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (onDelete != null) {
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Filled.Delete,
                    contentDescription = stringResource(R.string.button_delete),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        IconButton(onClick = onSetActive) {
            Icon(
                imageVector = if (isActive) Icons.Filled.CheckCircle else Icons.Outlined.CheckCircle,
                contentDescription = stringResource(R.string.caffeine_set_active_desc, label),
                tint = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun AddCaffeineDurationDialog(
    onDismiss: () -> Unit,
    onAdd: (Int) -> Unit
) {
    var input by remember { mutableStateOf("") }
    val parsed = input.trim().toIntOrNull()
    val isValid = parsed != null && parsed in 1..720

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.caffeine_add_custom_duration)) },
        text = {
            OutlinedTextField(
                value = input,
                onValueChange = { value ->
                    if (value.all { it.isDigit() } && value.length <= 3) {
                        input = value
                    }
                },
                label = { Text(stringResource(R.string.caffeine_custom_duration_hint)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            TextButton(
                enabled = isValid,
                onClick = { parsed?.let(onAdd) }
            ) {
                Text(stringResource(R.string.dialog_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.dialog_cancel))
            }
        }
    )
}
