package org.rouyashiki.yukisu.ui.kit

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.itos.coui.effect.couiButtonFeedback
import com.itos.coui.icon.Icon as CouiIcon
import com.itos.coui.icons.CouiIcons
import com.itos.coui.search.CouiSearchBarState
import com.itos.coui.search.SearchBar as CouiSearchBar
import com.itos.coui.search.rememberCouiSearchBarState
import com.itos.coui.shape.CouiCapsuleShape
import com.itos.coui.shape.CouiShape
import com.itos.coui.theme.CouiTheme
import com.itos.coui.topappbar.CollapsingTopAppBar as CouiCollapsingTopAppBar
import com.itos.coui.topappbar.CouiTopAppBarDefaults
import com.itos.coui.topappbar.LargeTopAppBar as CouiLargeTopAppBar
import com.itos.coui.topappbar.TopAppBar as CouiTopAppBar
import com.itos.coui.topappbar.TopAppBarButton as CouiTopAppBarButton
import com.itos.coui.topappbar.TopAppBarButtonGroup as CouiTopAppBarButtonGroup
import com.itos.coui.topappbar.TopAppBarSearch as CouiTopAppBarSearch
import com.itos.coui.topappbar.TopAppBarSearchAction as CouiTopAppBarSearchAction
import com.itos.coui.topappbar.TopAppBarSearchButton as CouiTopAppBarSearchButton
import com.itos.coui.topappbar.rememberCouiCollapsingAppBarState
import com.itos.coui.topappbar.rememberCouiTopAppBarSearchState
import org.rouyashiki.yukisu.R
import org.rouyashiki.yukisu.ui.component.toCouiIcon
import org.rouyashiki.yukisu.ui.theme.LocalCompactWindow
import org.rouyashiki.yukisu.ui.theme.LocalYukiSurfaceStyle
import org.rouyashiki.yukisu.ui.theme.LocalYukiVisualEffects

/**
 * Pure ColorOS 17 (COUI-Kit) top app bar icon button:
 * - API 34+ inside COUI Scaffold & visualBlurEnabled: native floating glass [CouiTopAppBarButton].
 * - Fallback (API 31–33 / visualBlurEnabled == false / outside backdrop): 40dp ColorOS capsule button.
 */
@Composable
fun YukiTopBarIconButton(
    onClick: () -> Unit,
    icon: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tint: Color = Color.Unspecified,
) {
    val dark = CouiTheme.isDark
    val hasBackdrop = LocalYukiHasCouiBackdrop.current
    val visualEffects = LocalYukiVisualEffects.current
    if (visualEffects.visualBlurEnabled &&
        supportsCouiFloatingEffects() &&
        hasBackdrop &&
        canUseCouiDisplayEffects()
    ) {
        val outerInteraction = remember { MutableInteractionSource() }
        // Expand outer 48.dp touch halo so slightly off-center taps still trigger onClick
        // even when landing outside CouiTopAppBarButton's inner 40.dp circle.
        Box(
            modifier = modifier
                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                .clickable(
                    interactionSource = outerInteraction,
                    indication = null,
                    enabled = enabled,
                    role = Role.Button,
                    onClick = onClick,
                ),
            contentAlignment = Alignment.Center,
        ) {
            CouiTopAppBarButton(
                onClick = onClick,
                enabled = enabled,
            ) {
                CouiIcon(
                    modifier = Modifier.size(22.dp),
                    imageVector = icon.toCouiIcon(),
                    contentDescription = contentDescription,
                    tint = if (tint != Color.Unspecified) tint else CouiTheme.contentColor,
                )
            }
        }
    } else {
        val interaction = remember { MutableInteractionSource() }
        val surfaceColor = if (dark) Color(0x28FFFFFF) else Color(0x14000000)
        val resolvedTint = if (tint != Color.Unspecified) tint else CouiTheme.colorScheme.onSurface
        Box(
            modifier = modifier
                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                .clickable(
                    interactionSource = interaction,
                    indication = null,
                    enabled = enabled,
                    role = Role.Button,
                    onClick = onClick,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(surfaceColor)
                    .couiButtonFeedback(dark, interaction, enabled),
                contentAlignment = Alignment.Center,
            ) {
                CouiIcon(
                    modifier = Modifier.size(22.dp),
                    imageVector = icon.toCouiIcon(),
                    contentDescription = contentDescription,
                    tint = if (enabled) resolvedTint else resolvedTint.copy(alpha = 0.38f),
                )
            }
        }
    }
}

