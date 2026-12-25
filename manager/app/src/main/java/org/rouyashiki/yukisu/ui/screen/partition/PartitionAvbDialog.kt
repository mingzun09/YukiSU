package org.rouyashiki.yukisu.ui.screen.partition
import org.rouyashiki.yukisu.ui.kit.YukiIndeterminateProgress

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.itos.coui.dialog.CouiDialogDefaults
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.rouyashiki.yukisu.R
import org.rouyashiki.yukisu.ui.kit.YukiButton
import org.rouyashiki.yukisu.ui.kit.YukiButtonStyle
import org.rouyashiki.yukisu.ui.kit.YukiDialog
import org.rouyashiki.yukisu.ui.kit.yukiDialogVerticalScroll
import org.rouyashiki.yukisu.ui.kit.YukiItemPosition
import org.rouyashiki.yukisu.ui.kit.YukiSection
import org.rouyashiki.yukisu.ui.kit.YukiSectionDivider
import org.rouyashiki.yukisu.ui.kit.YukiSwitchItem

@Composable
internal fun PartitionAvbDialog(partition: PartitionInfo, onDismiss: () -> Unit) {
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    var status by remember(partition.blockDevice) { mutableStateOf<PartitionAvbStatus?>(null) }
    var pendingChange by remember(partition.blockDevice) { mutableStateOf<AvbChange?>(null) }
    var busy by remember(partition.blockDevice) { mutableStateOf(true) }
    var error by remember(partition.blockDevice) { mutableStateOf<String?>(null) }
    var saved by remember(partition.blockDevice) { mutableStateOf(false) }
    var refresh by remember { mutableIntStateOf(0) }

    LaunchedEffect(partition.blockDevice, refresh) {
        busy = true
        status = null
        error = null
        saved = false
        try {
            status = PartitionManagerHelper.getAvbStatus(partition.blockDevice)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            error = failure.message ?: resources.getString(R.string.partition_unknown)
        } finally {
            busy = false
        }
    }

    val change = pendingChange
    val current = status
    val dismiss = {
        if (!busy) {
            if (pendingChange != null) pendingChange = null else onDismiss()
        }
    }

    YukiDialog(
        visible = true,
        title = stringResource(R.string.partition_avb_title),
        onDismissRequest = dismiss,
        confirmText = if (change != null && current != null) {
            stringResource(R.string.partition_avb_apply)
        } else {
            stringResource(android.R.string.ok)
        },
        confirmEnabled = !busy,
        destructive = change != null && current != null,
        onConfirm = {
            if (change != null && current != null) {
                if (busy) return@YukiDialog
                busy = true
                pendingChange = null
                saved = false
                error = null
                scope.launch {
                    try {
                        status = PartitionManagerHelper.setAvbState(partition.blockDevice, current, change)
                        saved = true
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (failure: Exception) {
                        status = null
                        error = failure.message ?: resources.getString(R.string.partition_unknown)
                    } finally {
                        busy = false
                    }
                }
            } else {
                dismiss()
            }
        },
        dismissText = if (change != null) stringResource(android.R.string.cancel) else null,
        onDismissAction = dismiss,
        properties = DialogProperties(
            dismissOnBackPress = !busy,
            dismissOnClickOutside = !busy,
            usePlatformDefaultWidth = false,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = CouiDialogDefaults.contentPadding)
                .yukiDialogVerticalScroll(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(partition.name, style = MaterialTheme.typography.titleMedium)
            Text(partition.blockDevice, style = MaterialTheme.typography.bodySmall)
            Text(
                stringResource(R.string.partition_info_slot) + ": " +
                    (partitionSlotSuffix(partition.blockDevice) ?: "/"),
            )
            if (busy) YukiIndeterminateProgress(modifier = Modifier.fillMaxWidth())
            if (change != null) {
                Text(
                    stringResource(
                        R.string.partition_avb_confirm,
                        stringResource(change.feature.labelResource()),
                        stringResource(
                            if (change.enabled) R.string.partition_avb_enabled else R.string.partition_avb_disabled,
                        ),
                    ),
                )
                Text(
                    stringResource(R.string.partition_avb_warning),
                    color = MaterialTheme.colorScheme.error,
                )
            } else {
                Text(stringResource(R.string.partition_avb_stored_state))
                current?.let { state ->
                    val canEdit = !busy && state.bootloader != AvbBootloaderState.Locked
                    YukiSection {
                        YukiSwitchItem(
                            title = stringResource(R.string.partition_avb_verification),
                            summary = stringResource(
                                if (state.verificationEnabled) R.string.partition_avb_enabled else R.string.partition_avb_disabled,
                            ),
                            checked = state.verificationEnabled,
                            enabled = canEdit,
                            position = YukiItemPosition.First,
                            onCheckedChange = { pendingChange = AvbChange(AvbFeature.Verification, it) },
                        )
                        YukiSectionDivider()
                        YukiSwitchItem(
                            title = stringResource(R.string.partition_avb_verity),
                            summary = stringResource(
                                if (state.verityEnabled) R.string.partition_avb_enabled else R.string.partition_avb_disabled,
                            ),
                            checked = state.verityEnabled,
                            enabled = canEdit,
                            position = YukiItemPosition.Last,
                            onCheckedChange = { pendingChange = AvbChange(AvbFeature.Verity, it) },
                        )
                    }
                    if (state.bootloader == AvbBootloaderState.Locked) {
                        Text(stringResource(R.string.partition_avb_locked), color = MaterialTheme.colorScheme.error)
                    }
                    if (!state.verificationEnabled) {
                        Text(stringResource(R.string.partition_avb_verity_note), style = MaterialTheme.typography.bodySmall)
                    }
                }
                if (saved) Text(stringResource(R.string.partition_avb_saved))
                error?.let {
                    Text(
                        stringResource(R.string.partition_avb_failed, it),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                YukiButton(
                    onClick = {
                        if (!busy) {
                            busy = true
                            refresh++
                        }
                    },
                    enabled = !busy,
                    style = YukiButtonStyle.Text,
                ) {
                    Text(stringResource(R.string.refresh))
                }
            }
        }
    }
}

private fun AvbFeature.labelResource(): Int = when (this) {
    AvbFeature.Verification -> R.string.partition_avb_verification
    AvbFeature.Verity -> R.string.partition_avb_verity
}
