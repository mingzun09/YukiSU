package org.rouyashiki.yukisu.ui.kit

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.tappableElement
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.itos.coui.backdrop.CouiBackdrop
import com.itos.coui.effect.CouiFloatingRenderer
import com.itos.coui.effect.couiButtonFeedback
import com.itos.coui.icon.Icon as CouiIcon
import com.itos.coui.motion.couiScaleVisibility
import com.itos.coui.motion.rememberCouiScaleVisibility
import com.itos.coui.navigation.CouiNavigationBarAction
import com.itos.coui.navigation.CouiNavigationBarDefaults
import com.itos.coui.navigation.CouiNavigationItem
import com.itos.coui.navigation.NavigationBar as CouiNavigationBar
import com.itos.coui.shape.CouiCapsuleShape
import com.itos.coui.shape.CouiShape
import com.itos.coui.theme.CouiColor
import com.itos.coui.theme.CouiTheme
import org.rouyashiki.yukisu.ui.theme.LocalYukiPersonalization
import org.rouyashiki.yukisu.ui.theme.LocalYukiVisualEffects

data class YukiNavItem<T>(
    val id: T,
    val label: String,
    val couiIcon: ImageVector,
    val couiSelectedIcon: ImageVector = couiIcon,
    val selected: Boolean,
    val badgeCount: Int = 0,
    val showBadge: Boolean = true,
    val isUpdateBadge: Boolean = false,
)

data class YukiNavAccessoryAction(
    val icon: ImageVector,
    val contentDescription: String,
    val visible: Boolean = true,
    val colored: Boolean = false,
    val onClick: () -> Unit,
)

/**
 * Pure ColorOS 17 (COUI-Kit) Primary Navigation Chrome:
 * - Compact phone (API 34+ & visualBlurEnabled): genuine [com.itos.coui.navigation.NavigationBar]
 *   with live [CouiBackdrop] glass blur, sliding selection capsule, drag-to-switch haptics, and
 *   standard full capsule width (reclaiming COUI's unused 136.dp accessory slots when no side
 *   actions are attached so 5-tab labels never squeeze or truncate).
 * - Compact phone (API 31–33 / visualBlurEnabled == false / shader fallback): crisp ColorOS 17
 *   capsule navigation bar with COUI scale visibility.
 * - Large screen (>= 600.dp): ColorOS 17 side navigation rail.
 */
@Composable
fun <T> YukiNavigationChrome(
    items: List<YukiNavItem<T>>,
    vertical: Boolean,
    onSelect: (YukiNavItem<T>) -> Unit,
    modifier: Modifier = Modifier,
    visible: Boolean = true,
    showLabels: Boolean = LocalYukiPersonalization.current.navBarStyle.showLabels,
    pagerState: PagerState? = null,
    leftAction: YukiNavAccessoryAction? = null,
    rightAction: YukiNavAccessoryAction? = null,
    backdrop: CouiBackdrop? = null,
) {
    if (items.isEmpty()) return
    if (vertical) {
        CouiSideNavigationRail(
            items = items,
            showLabels = showLabels,
            onSelect = onSelect,
            modifier = modifier,
        )
    } else {
        CouiBottomNavigationChrome(
            items = items,
            visible = visible,
            showLabels = showLabels,
            pagerState = pagerState,
            leftAction = leftAction,
            rightAction = rightAction,
            backdrop = backdrop,
            onSelect = onSelect,
            modifier = modifier,
        )
    }
}

private val CouiAccessoryReservation = 136.dp

