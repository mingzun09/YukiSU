package org.rouyashiki.yukisu.ui.component.profile

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import org.rouyashiki.yukisu.Natives
import org.rouyashiki.yukisu.R
import org.rouyashiki.yukisu.profile.Capabilities
import org.rouyashiki.yukisu.profile.Groups
import org.rouyashiki.yukisu.ui.component.SuperDropdown
import org.rouyashiki.yukisu.ui.component.rememberCustomDialog
import org.rouyashiki.yukisu.ui.kit.YukiDialog
import org.rouyashiki.yukisu.ui.kit.yukiDialogVerticalScroll
import com.itos.coui.dialog.CouiDialogDefaults
import org.rouyashiki.yukisu.ui.component.performClickHapticFeedback
import org.rouyashiki.yukisu.ui.kit.YukiBadge
import org.rouyashiki.yukisu.ui.kit.YukiCard
import org.rouyashiki.yukisu.ui.kit.YukiCardVariant
import org.rouyashiki.yukisu.ui.kit.YukiItemPosition
import org.rouyashiki.yukisu.ui.kit.YukiListItem
import org.rouyashiki.yukisu.ui.kit.YukiMultiChoiceDialog
import org.rouyashiki.yukisu.ui.kit.YukiSingleChoiceOption
import org.rouyashiki.yukisu.ui.kit.YukiSwitchItem
import org.rouyashiki.yukisu.ui.kit.YukiStateTextField
import org.rouyashiki.yukisu.ui.kit.YukiTextField
import org.rouyashiki.yukisu.ui.util.isSepolicyValid

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RootProfileConfig(
    modifier: Modifier = Modifier,
    fixedName: Boolean,
    profile: Natives.Profile,
    onProfileChange: (Natives.Profile) -> Unit,
) {
    Column(modifier = modifier) {
        if (!fixedName) {
            YukiTextField(
                title = stringResource(R.string.profile_name),
                value = profile.name,
                onValueChange = { onProfileChange(profile.copy(name = it)) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
            )
        }

        UidPanel(uid = profile.uid, label = "uid", onUidChange = {
            onProfileChange(
                profile.copy(
                    uid = it,
                    rootUseDefault = false
                )
            )
        })

        UidPanel(uid = profile.gid, label = "gid", onUidChange = {
            onProfileChange(
                profile.copy(
                    gid = it,
                    rootUseDefault = false
                )
            )
        })

        val selectedGroups = profile.groups.ifEmpty { listOf(0) }.let { e ->
            e.mapNotNull { g ->
                Groups.entries.find { it.gid == g }
            }
        }
        GroupsPanel(selectedGroups) {
            onProfileChange(
                profile.copy(
                    groups = it.map { group -> group.gid }.ifEmpty { listOf(0) },
                    rootUseDefault = false
                )
            )
        }

        val selectedCaps = profile.capabilities.mapNotNull { e ->
            Capabilities.entries.find { it.cap == e }
        }

        CapsPanel(selectedCaps) {
            onProfileChange(
                profile.copy(
                    capabilities = it.map { cap -> cap.cap },
                    rootUseDefault = false
                )
            )
        }

        SuperDropdown(
            title = stringResource(R.string.profile_namespace),
            items = listOf(
                stringResource(R.string.profile_namespace_inherited),
                stringResource(R.string.profile_namespace_global),
                stringResource(R.string.profile_namespace_individual),
            ),
            selectedIndex = profile.namespace,
            onSelectedIndexChange = {
                onProfileChange(profile.copy(namespace = it, rootUseDefault = false))
            },
        )

        SELinuxPanel(profile = profile, onSELinuxChange = { domain, rules ->
            onProfileChange(
                profile.copy(
                    context = domain,
                    rules = rules,
                    rootUseDefault = false
                )
            )
        })

        // Seed uncustomized profiles from the global no-new-privileges default.
        val noNewPrivs = if (profile.rootUseDefault) {
            Natives.isDefaultNoNewPrivsEnabled()
        } else {
            profile.flags and Natives.FLAG_KSU_NO_NEW_PRIVS != 0L
        }
        YukiSwitchItem(
            title = stringResource(R.string.profile_no_new_privs),
            summary = stringResource(R.string.profile_no_new_privs_summary),
            checked = noNewPrivs,
            position = YukiItemPosition.Only,
            onCheckedChange = { checked ->
                val newFlags = if (checked) {
                    profile.flags or Natives.FLAG_KSU_NO_NEW_PRIVS
                } else {
                    profile.flags and Natives.FLAG_KSU_NO_NEW_PRIVS.inv()
                }
                onProfileChange(
                    profile.copy(flags = newFlags, rootUseDefault = false),
                )
            },
        )

    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun GroupsPanel(selected: List<Groups>, closeSelection: (selection: Set<Groups>) -> Unit) {
    val selectGroupsDialog = rememberCustomDialog { dismiss: () -> Unit ->
        val feedbackView = LocalView.current
        val groups = Groups.entries.toTypedArray().sortedWith(
            compareBy<Groups> { if (selected.contains(it)) 0 else 1 }
                .then(compareBy {
                    when (it) {
                        Groups.ROOT -> 0
                        Groups.SYSTEM -> 1
                        Groups.SHELL -> 2
                        else -> Int.MAX_VALUE
                    }
                })
                .then(compareBy { it.name })

        )
        val options = groups.map { value ->
            YukiSingleChoiceOption(
                value = value,
                title = value.display,
                subtitle = value.desc,
            )
        }
        YukiMultiChoiceDialog(
            visible = true,
            title = stringResource(R.string.profile_groups),
            options = options,
            initialSelection = selected.toSet(),
            maxChoices = 32, // Kernel only supports 32 groups at most
            onConfirm = { picked ->
                feedbackView.performClickHapticFeedback()
                closeSelection(picked)
            },
            onDismissRequest = dismiss,
        )
    }

    YukiCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        variant = YukiCardVariant.Outlined,
        onClick = { selectGroupsDialog.show() },
        contentPadding = PaddingValues(16.dp),
    ) {
        Text(stringResource(R.string.profile_groups))
        Spacer(Modifier.height(6.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            selected.forEach { group ->
                YukiBadge(text = group.display)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun CapsPanel(
    selected: Collection<Capabilities>,
    closeSelection: (selection: Set<Capabilities>) -> Unit
) {
    val selectCapabilitiesDialog = rememberCustomDialog { dismiss ->
        val feedbackView = LocalView.current
        val caps = Capabilities.entries.toTypedArray().sortedWith(
            compareBy<Capabilities> { if (selected.contains(it)) 0 else 1 }
                .then(compareBy { it.name })
        )
        val options = caps.map { value ->
            YukiSingleChoiceOption(
                value = value,
                title = value.display,
                subtitle = value.desc,
            )
        }
        YukiMultiChoiceDialog(
            visible = true,
            title = stringResource(R.string.profile_capabilities),
            options = options,
            initialSelection = selected.toSet(),
            onConfirm = { picked ->
                feedbackView.performClickHapticFeedback()
                closeSelection(picked)
            },
            onDismissRequest = dismiss,
        )
    }

    YukiCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        variant = YukiCardVariant.Outlined,
        onClick = { selectCapabilitiesDialog.show() },
        contentPadding = PaddingValues(16.dp),
    ) {
        Text(stringResource(R.string.profile_capabilities))
        Spacer(Modifier.height(6.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            selected.forEach { group ->
                YukiBadge(text = group.display)
            }
        }
    }
}

@Composable
private fun UidPanel(uid: Int, label: String, onUidChange: (Int) -> Unit) {
    var isError by remember { mutableStateOf(false) }
    var lastValidUid by remember { mutableIntStateOf(uid) }
    val keyboardController = LocalSoftwareKeyboardController.current

    YukiTextField(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        title = label,
        value = uid.toString(),
        isError = isError,
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Number,
            imeAction = ImeAction.Done,
        ),
        onKeyboardAction = { keyboardController?.hide() },
        onValueChange = {
            if (it.isEmpty()) {
                onUidChange(0)
                return@YukiTextField
            }
            val valid = isTextValidUid(it)
            val targetUid = if (valid) it.toInt() else lastValidUid
            if (valid) lastValidUid = it.toInt()
            onUidChange(targetUid)
            isError = !valid
        },
    )
}

private val selinuxDomainPattern = Regex("^[a-z_]+:[a-z0-9_]+:[a-z0-9_]+(:[a-z0-9_]+)?$")

@Composable
internal fun ProfileSelinuxDialog(
    initialDomain: String,
    initialRules: String,
    onDismiss: () -> Unit,
    onConfirm: (String, String) -> Unit,
    validateRules: suspend (String) -> Boolean = ::isSepolicyValid,
) {
    val domain = rememberTextFieldState(initialDomain)
    val rules = rememberTextFieldState(initialRules)
    val draftDomain = domain.text.toString()
    val draftRules = rules.text.toString()
    val domainValid = selinuxDomainPattern.matches(draftDomain)
    var rulesValid by remember(draftRules) { mutableStateOf<Boolean?>(if (draftRules.isBlank()) true else null) }
    LaunchedEffect(draftRules) {
        if (draftRules.isNotBlank()) {
            delay(250)
            rulesValid = validateRules(draftRules)
        }
    }

    YukiDialog(
        visible = true,
        title = stringResource(R.string.profile_selinux_context),
        onDismissRequest = onDismiss,
        confirmText = stringResource(R.string.confirm),
        confirmEnabled = domainValid && rulesValid == true,
        onConfirm = {
            if (domain.text.toString() == draftDomain && rules.text.toString() == draftRules &&
                domainValid && rulesValid == true
            ) {
                onConfirm(draftDomain, draftRules)
            }
        },
        dismissText = stringResource(R.string.cancel),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = CouiDialogDefaults.contentPadding)
                .yukiDialogVerticalScroll(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            YukiStateTextField(
                state = domain,
                modifier = Modifier.fillMaxWidth(),
                title = stringResource(R.string.profile_selinux_domain),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii, imeAction = ImeAction.Next),
                minLines = 1,
                maxLines = 1,
                isError = !domainValid,
                supportingText = if (domainValid) null else {
                    { Text(stringResource(R.string.profile_selinux_domain_format)) }
                },
            )
            YukiStateTextField(
                state = rules,
                modifier = Modifier.fillMaxWidth(),
                title = stringResource(R.string.profile_selinux_rules),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
                minLines = 3,
                maxLines = 10,
                isError = rulesValid == false,
                supportingText = if (rulesValid == false) {
                    { Text(stringResource(R.string.profile_selinux_rules_invalid)) }
                } else null,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SELinuxPanel(
    profile: Natives.Profile,
    onSELinuxChange: (domain: String, rules: String) -> Unit
) {
    val editSELinuxDialog = rememberCustomDialog { dismiss ->
        val feedbackView = LocalView.current
        ProfileSelinuxDialog(
            initialDomain = profile.context,
            initialRules = profile.rules,
            onDismiss = dismiss,
            onConfirm = { domain, rules ->
                feedbackView.performClickHapticFeedback()
                onSELinuxChange(domain, rules)
                dismiss()
            },
        )
    }

    YukiListItem(
        title = stringResource(R.string.profile_selinux_context),
        subtitle = profile.context,
        position = YukiItemPosition.Only,
        onClick = { editSELinuxDialog.show() },
    )
}

@Preview
@Composable
private fun RootProfileConfigPreview() {
    var profile by remember { mutableStateOf(Natives.Profile("")) }
    RootProfileConfig(fixedName = true, profile = profile) {
        profile = it
    }
}

internal fun isTextValidUid(text: String): Boolean {
    return text.all(Char::isDigit) && text.toIntOrNull() != null
}