@Composable
fun YukiTopBarTextButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val dark = CouiTheme.isDark
    val hasBackdrop = LocalYukiHasCouiBackdrop.current
    val visualEffects = LocalYukiVisualEffects.current
    if (visualEffects.visualBlurEnabled &&
        supportsCouiFloatingEffects() &&
        hasBackdrop &&
        canUseCouiDisplayEffects()
    ) {
        CouiTopAppBarButton(
            modifier = modifier,
            onClick = onClick,
            enabled = enabled,
            text = true,
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    } else {
        val interaction = remember { MutableInteractionSource() }
        val surfaceColor = if (dark) Color(0x28FFFFFF) else Color(0x14000000)
        Box(
            modifier = modifier
                .defaultMinSize(minWidth = 48.dp, minHeight = 40.dp)
                .clip(CouiCapsuleShape)
                .background(surfaceColor)
                .couiButtonFeedback(dark, interaction, enabled)
                .clickable(
                    interactionSource = interaction,
                    indication = null,
                    enabled = enabled,
                    role = Role.Button,
                    onClick = onClick,
                )
                .padding(horizontal = 14.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = text,
                color = CouiTheme.colorScheme.onSurface.copy(alpha = if (enabled) 1f else 0.38f),
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun YukiTopBarBackButton(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    contentDescription: String = stringResource(R.string.back),
) {
    YukiTopBarIconButton(
        onClick = onBack,
        icon = CouiIcons.Filled.Back,
        contentDescription = contentDescription,
        modifier = modifier,
    )
}

@Composable
fun YukiTopBarActions(
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    val visualEffects = LocalYukiVisualEffects.current
    if (visualEffects.visualBlurEnabled &&
        LocalYukiHasCouiBackdrop.current &&
        supportsCouiFloatingEffects() &&
        canUseCouiDisplayEffects()
    ) {
        CouiTopAppBarButtonGroup(modifier = modifier) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                content = content,
            )
        }
    } else {
        Row(
            modifier = modifier,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun YukiCompactTopAppBar(
    title: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    windowInsets: WindowInsets = WindowInsets.safeDrawing.only(
        WindowInsetsSides.Top + WindowInsetsSides.Horizontal,
    ),
    @Suppress("UNUSED_PARAMETER") scrollBehavior: TopAppBarScrollBehavior? = null,
    containerColor: Color = Color.Unspecified,
) {
    val surfaceStyle = LocalYukiSurfaceStyle.current
    val bgColor = when {
        containerColor != Color.Unspecified -> containerColor
        surfaceStyle.isCustomBackgroundEnabled -> Color.Transparent
        else -> CouiTheme.colorScheme.background
    }
    CouiTopAppBar(
        modifier = modifier,
        title = title,
        navigationIcon = navigationIcon,
        actions = { YukiTopBarActions(content = actions) },
        colors = CouiTopAppBarDefaults.colors(backgroundColor = bgColor),
        windowInsets = windowInsets,
    )
}

@Composable
fun YukiCollapsibleTopAppBar(
    title: String,
    modifier: Modifier = Modifier,
    titleContent: (@Composable () -> Unit)? = null,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    windowInsets: WindowInsets = WindowInsets.safeDrawing.only(
        WindowInsetsSides.Top + WindowInsetsSides.Horizontal,
    ),
    scrollBehavior: YukiAppBarScrollBehavior? = null,
    containerColor: Color = Color.Unspecified,
) {
    val surfaceStyle = LocalYukiSurfaceStyle.current
    val renderedTitle: @Composable () -> Unit = titleContent ?: {
        Text(
            text = title,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
    val bgColor = when {
        containerColor != Color.Unspecified -> containerColor
        surfaceStyle.isCustomBackgroundEnabled -> Color.Transparent
        else -> CouiTheme.colorScheme.background
    }
    val couiColors = CouiTopAppBarDefaults.colors(backgroundColor = bgColor)
    if (LocalCompactWindow.current) {
        CouiTopAppBar(
            modifier = modifier,
            title = renderedTitle,
            navigationIcon = navigationIcon,
            actions = { YukiTopBarActions(content = actions) },
            colors = couiColors,
            windowInsets = windowInsets,
        )
    } else {
        CouiLargeTopAppBar(
            modifier = modifier,
            title = renderedTitle,
            navigationIcon = navigationIcon,
            actions = { YukiTopBarActions(content = actions) },
            colors = couiColors,
            windowInsets = windowInsets,
            scrollBehavior = scrollBehavior?.coui,
        )
    }
}

/**
 * Pure ColorOS 17 (COUI-Kit) Searchable Top App Bar:
 * - API 34+ with `visualBlurEnabled` (inline search with actions/back button):
 *   native [CouiTopAppBar] + [CouiTopAppBarSearch] + [CouiTopAppBarSearchButton] + [CouiTopAppBarSearchAction].
 * - Pure collapsing search (no back/actions): [CouiCollapsingTopAppBar] + persistent [CouiSearchBar].
 * - Fallback (API 31–33 / `visualBlurEnabled == false`): [YukiCompactTopAppBar] + persistent [CouiSearchBar].
 */
@Composable
fun YukiSearchTopAppBar(
    title: String,
    searchText: String,
    onSearchTextChange: (String) -> Unit,
    onClearClick: () -> Unit,
    modifier: Modifier = Modifier,
    titleContent: (@Composable () -> Unit)? = null,
    placeholder: String = stringResource(R.string.ui_search),
    onBackClick: (() -> Unit)? = null,
    onConfirm: (() -> Unit)? = null,
    actions: (@Composable RowScope.() -> Unit)? = null,
    scrollBehavior: YukiAppBarScrollBehavior? = null,
    externalSearchState: CouiSearchBarState? = null,
) {
    val surfaceStyle = LocalYukiSurfaceStyle.current
    val visualEffects = LocalYukiVisualEffects.current
    val keyboard = LocalSoftwareKeyboardController.current
    val cancelText = stringResource(R.string.cancel)
    val clearDesc = stringResource(R.string.ui_close_search)
    val bgColor = if (surfaceStyle.isCustomBackgroundEnabled) {
        Color.Transparent
    } else {
        CouiTheme.colorScheme.background
    }
    val compact = LocalCompactWindow.current

    if (!compact && onBackClick == null && actions == null && titleContent == null) {
        var expanded by remember { mutableStateOf(searchText.isNotEmpty()) }
        val searchState = externalSearchState ?: rememberCouiSearchBarState(expanded = expanded)
        val collapsingState = scrollBehavior?.couiCollapsingState
            ?: scrollBehavior?.coui?.state
            ?: rememberCouiCollapsingAppBarState()
        BackHandler(enabled = expanded) {
            expanded = false
            onClearClick()
            keyboard?.hide()
        }
        CouiCollapsingTopAppBar(
            modifier = modifier,
            state = collapsingState,
            searchState = searchState,
            title = title,
            backgroundColor = bgColor,
            searchBar = {
                CouiSearchBar(
                    state = searchState,
                    query = searchText,
                    onQueryChange = onSearchTextChange,
                    onExpandedChange = { isOpen ->
                        expanded = isOpen
                        if (!isOpen) onClearClick()
                    },
                    placeholder = placeholder,
                    cancelText = cancelText,
                    clearDescription = clearDesc,
                    shadowProgress = collapsingState.collapsedFraction,
                    onSearch = { onConfirm?.invoke() },
                )
            },
        )
        return
    }

    if (visualEffects.visualBlurEnabled &&
        supportsCouiFloatingEffects() &&
        canUseCouiDisplayEffects()
    ) {
        var searchExpanded by remember { mutableStateOf(searchText.isNotEmpty()) }
        var focusPending by remember { mutableStateOf(false) }
        val searchState = rememberCouiTopAppBarSearchState(expanded = searchExpanded)
        val closeSearch: () -> Unit = {
            searchExpanded = false
            focusPending = false
            onClearClick()
            keyboard?.hide()
        }
        LaunchedEffect(searchText) {
            if (searchText.isNotEmpty() && !searchExpanded) {
                searchExpanded = true
            }
        }
        BackHandler(enabled = searchExpanded) { closeSearch() }

        CouiTopAppBar(
            modifier = modifier,
            colors = CouiTopAppBarDefaults.colors(backgroundColor = bgColor),
            windowInsets = WindowInsets.safeDrawing.only(
                WindowInsetsSides.Top + WindowInsetsSides.Horizontal,
            ),
            navigationIcon = {
                if (onBackClick != null && !searchExpanded) {
                    YukiTopBarBackButton(onBack = onBackClick)
                }
            },
            title = {
                CouiTopAppBarSearch(
                    state = searchState,
                    query = searchText,
                    onQueryChange = onSearchTextChange,
                    onSearch = {
                        keyboard?.hide()
                        onConfirm?.invoke()
                    },
                    placeholder = placeholder,
                    focusPending = focusPending,
                    onFocused = { focusPending = false },
                    trailingIcon = {
                        if (searchText.isNotEmpty()) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CouiCapsuleShape)
                                    .clickable(role = Role.Button) { onClearClick() },
                                contentAlignment = Alignment.Center,
                            ) {
                                CouiIcon(
                                    modifier = Modifier.size(20.dp),
                                    imageVector = CouiIcons.Filled.Close,
                                    contentDescription = clearDesc,
                                )
                            }
                        }
                    },
                    action = {
                        Text(
                            text = cancelText,
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                        )
                    },
                    onActionClick = closeSearch,
                ) {
                    if (titleContent != null) {
                        titleContent()
                    } else {
                        Text(
                            text = title,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            },
            actions = {
                CouiTopAppBarButtonGroup {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CouiTopAppBarSearchButton(
                            state = searchState,
                            contentDescription = placeholder,
                            onClick = {
                                searchExpanded = true
                                focusPending = true
                            },
                        )
                        if (actions != null) {
                            CouiTopAppBarSearchAction(
                                state = searchState,
                                visibleWhileSearching = false,
                            ) {
                                Row(
                                    modifier = Modifier.padding(start = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    content = actions,
                                )
                            }
                        }
                    }
                }
            },
        )
        return
    }

    var expanded by remember { mutableStateOf(searchText.isNotEmpty()) }
    val searchState = rememberCouiSearchBarState(expanded = expanded)
    BackHandler(enabled = expanded) {
        expanded = false
        onClearClick()
        keyboard?.hide()
    }
    Column(modifier = modifier.fillMaxWidth()) {
        YukiCompactTopAppBar(
            title = {
                if (titleContent != null) {
                    titleContent()
                } else {
                    Text(text = title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            },
            navigationIcon = {
                if (onBackClick != null) {
                    YukiTopBarBackButton(onBack = onBackClick)
                }
            },
            actions = { actions?.invoke(this) },
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 6.dp),
        ) {
            CouiSearchBar(
                state = searchState,
                query = searchText,
                onQueryChange = onSearchTextChange,
                onExpandedChange = { isOpen ->
                    expanded = isOpen
                    if (!isOpen) onClearClick()
                },
                placeholder = placeholder,
                cancelText = cancelText,
                clearDescription = clearDesc,
                onSearch = { onConfirm?.invoke() },
            )
        }
    }
}
