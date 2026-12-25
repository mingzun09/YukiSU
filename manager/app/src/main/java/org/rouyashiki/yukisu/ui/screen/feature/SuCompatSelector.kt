package org.rouyashiki.yukisu.ui.screen.feature

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.RemoveModerator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import org.rouyashiki.yukisu.R
import org.rouyashiki.yukisu.ui.kit.YukiSingleChoiceDialog
import org.rouyashiki.yukisu.ui.kit.YukiSingleChoiceOption
import org.rouyashiki.yukisu.ui.screen.SettingItem

@Composable
internal fun SuCompatSelector(
    selected: SuCompatMode?,
    enabled: Boolean,
    ksmSupported: Boolean,
    loading: Boolean = false,
    forced: Boolean = false,
    managed: Boolean = false,
    onSelect: (SuCompatMode) -> Unit,
) {
    var showDialog by remember { mutableStateOf(false) }
    val labels = listOf(
        stringResource(R.string.su_compat_off),
        stringResource(R.string.su_compat_traditional),
        stringResource(R.string.su_compat_ksm),
    )
    val title = stringResource(R.string.su_compat_title)

    SettingItem(
        icon = Icons.Rounded.RemoveModerator,
        title = title,
        summary = when {
            forced -> stringResource(R.string.feature_status_forced_summary)
            managed -> stringResource(R.string.feature_status_managed_summary)
            loading -> null
            selected == null -> stringResource(R.string.feature_state_unavailable)
            else -> labels[selected.ordinal]
        },
        enabled = enabled,
        onClick = { showDialog = true },
    )

    val options = SuCompatMode.entries
        .filter { it != SuCompatMode.KSM || ksmSupported }
        .map { mode -> YukiSingleChoiceOption(value = mode, title = labels[mode.ordinal]) }

    YukiSingleChoiceDialog(
        visible = showDialog && enabled,
        title = title,
        options = options,
        selectedValue = selected,
        onSelect = { mode ->
            showDialog = false
            onSelect(mode)
        },
        onDismissRequest = { showDialog = false },
        dismissText = stringResource(R.string.cancel),
    )
}
