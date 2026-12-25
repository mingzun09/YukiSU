package org.rouyashiki.yukisu.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.itos.coui.dialog.CouiDialogDefaults
import org.rouyashiki.yukisu.Natives
import org.rouyashiki.yukisu.R
import org.rouyashiki.yukisu.ui.kit.YukiButton
import org.rouyashiki.yukisu.ui.kit.YukiButtonStyle
import org.rouyashiki.yukisu.ui.kit.YukiDialog
import org.rouyashiki.yukisu.ui.kit.yukiDialogVerticalScroll
import org.rouyashiki.yukisu.ui.kit.YukiTextField
import org.rouyashiki.yukisu.ui.util.KsuCli

@Composable
fun DynamicManagerCompatDialog(
    initial: KsuCli.DynamicManagerCompat,
    onDismiss: () -> Unit,
    onSave: (KsuCli.DynamicManagerCompat) -> Unit,
    visible: Boolean = true,
) {
    var version by rememberSaveable { mutableStateOf(initial.version.takeIf { it != 0L }?.toString().orEmpty()) }
    var uapi by rememberSaveable { mutableStateOf(initial.uapiVersion.takeIf { it != 0L }?.toString().orEmpty()) }
    var fullVersion by rememberSaveable { mutableStateOf(initial.versionFull) }
    fun parseVersion(text: String): Long? =
        if (text.isBlank()) 0 else text.toLongOrNull()?.takeIf { it in 0..0xffffffffL }
    val versionValue = parseVersion(version)
    val uapiValue = parseVersion(uapi)
    val validName = fullVersion.toByteArray(Charsets.UTF_8).size < 255 && '\u0000' !in fullVersion

    YukiDialog(
        visible = visible,
        title = stringResource(R.string.dynamic_manager_compat),
        onDismissRequest = onDismiss,
        confirmText = stringResource(android.R.string.ok),
        confirmEnabled = versionValue != null && uapiValue != null && validName,
        onConfirm = {
            if (versionValue != null && uapiValue != null && validName) {
                onSave(KsuCli.DynamicManagerCompat(versionValue, uapiValue, fullVersion))
            }
        },
        dismissText = stringResource(android.R.string.cancel),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = CouiDialogDefaults.contentPadding)
                .yukiDialogVerticalScroll(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.dynamic_manager_compat_summary),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            YukiTextField(
                value = version,
                onValueChange = { version = it },
                modifier = Modifier.fillMaxWidth(),
                title = stringResource(R.string.dynamic_manager_compat_version),
                underlinedInCoui = true,
                isError = versionValue == null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
            )
            YukiTextField(
                value = uapi,
                onValueChange = { uapi = it },
                modifier = Modifier.fillMaxWidth(),
                title = stringResource(R.string.dynamic_manager_compat_uapi),
                underlinedInCoui = true,
                isError = uapiValue == null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
            )
            YukiTextField(
                value = fullVersion,
                onValueChange = { fullVersion = it },
                modifier = Modifier.fillMaxWidth(),
                title = stringResource(R.string.dynamic_manager_compat_name),
                underlinedInCoui = true,
                isError = !validName,
                singleLine = true,
            )
            YukiButton(
                onClick = {
                    version = Natives.version.toUInt().toString()
                    uapi = Natives.getUapiVersion().toUInt().toString()
                    fullVersion = Natives.getFullVersion()
                },
                modifier = Modifier.fillMaxWidth(),
                style = YukiButtonStyle.Tonal,
            ) {
                Text(stringResource(R.string.dynamic_manager_compat_reset))
            }
        }
    }
}
