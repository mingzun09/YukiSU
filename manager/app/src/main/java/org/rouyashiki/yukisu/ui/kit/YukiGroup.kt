package org.rouyashiki.yukisu.ui.kit

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.itos.coui.effect.couiButtonFeedback
import com.itos.coui.icon.Icon as CouiIcon
import com.itos.coui.icons.CouiIcons
import com.itos.coui.input.CouiHapticFeedback
import com.itos.coui.input.performCouiHapticFeedback
import com.itos.coui.layout.CouiPageDefaults
import com.itos.coui.layout.Divider as CouiDivider
import com.itos.coui.layout.Footer as CouiFooter
import com.itos.coui.layout.Group as CouiGroup
import com.itos.coui.layout.Item as CouiItem
import com.itos.coui.menu.CouiMenuItem
import com.itos.coui.menu.Menu as CouiMenu
import com.itos.coui.menu.couiMenuAnchor
import com.itos.coui.menu.rememberCouiMenuAnchor
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text as CouiText
import com.itos.coui.theme.CouiTheme
import org.rouyashiki.yukisu.ui.component.YukiSwitch
import org.rouyashiki.yukisu.ui.component.toCouiIcon
import org.rouyashiki.yukisu.ui.theme.CardConfig
import org.rouyashiki.yukisu.ui.theme.CardCornerStyle
import org.rouyashiki.yukisu.ui.theme.LayoutDensity
import org.rouyashiki.yukisu.ui.theme.LocalYukiPersonalization

/**
 * Position of an item inside a [YukiSection]:
 * applies official ColorOS 17 multi-item `2.dp` top/bottom `contentPadding` +
 * `defaultMinSize(minHeight = CouiPageDefaults.rowMinHeight + 2.dp)` for [First] and [Last]
 * (omitted for [Only]), keeping press masks flush with card corners.
 */
enum class YukiItemPosition(val index: Int, val count: Int) {
    First(0, 3),
    Middle(1, 3),
    Last(2, 3),
    Only(0, 1);

    companion object {
        fun of(index: Int, count: Int): YukiItemPosition = when {
            count <= 1 -> Only
            index <= 0 -> First
            index >= count - 1 -> Last
            else -> Middle
        }
    }
}

private val CouiEdgeExtra = 2.dp

private fun couiItemContentPadding(
    position: YukiItemPosition,
    density: LayoutDensity,
): PaddingValues {
    val topExtra = if (position == YukiItemPosition.First) CouiEdgeExtra else 0.dp
    val bottomExtra = if (position == YukiItemPosition.Last) CouiEdgeExtra else 0.dp
    val baseVertical = (CouiPageDefaults.contentPadding + density.rowVerticalPaddingDelta).coerceAtLeast(6.dp)
    return PaddingValues(
        start = CouiPageDefaults.rowPadding,
        top = baseVertical + topExtra,
        end = CouiPageDefaults.rowPadding,
        bottom = baseVertical + bottomExtra,
    )
}

private fun couiItemMinHeight(
    position: YukiItemPosition,
    density: LayoutDensity,
): Dp {
    val baseMinHeight = (CouiPageDefaults.rowMinHeight + density.rowMinHeightDelta).coerceAtLeast(44.dp)
    return if (position == YukiItemPosition.First || position == YukiItemPosition.Last) {
        baseMinHeight + CouiEdgeExtra
    } else {
        baseMinHeight
    }
}

/**
 * Pure ColorOS 17 grouped card section ([CouiGroup], customizable corner radius / hairline stroke / density).
 */
