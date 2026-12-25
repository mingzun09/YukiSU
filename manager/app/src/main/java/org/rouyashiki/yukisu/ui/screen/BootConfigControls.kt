package org.rouyashiki.yukisu.ui.screen

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.itos.coui.theme.CouiTheme
import org.rouyashiki.yukisu.R
import org.rouyashiki.yukisu.ui.component.SuperDropdown
import org.rouyashiki.yukisu.ui.kit.YukiControlGroup
import org.rouyashiki.yukisu.ui.kit.YukiItemPosition
import org.rouyashiki.yukisu.ui.kit.YukiListItem
import org.rouyashiki.yukisu.ui.kit.YukiSectionDivider
import org.rouyashiki.yukisu.ui.kit.YukiSwitchItem
import org.rouyashiki.yukisu.ui.motion.YukiExpandArrow
import org.rouyashiki.yukisu.ui.motion.YukiExpandableContent
import org.rouyashiki.yukisu.ui.motion.yukiExpansionSemantics
import org.rouyashiki.yukisu.ui.util.bootForceFeatureNames

@Composable
internal fun BootConfigControls(
    allowConfigOnly: Boolean,
    configOnly: Boolean,
    onConfigOnlyChange: (Boolean) -> Unit,
    noPreinit: Boolean,
    onNoPreinitChange: (Boolean) -> Unit,
    noCustomRc: Boolean,
    onNoCustomRcChange: (Boolean) -> Unit,
    forcedFeatures: List<String>,
    onForcedFeaturesChange: (List<String>) -> Unit,
) {
    YukiExpandableContent(visible = allowConfigOnly) {
        Column(modifier = Modifier.fillMaxWidth()) {
            YukiSwitchItem(
                title = stringResource(R.string.install_config_only),
                summary = stringResource(R.string.install_config_only_summary),
                checked = configOnly,
                onCheckedChange = onConfigOnlyChange,
                position = YukiItemPosition.Middle,
            )
            YukiSectionDivider()
        }
    }
    YukiSwitchItem(
        title = stringResource(R.string.install_disable_preinit),
        summary = stringResource(R.string.install_disable_preinit_summary),
        checked = noPreinit,
        onCheckedChange = onNoPreinitChange,
        position = YukiItemPosition.Middle,
    )
    YukiSectionDivider()
    YukiSwitchItem(
        title = stringResource(R.string.install_disable_custom_rc),
        summary = stringResource(R.string.install_disable_custom_rc_summary),
        checked = noCustomRc,
        onCheckedChange = onNoCustomRcChange,
        position = YukiItemPosition.Middle,
    )
    YukiSectionDivider()
    var expanded by rememberSaveable { mutableStateOf(false) }
    YukiListItem(
        title = stringResource(R.string.install_force_features, forcedFeatures.size),
        position = YukiItemPosition.Middle,
        showChevron = false,
        modifier = Modifier.yukiExpansionSemantics(expanded),
        onClick = { expanded = !expanded },
        trailingContent = {
            YukiExpandArrow(
                expanded = expanded,
                tint = CouiTheme.colorScheme.onSurfaceVariant,
            )
        },
    )
    YukiExpandableContent(visible = expanded, large = true) {
        Column(modifier = Modifier.fillMaxWidth()) {
            YukiControlGroup(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            ) {
                Text(
                    text = stringResource(R.string.install_force_features_summary),
                    style = MaterialTheme.typography.bodySmall,
                    color = CouiTheme.colorScheme.onSurfaceVariant,
                )
            }
            val labels = listOf(
                R.string.su_compat_title,
                R.string.install_feature_kernel_umount,
                R.string.install_feature_sulog,
                R.string.settings_adb_root,
                R.string.settings_selinux_hide,
                R.string.settings_shell_su_adb_only,
                R.string.settings_avc_spoof,
            )
            val choices = listOf(
                stringResource(R.string.install_feature_unlocked),
                stringResource(R.string.install_feature_force_on),
                stringResource(R.string.install_feature_force_off),
            )
            bootForceFeatureNames.forEachIndexed { index, name ->
                val value = forcedFeatures.firstOrNull { it.startsWith("$name=") }
                YukiSectionDivider()
                SuperDropdown(
                    title = stringResource(labels[index]),
                    items = choices,
                    selectedIndex = when (value) {
                        "$name=1" -> 1
                        "$name=0" -> 2
                        else -> 0
                    },
                    onSelectedIndexChange = { selection ->
                        val updated = forcedFeatures.filterNot { it.startsWith("$name=") }
                        onForcedFeaturesChange(
                            when (selection) {
                                1 -> updated + "$name=1"
                                2 -> updated + "$name=0"
                                else -> updated
                            },
                        )
                    },
                )
            }
        }
    }
}
