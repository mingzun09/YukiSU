package org.rouyashiki.yukisu.ui.kit

import android.os.Build
import androidx.annotation.ChecksSdkIntAtLeast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.OverscrollEffect
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import com.itos.coui.theme.CouiTheme
import org.rouyashiki.yukisu.ui.component.LocalYukiPullRefreshCoordinator
import org.rouyashiki.yukisu.ui.component.YukiPullRefreshCoordinator
import org.rouyashiki.yukisu.ui.theme.LocalYukiPersonalization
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

private val DarkCardOutlineStroke = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.14f))
private val LightCardOutlineStroke = BorderStroke(0.8.dp, Color.Black.copy(alpha = 0.08f))

@Composable
fun yukiCardOutlineStroke(): BorderStroke? {
    if (!LocalYukiPersonalization.current.showCardOutline) return null
    return if (CouiTheme.isDark) DarkCardOutlineStroke else LightCardOutlineStroke
}

object YukiShapes {
    val CouiCard: Shape = CouiPageDefaults.shape // CouiShape(24.dp, 3f)
    val CouiMedium: Shape = CouiShape(18.dp, 2.5f)
    val CouiSmall: Shape = CouiShape(12.dp, 2.5f)
    val CouiDialog: Shape = CouiDialogDefaults.shape // CouiShape(45.dp, 3f)

    @Composable
    fun cardCouiShape(): CouiShape = LocalYukiPersonalization.current.cardCornerStyle.cardShape

    @Composable
    fun card(): Shape = LocalYukiPersonalization.current.cardCornerStyle.cardShape

    @Composable
    fun medium(): Shape = LocalYukiPersonalization.current.cardCornerStyle.mediumShape

    @Composable
    fun small(): Shape = LocalYukiPersonalization.current.cardCornerStyle.smallShape

    @Composable
    fun capsule(): Shape = CouiCapsuleShape
}

/**
 * ColorOS 17 spring overscroll vertical scroll modifier (falls back to standard [verticalScroll]
 * only in headless test environments without a finite display refresh rate).
 * When [scrollBehavior] is provided, coordinates top-edge overscroll unwind with
 * [YukiAppBarScrollBehavior] so releasing a top bounce never collapses the large top bar.
 */
@Composable
fun Modifier.yukiVerticalScroll(
    state: ScrollState,
    enabled: Boolean = true,
    scrollBehavior: YukiAppBarScrollBehavior? = null,
): Modifier {
    if (!canUseCouiDisplayEffects()) {
        return verticalScroll(state = state, enabled = enabled)
    }
    val overscroll = rememberCouiOverscrollEffect()
    if (scrollBehavior != null) {
        DisposableEffect(scrollBehavior, overscroll) {
            val check: () -> Boolean = { overscroll.isInProgress }
            scrollBehavior.topOverscrollCheck = check
            onDispose {
                if (scrollBehavior.topOverscrollCheck === check) {
                    scrollBehavior.topOverscrollCheck = null
                }
            }
        }
    }
    return couiVerticalScroll(state = state, enabled = enabled, overscrollEffect = overscroll)
}

/**
 * Coordinates [com.itos.coui.scroll.CouiOverscrollEffect] with:
 * - Collapsible top bars ([scrollBehavior]): expands the large top bar first while
 *   `collapsedFraction > 0.001f` so top-bar expansion and top-edge spring bounce never fight.
 * - Pull-to-refresh ([pullCoordinator]): lets COUI overscroll rubber-band the list smoothly on
 *   downward user drag while updating the refresh indicator in exact lockstep, and leaves fast
 *   upward flings (`NestedScrollSource.SideEffect`) 100% pure COUI over-fling spring bounce.
 * - Optional top-edge policy ([allowTopOverscroll]) when a list explicitly opts out of top bounce.
 */
internal class CoordinatedCouiOverscrollEffect(
    private val delegate: OverscrollEffect,
    private val scrollBehavior: YukiAppBarScrollBehavior?,
    private val pullCoordinator: YukiPullRefreshCoordinator?,
    private val allowTopOverscroll: Boolean = true,
) : OverscrollEffect {
    override val isInProgress: Boolean get() = delegate.isInProgress
    override val node: DelegatableNode get() = delegate.node

    private var activeTopPull = false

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

        val coordinator = pullCoordinator
        if (coordinator == null || source != NestedScrollSource.UserInput) {
            return delegate.applyToScroll(delta, source, performScroll)
        }

        var listConsumedY = 0f
        val totalConsumed = delegate.applyToScroll(delta, source) { availableForList ->
            val consumed = performScroll(availableForList)
            listConsumedY += consumed.y
            consumed
        }

        if (delta.y > 0f) {
            val overPullY = (delta.y - listConsumedY).coerceAtLeast(0f)
            if (overPullY > 0f) {
                activeTopPull = true
                coordinator.onUserPullDelta(overPullY)
            }
        } else if (delta.y < 0f && activeTopPull) {
            val reversePullY = (delta.y - listConsumedY).coerceAtMost(0f)
            if (reversePullY < 0f) {
                coordinator.onUserPullDelta(reversePullY)
            }
            if (!delegate.isInProgress) {
                activeTopPull = false
                coordinator.cancelPull()
            }
        }

        return totalConsumed
    }

    override suspend fun applyToFling(
        velocity: Velocity,
        performFling: suspend (Velocity) -> Velocity,
    ) {
        if (activeTopPull) {
            activeTopPull = false
            pullCoordinator?.onUserRelease()
        }
        if (!allowTopOverscroll && velocity.y > 0f && !delegate.isInProgress) {
            val _ = performFling(velocity)
            return
        }
        delegate.applyToFling(velocity, performFling)
    }
}

/**
 * Independent ColorOS 17 LazyColumn/LazyGrid overscroll effect.
 * Automatically bridges to an enclosing [org.rouyashiki.yukisu.ui.component.YukiPullToRefreshBox]
 * when called inside its content lambda, delivering conflict-free top & bottom spring bounce on
 * both drag and fling without frame drops.
 */
@Composable
fun rememberYukiLazyOverscroll(
    scrollBehavior: YukiAppBarScrollBehavior? = null,
    allowTopOverscroll: Boolean = true,
): OverscrollEffect? {
    if (!canUseCouiDisplayEffects()) return null
    val base = rememberCouiOverscrollEffect()
    if (scrollBehavior != null) {
        DisposableEffect(scrollBehavior, base) {
            val check: () -> Boolean = { base.isInProgress }
            scrollBehavior.topOverscrollCheck = check
            onDispose {
                if (scrollBehavior.topOverscrollCheck === check) {
                    scrollBehavior.topOverscrollCheck = null
                }
            }
        }
    }
    val pullCoordinator = LocalYukiPullRefreshCoordinator.current
    if (pullCoordinator != null) {
        DisposableEffect(pullCoordinator) {
            pullCoordinator.hasOverscrollBridge = true
            onDispose {
                pullCoordinator.hasOverscrollBridge = false
            }
        }
    }
    return if (scrollBehavior != null || pullCoordinator != null || !allowTopOverscroll) {
        remember(base, scrollBehavior, pullCoordinator, allowTopOverscroll) {
            CoordinatedCouiOverscrollEffect(
                delegate = base,
                scrollBehavior = scrollBehavior,
                pullCoordinator = pullCoordinator,
                allowTopOverscroll = allowTopOverscroll,
            )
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