@Composable
private fun <T> CouiBottomNavigationChrome(
    items: List<YukiNavItem<T>>,
    visible: Boolean,
    showLabels: Boolean,
    pagerState: PagerState?,
    leftAction: YukiNavAccessoryAction?,
    rightAction: YukiNavAccessoryAction?,
    backdrop: CouiBackdrop?,
    onSelect: (YukiNavItem<T>) -> Unit,
    modifier: Modifier = Modifier,
) {
    val selectedIndex = items.indexOfFirst { it.selected }.coerceIn(items.indices)
    val hasAmbientBackdrop = LocalYukiHasCouiBackdrop.current
    val visualEffects = LocalYukiVisualEffects.current
    val renderer = remember {
        if (Build.VERSION.SDK_INT >= 34) runCatching { CouiFloatingRenderer() }.getOrNull() else null
    }

    if (visualEffects.visualBlurEnabled &&
        supportsCouiFloatingEffects() &&
        (backdrop != null || hasAmbientBackdrop) &&
        renderer != null &&
        canUseCouiDisplayEffects()
    ) {
        val itemDescriptors = items.map { item ->
            Triple(item.label, item.couiIcon, item.couiSelectedIcon)
        }
        val couiItems = remember(itemDescriptors) {
            itemDescriptors.map { (label, icon, selectedIcon) ->
                CouiNavigationItem(
                    title = label,
                    icon = icon,
                    selectedIcon = selectedIcon,
                )
            }
        }
        val couiLeft = leftAction?.let { act ->
            CouiNavigationBarAction(
                icon = act.icon,
                contentDescription = act.contentDescription,
                visible = act.visible,
                style = if (act.colored) {
                    CouiNavigationBarDefaults.coloredActionStyle()
                } else {
                    CouiNavigationBarDefaults.transparentActionStyle()
                },
                onClick = act.onClick,
            )
        }
        val couiRight = rightAction?.let { act ->
            CouiNavigationBarAction(
                icon = act.icon,
                contentDescription = act.contentDescription,
                visible = act.visible,
                style = if (act.colored) {
                    CouiNavigationBarDefaults.coloredActionStyle()
                } else {
                    CouiNavigationBarDefaults.transparentActionStyle()
                },
                onClick = act.onClick,
            )
        }

        // CouiNavigationBar internally reserves 136.dp (68.dp per side) for left/right actions.
        // When neither side action is used, expand the measured offer by 136.dp centered so the
        // capsule renders at standard full ColorOS 17 width without truncating 5-tab labels.
        val reclaimUnusedSlots = couiLeft == null && couiRight == null
        val widthModifier = if (reclaimUnusedSlots) {
            Modifier.layout { measurable, constraints ->
                val extraPx = CouiAccessoryReservation.roundToPx()
                val expandedMax = if (constraints.hasBoundedWidth) {
                    constraints.maxWidth + extraPx
                } else {
                    constraints.maxWidth
                }
                val placeable = measurable.measure(
                    Constraints(
                        minWidth = 0,
                        maxWidth = expandedMax,
                        minHeight = constraints.minHeight,
                        maxHeight = constraints.maxHeight,
                    ),
                )
                val reportWidth = constraints.maxWidth.coerceAtMost(placeable.width)
                layout(reportWidth, placeable.height) {
                    placeable.placeRelative((reportWidth - placeable.width) / 2, 0)
                }
            }
        } else {
            Modifier
        }

        Box(
            modifier = modifier.fillMaxWidth(),
            contentAlignment = Alignment.BottomCenter,
        ) {
            if (backdrop != null) {
                CouiNavigationBar(
                    modifier = widthModifier,
                    backdrop = backdrop,
                    renderer = renderer,
                    items = couiItems,
                    selectedIndex = selectedIndex,
                    visible = visible,
                    leftAction = couiLeft,
                    rightAction = couiRight,
                    hapticFeedbackEnabled = true,
                    showSelectionIndicator = true,
                    pagerState = pagerState,
                    showLabels = showLabels,
                    onSelection = { index ->
                        items.getOrNull(index)?.let(onSelect)
                    },
                )
            } else {
                CouiNavigationBar(
                    modifier = widthModifier,
                    renderer = renderer,
                    items = couiItems,
                    selectedIndex = selectedIndex,
                    visible = visible,
                    leftAction = couiLeft,
                    rightAction = couiRight,
                    hapticFeedbackEnabled = true,
                    showSelectionIndicator = true,
                    pagerState = pagerState,
                    showLabels = showLabels,
                    onSelection = { index ->
                        items.getOrNull(index)?.let(onSelect)
                    },
                )
            }
        }
        return
    }

    // Opaque ColorOS 17 capsule fallback (used when visualBlurEnabled == false or API 31-33)
    val scaleVisibility = rememberCouiScaleVisibility(visible)
    if (!scaleVisibility.isPresent) return

    val dark = CouiTheme.isDark
    val density = LocalDensity.current
    val bottomExtra = if (WindowInsets.tappableElement.getBottom(density) > 0) 0.dp else 8.dp
    val selectedColor = (if (dark) Color.White else Color.Black).copy(alpha = 230f / 255f)
    val unselectedColor = (if (dark) Color.White else Color.Black).copy(alpha = 184f / 255f)
    val indicatorColor = if (dark) Color(0x26FFFFFF) else Color(0x14000000)
    val fallbackBg = if (dark) Color(0xF21E2024) else Color(0xF5FFFFFF)
    val maxCapsuleWidth = 24.dp + 70.dp * items.size + 8.dp * (items.size - 1)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .couiScaleVisibility(scaleVisibility)
            .windowInsetsPadding(
                WindowInsets.navigationBars.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom),
            )
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 16.dp + bottomExtra),
        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leftAction != null && leftAction.visible) {
            FallbackNavActionCircle(action = leftAction, dark = dark)
        }
        Row(
            modifier = Modifier
                .weight(1f, fill = false)
                .widthIn(max = maxCapsuleWidth)
                .fillMaxWidth()
                .height(56.dp)
                .clip(CouiCapsuleShape)
                .background(fallbackBg)
                .selectableGroup()
                .padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items.forEach { item ->
                val fg by animateColorAsState(
                    targetValue = if (item.selected) selectedColor else unselectedColor,
                    label = "CouiFallbackNavFg",
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(CouiCapsuleShape)
                        .background(if (item.selected) indicatorColor else Color.Transparent)
                        .semantics(mergeDescendants = true) {
                            role = Role.Tab
                            selected = item.selected
                            contentDescription = item.label
                        }
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            enabled = visible,
                            onClick = { onSelect(item) },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        NavItemIconWithBadge(
                            icon = if (item.selected) item.couiSelectedIcon else item.couiIcon,
                            tint = fg,
                            badgeCount = item.badgeCount,
                            showBadge = item.showBadge,
                            isUpdateBadge = item.isUpdateBadge,
                            dark = dark,
                            iconSize = if (showLabels) 24.dp else 26.dp,
                        )
                        if (showLabels) {
                            Text(
                                text = item.label,
                                color = fg,
                                fontSize = 10.sp,
                                lineHeight = 12.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
        if (rightAction != null && rightAction.visible) {
            FallbackNavActionCircle(action = rightAction, dark = dark)
        }
    }
}

@Composable
private fun FallbackNavActionCircle(
    action: YukiNavAccessoryAction,
    dark: Boolean,
) {
    val interaction = remember { MutableInteractionSource() }
    val bg = if (action.colored) {
        CouiTheme.colorSchemeFor(dark).controlAccent
    } else if (dark) {
        Color(0xF21E2024)
    } else {
        Color(0xF5FFFFFF)
    }
    val fg = if (action.colored) Color.White else CouiTheme.colorSchemeFor(dark).onSurface
    Box(
        modifier = Modifier
            .size(56.dp)
            .clip(CouiShape(28.dp, 2f))
            .background(bg)
            .couiButtonFeedback(dark, interaction)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = action.onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        CouiIcon(
            modifier = Modifier.size(22.dp),
            imageVector = action.icon,
            contentDescription = action.contentDescription,
            tint = fg,
        )
    }
}

@Composable
private fun NavItemIconWithBadge(
    icon: ImageVector,
    tint: Color,
    badgeCount: Int,
    showBadge: Boolean,
    isUpdateBadge: Boolean,
    dark: Boolean,
    iconSize: androidx.compose.ui.unit.Dp = 24.dp,
) {
    Box(contentAlignment = Alignment.Center) {
        CouiIcon(
            modifier = Modifier.size(iconSize),
            imageVector = icon,
            contentDescription = null,
            tint = tint,
        )
        if (showBadge && badgeCount > 0) {
            val badgeBg = if (isUpdateBadge) {
                if (dark) CouiColor.Night.RED else CouiColor.Day.RED
            } else {
                CouiTheme.colorSchemeFor(dark).controlAccent
            }
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 6.dp, y = (-3).dp)
                    .clip(CircleShape)
                    .background(badgeBg)
                    .padding(horizontal = 4.dp, vertical = 0.5.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (badgeCount > 99) "99+" else badgeCount.toString(),
                    color = Color.White,
                    fontSize = 8.sp,
                    lineHeight = 9.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
            }
        }
    }
}

private val RailItemShape = CouiShape(18.dp, 2.5f)

@Composable
private fun <T> CouiSideNavigationRail(
    items: List<YukiNavItem<T>>,
    showLabels: Boolean,
    onSelect: (YukiNavItem<T>) -> Unit,
    modifier: Modifier = Modifier,
) {
    val dark = CouiTheme.isDark
    val colors = CouiTheme.colorSchemeFor(dark)
    val activeBg = colors.accent.copy(alpha = if (dark) 0.20f else 0.12f)
    Column(
        modifier = modifier
            .fillMaxHeight()
            .width(if (showLabels) 92.dp else 72.dp)
            .background(colors.surface)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical + WindowInsetsSides.Start))
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 8.dp, vertical = 12.dp)
            .selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        items.forEach { item ->
            val interaction = remember { MutableInteractionSource() }
            val fg = if (item.selected) colors.accentOnSurface else colors.onSurfaceVariant
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RailItemShape)
                    .background(if (item.selected) activeBg else Color.Transparent)
                    .couiButtonFeedback(dark, interaction)
                    .selectable(
                        selected = item.selected,
                        interactionSource = interaction,
                        indication = null,
                        role = Role.Tab,
                        onClick = { onSelect(item) },
                    )
                    .padding(vertical = if (showLabels) 10.dp else 12.dp, horizontal = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                NavItemIconWithBadge(
                    icon = if (item.selected) item.couiSelectedIcon else item.couiIcon,
                    tint = fg,
                    badgeCount = item.badgeCount,
                    showBadge = item.showBadge,
                    isUpdateBadge = item.isUpdateBadge,
                    dark = dark,
                    iconSize = 22.dp,
                )
                if (showLabels) {
                    Text(
                        text = item.label,
                        color = fg,
                        fontSize = 11.sp,
                        fontWeight = if (item.selected) FontWeight.SemiBold else FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