@Composable
fun YukiSection(
    modifier: Modifier = Modifier,
    title: String? = null,
    @Suppress("UNUSED_PARAMETER") icon: ImageVector? = null,
    footer: String? = null,
    headerActions: @Composable RowScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    val pageColors = CouiPageDefaults.themeColors()
    val effectiveColors = if (CardConfig.isCustomBackgroundEnabled) {
        pageColors.copy(
            card = pageColors.card.copy(
                alpha = (pageColors.card.alpha * CardConfig.cardAlpha).coerceIn(0.15f, 1f),
            ),
        )
    } else {
        pageColors
    }
    val personalization = LocalYukiPersonalization.current
    val outlineStroke = yukiCardOutlineStroke()
    if (personalization.cardCornerStyle == CardCornerStyle.Standard &&
        personalization.layoutDensity == LayoutDensity.Standard &&
        outlineStroke == null
    ) {
        CouiGroup(
            modifier = modifier,
            title = title,
            footer = footer,
            headerActions = headerActions,
            colors = effectiveColors,
            content = content,
        )
        return
    }

    val shape = personalization.cardCornerStyle.cardShape
    val density = personalization.layoutDensity
    val topSpacing = if (title.isNullOrEmpty()) {
        (CouiPageDefaults.groupSpacing + density.rowVerticalPaddingDelta).coerceAtLeast(4.dp)
    } else {
        (CouiPageDefaults.categoryTopSpacing + density.rowVerticalPaddingDelta).coerceAtLeast(8.dp)
    }
    val borderMod = if (outlineStroke != null) {
        Modifier.border(outlineStroke, shape)
    } else {
        Modifier
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = topSpacing),
    ) {
        if (!title.isNullOrEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 32.dp, vertical = 8.dp)
                    .heightIn(min = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CouiText(
                    text = title,
                    kind = CouiTextKind.GroupTitle,
                    color = effectiveColors.summary,
                    modifier = Modifier
                        .weight(1f)
                        .semantics { heading() },
                    textAlign = TextAlign.Start,
                )
                headerActions()
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = CouiPageDefaults.horizontalMargin)
                .clip(shape)
                .background(effectiveColors.card)
                .then(borderMod),
            content = content,
        )
        if (!footer.isNullOrEmpty()) {
            CouiFooter(
                text = footer,
                color = effectiveColors.summary,
            )
        }
    }
}

/**
 * Hairline divider inside a [YukiSection].
 * When [hasLeadingIcon] is true, aligns cleanly with the title text edge (`56.dp`).
 */
@Composable
fun YukiSectionDivider(
    modifier: Modifier = Modifier,
    hasLeadingIcon: Boolean = false,
    startIndent: Dp = if (hasLeadingIcon) {
        CouiPageDefaults.rowPadding + CouiPageDefaults.iconSize + CouiPageDefaults.iconSpacing
    } else {
        CouiPageDefaults.rowPadding
    },
    endIndent: Dp = CouiPageDefaults.rowPadding,
    @Suppress("UNUSED_PARAMETER") showInMd3e: Boolean = false,
) {
    CouiDivider(
        modifier = modifier,
        startIndent = startIndent,
        endIndent = endIndent,
    )
}

@Composable
fun YukiSectionFooter(
    text: String,
    modifier: Modifier = Modifier,
) {
    CouiFooter(modifier = modifier, text = text)
}

/**
 * Standard ColorOS 17 clickable or display row inside a [YukiSection].
 */
