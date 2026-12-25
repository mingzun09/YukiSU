package org.rouyashiki.yukisu.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.itos.coui.dialog.CouiDialogDefaults
import org.rouyashiki.yukisu.R
import org.rouyashiki.yukisu.superkey.SuperKeyHelper
import org.rouyashiki.yukisu.ui.kit.YukiButton
import org.rouyashiki.yukisu.ui.kit.YukiButtonStyle
import org.rouyashiki.yukisu.ui.kit.YukiDialog
import org.rouyashiki.yukisu.ui.kit.yukiDialogVerticalScroll
import org.rouyashiki.yukisu.ui.kit.YukiItemPosition
import org.rouyashiki.yukisu.ui.kit.YukiSwitchItem

@Composable
fun SuperKeySettingsDialog(
    onDismiss: () -> Unit,
    onKeyCleared: () -> Unit,
    visible: Boolean = true,
) {
    val context = LocalContext.current
    var skipStoreSuperKey by remember {
        mutableStateOf(SuperKeyHelper.shouldSkipStorage(context))
    }
    var autoAuthenticateSuperKey by remember {
        mutableStateOf(SuperKeyHelper.isAutoAuthenticationEnabled(context))
    }
    var hasSavedSuperKey by remember {
        mutableStateOf(SuperKeyHelper.hasSavedSuperKey(context))
    }
    var confirmingClear by rememberSaveable { mutableStateOf(false) }
    val clearKeyDialogTitle = stringResource(R.string.clear_super_key)
    val clearKeyDialogContent = stringResource(R.string.settings_clear_super_key_dialog)

    YukiDialog(
        visible = visible,
        title = if (confirmingClear) clearKeyDialogTitle else stringResource(R.string.settings_superkey_management),
        message = if (confirmingClear) clearKeyDialogContent else null,
        onDismissRequest = { if (confirmingClear) confirmingClear = false else onDismiss() },
        confirmText = if (confirmingClear) stringResource(android.R.string.ok) else stringResource(R.string.close),
        destructive = confirmingClear,
        onConfirm = {
            if (confirmingClear) {
                SuperKeyHelper.clearSavedSuperKey(context)
                hasSavedSuperKey = false
                autoAuthenticateSuperKey = false
                confirmingClear = false
                onKeyCleared()
            } else {
                onDismiss()
            }
        },
        dismissText = if (confirmingClear) stringResource(android.R.string.cancel) else null,
        onDismissAction = if (confirmingClear) {
            { confirmingClear = false }
        } else {
            null
        },
    ) {
        if (!confirmingClear) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = CouiDialogDefaults.contentPadding)
                    .yukiDialogVerticalScroll(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                YukiSwitchItem(
                    title = stringResource(R.string.settings_donot_store_superkey),
                    summary = stringResource(R.string.settings_donot_store_superkey_summary),
                    checked = skipStoreSuperKey,
                    position = YukiItemPosition.First,
                    onCheckedChange = {
                        skipStoreSuperKey = it
                        SuperKeyHelper.setSkipStorage(context, it)
                        hasSavedSuperKey = SuperKeyHelper.hasSavedSuperKey(context)
                        autoAuthenticateSuperKey = SuperKeyHelper.isAutoAuthenticationEnabled(context)
                    },
                )
                YukiSwitchItem(
                    title = stringResource(R.string.settings_auto_authenticate_superkey),
                    summary = stringResource(R.string.settings_auto_authenticate_superkey_summary),
                    checked = autoAuthenticateSuperKey,
                    enabled = hasSavedSuperKey && !skipStoreSuperKey,
                    position = YukiItemPosition.Last,
                    onCheckedChange = {
                        autoAuthenticateSuperKey = it
                        SuperKeyHelper.setAutoAuthenticationEnabled(context, it)
                    },
                )
                YukiButton(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { confirmingClear = true },
                    style = YukiButtonStyle.Secondary,
                ) {
                    Text(clearKeyDialogTitle)
                }
            }
        }
    }
}
