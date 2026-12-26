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
 * Zero-redundant-FBO ColorOS 17 Root Application Shell:
 * - Mounted ONCE at app root, keeping the single [com.itos.coui.navigation.NavigationBar]
 *   and its [com.itos.coui.effect.CouiFloatingRenderer] permanently alive across tab switches
 *   and push/pop navigation.
 * - Eliminates the redundant outer full-screen `CouiScaffold` offscreen FBO: the active
 *   [org.rouyashiki.yukisu.ui.kit.YukiPageScaffold] publishes its single body `CouiBackdrop`
 *   through [LocalSharedPageBackdropHost], which the floating [BottomBar] samples directly.
 */
@Composable
fun ManagerScaffold(
    navController: NavHostController,
    showNavigation: Boolean,
    containerColor: Color,
    snackbarHost: @Composable () -> Unit,
    content: @Composable (PaddingValues) -> Unit,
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
        val floatingClearance = if (showNavigation && !useRail) {
            if (bottomBarHeightPx > 0) {
                with(density) { bottomBarHeightPx.toDp() }
            } else {
                88.dp
            }
        } else {
            0.dp
        }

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
                    // Main navigation viewport (bottom layer, records the single active page CouiBackdrop)
                    CompositionLocalProvider(
                        LocalTabBottomPadding provides floatingClearance,
                        LocalFloatingBottomBarPadding provides floatingClearance,
                    ) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                            if (surfaceStyle.isCustomBackgroundEnabled) {
                                BackgroundLayer(surfaceStyle.isDark)
                            }
                            Box(
                                Modifier
                                    .widthIn(
                                        max = if (showNavigation) ManagerUi.ListMaxWidth else ManagerUi.ContentMaxWidth,
                                    )
                                    .fillMaxSize(),
                            ) {
                                content(PaddingValues(0.dp))
                            }
                        }
                    }

                    // Snackbar overlay above bottom navigation bar
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(
                                start = 16.dp,
                                end = 16.dp,
                                bottom = floatingClearance + 8.dp,
                            ),
                    ) {
                        snackbarHost()
                    }

                    // Floating ColorOS 17 glass BottomBar sampling the active page's single CouiBackdrop directly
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
                                visible = showNavigation,
                                backdrop = sharedBackdropHost.activeBackdrop,
                            )
                        }
                    }
                }
            }
            }
        }
    }
}
