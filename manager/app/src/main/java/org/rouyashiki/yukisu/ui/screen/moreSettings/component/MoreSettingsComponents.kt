package org.rouyashiki.yukisu.ui.screen.moreSettings.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import org.rouyashiki.yukisu.ui.kit.YukiControlGroup
import org.rouyashiki.yukisu.ui.kit.YukiItemPosition
import org.rouyashiki.yukisu.ui.kit.YukiListItem
import org.rouyashiki.yukisu.ui.kit.YukiSection
import org.rouyashiki.yukisu.ui.kit.YukiSectionDivider
import org.rouyashiki.yukisu.ui.kit.YukiSwitchItem

enum class MoreSettingsItemPosition(val index: Int, val count: Int) {
    First(0, 3),
    Middle(1, 3),
    Last(2, 3),
    Only(0, 1);

    fun toYukiPosition(): YukiItemPosition = when (this) {
        First -> YukiItemPosition.First
        Middle -> YukiItemPosition.Middle
        Last -> YukiItemPosition.Last
        Only -> YukiItemPosition.Only
    }
}

@Composable
fun SettingsCard(
    title: String,
    icon: ImageVector? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    YukiSection(
        title = title,
        icon = icon,
        content = content,
    )
}

@Composable
fun SettingItem(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    groupPosition: MoreSettingsItemPosition = MoreSettingsItemPosition.Middle,
    onClick: () -> Unit,
    iconTint: Color = Color.Unspecified,
    trailingContent: (@Composable () -> Unit)? = null,
) {
    YukiListItem(
        title = title,
        subtitle = subtitle,
        icon = icon,
        iconTint = iconTint,
        position = groupPosition.toYukiPosition(),
        onClick = onClick,
        trailingContent = trailingContent,
    )
}

@Composable
fun SwitchSettingItem(
    icon: ImageVector,
    title: String,
    summary: String? = null,
    checked: Boolean,
    enabled: Boolean = true,
    groupPosition: MoreSettingsItemPosition = MoreSettingsItemPosition.Middle,
    onChange: (Boolean) -> Unit,
) {
    YukiSwitchItem(
        title = title,
        checked = checked,
        onCheckedChange = onChange,
        summary = summary,
        icon = icon,
        enabled = enabled,
        position = groupPosition.toYukiPosition(),
    )
}

@Composable
fun SettingsControlGroup(
    groupPosition: MoreSettingsItemPosition = MoreSettingsItemPosition.Middle,
    content: @Composable ColumnScope.() -> Unit,
) {
    YukiControlGroup(
        position = groupPosition.toYukiPosition(),
        content = content,
    )
}

@Composable
fun SettingsDivider() {
    YukiSectionDivider(hasLeadingIcon = true, showInMd3e = false)
}

@Composable
fun ColorCircle(
    color: Color,
    isSelected: Boolean,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(20.dp)
            .clip(CircleShape)
            .background(color)
            .then(
                if (isSelected) {
                    Modifier.border(
                        width = 2.dp,
                        color = MaterialTheme.colorScheme.primary,
                        shape = CircleShape,
                    )
                } else {
                    Modifier
                },
            ),
    )
}
