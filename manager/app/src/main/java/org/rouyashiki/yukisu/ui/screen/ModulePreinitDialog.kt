package org.rouyashiki.yukisu.ui.screen
import org.rouyashiki.yukisu.ui.kit.YukiIndeterminateProgress

import android.util.Log
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.itos.coui.dialog.CouiDialogDefaults
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.rouyashiki.yukisu.R
import org.rouyashiki.yukisu.ui.kit.YukiButton
import org.rouyashiki.yukisu.ui.kit.YukiButtonStyle
import org.rouyashiki.yukisu.ui.kit.YukiDialog
import org.rouyashiki.yukisu.ui.kit.yukiDialogVerticalScroll
import org.rouyashiki.yukisu.ui.util.ModulePreinitStatus
import org.rouyashiki.yukisu.ui.util.readModulePreinitStatus
import org.rouyashiki.yukisu.ui.util.resetModulePreinitBootCount

@Composable
internal fun ModulePreinitDialog(
    onDismiss: () -> Unit,
    onReset: () -> Unit,
    visible: Boolean = true,
) {
    val scope = rememberCoroutineScope()
    val operationFailed = stringResource(R.string.operation_failed)
    var status by remember { mutableStateOf<ModulePreinitStatus?>(null) }
    var busy by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var resetDone by remember { mutableStateOf(false) }
    var confirmReset by remember { mutableStateOf(false) }

    suspend fun refresh() {
        busy = true
        errorMessage = null
        try {
            status = readModulePreinitStatus()
        } catch (error: Exception) {
            if (error is CancellationException) throw error
            Log.e("ModulePreinit", "Failed to read preinit status", error)
            status = null
            errorMessage = error.message?.takeIf { it.isNotBlank() } ?: operationFailed
        } finally {
            busy = false
        }
    }

    LaunchedEffect(Unit) { refresh() }

    YukiDialog(
        visible = visible,
        title = stringResource(R.string.module_preinit_title),
        onDismissRequest = { if (!busy) onDismiss() },
        confirmText = stringResource(android.R.string.ok),
        confirmEnabled = !busy,
        onConfirm = onDismiss,
        dismissText = stringResource(R.string.refresh),
        onDismissAction = { if (!busy) scope.launch { refresh() } },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = CouiDialogDefaults.contentPadding)
                .yukiDialogVerticalScroll(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (busy) YukiIndeterminateProgress(Modifier.fillMaxWidth())
            errorMessage?.let { message ->
                SelectionContainer {
                    Text(message, color = MaterialTheme.colorScheme.error)
                }
            }
            if (resetDone) Text(stringResource(R.string.module_preinit_reset_done))
            status?.let { current ->
                Text(
                    stringResource(
                        when {
                            !current.supported -> R.string.module_preinit_unsupported
                            current.bootloop -> R.string.module_preinit_bootloop
                            else -> R.string.module_preinit_ready
                        },
                    ),
                )
                Text(stringResource(R.string.module_preinit_boot_count, current.bootCount.coerceAtMost(3)))
                if (current.modules.isEmpty()) Text(stringResource(R.string.module_preinit_empty))
                current.modules.forEach { (id, state) ->
                    Column {
                        Text(id, style = MaterialTheme.typography.titleSmall)
                        Text(
                            stringResource(
                                when (state) {
                                    "ok" -> R.string.module_preinit_staged
                                    "bootloop" -> R.string.module_preinit_bootloop
                                    "no_space" -> R.string.module_preinit_no_space
                                    "unsupported" -> R.string.module_preinit_unsupported
                                    else -> R.string.module_preinit_error
                                },
                            ),
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
                Text(stringResource(R.string.module_preinit_manage_hint), style = MaterialTheme.typography.bodySmall)
                YukiButton(
                    onClick = { confirmReset = true },
                    enabled = !busy && current.bootCount > 0,
                    style = YukiButtonStyle.Secondary,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(R.string.module_preinit_reset))
                }
            }
        }
    }

    YukiDialog(
        visible = confirmReset,
        title = stringResource(R.string.module_preinit_reset),
        message = stringResource(R.string.module_preinit_reset_confirm),
        confirmText = stringResource(android.R.string.ok),
        destructive = true,
        onConfirm = {
            confirmReset = false
            busy = true
            errorMessage = null
            resetDone = false
            scope.launch {
                try {
                    resetModulePreinitBootCount()
                    resetDone = true
                    onReset()
                    refresh()
                } catch (error: Exception) {
                    if (error is CancellationException) throw error
                    Log.e("ModulePreinit", "Failed to reset preinit boot counter", error)
                    errorMessage = error.message?.takeIf { it.isNotBlank() } ?: operationFailed
                } finally {
                    busy = false
                }
            }
        },
        dismissText = stringResource(android.R.string.cancel),
        onDismissRequest = { confirmReset = false },
    )
}
