package org.rouyashiki.yukisu.ui.webui

import android.content.Intent
import androidx.activity.result.ActivityResultLauncher
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import org.rouyashiki.yukisu.R
import org.rouyashiki.yukisu.ui.kit.YukiDialog
import org.rouyashiki.yukisu.ui.kit.YukiInputDialog

@Composable
fun HandleWebUIEvent(
    webUIState: WebUIState,
    fileLauncher: ActivityResultLauncher<Intent>,
) {
    when (val event = webUIState.uiEvent) {
        is WebUIEvent.ShowAlert -> {
            val showDialog = remember(event) { mutableStateOf(true) }
            YukiDialog(
                visible = showDialog.value,
                title = null,
                message = event.message,
                onDismissRequest = {
                    webUIState.onAlertResult()
                    showDialog.value = false
                },
                confirmText = stringResource(R.string.confirm),
                onConfirm = {
                    webUIState.onAlertResult()
                    showDialog.value = false
                },
            )
        }

        is WebUIEvent.ShowConfirm -> {
            val showDialog = remember(event) { mutableStateOf(true) }
            YukiDialog(
                visible = showDialog.value,
                title = null,
                message = event.message,
                onDismissRequest = {
                    webUIState.onConfirmResult(false)
                    showDialog.value = false
                },
                confirmText = stringResource(R.string.confirm),
                onConfirm = {
                    webUIState.onConfirmResult(true)
                    showDialog.value = false
                },
                dismissText = stringResource(android.R.string.cancel),
                onDismissAction = {
                    webUIState.onConfirmResult(false)
                    showDialog.value = false
                },
            )
        }

        is WebUIEvent.ShowPrompt -> {
            val showDialog = remember(event) { mutableStateOf(true) }
            val state = remember(event) { mutableStateOf(event.defaultValue) }
            YukiInputDialog(
                visible = showDialog.value,
                title = event.message,
                value = state.value,
                onValueChange = { state.value = it },
                confirmText = stringResource(R.string.confirm),
                onConfirm = {
                    webUIState.onPromptResult(state.value)
                    showDialog.value = false
                },
                dismissText = stringResource(android.R.string.cancel),
                onDismissRequest = {
                    webUIState.onPromptResult(null)
                    showDialog.value = false
                },
            )
        }

        is WebUIEvent.ShowFileChooser -> {
            LaunchedEffect(event) {
                try {
                    fileLauncher.launch(event.intent)
                } catch (_: Exception) {
                    webUIState.onFileChooserResult(null)
                }
            }
        }

        else -> {}
    }
}