@Composable
fun YukiListItem(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    value: String? = null,
    icon: ImageVector? = null,
    iconTint: Color = Color.Unspecified,
    enabled: Boolean = true,
    position: YukiItemPosition = YukiItemPosition.Middle,
    showChevron: Boolean = true,
    onClick: (() -> Unit)? = null,
    trailingContent: (@Composable () -> Unit)? = null,
) {
    val colors = CouiPageDefaults.themeColors()
    val density = LocalYukiPersonalization.current.layoutDensity
    val titleColor = if (enabled) colors.title else colors.disabled
    val summaryColor = if (enabled) colors.summary else colors.disabled
    val resolvedIconTint = when {
        !enabled -> colors.disabled
        iconTint != Color.Unspecified -> iconTint
        else -> colors.summary
    }
    CouiItem(
        modifier = modifier.defaultMinSize(minHeight = couiItemMinHeight(position, density)),
        contentPadding = couiItemContentPadding(position, density),
        icon = icon?.let {
            {
                CouiIcon(
                    imageVector = it.toCouiIcon(),
                    contentDescription = null,
                    tint = resolvedIconTint,
                    modifier = Modifier.size(22.dp),
                )
            }
        },
        summary = subtitle?.let {
            {
                CouiText(
                    text = it,
                    kind = CouiTextKind.ItemSummary,
                    color = summaryColor,
                )
            }
        },
        trailing = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (!value.isNullOrEmpty()) {
                    CouiText(
                        text = value,
                        kind = CouiTextKind.ItemValue,
                        color = summaryColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                when {
                    trailingContent != null -> trailingContent()
                    showChevron && onClick != null -> CouiIcon(
                        modifier = Modifier.size(16.dp),
                        imageVector = CouiIcons.Filled.Next,
                        contentDescription = null,
                        tint = summaryColor,
                    )
                }
            }
        },
        onClick = onClick,
        enabled = enabled,
        title = {
            CouiText(
                text = title,
                kind = CouiTextKind.ItemTitle,
                color = titleColor,
            )
        },
    )
}

/**
 * Pure COUI-Kit full-row switch item:
 * - `defaultMinSize` placed BEFORE `couiButtonFeedback` + `toggleable`
 * - Shared `MutableInteractionSource` between row and trailing `Switch`
 * - Triggers `performCouiHapticFeedback(CouiHapticFeedback.Switch)` on tap
 * - Built-in `loading` indicator on COUI Switch (and COUI arc spinner when state is null)
 */
@Composable
fun YukiSwitchItem(
    title: String,
    checked: Boolean?,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    summary: String? = null,
    icon: ImageVector? = null,
    iconTint: Color = Color.Unspecified,
    enabled: Boolean = true,
    loading: Boolean = false,
    beta: Boolean = false,
    position: YukiItemPosition = YukiItemPosition.Middle,
) {
    val interactive = enabled && checked != null && !loading
    val dark = CouiTheme.isDark
    val colors = CouiPageDefaults.themeColors(dark)
    val view = LocalView.current
    val titleColor = if (enabled) colors.title else colors.disabled
    val summaryColor = if (enabled) colors.summary else colors.disabled
    val resolvedIconTint = when {
        !enabled -> colors.disabled
        iconTint != Color.Unspecified -> iconTint
        else -> colors.summary
    }
    val interaction = remember { MutableInteractionSource() }
    val density = LocalYukiPersonalization.current.layoutDensity
    val baseMod = modifier.defaultMinSize(minHeight = couiItemMinHeight(position, density))
    val rowModifier = if (checked != null) {
        baseMod
            .couiButtonFeedback(dark, interaction, interactive, list = true)
            .toggleable(
                value = checked,
                interactionSource = interaction,
                indication = null,
                enabled = interactive,
                role = Role.Switch,
                onValueChange = { next ->
                    view.performCouiHapticFeedback(CouiHapticFeedback.Switch)
                    onCheckedChange(next)
                },
            )
    } else {
        baseMod
    }
    CouiItem(
        modifier = rowModifier,
        contentPadding = couiItemContentPadding(position, density),
        icon = icon?.let {
            {
                CouiIcon(
                    imageVector = it.toCouiIcon(),
                    contentDescription = null,
                    tint = resolvedIconTint,
                    modifier = Modifier.size(22.dp),
                )
            }
        },
        summary = summary?.let {
            {
                CouiText(
                    text = it,
                    kind = CouiTextKind.ItemSummary,
                    color = summaryColor,
                )
            }
        },
        trailing = {
            Spacer(modifier = Modifier.width(12.dp))
            when {
                checked != null -> YukiSwitch(
                    checked = checked,
                    onCheckedChange = null,
                    onDragCheckedChange = if (interactive) onCheckedChange else null,
                    enabled = enabled,
                    loading = loading,
                    interactionSource = interaction,
                )
                loading -> YukiLoadingIndicator(size = 20.dp, color = colors.accent)
                else -> Text(text = "—", color = summaryColor)
            }
        },
        enabled = interactive,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (beta) {
                    YukiBadge(text = "Beta")
                }
                CouiText(
                    text = title,
                    kind = CouiTextKind.ItemTitle,
                    color = titleColor,
                )
            }
        },
    )
}

