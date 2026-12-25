package org.rouyashiki.yukisu.ui.component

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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.itos.coui.dialog.CouiDialogDefaults
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.rouyashiki.yukisu.Natives
import org.rouyashiki.yukisu.R
import org.rouyashiki.yukisu.ui.kit.YukiDialog
import org.rouyashiki.yukisu.ui.kit.yukiDialogVerticalScroll
import org.rouyashiki.yukisu.ui.util.KasumiConflict
import org.rouyashiki.yukisu.ui.util.KasumiConflictController

@Composable
fun KasumiConflictDialog() {
    val controller = remember {
        KasumiConflictController(
            read = { withContext(Dispatchers.IO) { Natives.getKasumiConflicts()?.toList() } },
            acknowledge = { sequence ->
                withContext(Dispatchers.IO) { Natives.ackKasumiConflicts(sequence) }
            },
        )
    }
    val state by controller.state.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    LaunchedEffect(lifecycleOwner, controller) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (isActive) {
                controller.refresh()
                delay(2000)
            }
        }
    }

    YukiDialog(
        visible = state.events.isNotEmpty(),
        title = stringResource(R.string.kasumi_conflict_title),
        onDismissRequest = {},
        confirmText = stringResource(R.string.kasumi_conflict_confirm),
        confirmEnabled = !state.confirming,
        destructive = true,
        onConfirm = { scope.launch { controller.confirm() } },
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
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
            Text(stringResource(R.string.kasumi_conflict_risk))
            state.events.forEach { event ->
                val message = when (event.kind) {
                    KasumiConflict.LOADED_MODULE -> R.string.kasumi_conflict_loaded_module
                    KasumiConflict.BUILTIN_CONFIG -> R.string.kasumi_conflict_builtin_config
                    KasumiConflict.MODULE_LOAD -> R.string.kasumi_conflict_module_load
                    else -> R.string.kasumi_conflict_unknown
                }
                Text(stringResource(message, event.target))
            }
            Text(stringResource(R.string.kasumi_conflict_recovery))
            if (state.confirmationFailed) {
                Text(
                    stringResource(R.string.kasumi_conflict_ack_failed),
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}
