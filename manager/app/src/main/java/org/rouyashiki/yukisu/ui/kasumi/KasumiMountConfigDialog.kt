package org.rouyashiki.yukisu.ui.kasumi

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.itos.coui.dialog.CouiDialogDefaults
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.rouyashiki.yukisu.R
import org.rouyashiki.yukisu.ui.component.YukiIcon
import org.rouyashiki.yukisu.ui.component.YukiSwitch
import org.rouyashiki.yukisu.ui.kasumi.util.KasumiManager
import org.rouyashiki.yukisu.ui.kit.YukiButton
import org.rouyashiki.yukisu.ui.kit.YukiButtonStyle
import org.rouyashiki.yukisu.ui.kit.YukiChipTabOption
import org.rouyashiki.yukisu.ui.kit.YukiChipTabRow
import org.rouyashiki.yukisu.ui.kit.YukiDialog
import org.rouyashiki.yukisu.ui.kit.yukiDialogVerticalScroll
import org.rouyashiki.yukisu.ui.kit.YukiDropdownMenu
import org.rouyashiki.yukisu.ui.kit.YukiMenuEntry
import org.rouyashiki.yukisu.ui.kit.YukiShapes
import org.rouyashiki.yukisu.ui.kit.YukiTextField
import org.rouyashiki.yukisu.ui.motion.YukiExpandArrow
import org.rouyashiki.yukisu.ui.motion.YukiExpandableContent

private val KASUMI_MOUNT_MODES = listOf("auto", "kasumi", "overlay", "magic", "none")

internal val KASUMI_MODE_COLORS = mapOf(
    "auto" to Color(0xFF1976D2),
    "kasumi" to Color(0xFF388E3C),
    "overlay" to Color(0xFFF57C00),
    "magic" to Color(0xFF7B1FA2),
    "none" to Color(0xFF616161),
)

