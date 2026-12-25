package org.rouyashiki.yukisu.ui.kasumi

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Subject
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FolderOff
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AssistChip
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.rouyashiki.yukisu.R
import org.rouyashiki.yukisu.ui.component.YukiIcon
import org.rouyashiki.yukisu.ui.kasumi.util.KasumiUiAdapter as Controller
import org.rouyashiki.yukisu.ui.kit.YukiButton
import org.rouyashiki.yukisu.ui.kit.YukiButtonStyle
import org.rouyashiki.yukisu.ui.kit.YukiCard
import org.rouyashiki.yukisu.ui.kit.YukiCardVariant
import org.rouyashiki.yukisu.ui.kit.YukiControlGroup
import org.rouyashiki.yukisu.ui.kit.YukiItemPosition
import org.rouyashiki.yukisu.ui.kit.YukiMenuEntry
import org.rouyashiki.yukisu.ui.kit.YukiMenuItem
import org.rouyashiki.yukisu.ui.kit.YukiSection
import org.rouyashiki.yukisu.ui.kit.YukiSectionDivider
import org.rouyashiki.yukisu.ui.kit.YukiSegmentedControl
import org.rouyashiki.yukisu.ui.kit.YukiShapes
import org.rouyashiki.yukisu.ui.kit.YukiTextField
import org.rouyashiki.yukisu.ui.kit.yukiVerticalScroll
import org.rouyashiki.yukisu.ui.motion.YukiExpandArrow
import org.rouyashiki.yukisu.ui.motion.YukiExpandableContent
import org.rouyashiki.yukisu.ui.util.SnackbarController

