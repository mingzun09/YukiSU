package org.rouyashiki.yukisu.ui.component.profile

import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.NavigateNext
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Fence
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.res.stringResource
import org.rouyashiki.yukisu.Natives
import org.rouyashiki.yukisu.R
import org.rouyashiki.yukisu.ui.component.YukiIcon
import org.rouyashiki.yukisu.ui.kit.YukiItemPosition
import org.rouyashiki.yukisu.ui.kit.YukiListItem
import org.rouyashiki.yukisu.ui.kit.YukiMenuEntry
import org.rouyashiki.yukisu.ui.kit.YukiMenuItem
import org.rouyashiki.yukisu.ui.util.listAppProfileTemplates
import org.rouyashiki.yukisu.ui.util.setSepolicy
import org.rouyashiki.yukisu.ui.viewmodel.getTemplateInfoById

@Composable
fun TemplateConfig(
    profile: Natives.Profile,
    onViewTemplate: (id: String) -> Unit = {},
    onManageTemplate: () -> Unit = {},
    onProfileChange: (Natives.Profile) -> Unit,
) {
    var template by rememberSaveable { mutableStateOf(profile.rootTemplate ?: "") }
    val profileTemplates = listAppProfileTemplates()

    if (profileTemplates.isEmpty()) {
        YukiListItem(
            title = stringResource(R.string.profile_template),
            value = "None",
            icon = Icons.Filled.Fence,
            position = YukiItemPosition.Only,
            onClick = onManageTemplate,
            trailingContent = {
                IconButton(onClick = onManageTemplate) {
                    YukiIcon(Icons.Filled.Add, contentDescription = null)
                }
            },
        )
        return
    }

    Row(verticalAlignment = Alignment.CenterVertically) {
        YukiMenuItem(
            title = stringResource(R.string.profile_template),
            entries = profileTemplates.map { tid ->
                YukiMenuEntry(
                    value = tid,
                    title = tid,
                    selected = tid == template,
                )
            },
            selectedLabel = template.ifEmpty { "None" },
            icon = Icons.Filled.Fence,
            position = YukiItemPosition.Only,
            onSelect = { tid ->
                val templateInfo = getTemplateInfoById(tid) ?: return@YukiMenuItem
                template = tid
                if (setSepolicy(tid, templateInfo.rules.joinToString("\n"))) {
                    onProfileChange(
                        profile.copy(
                            rootTemplate = tid,
                            rootUseDefault = false,
                            uid = templateInfo.uid,
                            gid = templateInfo.gid,
                            groups = templateInfo.groups,
                            capabilities = templateInfo.capabilities,
                            context = templateInfo.context,
                            namespace = templateInfo.namespace,
                            flags = templateInfo.flags,
                        ),
                    )
                }
            },
        )
    }
    if (template.isNotEmpty() && template in profileTemplates) {
        YukiListItem(
            title = template,
            subtitle = stringResource(R.string.app_profile_template_view),
            position = YukiItemPosition.Only,
            onClick = { onViewTemplate(template) },
            trailingContent = {
                YukiIcon(Icons.AutoMirrored.Filled.NavigateNext, contentDescription = null)
            },
        )
    }
}
