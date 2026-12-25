package org.rouyashiki.yukisu.ui.component
import org.rouyashiki.yukisu.ui.kit.YukiLoadingIndicator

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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.itos.coui.dialog.CouiDialogDefaults
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.rouyashiki.yukisu.R
import org.rouyashiki.yukisu.ui.kit.YukiButton
import org.rouyashiki.yukisu.ui.kit.YukiButtonStyle
import org.rouyashiki.yukisu.ui.kit.YukiDialog
import org.rouyashiki.yukisu.ui.kit.yukiDialogVerticalScroll
import org.rouyashiki.yukisu.ui.kit.YukiItemPosition
import org.rouyashiki.yukisu.ui.kit.YukiSwitchItem
import org.rouyashiki.yukisu.ui.kit.YukiTextField
import org.rouyashiki.yukisu.ui.util.ModuleCompatConfig
import org.rouyashiki.yukisu.ui.util.getModuleCompatSettings
import org.rouyashiki.yukisu.ui.util.setModuleCompatSettings

@Composable
fun ModuleCompatDialog(
    onDismiss: () -> Unit,
    visible: Boolean = true,
) {
    var enabled by rememberSaveable { mutableStateOf(false) }
    var ksudCode by rememberSaveable { mutableStateOf("") }
    var kernelCode by rememberSaveable { mutableStateOf("") }
    var uapi by rememberSaveable { mutableStateOf("") }
    var ksudVersion by rememberSaveable { mutableStateOf("") }
    var initialized by rememberSaveable { mutableStateOf(false) }
    var actual by remember { mutableStateOf<ModuleCompatConfig?>(null) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        busy = true
        try {
            val settings = getModuleCompatSettings()
            actual = settings.actual
            if (!initialized) {
                enabled = settings.config.enabled
                ksudCode = settings.config.ksudVersionCode.takeIf { it != 0L }?.toString().orEmpty()
                kernelCode = settings.config.kernelVersionCode.takeIf { it != 0L }?.toString().orEmpty()
                uapi = settings.config.uapiVersion.takeIf { it != 0L }?.toString().orEmpty()
                ksudVersion = settings.config.ksudVersion
                initialized = true
            }
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            error = e.message ?: e.javaClass.simpleName
        } finally {
            busy = false
        }
    }

    fun parseCode(value: String): Long? =
        if (value.isBlank()) 0 else value.toLongOrNull()?.takeIf { it in 0..0xffffffffL }
    val ksudValue = parseCode(ksudCode)
    val kernelValue = parseCode(kernelCode)
    val uapiValue = parseCode(uapi)
    val nameValid = ksudVersion.toByteArray(Charsets.UTF_8).size < 255 &&
        ksudVersion.none { it.code < 0x20 || it.code == 0x7f }

    YukiDialog(
        visible = visible,
        title = stringResource(R.string.module_compat_title),
        onDismissRequest = { if (!busy) onDismiss() },
        confirmText = stringResource(android.R.string.ok),
        confirmEnabled = initialized && !busy && ksudValue != null && kernelValue != null && uapiValue != null && nameValid,
        onConfirm = {
            if (ksudValue != null && kernelValue != null && uapiValue != null) {
                busy = true
                error = null
                scope.launch {
                    try {
                        setModuleCompatSettings(ModuleCompatConfig(enabled, ksudValue, kernelValue, uapiValue, ksudVersion))
                        onDismiss()
                    } catch (e: Exception) {
                        if (e is CancellationException) throw e
                        error = e.message ?: e.javaClass.simpleName
                    } finally {
                        busy = false
                    }
                }
            }
        },
        dismissText = stringResource(android.R.string.cancel),
        onDismissAction = { if (!busy) onDismiss() },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = CouiDialogDefaults.contentPadding)
                .yukiDialogVerticalScroll(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.module_compat_summary),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (busy) YukiLoadingIndicator()
            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            YukiSwitchItem(
                title = stringResource(R.string.module_compat_enable),
                checked = enabled,
                enabled = initialized && !busy,
                position = YukiItemPosition.Only,
                onCheckedChange = { enabled = it },
            )
            YukiTextField(
                value = ksudCode,
                onValueChange = { ksudCode = it },
                title = stringResource(R.string.module_compat_ksud_code),
                underlinedInCoui = true,
                modifier = Modifier.fillMaxWidth(),
                enabled = initialized && !busy,
                singleLine = true,
                isError = ksudValue == null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            )
            YukiTextField(
                value = kernelCode,
                onValueChange = { kernelCode = it },
                title = stringResource(R.string.module_compat_kernel_code),
                underlinedInCoui = true,
                modifier = Modifier.fillMaxWidth(),
                enabled = initialized && !busy,
                singleLine = true,
                isError = kernelValue == null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            )
            YukiTextField(
                value = uapi,
                onValueChange = { uapi = it },
                title = stringResource(R.string.module_compat_uapi),
                underlinedInCoui = true,
                modifier = Modifier.fillMaxWidth(),
                enabled = initialized && !busy,
                singleLine = true,
                isError = uapiValue == null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            )
            YukiTextField(
                value = ksudVersion,
                onValueChange = { ksudVersion = it },
                title = stringResource(R.string.module_compat_ksud_version),
                underlinedInCoui = true,
                modifier = Modifier.fillMaxWidth(),
                enabled = initialized && !busy,
                singleLine = true,
                isError = !nameValid,
            )
            YukiButton(
                onClick = {
                    actual?.let {
                        ksudCode = it.ksudVersionCode.toString()
                        kernelCode = it.kernelVersionCode.toString()
                        uapi = it.uapiVersion.toString()
                        ksudVersion = it.ksudVersion
                    }
                },
                enabled = actual != null && !busy,
                modifier = Modifier.fillMaxWidth(),
                style = YukiButtonStyle.Tonal,
            ) {
                Text(stringResource(R.string.module_compat_actual))
            }
        }
    }
}
