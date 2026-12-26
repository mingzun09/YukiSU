package org.rouyashiki.yukisu.ui.kit

import android.os.Build
import androidx.annotation.ChecksSdkIntAtLeast
import androidx.compose.foundation.OverscrollEffect
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import com.itos.coui.dialog.CouiDialogDefaults
import com.itos.coui.effect.CouiFloatingRenderer
import com.itos.coui.layout.CouiPageDefaults
import com.itos.coui.layout.rememberCouiImeInsets
import com.itos.coui.scroll.couiVerticalScroll
import com.itos.coui.scroll.rememberCouiOverscrollEffect
import com.itos.coui.shape.CouiCapsuleShape
import com.itos.coui.shape.CouiShape
import org.rouyashiki.yukisu.ui.theme.LocalYukiVisualEffects

/** True inside COUI Scaffold overlay slots (topBar, bottomBar, FAB) where LocalCouiBackdrop is provided. */
internal val LocalYukiHasCouiBackdrop = staticCompositionLocalOf { false }

/**
 * Checks whether the current host window has a valid finite display refresh rate.
 * Guards COUI spring/overscroll/shader APIs against headless Robolectric environments where View.display is null.
 */
@Composable
internal fun canUseCouiDisplayEffects(): Boolean {
    val display = LocalView.current.display
    return display != null && display.refreshRate.isFinite() && display.refreshRate > 0f
}

/** True when real-time visual blur is enabled by user preference and supported by the display. */
@Composable
internal fun canUseCouiVisualBlur(): Boolean =
    LocalYukiVisualEffects.current.visualBlurEnabled && canUseCouiDisplayEffects()

private val couiFloatingRendererAvailable: Boolean by lazy {
    Build.VERSION.SDK_INT >= 34 && runCatching { CouiFloatingRenderer.standalone() }.isSuccess
}

@ChecksSdkIntAtLeast(api = Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
internal fun supportsCouiFloatingEffects(): Boolean = couiFloatingRendererAvailable

@ChecksSdkIntAtLeast(api = Build.VERSION_CODES.TIRAMISU)
internal fun supportsCouiShaderEffects(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

object YukiShapes {
    val CouiCard: Shape = CouiPageDefaults.shape // CouiShape(24.dp, 3f)
    val CouiMedium: Shape = CouiShape(18.dp, 2.5f)
    val CouiSmall: Shape = CouiShape(12.dp, 2.5f)
    val CouiDialog: Shape = CouiDialogDefaults.shape // CouiShape(45.dp, 3f)

    @Composable
    fun card(): Shape = CouiCard

    @Composable
    fun medium(): Shape = CouiMedium

    @Composable
    fun small(): Shape = CouiSmall

    @Composable
    fun capsule(): Shape = CouiCapsuleShape
}

/**
 * ColorOS 17 spring overscroll vertical scroll modifier (falls back to standard [verticalScroll]
 * only in headless test environments without a finite display refresh rate).
 */
@Composable
fun Modifier.yukiVerticalScroll(
    state: ScrollState,
    enabled: Boolean = true,
): Modifier {
    if (!canUseCouiDisplayEffects()) {
        return verticalScroll(state = state, enabled = enabled)
    }
    val overscroll = rememberCouiOverscrollEffect()
    return couiVerticalScroll(state = state, enabled = enabled, overscrollEffect = overscroll)
}

/**
 * Coordinates [com.itos.coui.scroll.CouiOverscrollEffect] with top-edge policies:
 * - When [allowTopOverscroll] is false (e.g. Module / SuperUser pull-to-refresh lists), disables
 *   top-edge drag & fling spring bounce so reaching item 0 stops crisply with zero jank while
 *   retaining bottom-edge spring bounce.
 * - When [scrollBehavior] is supplied on collapsible top-bar pages, skips premature top-edge
 *   overfling while the large top bar is still collapsed (`collapsedFraction > 0.001f`) so the
 *   top bar smoothly expands first without a double-spring jerk.
 */
private class TopBarCoordinatedOverscrollEffect(
    private val delegate: OverscrollEffect,
    private val scrollBehavior: YukiAppBarScrollBehavior?,
    private val allowTopOverscroll: Boolean,
) : OverscrollEffect {
    override val isInProgress: Boolean get() = delegate.isInProgress
    override val node: DelegatableNode get() = delegate.node

    override fun applyToScroll(
        delta: Offset,
        source: NestedScrollSource,
        performScroll: (Offset) -> Offset,
    ): Offset {
        if (delta.y > 0f && !delegate.isInProgress) {
            if (!allowTopOverscroll || (scrollBehavior != null && scrollBehavior.collapsedFraction > 0.001f)) {
                return performScroll(delta)
            }
        }
        return delegate.applyToScroll(delta, source, performScroll)
    }

    override suspend fun applyToFling(
        velocity: Velocity,
        performFling: suspend (Velocity) -> Velocity,
    ) {
        if (!allowTopOverscroll && velocity.y > 0f && !delegate.isInProgress) {
            val _ = performFling(velocity)
            return
        }
        delegate.applyToFling(velocity, performFling)
    }
}

/**
 * Independent ColorOS 17 LazyColumn/LazyGrid overscroll effect.
 * Pass [scrollBehavior] on pages with [YukiCollapsibleTopAppBar] so top-bar expansion and
 * top-edge spring bounce never fight each other at `scroll == 0`, or set [allowTopOverscroll]
 * to `false` on dense pull-to-refresh lists (Module / SuperUser) to eliminate top-edge bounce jank.
 */
@Composable
fun rememberYukiLazyOverscroll(
    scrollBehavior: YukiAppBarScrollBehavior? = null,
    allowTopOverscroll: Boolean = true,
): OverscrollEffect? {
    if (!canUseCouiDisplayEffects()) return null
    val base = rememberCouiOverscrollEffect()
    return if (scrollBehavior != null || !allowTopOverscroll) {
        remember(base, scrollBehavior, allowTopOverscroll) {
            TopBarCoordinatedOverscrollEffect(base, scrollBehavior, allowTopOverscroll)
        }
    } else {
        base
    }
}

/**
 * Applies COUI-safe edge-to-edge IME viewport resizing outside scrollable containers/scaffolds.
 */
@Composable
fun Modifier.yukiImeViewport(background: Color): Modifier {
    return this
        .background(background)
        .windowInsetsPadding(rememberCouiImeInsets())
}
