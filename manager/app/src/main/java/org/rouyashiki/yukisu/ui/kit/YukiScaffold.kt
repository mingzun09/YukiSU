package org.rouyashiki.yukisu.ui.kit

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.MutableWindowInsets
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.onConsumedWindowInsetsChanged
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import com.itos.coui.backdrop.CouiBackdrop
import com.itos.coui.backdrop.ProvideCouiBackdrop
import com.itos.coui.backdrop.couiBackdrop
import com.itos.coui.backdrop.rememberCouiBackdrop
import com.itos.coui.menu.ProvideCouiMenuBackdrop
import com.itos.coui.theme.CouiTheme
import com.itos.coui.topappbar.CouiCollapsingAppBarState
import com.itos.coui.topappbar.CouiTopAppBarDefaults
import com.itos.coui.topappbar.CouiTopAppBarScrollBehavior
import com.itos.coui.topappbar.ProvideCouiTopAppBarBlur
import com.itos.coui.topappbar.rememberCouiCollapsingAppBarState
import org.rouyashiki.yukisu.ui.theme.BackgroundLayer
import org.rouyashiki.yukisu.ui.theme.LocalYukiSurfaceStyle
import org.rouyashiki.yukisu.ui.theme.LocalYukiVisualEffects

/**
 * Bottom clearance occupied by the top-level floating COUI NavigationBar on primary tabs.
 * Primary tab screens apply this as bottom content padding so lists scroll beneath the glass bar.
 */
val LocalTabBottomPadding = staticCompositionLocalOf<Dp> { 0.dp }

/**
 * Shared single-FBO backdrop host owned by [org.rouyashiki.yukisu.ui.activity.component.ManagerScaffold].
 * The currently active [YukiPageScaffold] publishes its single body [CouiBackdrop] here so the
 * floating root BottomBar samples the active page directly without nesting a second full-screen
 * `CompositingStrategy.Offscreen` FBO around the entire NavHost.
 */
@Stable
internal class SharedPageBackdropHost {
    var activeBackdrop by mutableStateOf<CouiBackdrop?>(null)
}

internal val LocalSharedPageBackdropHost = staticCompositionLocalOf<SharedPageBackdropHost?> { null }

/** True for the currently targeted navigation destination (false while a destination is exiting). */
internal val LocalIsActivePage = compositionLocalOf { true }

/** True while a persistent tab is placed on screen (active); false when hidden off-stage. */
internal val LocalIsTabPlaced = compositionLocalOf { true }

/** True only inside [org.rouyashiki.yukisu.ui.activity.component.PrimaryTabsHost] so secondary sliding routes never overwrite the root BottomBar backdrop. */
internal val LocalIsPrimaryTabHost = compositionLocalOf { false }

/** Optional graphicsLayer transition applied to page content INSIDE the stationary full-screen opaque backdrop. */
internal val LocalTabContentTransitionModifier = compositionLocalOf<Modifier> { Modifier }

/**
 * Pure COUI-Kit app bar scroll behavior wrapping [CouiTopAppBarScrollBehavior] / [CouiCollapsingAppBarState]
 * with exact top [contentPadding] compensation.
 */
@Stable
class YukiAppBarScrollBehavior internal constructor(
    internal val coui: CouiTopAppBarScrollBehavior?,
    internal val couiCollapsingState: CouiCollapsingAppBarState?,
    private val scrollableState: ScrollableState? = null,
) {
    private val rawConnection: NestedScrollConnection
        get() = coui?.nestedScrollConnection
            ?: checkNotNull(couiCollapsingState).nestedScrollConnection

    val nestedScrollConnection: NestedScrollConnection = if (scrollableState != null) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                // When at the very top of the scroll container while the large top bar is still
                // collapsed, expand the top bar FIRST in onPreScroll so CouiOverscrollEffect does
                // not simultaneously start a competing top-edge bounce!
                if (available.y > 0f && !scrollableState.canScrollBackward && collapsedFraction > 0.001f) {
                    return rawConnection.onPostScroll(Offset.Zero, available, source)
                }
                return rawConnection.onPreScroll(available, source)
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset =
                rawConnection.onPostScroll(consumed, available, source)

            override suspend fun onPreFling(available: Velocity): Velocity =
                rawConnection.onPreFling(available)

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity =
                rawConnection.onPostFling(consumed, available)
        }
    } else {
        rawConnection
    }

    val collapsedFraction: Float
        get() = coui?.state?.collapsedFraction
            ?: couiCollapsingState?.collapsedFraction
            ?: 0f

    fun contentPadding(insets: PaddingValues, density: Density): PaddingValues {
        val state = coui?.state ?: couiCollapsingState
        return state?.contentPadding(insets, density) ?: insets
    }
}

@Composable
fun rememberYukiAppBarScrollBehavior(
    scrollableState: ScrollableState? = null,
): YukiAppBarScrollBehavior {
    val couiBehavior = if (scrollableState != null) {
        CouiTopAppBarDefaults.exitUntilCollapsedScrollBehavior(scrollableState)
    } else {
        CouiTopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    }
    return remember(couiBehavior, scrollableState) {
        YukiAppBarScrollBehavior(
            coui = couiBehavior,
            couiCollapsingState = null,
            scrollableState = scrollableState,
        )
    }
}