@Composable
internal fun SettingsTab(
    config: Controller.KagamiConfig,
    kasumiStatus: Controller.KasumiStatus,
    features: Controller.FeaturesResult?,
    snackbarHostState: SnackbarController,
    controlsEnabled: Boolean,
    runtimeApplyPending: Boolean,
    hideDraftPath: String,
    hideDraftBypass: Boolean,
    onHideDraftPathChange: (String) -> Unit,
    onHideDraftBypassChange: (Boolean) -> Unit,
    onRetryApply: () -> Unit,
    onConfigChanged: (Controller.KagamiConfig) -> Unit,
) {
    val enabled = controlsEnabled
    val mountEnabled = enabled && config.externalOwner.isEmpty()
    val kernelEnabled = enabled && kasumiStatus == Controller.KasumiStatus.AVAILABLE
    val scrollState = rememberScrollState()
    Column(
        Modifier
            .fillMaxSize()
            .yukiVerticalScroll(scrollState)
            .padding(horizontal = 0.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        ConfigSection(stringResource(R.string.kasumi_general), segmented = true) {
            if (config.externalOwner.isNotEmpty()) {
                KasumiControlGroup {
                    Text(
                        stringResource(R.string.kasumi_external_mount, config.externalOwner),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(12.dp))
                }
                YukiSectionDivider()
            }
            SettingSwitch(
                stringResource(R.string.kasumi_debug),
                stringResource(R.string.kasumi_debug_desc),
                config.debug,
                { onConfigChanged(config.copy(debug = it)) },
                enabled,
                Icons.Filled.BugReport,
                YukiItemPosition.First,
            )
            YukiSectionDivider(hasLeadingIcon = true)
            SettingSwitch(
                stringResource(R.string.kasumi_verbose),
                stringResource(R.string.kasumi_verbose_desc),
                config.verbose,
                { onConfigChanged(config.copy(verbose = it)) },
                enabled,
                Icons.AutoMirrored.Filled.Subject,
            )
            YukiSectionDivider()
            FileSystemChoice(config.fsType, mountEnabled) {
                onConfigChanged(config.copy(fsType = it))
            }
            YukiSectionDivider()
            SettingSwitch(
                "OverlayFS",
                stringResource(R.string.kasumi_backend_enable_desc),
                config.overlayfsEnabled,
                { onConfigChanged(config.copy(overlayfsEnabled = it)) },
                mountEnabled,
                Icons.Filled.Layers,
            )
            YukiSectionDivider(hasLeadingIcon = true)
            SettingSwitch(
                "Magic Mount",
                stringResource(R.string.kasumi_backend_enable_desc),
                config.magicMountEnabled,
                { onConfigChanged(config.copy(magicMountEnabled = it)) },
                mountEnabled,
                Icons.Filled.AutoFixHigh,
            )
            YukiSectionDivider()
            MountSourceInput(config.mountsource, mountEnabled) { onConfigChanged(config.copy(mountsource = it)) }
            YukiSectionDivider()
            EditableConfigPath(R.string.kasumi_tempdir, R.string.kasumi_tempdir_desc, config.tempdir, mountEnabled, true) {
                onConfigChanged(config.copy(tempdir = it))
            }
            YukiSectionDivider()
            EditableConfigPath(
                R.string.kasumi_mirror_path,
                R.string.kasumi_mirror_path_desc,
                config.mirrorPath,
                mountEnabled,
                true,
                YukiItemPosition.Last,
            ) {
                onConfigChanged(config.copy(mirrorPath = it))
            }
        }
        ConfigSection(stringResource(R.string.kasumi_advanced), segmented = true) {
            SettingSwitch(
                stringResource(R.string.kasumi_enable_title),
                stringResource(R.string.kasumi_enable_desc),
                config.kasumiEnabled,
                { onConfigChanged(config.copy(kasumiEnabled = it)) },
                kernelEnabled,
                Icons.Filled.Memory,
                YukiItemPosition.First,
            )
            YukiSectionDivider(hasLeadingIcon = true)
            SettingSwitch(
                stringResource(R.string.kasumi_kernel_debug),
                stringResource(R.string.kasumi_kernel_debug_desc),
                config.enableKernelDebug,
                { onConfigChanged(config.copy(enableKernelDebug = it)) },
                kernelEnabled,
                Icons.Filled.BugReport,
            )
            YukiSectionDivider(hasLeadingIcon = true)
            SettingSwitch(
                stringResource(R.string.kasumi_stealth),
                stringResource(R.string.kasumi_stealth_desc),
                config.enableStealth,
                { onConfigChanged(config.copy(enableStealth = it)) },
                kernelEnabled,
                Icons.Filled.VisibilityOff,
            )
            val toggles = listOf(
                FeatureToggle("mount_hide", R.string.kasumi_mount_hide, R.string.kasumi_mount_hide_desc, config.enableMountHide) { config.copy(enableMountHide = it) },
                FeatureToggle("maps_spoof", R.string.kasumi_maps_spoof, R.string.kasumi_maps_spoof_desc, config.enableMapsSpoof) { config.copy(enableMapsSpoof = it) },
                FeatureToggle("overlay_xattr_hide", R.string.kasumi_overlay_xattr, R.string.kasumi_overlay_xattr_desc, config.enableOverlayXattrHide) { config.copy(enableOverlayXattrHide = it) },
                FeatureToggle("statfs_spoof", R.string.kasumi_statfs_spoof, R.string.kasumi_statfs_spoof_desc, config.enableStatfsSpoof) { config.copy(enableStatfsSpoof = it) },
                FeatureToggle("selinux_fix", R.string.kasumi_selinux_guard, R.string.kasumi_selinux_guard_desc, config.enableSelinuxFix) { config.copy(enableSelinuxFix = it) },
            )
            toggles.forEach { toggle ->
                YukiSectionDivider(hasLeadingIcon = true)
                val supported = features?.names?.contains(toggle.capability) == true
                SettingSwitch(
                    stringResource(toggle.title),
                    stringResource(
                        when {
                            supported -> toggle.subtitle
                            toggle.checked -> R.string.kasumi_disable_unsupported
                            else -> R.string.feature_status_unsupported_summary
                        },
                    ),
                    toggle.checked,
                    { onConfigChanged(toggle.changed(it)) },
                    enabled && ((kernelEnabled && supported) || (!supported && toggle.checked)),
                    icon = when (toggle.capability) {
                        "mount_hide" -> Icons.Filled.FolderOff
                        "maps_spoof" -> Icons.Filled.Memory
                        "statfs_spoof" -> Icons.Filled.Storage
                        else -> Icons.Filled.Security
                    },
                    position = if (toggle == toggles.last() && !runtimeApplyPending) YukiItemPosition.Last else YukiItemPosition.Middle,
                )
            }
            if (runtimeApplyPending) {
                YukiSectionDivider()
                KasumiControlGroup(YukiItemPosition.Last) {
                    Text(stringResource(R.string.kasumi_apply_failed), color = MaterialTheme.colorScheme.error)
                    Spacer(Modifier.height(8.dp))
                    YukiButton(
                        onClick = onRetryApply,
                        enabled = kernelEnabled,
                        style = YukiButtonStyle.Secondary,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        YukiIcon(Icons.Filled.Refresh, null)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.kasumi_retry_apply))
                    }
                }
            }
        }
        UserHideRulesCard(
            enabled,
            features?.names?.contains("rule_bypass") == true,
            snackbarHostState,
            hideDraftPath,
            hideDraftBypass,
            onHideDraftPathChange,
            onHideDraftBypassChange,
        )
        if (config.kernelAvailable && features?.names?.contains("maps_spoof") == true) {
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                MapsSpoofCard(snackbarHostState)
            }
        }
    }
}