/**
 * Pure COUI-Kit anchored row popup menu item (`hoverLocked = expanded`, `CouiIcons.Outlined.Popup`, `CouiMenu`).
 */
@Composable
fun <T> YukiMenuItem(
    title: String,
    entries: List<YukiMenuEntry<T>>,
    selectedLabel: String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    position: YukiItemPosition = YukiItemPosition.Middle,
    showSelectionCheckmark: Boolean = true,
) {
    var expanded by remember { mutableStateOf(false) }
    val dark = CouiTheme.isDark
    val colors = CouiPageDefaults.themeColors(dark)
    val anchor = rememberCouiMenuAnchor()
    val interaction = remember { MutableInteractionSource() }
    val density = LocalYukiPersonalization.current.layoutDensity
    val titleColor = if (enabled) colors.title else colors.disabled
    val summaryColor = if (enabled) colors.summary else colors.disabled
    Box(modifier = modifier.fillMaxWidth()) {
        CouiItem(
            modifier = Modifier
                .defaultMinSize(minHeight = couiItemMinHeight(position, density))
                .couiMenuAnchor(anchor)
                .couiButtonFeedback(dark, interaction, enabled, list = true, hoverLocked = expanded)
                .clickable(
                    interactionSource = interaction,
                    indication = null,
                    enabled = enabled,
                    role = Role.Button,
                    onClick = { anchor.open { expanded = true } },
                ),
            contentPadding = couiItemContentPadding(position, density),
            icon = icon?.let {
                {
                    CouiIcon(
                        imageVector = it.toCouiIcon(),
                        contentDescription = null,
                        tint = summaryColor,
                        modifier = Modifier.size(22.dp),
                    )
                }
            },
            summary = subtitle?.let {
                {
                    CouiText(
                        text = it,
                        kind = CouiTextKind.ItemSummary,
                        color = summaryColor,
                    )
                }
            },
            trailing = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    CouiText(
                        text = selectedLabel,
                        kind = CouiTextKind.ItemValue,
                        color = summaryColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    CouiIcon(
                        modifier = Modifier.size(16.dp),
                        imageVector = CouiIcons.Outlined.Popup,
                        contentDescription = null,
                        tint = summaryColor,
                    )
                }
            },
            enabled = enabled,
            title = {
                CouiText(
                    text = title,
                    kind = CouiTextKind.ItemTitle,
                    color = titleColor,
                )
            },
        )
        val couiItems = remember(entries) {
            entries.map {
                CouiMenuItem(
                    value = it.value,
                    text = it.title,
                    icon = it.icon,
                    selected = it.selected,
                    enabled = it.enabled,
                    dividerBefore = it.dividerBefore,
                )
            }
        }
        CouiMenu(
            anchor = anchor,
            expanded = expanded,
            onDismissRequest = { expanded = false },
            items = couiItems,
            showSelectionCheckmark = showSelectionCheckmark,
            onItemClick = { clicked ->
                expanded = false
                onSelect(clicked.value)
            },
        )
    }
}

/**
 * Custom content container inside a [YukiSection] (e.g. sliders, segmented controls, previews).
 */
@Composable
fun YukiControlGroup(
    modifier: Modifier = Modifier,
    @Suppress("UNUSED_PARAMETER") position: YukiItemPosition = YukiItemPosition.Middle,
    contentPadding: PaddingValues? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val density = LocalYukiPersonalization.current.layoutDensity
    val resolvedPadding = contentPadding ?: PaddingValues(
        horizontal = 16.dp,
        vertical = (12.dp + density.rowVerticalPaddingDelta).coerceAtLeast(8.dp),
    )
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(resolvedPadding),
        content = content,
    )
}