@Composable
fun rememberYukiCollapsingSearchScrollBehavior(
    scrollableState: ScrollableState? = null,
): YukiAppBarScrollBehavior {
    val state = if (scrollableState != null) {
        rememberCouiCollapsingAppBarState(scrollableState)
    } else {
        rememberCouiCollapsingAppBarState()
    }
    return remember(state, scrollableState) {
        YukiAppBarScrollBehavior(
            coui = null,
            couiCollapsingState = state,
            scrollableState = scrollableState,
        )
    }
}

@Composable
fun rememberYukiCompensatedPadding(
    scrollBehavior: YukiAppBarScrollBehavior?,
    insets: PaddingValues,
): PaddingValues {
    val density = LocalDensity.current
    return remember(scrollBehavior, insets, density) {
        scrollBehavior?.contentPadding(insets, density) ?: insets
    }
}

/**
 * Deferred [PaddingValues] addition that adds extra edge spacing strictly in layout phase,
 * avoiding composition-phase reads of `calculateTopPadding()` during top-bar collapse/expand.
 */
@Composable
fun PaddingValues.plus(
    start: Dp = 0.dp,
    top: Dp = 0.dp,
    end: Dp = 0.dp,
    bottom: Dp = 0.dp,
): PaddingValues {
    val base = this
    return remember(base, start, top, end, bottom) {
        object : PaddingValues {
            override fun calculateLeftPadding(layoutDirection: LayoutDirection): Dp =
                base.calculateLeftPadding(layoutDirection) +
                    if (layoutDirection == LayoutDirection.Ltr) start else end

            override fun calculateTopPadding(): Dp = base.calculateTopPadding() + top

            override fun calculateRightPadding(layoutDirection: LayoutDirection): Dp =
                base.calculateRightPadding(layoutDirection) +
                    if (layoutDirection == LayoutDirection.Ltr) end else start

            override fun calculateBottomPadding(): Dp = base.calculateBottomPadding() + bottom
        }
    }
}

private enum class YukiScaffoldSlot { TopBar, BottomBar, Content, FloatingAction }

@Stable
private class YukiScaffoldPadding : PaddingValues {
    var top by mutableStateOf(0.dp)
    var bottom by mutableStateOf(0.dp)

    override fun calculateLeftPadding(layoutDirection: LayoutDirection) = 0.dp
    override fun calculateTopPadding() = top
    override fun calculateRightPadding(layoutDirection: LayoutDirection) = 0.dp
    override fun calculateBottomPadding() = bottom
}