@Composable
private fun FileSystemChoice(value: String, enabled: Boolean, onSelect: (String) -> Unit) {
    val options = listOf(
        "auto" to R.string.kasumi_fs_type_auto,
        "ext4" to R.string.kasumi_fs_type_ext4,
        "erofs" to R.string.kasumi_fs_type_erofs,
        "tmpfs" to R.string.kasumi_fs_type_tmpfs,
    )
    val labels = options.map { stringResource(it.second) }
    val selectedIndex = options.indexOfFirst { it.first == value }.coerceAtLeast(0)
    KasumiControlGroup(YukiItemPosition.Middle) {
        Text(
            stringResource(R.string.kasumi_fs_type_title),
            style = MaterialTheme.typography.titleMedium,
        )
        Spacer(Modifier.height(8.dp))
        YukiSegmentedControl(
            labels = labels,
            selectedIndex = selectedIndex,
            enabled = enabled,
            small = true,
            onSelected = { idx -> options.getOrNull(idx)?.first?.let(onSelect) },
        )
    }
}

private data class FeatureToggle(
    val capability: String,
    val title: Int,
    val subtitle: Int,
    val checked: Boolean,
    val changed: (Boolean) -> Controller.KagamiConfig,
)

@Composable
internal fun ConfigSection(
    title: String,
    segmented: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    YukiSection(title = title.ifEmpty { null }) {
        if (segmented) {
            content()
        } else {
            YukiControlGroup(position = YukiItemPosition.Only, content = content)
        }
    }
}

@Composable
internal fun ConfigChoice(
    title: String,
    value: String,
    values: List<String>,
    enabled: Boolean,
    position: YukiItemPosition = YukiItemPosition.Only,
    selected: (String) -> Unit,
) {
    val labels = mapOf(
        "auto" to stringResource(R.string.kasumi_mount_mode_auto),
        "kasumi" to "Kasumi",
        "overlay" to "OverlayFS",
        "magic" to "Magic Mount",
        "none" to stringResource(R.string.kasumi_mount_mode_none),
        "magisk" to "Magisk",
        "all" to stringResource(R.string.kasumi_filter_all),
        "kasumi-active" to stringResource(R.string.kasumi_filter_active),
    )
    val entries = values.map { choice ->
        YukiMenuEntry(
            value = choice,
            title = labels[choice] ?: choice,
            selected = choice == value,
        )
    }
    YukiMenuItem(
        title = title,
        entries = entries,
        selectedLabel = labels[value] ?: value,
        enabled = enabled,
        position = position,
        onSelect = selected,
    )
}

@Composable
internal fun MountSourceInput(value: String, enabled: Boolean, onSave: (String) -> Unit) {
    var draft by remember(value) { mutableStateOf(value) }
    val changed = draft != value
    val valid = draft.isNotEmpty() && draft.none { it.isWhitespace() || it.isISOControl() || it == '\\' }

    fun save() {
        if (enabled && changed && valid) onSave(draft)
    }

    KasumiControlGroup(YukiItemPosition.Middle) {
        Text(
            stringResource(R.string.kasumi_mountsource),
            style = MaterialTheme.typography.titleMedium,
        )
        Spacer(Modifier.height(6.dp))
        YukiTextField(
            value = draft,
            onValueChange = { draft = it },
            modifier = Modifier.fillMaxWidth(),
            enabled = enabled,
            singleLine = true,
            isError = changed && !valid,
            placeholder = "KSU",
            trailingIcon = if (changed) {
                {
                    IconButton(onClick = { save() }, enabled = enabled && valid) {
                        YukiIcon(Icons.Filled.Check, stringResource(R.string.kasumi_rule_save))
                    }
                }
            } else {
                null
            },
            supportingText = if (changed && !valid) {
                { Text(stringResource(R.string.kasumi_mountsource_invalid)) }
            } else {
                null
            },
            keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, imeAction = ImeAction.Done),
            onKeyboardAction = { save() },
        )
    }
}

