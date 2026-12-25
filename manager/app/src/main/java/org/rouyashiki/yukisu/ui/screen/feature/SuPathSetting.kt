package org.rouyashiki.yukisu.ui.screen.feature

import android.util.Log
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Folder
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
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import org.rouyashiki.yukisu.Natives
import org.rouyashiki.yukisu.R
import org.rouyashiki.yukisu.ui.kit.YukiDialog
import org.rouyashiki.yukisu.ui.kit.YukiTextField
import org.rouyashiki.yukisu.ui.screen.SettingItem
import org.rouyashiki.yukisu.ui.util.getKsud

internal const val DEFAULT_SU_PATH = "/system/bin/su"

internal fun isValidSuPath(path: String): Boolean =
    path.startsWith('/') && path.toByteArray(Charsets.UTF_8).size < 4096 &&
        path.none { it.code < 0x20 } &&
        path.substring(1).split('/').all {
            it.isNotEmpty() && it != "." && it != ".." &&
                it.toByteArray(Charsets.UTF_8).size <= 255
        }

@StringRes
internal fun suPathErrorResource(code: String): Int = when (code) {
    "path_exists" -> R.string.su_compat_path_error_exists
    "parent_unavailable" -> R.string.su_compat_path_error_parent
    "invalid_path", "path_too_long" -> R.string.su_compat_path_invalid
    "permission_denied" -> R.string.su_compat_path_error_permission
    "unsupported" -> R.string.feature_status_unsupported_summary
    "persistence_failed" -> R.string.su_compat_path_error_persistence
    else -> R.string.setting_change_failed
}

private val suPathQuery = FeatureQuery(blocksWrites = false) {
    runCatching { Natives.getSuPath()?.toString(Charsets.UTF_8) }.getOrNull()
}

private fun saveSuPath(requested: String): ByteArray =
    Natives.saveSuPath(getKsud().toByteArray(Charsets.UTF_8), requested.toByteArray(Charsets.UTF_8))

private suspend fun changeSuPath(
    requested: String,
    save: (String) -> ByteArray,
    read: suspend () -> String?,
): Pair<Int?, String?> {
    val error = runCatching {
        val reply = JSONObject(save(requested).toString(Charsets.UTF_8))
        check(reply.getInt("version") == 1)
        val code = reply.getString("error")
        if (code == "none") null else {
            Log.w("SuPathSetting", "su path error: $code (${reply.optInt("errno")})")
            suPathErrorResource(code)
        }
    }.getOrElse {
        Log.w("SuPathSetting", "Failed to save su path", it)
        R.string.setting_change_failed
    }
    val current = read() ?: if (error == null) read() else null
    if (error == null && current != null && current != requested) return R.string.setting_change_failed to current
    return error to current
}

@Composable
internal fun SuPathSetting(
    enabled: Boolean,
    refreshKey: Int,
    onSavingChange: (Boolean) -> Unit,
    pathQuery: FeatureQuery<String?> = suPathQuery,
    save: (String) -> ByteArray = ::saveSuPath,
) {
    val scope = rememberCoroutineScope()
    var path by remember { mutableStateOf<String?>(null) }
    var hasReportedPath by remember { mutableStateOf(false) }
    var input by remember { mutableStateOf("") }
    var showDialog by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<Int?>(null) }
    val title = stringResource(R.string.su_compat_path_title)

    LaunchedEffect(refreshKey) {
        path = featureReads.read(pathQuery)
        if (path != null) hasReportedPath = true
    }
    if (!hasReportedPath) return

    SettingItem(
        icon = Icons.Rounded.Folder,
        title = title,
        summary = path ?: stringResource(R.string.feature_state_unavailable),
        enabled = enabled && !saving && path != null,
        onClick = {
            input = path.orEmpty()
            error = null
            showDialog = true
        },
    )

    val valid = isValidSuPath(input)
    YukiDialog(
        visible = showDialog,
        title = title,
        message = stringResource(R.string.su_compat_path_help),
        onDismissRequest = { if (!saving) showDialog = false },
        confirmText = stringResource(R.string.app_profile_template_save),
        confirmEnabled = enabled && valid && !saving,
        onConfirm = {
            val requested = input
            saving = true
            onSavingChange(true)
            scope.launch(start = CoroutineStart.UNDISPATCHED) {
                withContext(NonCancellable) {
                    try {
                        val (saveError, currentPath) = featureReads.change {
                            changeSuPath(requested, save, pathQuery.load)
                        }
                        if (currentPath != null || saveError == null) path = currentPath
                        error = saveError
                        if (error == null) {
                            showDialog = false
                        }
                    } finally {
                        saving = false
                        onSavingChange(false)
                    }
                }
            }
        },
        dismissText = stringResource(R.string.cancel),
        onDismissAction = { if (!saving) showDialog = false },
        neutralText = stringResource(R.string.su_compat_path_reset),
        onNeutralAction = {
            if (!saving) {
                input = DEFAULT_SU_PATH
                error = null
            }
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = CouiDialogDefaults.contentPadding),
        ) {
            Spacer(Modifier.height(4.dp))
            YukiTextField(
                value = input,
                onValueChange = { input = it; error = null },
                modifier = Modifier.fillMaxWidth(),
                enabled = !saving,
                singleLine = true,
                title = title,
                label = { Text(title) },
                isError = !valid || error != null,
                supportingText = if (!valid) {
                    { Text(stringResource(R.string.su_compat_path_invalid)) }
                } else {
                    null
                },
            )
            error?.let { message ->
                Spacer(Modifier.height(6.dp))
                Text(
                    stringResource(message),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}