/**
 * High-performance ColorOS 17 Page Scaffold:
 * - Records at most ONE body [CouiBackdrop] per active screen (zero recording when `visualBlurEnabled == false`)
 *   and shares that exact backdrop with both its own TopAppBar/FAB slots AND the root floating BottomBar via
 *   [LocalSharedPageBackdropHost], eliminating double full-screen `CompositingStrategy.Offscreen` FBO nesting.
 * - Uses COUI-Kit's hardware-accelerated cached progressive blur backend (`useComposeBlur = true`) so scrolling
 *   never allocates per-frame `RenderEffect` objects or runs un-downsampled 2-pass AGSL convolution.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun YukiPageScaffold(
    modifier: Modifier = Modifier,
    topBar: @Composable () -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    snackbarHost: @Composable () -> Unit = {},
    floatingActionButton: @Composable () -> Unit = {},
    floatingActionButtonAlignment: Alignment = Alignment.BottomEnd,
    containerColor: Color = Color.Unspecified,
    imeAvoidance: Boolean = false,
    contentWindowInsets: WindowInsets = WindowInsets.safeDrawing.only(
        WindowInsetsSides.Top + WindowInsetsSides.Horizontal,
    ),
    content: @Composable (PaddingValues) -> Unit,
) {
    val surfaceStyle = LocalYukiSurfaceStyle.current
    val visualEffects = LocalYukiVisualEffects.current
    val blurEnabled = visualEffects.visualBlurEnabled && canUseCouiDisplayEffects()
    val pageBg = if (containerColor != Color.Unspecified) containerColor else CouiTheme.colorScheme.background
    val scaffoldContainer = if (surfaceStyle.isCustomBackgroundEnabled && containerColor == Color.Unspecified) {
        Color.Transparent
    } else {
        pageBg
    }
    val rootModifier = if (imeAvoidance) {
        modifier.yukiImeViewport(pageBg)
    } else {
        modifier
    }

    val backdrop = rememberCouiBackdrop()
    val sharedHost = LocalSharedPageBackdropHost.current
    val isPrimaryTabHost = LocalIsPrimaryTabHost.current
    val isActivePage = LocalIsActivePage.current
    val isTabPlaced = LocalIsTabPlaced.current
    val contentTransitionModifier = LocalTabContentTransitionModifier.current
    val recordBackdrop = blurEnabled && isTabPlaced
    if (sharedHost != null && isPrimaryTabHost && isActivePage) {
        SideEffect {
            sharedHost.activeBackdrop = if (recordBackdrop) backdrop else null
        }
    }
    DisposableEffect(sharedHost, backdrop) {
        onDispose {
            if (sharedHost?.activeBackdrop === backdrop) {
                sharedHost.activeBackdrop = null
            }
        }
    }

    val remainingInsets = remember(contentWindowInsets) { MutableWindowInsets(contentWindowInsets) }
    val contentPadding = remember { YukiScaffoldPadding() }
    val body: @Composable () -> Unit = remember(
        content,
        backdrop,
        recordBackdrop,
        scaffoldContainer,
        surfaceStyle.isCustomBackgroundEnabled,
        surfaceStyle.isDark,
        containerColor,
        contentTransitionModifier,
    ) {
        {
            val bodyModifier = if (recordBackdrop) {
                Modifier
                    .fillMaxSize()
                    .couiBackdrop(backdrop)
                    .background(scaffoldContainer)
            } else {
                Modifier
                    .fillMaxSize()
                    .background(scaffoldContainer)
            }
            Box(bodyModifier) {
                if (surfaceStyle.isCustomBackgroundEnabled && containerColor == Color.Unspecified) {
                    BackgroundLayer(surfaceStyle.isDark)
                }
                Box(Modifier.fillMaxSize().then(contentTransitionModifier)) {
                    content(contentPadding)
                }
            }
        }
    }

    // Reuse this single page backdrop for menus/dialogs/sheets (zero duplicate root window backdrop pass),
    // and use COUI's 2-pass top-bar blur backend which proved lower IssueDraw latency on Android 17 hardware.
    ProvideCouiMenuBackdrop(if (recordBackdrop) backdrop else null) {
        ProvideCouiTopAppBarBlur(useComposeBlur = false) {
            SubcomposeLayout(
                modifier = rootModifier
                    .onConsumedWindowInsetsChanged { remainingInsets.insets = contentWindowInsets.exclude(it) }
                    .drawBehind {
                        val left = remainingInsets.getLeft(this, layoutDirection).toFloat().coerceAtMost(size.width)
                        val right = remainingInsets.getRight(this, layoutDirection).toFloat().coerceAtMost(size.width - left)
                        if (left > 0f) drawRect(scaffoldContainer, size = Size(left, size.height))
                        if (right > 0f) drawRect(scaffoldContainer, topLeft = Offset(size.width - right, 0f), size = Size(right, size.height))
                    }
                    .windowInsetsPadding(contentWindowInsets.only(WindowInsetsSides.Horizontal)),
            ) { constraints ->
                val looseConstraints = constraints.copy(minWidth = 0, minHeight = 0)
                val top = subcompose(YukiScaffoldSlot.TopBar) {
                    ProvideCouiBackdrop(backdrop) {
                        CompositionLocalProvider(LocalYukiHasCouiBackdrop provides recordBackdrop) {
                            topBar()
                        }
                    }
                }.map { it.measure(looseConstraints) }
                val bottom = subcompose(YukiScaffoldSlot.BottomBar) {
                    ProvideCouiBackdrop(backdrop) {
                        CompositionLocalProvider(LocalYukiHasCouiBackdrop provides recordBackdrop) {
                            bottomBar()
                        }
                    }
                }.map { it.measure(looseConstraints) }
                val topHeight = top.maxOfOrNull { it.height } ?: 0
                val bottomHeight = bottom.maxOfOrNull { it.height } ?: 0
                val nextTop = (if (topHeight > 0) topHeight else remainingInsets.getTop(this)).toDp()
                val nextBottom = (if (bottomHeight > 0) bottomHeight else remainingInsets.getBottom(this)).toDp()
                if (contentPadding.top != nextTop) contentPadding.top = nextTop
                if (contentPadding.bottom != nextBottom) contentPadding.bottom = nextBottom
                val bodyPlaceables = subcompose(YukiScaffoldSlot.Content, body).map { it.measure(looseConstraints) }
                val floating = subcompose(YukiScaffoldSlot.FloatingAction) {
                    ProvideCouiBackdrop(backdrop) {
                        CompositionLocalProvider(LocalYukiHasCouiBackdrop provides recordBackdrop) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(contentPadding)
                                    .consumeWindowInsets(contentPadding),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                ) {
                                    snackbarHost()
                                }
                                Box(
                                    modifier = Modifier
                                        .align(floatingActionButtonAlignment)
                                        .padding(16.dp),
                                ) {
                                    floatingActionButton()
                                }
                            }
                        }
                    }
                }.map { it.measure(looseConstraints) }
                layout(constraints.maxWidth, constraints.maxHeight) {
                    bodyPlaceables.forEach { it.placeRelative(0, 0) }
                    top.forEach { it.placeRelative(0, 0) }
                    bottom.forEach { it.placeRelative(0, constraints.maxHeight - bottomHeight) }
                    floating.forEach { it.placeRelative(0, 0) }
                }
            }
        }
    }
}