@Composable
private fun EditableConfigPath(
    title: Int,
    subtitle: Int,
    value: String,
    enabled: Boolean,
    allowEmpty: Boolean,
    position: YukiItemPosition = YukiItemPosition.Middle,
    save: (String) -> Unit,
) {
    var draft by remember(value) { mutableStateOf(value) }
    var invalid by remember(value) { mutableStateOf(false) }
    SettingTextField(
        stringResource(title),
        stringResource(subtitle),
        draft,
        {
            draft = it
            invalid = false
        },
        {
            if (draft.startsWith('/') || (allowEmpty && draft.isEmpty())) save(draft)
            else invalid = true
        },
        enabled,
        position = position,
    )
    if (invalid) {
        Text(
            stringResource(R.string.kasumi_absolute_path),
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun UserHideRulesCard(
    enabled: Boolean,
    bypassSupported: Boolean,
    snackbar: SnackbarController,
    newPath: String,
    newBypass: Boolean,
    onNewPathChange: (String) -> Unit,
    onNewBypassChange: (Boolean) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val resources = LocalResources.current
    var states by remember { mutableStateOf(emptyList<Controller.ActiveRule>()) }
    val paths = states.map { it.src }
    var working by remember { mutableStateOf(false) }
    var draftOptionsExpanded by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        try {
            states = Controller.userHideStates()
        } catch (error: Exception) {
            if (error is CancellationException) throw error
            snackbar.showSnackbar(error.message.orEmpty())
        }
    }
    fun change(path: String, remove: Boolean, bypass: Boolean = false) {
        if (!enabled || working) return
        working = true
        scope.launch {
            try {
                val ok = if (remove) Controller.removeUserHideRule(path) else Controller.addUserHideRule(path, bypass)
                states = Controller.userHideStates()
                working = false
                if (ok) {
                    if (!remove && path == newPath.trim()) onNewPathChange("")
                } else {
                    snackbar.showSnackbar(resources.getString(R.string.operation_failed))
                }
            } catch (error: Exception) {
                working = false
                if (error is CancellationException) throw error
                snackbar.showSnackbar(error.message.orEmpty())
            } finally {
                working = false
            }
        }
    }
    fun refresh(path: String? = null) {
        if (working) return
        working = true
        scope.launch {
            try {
                val ok = when {
                    path == null -> true
                    states.find { it.src == path }?.hideState == -1 ->
                        Controller.addUserHideRule(path, states.find { it.src == path }?.bypass == true)
                    else -> Controller.retryUserHide(path)
                }
                states = Controller.userHideStates()
                working = false
                if (!ok) snackbar.showSnackbar(resources.getString(R.string.operation_failed))
            } catch (error: Exception) {
                working = false
                if (error is CancellationException) throw error
                snackbar.showSnackbar(error.message.orEmpty())
            } finally {
                working = false
            }
        }
    }
    ConfigSection(stringResource(R.string.kasumi_user_hide_title), segmented = true) {
        KasumiControlGroup(YukiItemPosition.First) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.kasumi_quick_hide), Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                IconButton(onClick = { refresh() }, enabled = !working) {
                    YukiIcon(Icons.Filled.Refresh, stringResource(R.string.kasumi_rules_refresh))
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val externalStorage = android.os.Environment.getExternalStorageDirectory()
                listOf(
                    "/dev/scene",
                    "/dev/cpuset/scene-daemon",
                    externalStorage.resolve("Download/advanced").path,
                    externalStorage.resolve("MT2").path,
                ).forEach { path ->
                    AssistChip(
                        onClick = { change(path, false) },
                        enabled = enabled && !working && path !in paths,
                        label = { Text(path) },
                    )
                }
            }
        }
        states.forEach { rule ->
            YukiSectionDivider()
            key(rule.src) {
                var expanded by rememberSaveable { mutableStateOf(false) }
                val expansionState = stringResource(if (expanded) R.string.motion_expanded else R.string.motion_collapsed)
                KasumiControlGroup(YukiItemPosition.Middle) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Row(
                            Modifier
                                .weight(1f)
                                .heightIn(min = 56.dp)
                                .clip(YukiShapes.small())
                                .semantics { stateDescription = expansionState }
                                .clickable(role = Role.Button, onClickLabel = hideOptionsAction(expanded)) { expanded = !expanded }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    rule.src,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontFamily = FontFamily.Monospace,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (rule.hideState != null) {
                                        Text(
                                            userHideStatus(rule),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (rule.hideState == 3) {
                                                MaterialTheme.colorScheme.error
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                        )
                                    }
                                    if (rule.bypass) {
                                        Text(
                                            stringResource(R.string.kasumi_hide_scope_global),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                }
                            }
                            HideOptionsArrow(expanded)
                        }
                        IconButton(onClick = { change(rule.src, true) }, enabled = enabled && !working) {
                            YukiIcon(Icons.Filled.Delete, stringResource(R.string.kasumi_user_hide_remove))
                        }
                    }
                    HideOptionsExpansion(expanded) {
                        KasumiBypassSwitch(
                            rule.bypass,
                            { change(rule.src, false, it) },
                            enabled && !working && (bypassSupported || rule.bypass),
                        )
                        if (rule.hideState == 3 || rule.hideState == 0 || rule.hideState == -1) {
                            YukiButton(
                                onClick = { refresh(rule.src) },
                                enabled = enabled && !working,
                                style = YukiButtonStyle.Text,
                            ) {
                                YukiIcon(Icons.Filled.Refresh, null, Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(stringResource(R.string.kasumi_hide_retry))
                            }
                        }
                    }
                }
            }
        }
        YukiSectionDivider()
        KasumiControlGroup(YukiItemPosition.Last) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                YukiTextField(
                    value = newPath,
                    onValueChange = onNewPathChange,
                    modifier = Modifier.weight(1f),
                    enabled = enabled && !working,
                    singleLine = true,
                    placeholder = stringResource(R.string.kasumi_user_hide_placeholder),
                )
                YukiButton(
                    onClick = { change(newPath.trim(), false, newBypass) },
                    enabled = enabled && !working && newPath.startsWith('/') && newPath != "/system/bin/su",
                    style = YukiButtonStyle.Primary,
                ) {
                    Text(stringResource(R.string.kasumi_user_hide_add))
                }
            }
            val expansionState = stringResource(if (draftOptionsExpanded) R.string.motion_expanded else R.string.motion_collapsed)
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(YukiShapes.small())
                    .semantics { stateDescription = expansionState }
                    .clickable(role = Role.Button, onClickLabel = hideOptionsAction(draftOptionsExpanded)) {
                        draftOptionsExpanded = !draftOptionsExpanded
                    }
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(stringResource(R.string.kasumi_hide_options), Modifier.weight(1f), style = MaterialTheme.typography.labelLarge)
                Text(
                    stringResource(if (newBypass) R.string.kasumi_hide_scope_global else R.string.kasumi_hide_scope_policy),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (newBypass) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
                HideOptionsArrow(draftOptionsExpanded)
            }
            HideOptionsExpansion(draftOptionsExpanded) {
                KasumiBypassSwitch(
                    newBypass,
                    onNewBypassChange,
                    enabled && !working && bypassSupported,
                    label = stringResource(R.string.kasumi_hide_draft_bypass),
                )
                Text(
                    stringResource(if (bypassSupported) R.string.kasumi_hide_draft_summary else R.string.kasumi_rule_bypass_unavailable),
                    Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun hideOptionsAction(expanded: Boolean): String =
    stringResource(if (expanded) R.string.kasumi_hide_collapse_options else R.string.kasumi_hide_expand_options)

@Composable
private fun HideOptionsArrow(expanded: Boolean) {
    YukiExpandArrow(expanded, tint = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun HideOptionsExpansion(expanded: Boolean, content: @Composable ColumnScope.() -> Unit) {
    YukiExpandableContent(visible = expanded) {
        Column(Modifier.fillMaxWidth().padding(top = 4.dp), content = content)
    }
}

@Composable
internal fun userHideStatus(rule: Controller.ActiveRule): String = when (rule.hideState) {
    -1 -> stringResource(R.string.kasumi_hide_saved)
    0 -> stringResource(R.string.kasumi_hide_pending)
    1 -> stringResource(R.string.kasumi_hide_binding)
    2 -> stringResource(R.string.kasumi_hide_bound)
    4 -> stringResource(R.string.kasumi_hide_suspended)
    else -> when (rule.hideError) {
        -13, -1 -> stringResource(R.string.kasumi_hide_permission)
        -95 -> stringResource(R.string.kasumi_hide_unsupported)
        else -> stringResource(R.string.kasumi_hide_error, -rule.hideError)
    }
}

@Composable
internal fun KernelHooksCard(hooks: String) {
    if (hooks.isEmpty()) return
    var expanded by rememberSaveable { mutableStateOf(false) }
    val expansionState = stringResource(if (expanded) R.string.motion_expanded else R.string.motion_collapsed)
    val expansionAction = stringResource(if (expanded) R.string.collapse_menu else R.string.expand_menu)
    YukiCard(
        modifier = Modifier.fillMaxWidth(),
        variant = YukiCardVariant.Filled,
        shape = kasumiCardShape(),
        contentPadding = PaddingValues(16.dp),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .semantics { stateDescription = expansionState }
                .clickable(role = Role.Button, onClickLabel = expansionAction) { expanded = !expanded },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(R.string.kasumi_kernel_hooks),
                Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Normal,
            )
            YukiExpandArrow(expanded)
        }
        YukiExpandableContent(visible = expanded, large = true) {
            Text(
                hooks,
                Modifier.padding(top = 8.dp),
                fontFamily = FontFamily.Monospace,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}
