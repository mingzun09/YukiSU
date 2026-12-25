package org.rouyashiki.yukisu.ui.activity.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.itos.coui.layout.Scaffold as CouiScaffold
import org.rouyashiki.yukisu.ui.kit.LocalTabBottomPadding
import org.rouyashiki.yukisu.ui.kit.LocalYukiHasCouiBackdrop
import org.rouyashiki.yukisu.ui.theme.BackgroundLayer
import org.rouyashiki.yukisu.ui.theme.LocalCompactWindow
import org.rouyashiki.yukisu.ui.theme.LocalYukiSurfaceStyle
import org.rouyashiki.yukisu.ui.theme.ManagerUi

/** Provided by MainActivity so BottomBar avoids casting LocalContext to MainActivity. */
val LocalHideOtherInfo = staticCompositionLocalOf { false }

/** Alias kept for compatibility with top-level screens reading bottom floating bar clearance. */
val LocalFloatingBottomBarPadding = staticCompositionLocalOf<Dp> { 0.dp }

/**
 * Pure COUI-Kit Root Application Shell:
 * - Mounted ONCE at app root (never per-destination!), keeping the single [CouiNavigationBar]
 *   and its [com.itos.coui.effect.CouiFloatingRenderer] permanently alive across tab switches
 *   and push/pop navigation for zero-jank 120fps transitions.
 * - On phones (< 600.dp): single [CouiScaffold] recording the viewport backdrop directly for
 *   the floating glass [BottomBar] (`visible = showNavigation`).
 * - On tablets / foldables (>= 600.dp): ColorOS 17 side navigation rail + width-capped body.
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

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val windowHeight = with(LocalDensity.current) {
            LocalWindowInfo.current.containerSize.height.toDp()
        }
        val compactHeight = windowHeight < 480.dp
        val useRail = maxWidth >= 600.dp
        val bottomInsets = if (useRail) {
            WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom)
        } else {
            WindowInsets(0, 0, 0, 0)
        }
        CompositionLocalProvider(
            LocalCompactWindow provides compactHeight,
        ) {
            Row(Modifier.fillMaxSize()) {
                if (showNavigation && useRail) {
                    BottomBar(navController = navController, vertical = true)
                }
                val resolvedContainer = if (surfaceStyle.isCustomBackgroundEnabled) {
                    Color.Transparent
                } else {
                    containerColor
                }
                CouiScaffold(
                    modifier = Modifier
                        .weight(1f)
                        .windowInsetsPadding(bottomInsets),
                    containerColor = resolvedContainer,
                    windowInsets = WindowInsets(0, 0, 0, 0),
                    bottomBar = {
                        if (!useRail) {
                            CompositionLocalProvider(LocalYukiHasCouiBackdrop provides true) {
                                BottomBar(
                                    navController = navController,
                                    vertical = false,
                                    visible = showNavigation,
                                )
                            }
                        }
                    },
                    floatingActionButton = {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                        ) {
                            snackbarHost()
                        }
                    },
                ) { couiPadding ->
                    val floatingClearance = if (showNavigation && !useRail) {
                        couiPadding.calculateBottomPadding()
                    } else {
                        0.dp
                    }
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
                }
            }
        }
    }
}