@Composable
internal fun KasumiMountConfigDialog(
    moduleId: String,
    moduleName: String,
    initialInfo: KasumiManager.ModuleInfo?,
    kasumiAvailable: Boolean,
    globalMode: String,
    bypassSupported: Boolean = false,
    onDismiss: () -> Unit,
    onSaved: (Boolean) -> Unit,
) {
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    var error by remember { mutableStateOf<String?>(null) }
    val selectableModes = KASUMI_MOUNT_MODES.filter { it != "kasumi" || kasumiAvailable }

    var selectedMode by remember(moduleId) {
        mutableStateOf(initialInfo?.mode ?: "auto")
    }
    var rules by remember(moduleId) {
        mutableStateOf(initialInfo?.rules ?: emptyList<KasumiManager.ModuleRule>())
    }
    var moduleBypass by remember(moduleId) { mutableStateOf(initialInfo?.bypass ?: false) }
    var newBypass by remember { mutableStateOf(false) }
    var newPath by remember { mutableStateOf("") }
    var newMode by remember { mutableStateOf(if (kasumiAvailable) "kasumi" else "overlay") }
    var editingPath by remember { mutableStateOf<String?>(null) }
    var modeExpanded by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }
    var rulesExpanded by remember { mutableStateOf(false) }
    val expansionState = stringResource(if (rulesExpanded) R.string.motion_expanded else R.string.motion_collapsed)
    val expansionAction = stringResource(if (rulesExpanded) R.string.collapse_menu else R.string.expand_menu)

    val modeLabels = mapOf(
        "auto" to stringResource(R.string.kasumi_mount_mode_auto),
        "kasumi" to stringResource(R.string.kasumi_mount_mode_kasumi),
        "overlay" to stringResource(R.string.kasumi_mount_mode_overlay),
        "magic" to stringResource(R.string.kasumi_mount_mode_magic),
        "none" to stringResource(R.string.kasumi_mount_mode_none),
        "hide" to stringResource(R.string.kasumi_mount_mode_hide),
    )

    val canConfirm = !isSaving && (
        newPath.isEmpty() ||
            (newPath.startsWith('/') && rules.none { it.path == newPath.trim() && it.path != editingPath })
        )

    YukiDialog(
        visible = true,
        title = stringResource(R.string.kasumi_mount_config),
        message = moduleName,
        onDismissRequest = { if (!isSaving) onDismiss() },
        confirmText = stringResource(android.R.string.ok),
        confirmEnabled = canConfirm,
        onConfirm = {
            if (isSaving) return@YukiDialog
            isSaving = true
            scope.launch {
                val rulesToSave = if (newPath.isNotEmpty()) {
                    rules.filterNot { it.path == editingPath } +
                        KasumiManager.ModuleRule(newPath.trim(), newMode, newBypass)
                } else {
                    rules
                }
                try {
                    val result = KasumiManager.saveModule(moduleId, selectedMode, rulesToSave, moduleBypass)
                    if (result.error == null) onSaved(result.applied)
                    else error = resources.getString(R.string.kasumi_saved_apply_failed, result.error)
                } catch (e: Exception) {
                    if (e is CancellationException) throw e
                    error = e.message ?: resources.getString(R.string.operation_failed)
                } finally {
                    isSaving = false
                }
            }
        },
        dismissText = stringResource(android.R.string.cancel),
        onDismissAction = { if (!isSaving) onDismiss() },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = CouiDialogDefaults.contentPadding)
                .yukiDialogVerticalScroll(),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            if (globalMode != "auto") {
                Text(stringResource(R.string.kasumi_global_override, globalMode))
            }
            Text(
                text = stringResource(R.string.kasumi_mount_mode),
                style = MaterialTheme.typography.titleSmall,
            )
            val modeChips = selectableModes.map { mode ->
                YukiChipTabOption(
                    key = mode,
                    label = modeLabels[mode] ?: mode,
                    enabled = !isSaving,
                    icon = {
                        YukiIcon(
                            imageVector = if (selectedMode == mode) {
                                Icons.Outlined.Check
                            } else {
                                when (mode) {
                                    "kasumi" -> Icons.Outlined.Memory
                                    "overlay" -> Icons.Outlined.Layers
                                    "magic" -> Icons.Outlined.AutoFixHigh
                                    "none" -> Icons.Outlined.Block
                                    else -> Icons.Outlined.Settings
                                }
                            },
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    },
                )
            }
            YukiChipTabRow(
                items = modeChips,
                selectedKey = selectedMode,
                onSelect = { selectedMode = it },
            )

            KasumiBypassSwitch(moduleBypass, { moduleBypass = it }, !isSaving && (bypassSupported || moduleBypass))
            Text(stringResource(R.string.kasumi_rule_bypass_summary), style = MaterialTheme.typography.bodySmall)
            if (!bypassSupported) {
                Text(stringResource(R.string.kasumi_rule_bypass_unavailable), style = MaterialTheme.typography.bodySmall)
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(YukiShapes.card())
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .heightIn(min = 48.dp)
                    .semantics { stateDescription = expansionState }
                    .clickable(role = Role.Button, onClickLabel = expansionAction) {
                        rulesExpanded = !rulesExpanded
                        if (!rulesExpanded) modeExpanded = false
                    }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.kasumi_module_rules_title),
                    style = MaterialTheme.typography.titleMedium,
                )
                YukiExpandArrow(rulesExpanded)
            }

            YukiExpandableContent(visible = rulesExpanded, large = true) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    rules.forEach { rule: KasumiManager.ModuleRule ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(YukiShapes.small())
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "${rule.path} → ${rule.mode}" + if (moduleBypass || rule.bypass) {
                                    " · " + stringResource(R.string.kasumi_rule_bypass)
                                } else {
                                    ""
                                },
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            IconButton(
                                enabled = !isSaving,
                                onClick = {
                                    editingPath = rule.path
                                    newPath = rule.path
                                    newMode = rule.mode
                                    newBypass = rule.bypass
                                },
                            ) {
                                YukiIcon(Icons.Outlined.Edit, stringResource(R.string.kasumi_edit_rule))
                            }
                            IconButton(
                                enabled = !isSaving,
                                onClick = {
                                    rules = rules.filter { r -> r != rule }
                                    if (editingPath == rule.path) {
                                        editingPath = null
                                        newPath = ""
                                    }
                                },
                            ) {
                                YukiIcon(Icons.Outlined.Delete, contentDescription = null)
                            }
                        }
                    }
                    KasumiBypassSwitch(
                        moduleBypass || newBypass,
                        { newBypass = it },
                        !isSaving && !moduleBypass && (bypassSupported || newBypass),
                    )
                    YukiTextField(
                        value = newPath,
                        onValueChange = { newPath = it },
                        enabled = !isSaving,
                        isError = newPath.isNotEmpty() &&
                            (!newPath.startsWith("/") || rules.any { it.path == newPath.trim() && it.path != editingPath }),
                        placeholder = stringResource(R.string.kasumi_module_rules_placeholder),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box {
                            YukiButton(
                                enabled = !isSaving,
                                onClick = { modeExpanded = true },
                                style = YukiButtonStyle.Tonal,
                            ) {
                                Text(modeLabels[newMode] ?: newMode)
                                YukiExpandArrow(modeExpanded && rulesExpanded)
                            }
                            YukiDropdownMenu(
                                expanded = modeExpanded && rulesExpanded,
                                onDismissRequest = { modeExpanded = false },
                                items = selectableModes
                                    .filter { it != "auto" || newMode == "auto" }
                                    .map { mode ->
                                        YukiMenuEntry(
                                            value = mode,
                                            title = modeLabels[mode] ?: mode,
                                            selected = mode == newMode,
                                        )
                                    },
                                showSelectionCheckmark = true,
                                onItemClick = { clicked ->
                                    newMode = clicked.value
                                    modeExpanded = false
                                },
                            )
                        }
                        YukiButton(
                            enabled = !isSaving &&
                                newPath.startsWith('/') &&
                                rules.none { it.path == newPath.trim() && it.path != editingPath },
                            onClick = {
                                if (newPath.startsWith("/")) {
                                    rules = rules.filterNot { it.path == editingPath } +
                                        KasumiManager.ModuleRule(newPath.trim(), newMode, newBypass)
                                    newPath = ""
                                    newBypass = false
                                    editingPath = null
                                }
                            },
                            style = YukiButtonStyle.Tonal,
                        ) {
                            Text(
                                stringResource(
                                    if (editingPath == null) R.string.kasumi_module_rules_add else R.string.kasumi_rule_save,
                                ),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun KasumiBypassSwitch(
    checked: Boolean,
    onChange: (Boolean) -> Unit,
    enabled: Boolean,
    label: String? = null,
) {
    val interactionSource = remember { MutableInteractionSource() }
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(YukiShapes.small())
            .toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Switch,
                interactionSource = interactionSource,
                indication = androidx.compose.foundation.LocalIndication.current,
                onValueChange = onChange,
            )
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            label ?: stringResource(R.string.kasumi_rule_bypass),
            Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium,
        )
        YukiSwitch(checked, null, enabled = enabled, interactionSource = interactionSource)
    }
}
