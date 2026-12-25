package org.rouyashiki.yukisu.ui.component

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.rouyashiki.yukisu.ui.kit.YukiItemPosition
import org.rouyashiki.yukisu.ui.kit.YukiListItem
import org.rouyashiki.yukisu.ui.kit.YukiSingleChoiceDialog
import org.rouyashiki.yukisu.ui.kit.YukiSingleChoiceOption

@Composable
fun SuperDropdown(
    items: List<String>,
    selectedIndex: Int,
    title: String,
    summary: String? = null,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    showValue: Boolean = true,
    maxHeight: Dp? = 400.dp,
    colors: SuperDropdownColors = SuperDropdownDefaults.colors(),
    leftAction: (@Composable () -> Unit)? = null,
    onSelectedIndexChange: (Int) -> Unit,
) {
    var showDialog by remember { mutableStateOf(false) }
    val selectedItemText = items.getOrNull(selectedIndex).orEmpty()
    val actualEnabled = enabled && items.isNotEmpty()

    YukiListItem(
        title = title,
        subtitle = summary,
        value = if (showValue) selectedItemText else null,
        icon = icon,
        enabled = actualEnabled,
        position = YukiItemPosition.Only,
        onClick = { showDialog = true },
    )

    YukiSingleChoiceDialog(
        visible = showDialog && items.isNotEmpty(),
        title = title,
        options = items.mapIndexed { idx, label ->
            YukiSingleChoiceOption(value = idx, title = label)
        },
        selectedValue = selectedIndex,
        onSelect = onSelectedIndexChange,
        onDismissRequest = { showDialog = false },
    )
}

@Immutable
data class SuperDropdownColors(
    val titleColor: Color,
    val summaryColor: Color,
    val valueColor: Color,
    val iconColor: Color,
    val arrowColor: Color,
    val disabledTitleColor: Color,
    val disabledSummaryColor: Color,
    val disabledValueColor: Color,
    val disabledIconColor: Color,
    val disabledArrowColor: Color,
    val dialogBackgroundColor: Color,
    val contentColor: Color,
    val selectedContentColor: Color,
    val selectedBackgroundColor: Color,
)

object SuperDropdownDefaults {
    @Composable
    fun colors(
        titleColor: Color = MaterialTheme.colorScheme.onSurface,
        summaryColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
        valueColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
        iconColor: Color = MaterialTheme.colorScheme.primary,
        arrowColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
        disabledTitleColor: Color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
        disabledSummaryColor: Color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f),
        disabledValueColor: Color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f),
        disabledIconColor: Color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f),
        disabledArrowColor: Color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f),
        dialogBackgroundColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor: Color = MaterialTheme.colorScheme.onSurface,
        selectedContentColor: Color = MaterialTheme.colorScheme.primary,
        selectedBackgroundColor: Color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f),
    ): SuperDropdownColors = SuperDropdownColors(
        titleColor = titleColor,
        summaryColor = summaryColor,
        valueColor = valueColor,
        iconColor = iconColor,
        arrowColor = arrowColor,
        disabledTitleColor = disabledTitleColor,
        disabledSummaryColor = disabledSummaryColor,
        disabledValueColor = disabledValueColor,
        disabledIconColor = disabledIconColor,
        disabledArrowColor = disabledArrowColor,
        dialogBackgroundColor = dialogBackgroundColor,
        contentColor = contentColor,
        selectedContentColor = selectedContentColor,
        selectedBackgroundColor = selectedBackgroundColor,
    )
}
