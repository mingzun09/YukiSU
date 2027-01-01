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
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.layout.Layout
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
import kotlin.math.roundToInt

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
 * with coordinated top-edge overscroll handoff and exact top [contentPadding] compensation.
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

    internal var topOverscrollCheck: (() -> Boolean)? = null

    val nestedScrollConnection: NestedScrollConnection = if (scrollableState != null) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                // While the user is releasing a top-edge rubber-band stretch, let the overscroll
                // effect unwind back to 0 before collapsing the large top bar.
                if (available.y < 0f && !scrollableState.canScrollBackward && topOverscrollCheck?.invoke() == true) {
                    return Offset.Zero
                }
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

    internal val collapsingState: CouiCollapsingAppBarState?
        get() = coui?.state ?: couiCollapsingState

    fun contentPadding(insets: PaddingValues, density: Density): PaddingValues {
        val state = collapsingState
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

/**
 * Stabilized top-bar compensated [PaddingValues]:
 * Uses [derivedStateOf] on integer pixel sum (`topBarPx + contentTranslationY`) so during the
 * ~25 spring frames where `LargeTopAppBar` expands while `contentOffsetPx` is already settled,
 * `topBarPx` (+delta) and `contentTranslationY` (-delta) cancel out to the exact same integer px
 * and NEVER trigger redundant relayout/redraw of the body `LazyColumn`.
 */
@Composable
fun rememberYukiCompensatedPadding(
    scrollBehavior: YukiAppBarScrollBehavior?,
    insets: PaddingValues,
): PaddingValues {
    val density = LocalDensity.current
    val state = scrollBehavior?.collapsingState
    return remember(state, insets, density) {
        if (state == null) {
            insets
        } else {
            val stabilizedTopPx = derivedStateOf {
                val baseTopPx = with(density) { insets.calculateTopPadding().roundToPx() }
                (baseTopPx + state.contentTranslationY.roundToInt()).coerceAtLeast(0)
            }
            object : PaddingValues {
                override fun calculateLeftPadding(layoutDirection: LayoutDirection) =
                    insets.calculateLeftPadding(layoutDirection)

                override fun calculateTopPadding(): Dp =
                    with(density) { stabilizedTopPx.value.toDp() }

                override fun calculateRightPadding(layoutDirection: LayoutDirection) =
                    insets.calculateRightPadding(layoutDirection)

                override fun calculateBottomPadding() =
                    insets.calculateBottomPadding()
            }
        }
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

@OptIn(ExperimentalLayoutApi::class)
@Stable
private class YukiScaffoldPadding(
    private val density: Density,
    private val fallbackInsets: MutableWindowInsets,
) : PaddingValues {
    var topBarHeightPx by mutableIntStateOf(0)
    var bottomBarHeightPx by mutableIntStateOf(0)

    override fun calculateLeftPadding(layoutDirection: LayoutDirection) = 0.dp

    override fun calculateTopPadding(): Dp {
        val px = if (topBarHeightPx > 0) topBarHeightPx else fallbackInsets.getTop(density)
        return with(density) { px.toDp() }
    }

    override fun calculateRightPadding(layoutDirection: LayoutDirection) = 0.dp

    override fun calculateBottomPadding(): Dp {
        val px = if (bottomBarHeightPx > 0) bottomBarHeightPx else fallbackInsets.getBottom(density)
        return with(density) { px.toDp() }
    }
}

/**
 * High-performance ColorOS 17 Page Scaffold with strict relayout isolation:
 * - Isolates `topBar`, `bottomBar`, and `body` inside fixed `fillMaxSize()` containers instead of
 *   re-subcomposing the entire scaffold on every pixel of `LargeTopAppBar` collapse/expand.
 * - Combined with [rememberYukiCompensatedPadding]'s `derivedStateOf` integer-px stabilization,
 *   expanding/collapsing the large title bar no longer invalidates or redraws the body `LazyColumn`.
 * - Records at most ONE body [CouiBackdrop] per active placed screen (zero recording when hidden or
 *   when `visualBlurEnabled == false`) and shares it with TopAppBar, menus/dialogs/sheets, and the
 *   root floating BottomBar via [LocalSharedPageBackdropHost].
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
    val density = LocalDensity.current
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
    val contentTransitionModifier = LocalTabContentTransitionModifier.current
    // Keep .couiBackdrop attached on hidden unplaced primary tabs (layout(0,0) skips draw so GPU
    // cost is zero, while avoiding backdrop.detach() clearing `recorded` -> zero 1-frame black flash!).
    // Keyed on (backdrop, blurEnabled) so toggling visual blur off/on resets readiness cleanly.
    var hasRecordedBackdrop by remember(backdrop, blurEnabled) { mutableStateOf(false) }
    if (sharedHost != null && isPrimaryTabHost) {
        SyncPrimaryBackdropEffect(
            sharedHost = sharedHost,
            backdrop = backdrop,
            blurEnabled = blurEnabled,
            isActivePage = isActivePage,
            isRecorded = { hasRecordedBackdrop },
        )
    }
    DisposableEffect(sharedHost, backdrop) {
        onDispose {
            if (sharedHost?.activeBackdrop === backdrop) {
                sharedHost.activeBackdrop = null
            }
        }
    }

    val remainingInsets = remember(contentWindowInsets) { MutableWindowInsets(contentWindowInsets) }
    val contentPadding = remember(density, remainingInsets) {
        YukiScaffoldPadding(density, remainingInsets)
    }

    val bodyModifier = if (blurEnabled) {
        Modifier
            .fillMaxSize()
            .drawWithContent {
                drawContent()
                if (!hasRecordedBackdrop && size.width > 0f && size.height > 0f) {
                    hasRecordedBackdrop = true
                }
            }
            .couiBackdrop(backdrop)
            .background(scaffoldContainer)
    } else {
        Modifier
            .fillMaxSize()
            .background(scaffoldContainer)
    }

    // Reuse this single page backdrop for menus/dialogs/sheets (zero duplicate root window backdrop pass),
    // and use COUI's 2-pass top-bar blur backend which proved lower IssueDraw latency on Android 17 hardware.
    ProvideCouiMenuBackdrop(if (blurEnabled) backdrop else null) {
        ProvideCouiTopAppBarBlur(useComposeBlur = false) {
            Layout(
                modifier = rootModifier
                    .fillMaxSize()
                    .onConsumedWindowInsetsChanged { remainingInsets.insets = contentWindowInsets.exclude(it) }
                    .drawBehind {
                        val left = remainingInsets.getLeft(this, layoutDirection).toFloat().coerceAtMost(size.width)
                        val right = remainingInsets.getRight(this, layoutDirection).toFloat().coerceAtMost(size.width - left)
                        if (left > 0f) drawRect(scaffoldContainer, size = Size(left, size.height))
                        if (right > 0f) drawRect(scaffoldContainer, topLeft = Offset(size.width - right, 0f), size = Size(right, size.height))
                    }
                    .windowInsetsPadding(contentWindowInsets.only(WindowInsetsSides.Horizontal)),
                content = {
                    // Slot 0: Scrollable page body (measured AFTER topBar & bottomBar in the same frame)
                    Box(bodyModifier) {
                        if (surfaceStyle.isCustomBackgroundEnabled && containerColor == Color.Unspecified) {
                            BackgroundLayer(surfaceStyle.isDark)
                        }
                        Box(Modifier.fillMaxSize().then(contentTransitionModifier)) {
                            content(contentPadding)
                        }
                    }

                    // Slot 1: TopBar (measured FIRST so contentPadding.topBarHeightPx is same-frame exact)
                    Box {
                        ProvideCouiBackdrop(backdrop) {
                            CompositionLocalProvider(LocalYukiHasCouiBackdrop provides blurEnabled) {
                                topBar()
                            }
                        }
                    }

                    // Slot 2: BottomBar (measured FIRST so contentPadding.bottomBarHeightPx is same-frame exact)
                    Box {
                        ProvideCouiBackdrop(backdrop) {
                            CompositionLocalProvider(LocalYukiHasCouiBackdrop provides blurEnabled) {
                                bottomBar()
                            }
                        }
                    }

                    // Slot 3: Floating Snackbar + FAB overlay
                    ProvideCouiBackdrop(backdrop) {
                        CompositionLocalProvider(LocalYukiHasCouiBackdrop provides blurEnabled) {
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
                },
            ) { measurables, constraints ->
                val loose = constraints.copy(minWidth = 0, minHeight = 0)
                val topPlaceable = measurables[1].measure(loose)
                val bottomPlaceable = measurables[2].measure(loose)
                // Synchronously publish measured bar heights before measuring body/overlay in the
                // same frame so `topBarHeightPx + contentTranslationY` cancels `offsetPx` to 0px
                // error on every LargeTopAppBar spring frame without SubcomposeLayout recomposition.
                if (topPlaceable.height != contentPadding.topBarHeightPx) {
                    contentPadding.topBarHeightPx = topPlaceable.height
                }
                if (bottomPlaceable.height != contentPadding.bottomBarHeightPx) {
                    contentPadding.bottomBarHeightPx = bottomPlaceable.height
                }
                val bodyPlaceable = measurables[0].measure(constraints)
                val overlayPlaceable = measurables[3].measure(constraints)
                layout(constraints.maxWidth, constraints.maxHeight) {
                    bodyPlaceable.placeRelative(0, 0)
                    topPlaceable.placeRelative((constraints.maxWidth - topPlaceable.width) / 2, 0)
                    bottomPlaceable.placeRelative(
                        (constraints.maxWidth - bottomPlaceable.width) / 2,
                        constraints.maxHeight - bottomPlaceable.height,
                    )
                    overlayPlaceable.placeRelative(0, 0)
                }
            }
        }
    }
}

/**
 * Isolated zero-UI recompose scope so flipping `hasRecordedBackdrop` after a lazily-mounted
 * primary tab's first real draw immediately publishes its [CouiBackdrop] to [SharedPageBackdropHost]
 * on the very next frame without recomposing [YukiPageScaffold] or its scrollable content.
 */
@Composable
internal fun SyncPrimaryBackdropEffect(
    sharedHost: SharedPageBackdropHost,
    backdrop: CouiBackdrop,
    blurEnabled: Boolean,
    isActivePage: Boolean,
    isRecorded: () -> Boolean,
) {
    val recorded = if (isActivePage && blurEnabled) isRecorded() else false
    if (isActivePage) {
        SideEffect {
            if (!blurEnabled) {
                sharedHost.activeBackdrop = null
            } else if (recorded) {
                sharedHost.activeBackdrop = backdrop
            }
        }
    }
}
