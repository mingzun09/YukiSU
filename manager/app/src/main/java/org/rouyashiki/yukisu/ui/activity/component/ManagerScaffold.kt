package org.rouyashiki.yukisu.ui.activity.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.itos.coui.menu.ProvideCouiMenuBackdrop
import org.rouyashiki.yukisu.ui.kit.LocalSharedPageBackdropHost
import org.rouyashiki.yukisu.ui.kit.LocalTabBottomPadding
import org.rouyashiki.yukisu.ui.kit.SharedPageBackdropHost
import org.rouyashiki.yukisu.ui.theme.BackgroundLayer
import org.rouyashiki.yukisu.ui.theme.LocalCompactWindow
import org.rouyashiki.yukisu.ui.theme.LocalYukiSurfaceStyle
import org.rouyashiki.yukisu.ui.theme.ManagerUi

/** Provided by MainActivity so BottomBar avoids casting LocalContext to MainActivity. */
val LocalHideOtherInfo = staticCompositionLocalOf { false }

/** Alias kept for compatibility with top-level screens reading bottom floating bar clearance. */
val LocalFloatingBottomBarPadding = staticCompositionLocalOf<Dp> { 0.dp }

/**
 * Zero-redundant-FBO ColorOS 17 Root Application Shell with strict Z-ordering:
 * - On phones (< 600.dp):
 *   - Z=0 (`primaryTabs`): active primary bottom-tab screen recording its single stationary `CouiBackdrop`.
 *   - Z=1 (`BottomBar`): floating liquid-glass `CouiNavigationBar` sampling Z=0 directly. Both Z=0 and Z=1
 *     live inside the `showPrimaryTabsLayer` container and unplace together when covered by a secondary page.
 *   - Z=2 (`secondaryHost`): `DestinationsNavHost` for pushed secondary pages (`MoreSettings`, `UTS`,
 *     `FeatureControl`, `Install`, `AppProfile`, ...). Because Z=2 is strictly ABOVE Z=1, pushed secondary
 *     pages slide cleanly OVER both the primary tab and the floating bottom bar — `CouiNavigationBar`'s
 *     `BlendMode.Src` glass patch can never stamp stale primary-tab pixels onto secondary screens.
 * - On tablets / foldables (>= 600.dp): ColorOS 17 side navigation rail + width-capped body.
 */
@Composable
fun ManagerScaffold(
    navController: NavHostController,
    showNavigation: Boolean,
    showPrimaryTabsLayer: Boolean,
    containerColor: Color,
    snackbarHost: @Composable () -> Unit,
    primaryTabs: @Composable () -> Unit,
    secondaryHost: @Composable (PaddingValues) -> Unit,
) {
    val surfaceStyle = LocalYukiSurfaceStyle.current
    val density = LocalDensity.current
    val sharedBackdropHost = remember { SharedPageBackdropHost() }
    var bottomBarHeightPx by remember { mutableIntStateOf(0) }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val windowHeight = with(density) {
            LocalWindowInfo.current.containerSize.height.toDp()
        }
        val compactHeight = windowHeight < 480.dp
        val useRail = maxWidth >= 600.dp
        val bottomInsets = if (useRail) {
            WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom)
        } else {
            WindowInsets(0, 0, 0, 0)
        }
        val resolvedContainer = if (surfaceStyle.isCustomBackgroundEnabled) {
            Color.Transparent
        } else {
            containerColor
        }
        val primaryBarClearance = if (!useRail) {
            if (bottomBarHeightPx > 0) {
                with(density) { bottomBarHeightPx.toDp() }
            } else {
                88.dp
            }
        } else {
            0.dp
        }
        val snackbarBottomClearance = if (showNavigation && !useRail) primaryBarClearance else 0.dp

        CompositionLocalProvider(
            LocalCompactWindow provides compactHeight,
            LocalSharedPageBackdropHost provides sharedBackdropHost,
        ) {
            ProvideCouiMenuBackdrop(sharedBackdropHost.activeBackdrop) {
                Row(Modifier.fillMaxSize()) {
                    if (showNavigation && useRail) {
                        BottomBar(navController = navController, vertical = true)
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .background(resolvedContainer)
                            .windowInsetsPadding(bottomInsets),
                    ) {
                        if (surfaceStyle.isCustomBackgroundEnabled) {
                            BackgroundLayer(surfaceStyle.isDark)
                        }

                        // Z=0 + Z=1: Primary tabs + floating glass BottomBar (bound together underneath secondary pages)
                        val primaryGroupModifier = if (!showPrimaryTabsLayer) {
                            Modifier.layout { _, _ -> layout(0, 0) {} }
                        } else {
                            Modifier.fillMaxSize()
                        }
                        Box(modifier = primaryGroupModifier, contentAlignment = Alignment.TopCenter) {
                            CompositionLocalProvider(
                                LocalTabBottomPadding provides primaryBarClearance,
                                LocalFloatingBottomBarPadding provides primaryBarClearance,
                            ) {
                                Box(
                                    Modifier
                                        .widthIn(max = ManagerUi.ListMaxWidth)
                                        .fillMaxSize(),
                                ) {
                                    primaryTabs()
                                }
                            }

                            if (!useRail) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .fillMaxWidth()
                                        .onSizeChanged { size ->
                                            if (size.height > 0 && size.height != bottomBarHeightPx) {
                                                bottomBarHeightPx = size.height
                                            }
                                        },
                                ) {
                                    BottomBar(
                                        navController = navController,
                                        vertical = false,
                                        visible = true,
                                        backdrop = sharedBackdropHost.activeBackdrop,
                                    )
                                }
                            }
                        }

                        // Z=2: Secondary screens slide cleanly OVER both primary tabs and BottomBar
                        CompositionLocalProvider(
                            LocalTabBottomPadding provides 0.dp,
                            LocalFloatingBottomBarPadding provides 0.dp,
                        ) {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                                Box(
                                    Modifier
                                        .widthIn(
                                            max = if (showNavigation) ManagerUi.ListMaxWidth else ManagerUi.ContentMaxWidth,
                                        )
                                        .fillMaxSize(),
                                ) {
                                    secondaryHost(PaddingValues(0.dp))
                                }
                            }
                        }

                        // Z=3: Root Snackbar overlay
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(
                                    start = 16.dp,
                                    end = 16.dp,
                                    bottom = snackbarBottomClearance + 8.dp,
                                ),
                        ) {
                            snackbarHost()
                        }
                    }
                }
            }
        }
    }
}
