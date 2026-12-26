package org.rouyashiki.yukisu.ui.kit

import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.itos.coui.layout.Scaffold as CouiScaffold
import com.itos.coui.theme.CouiTheme
import com.itos.coui.topappbar.CouiCollapsingAppBarState
import com.itos.coui.topappbar.CouiTopAppBarDefaults
import com.itos.coui.topappbar.CouiTopAppBarScrollBehavior
import com.itos.coui.topappbar.ProvideCouiTopAppBarBlur
import com.itos.coui.topappbar.rememberCouiCollapsingAppBarState
import org.rouyashiki.yukisu.ui.theme.BackgroundLayer
import org.rouyashiki.yukisu.ui.theme.LocalYukiSurfaceStyle

/**
 * Bottom clearance occupied by the top-level floating COUI NavigationBar on primary tabs.
 * Primary tab screens apply this as bottom content padding so lists scroll beneath the glass bar.
 */
val LocalTabBottomPadding = staticCompositionLocalOf<Dp> { 0.dp }

/**
 * Pure COUI-Kit app bar scroll behavior wrapping [CouiTopAppBarScrollBehavior] / [CouiCollapsingAppBarState]
 * with exact top [contentPadding] compensation.
 */
@Stable
class YukiAppBarScrollBehavior internal constructor(
    internal val coui: CouiTopAppBarScrollBehavior?,
    internal val couiCollapsingState: CouiCollapsingAppBarState?,
) {
    val nestedScrollConnection: NestedScrollConnection
        get() = coui?.nestedScrollConnection
            ?: checkNotNull(couiCollapsingState).nestedScrollConnection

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
    return remember(couiBehavior) {
        YukiAppBarScrollBehavior(coui = couiBehavior, couiCollapsingState = null)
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
    return remember(state) {
        YukiAppBarScrollBehavior(coui = null, couiCollapsingState = state)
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
 * Pure COUI-Kit Page Scaffold (`com.itos.coui.layout.Scaffold`):
 * automatically records the opaque body [com.itos.coui.backdrop.CouiBackdrop] for topBar,
 * bottomBar, and floatingActionButton slots, paints custom wallpaper inside the recorded
 * viewport when enabled, and supports COUI IME viewport resizing.
 */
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
    ProvideCouiTopAppBarBlur(useComposeBlur = false) {
        CouiScaffold(
            modifier = rootModifier,
            topBar = {
                CompositionLocalProvider(LocalYukiHasCouiBackdrop provides true) {
                    topBar()
                }
            },
            bottomBar = {
                CompositionLocalProvider(LocalYukiHasCouiBackdrop provides true) {
                    bottomBar()
                }
            },
            containerColor = scaffoldContainer,
            windowInsets = contentWindowInsets,
            floatingActionButton = {
                CompositionLocalProvider(LocalYukiHasCouiBackdrop provides true) {
                    Box(modifier = Modifier.fillMaxSize()) {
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
            },
        ) { padding ->
            if (surfaceStyle.isCustomBackgroundEnabled && containerColor == Color.Unspecified) {
                Box(modifier = Modifier.fillMaxSize()) {
                    BackgroundLayer(surfaceStyle.isDark)
                    content(padding)
                }
            } else {
                content(padding)
            }
        }
    }
}
