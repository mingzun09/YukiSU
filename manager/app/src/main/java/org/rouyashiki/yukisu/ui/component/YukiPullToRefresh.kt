package org.rouyashiki.yukisu.ui.component

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import com.itos.coui.theme.CouiTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.rouyashiki.yukisu.ui.kit.YukiLoadingIndicator
import org.rouyashiki.yukisu.ui.theme.LocalYukiVisualEffects

private const val DEFAULT_PULL_DAMPING = 0.4f
private const val MAX_PULL_MULTIPLIER = 1.5f

/**
 * Coordinates ColorOS 17 spring overscroll with pull-to-refresh without stealing touch deltas
 * from [com.itos.coui.scroll.CouiOverscrollEffect].
 *
 * - User downward pull at top stretches the list smoothly via COUI overscroll while advancing
 *   [pullVisualPx] strictly in graphicsLayer / draw phases (zero recomposition per drag frame).
 * - Flinging rapidly to the top (`NestedScrollSource.SideEffect`) never activates pull-to-refresh,
 *   letting the list perform a pure 120fps ColorOS 17 over-fling spring bounce.
 */
@Stable
internal class YukiPullRefreshCoordinator(
    internal val thresholdPx: Float,
    private val scope: CoroutineScope,
) {
    var pullVisualPx by mutableFloatStateOf(0f)
        private set

    var hasOverscrollBridge: Boolean = false
    var isRefreshing: Boolean = false
    var onRefresh: () -> Unit = {}
    var onThresholdCrossed: () -> Unit = {}

    private var rawPullPx = 0f
    private var crossedThreshold = false
    private var retractJob: Job? = null

    val isPulling: Boolean
        get() = rawPullPx > 0f

    val progress: Float
        get() = if (thresholdPx > 0f) {
            (pullVisualPx / thresholdPx).coerceIn(0f, MAX_PULL_MULTIPLIER)
        } else {
            0f
        }

    fun onUserPullDelta(deltaRawPx: Float, dampingFactor: Float = DEFAULT_PULL_DAMPING) {
        if (isRefreshing || deltaRawPx == 0f) return
        retractJob?.cancel()
        retractJob = null
        val maxVisual = thresholdPx * MAX_PULL_MULTIPLIER
        val maxRaw = if (dampingFactor > 0f) maxVisual / dampingFactor else maxVisual * 2.5f
        val nextRaw = (rawPullPx + deltaRawPx).coerceIn(0f, maxRaw)
        rawPullPx = nextRaw
        val nextVisual = (nextRaw * dampingFactor).coerceIn(0f, maxVisual)
        pullVisualPx = nextVisual
        if (!crossedThreshold && nextVisual >= thresholdPx) {
            crossedThreshold = true
            onThresholdCrossed()
        } else if (crossedThreshold && nextVisual < thresholdPx * 0.9f) {
            crossedThreshold = false
        }
    }

    fun onUserRelease() {
        if (rawPullPx <= 0f) return
        val shouldRefresh = !isRefreshing && pullVisualPx >= thresholdPx
        rawPullPx = 0f
        crossedThreshold = false
        if (shouldRefresh) {
            onRefresh()
        }
        animateRetract()
    }

    fun cancelPull() {
        rawPullPx = 0f
        crossedThreshold = false
        animateRetract()
    }

    private fun animateRetract() {
        retractJob?.cancel()
        val start = pullVisualPx
        if (start <= 0.5f) {
            pullVisualPx = 0f
            return
        }
        retractJob = scope.launch {
            animate(
                initialValue = start,
                targetValue = 0f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            ) { value, _ ->
                pullVisualPx = value
            }
            pullVisualPx = 0f
        }
    }
}

internal val LocalYukiPullRefreshCoordinator =
    staticCompositionLocalOf<YukiPullRefreshCoordinator?> { null }

/**
 * Pure ColorOS 17 pull-to-refresh container harmonized with [com.itos.coui.scroll.CouiOverscrollEffect]:
 * - Lets COUI overscroll smoothly stretch & spring-rebound the list on both drag and fling.
 * - Drives the ColorOS 17 circular refresh indicator strictly in `graphicsLayer` + `Canvas` draw
 *   phases with hardware [CircleShape] clipping (zero recomposition per drag frame, zero
 *   coroutine-per-move-event overhead).
 */
@Composable
fun YukiPullToRefreshBox(
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    indicatorPadding: PaddingValues = PaddingValues(0.dp),
    content: @Composable BoxScope.() -> Unit,
) {
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val thresholdPx = remember(density) { with(density) { 68.dp.toPx() } }
    val coordinator = remember(thresholdPx, scope) {
        YukiPullRefreshCoordinator(thresholdPx = thresholdPx, scope = scope)
    }

    SideEffect {
        coordinator.isRefreshing = isRefreshing
        coordinator.onRefresh = onRefresh
        coordinator.onThresholdCrossed = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    LaunchedEffect(isRefreshing) {
        if (!isRefreshing) {
            coordinator.cancelPull()
        }
    }

    // Fallback bridge for scroll containers that pass CouiOverscrollEffect directly (e.g. Home's
    // couiVerticalScroll) or headless Robolectric environments where overscroll is null.
    // Returns Offset.Zero so CouiOverscrollEffect still receives 100% of drag delta for bounce.
    val fallbackNestedScroll = remember(coordinator) {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                if (!coordinator.hasOverscrollBridge &&
                    source == NestedScrollSource.UserInput &&
                    available.y > 0f
                ) {
                    coordinator.onUserPullDelta(available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (!coordinator.hasOverscrollBridge && coordinator.isPulling) {
                    coordinator.onUserRelease()
                }
                return Velocity.Zero
            }
        }
    }

    CompositionLocalProvider(LocalYukiPullRefreshCoordinator provides coordinator) {
        Box(
            modifier = modifier
                .nestedScroll(fallbackNestedScroll)
                .pointerInput(coordinator) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Final)
                            if (coordinator.hasOverscrollBridge || !coordinator.isPulling) continue
                            val changes = event.changes
                            if (changes.none { it.pressed }) {
                                coordinator.onUserRelease()
                            } else {
                                val dy = changes.firstOrNull { it.pressed }?.positionChange()?.y ?: 0f
                                if (dy < 0f) {
                                    coordinator.onUserPullDelta(dy)
                                }
                            }
                        }
                    }
                },
        ) {
            content()
            CouiPullToRefreshIndicator(
                coordinator = coordinator,
                isRefreshing = isRefreshing,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(indicatorPadding)
                    .padding(top = 8.dp),
            )
        }
    }
}

@Composable
private fun CouiPullToRefreshIndicator(
    coordinator: YukiPullRefreshCoordinator,
    isRefreshing: Boolean,
    modifier: Modifier = Modifier,
) {
    val activePull by remember(coordinator) {
        derivedStateOf { coordinator.pullVisualPx > 1f }
    }
    if (!isRefreshing && !activePull) return

    val dark = CouiTheme.isDark
    val colors = CouiTheme.colorScheme
    val contourEnabled = LocalYukiVisualEffects.current.contourGlowEnabled
    val containerColor = if (dark) Color(0xFF26282E) else Color.White
    val spinnerColor = colors.onSurface

    Box(
        modifier = modifier
            .graphicsLayer {
                val p = coordinator.progress
                val restPx = 10.dp.toPx()
                val dropPx = p.coerceAtMost(1.25f) * 44.dp.toPx()
                translationY = if (isRefreshing) maxOf(restPx, dropPx) else dropPx
                val scale = if (isRefreshing) 1f else p.coerceIn(0f, 1f)
                scaleX = scale
                scaleY = scale
                alpha = if (isRefreshing) 1f else (p * 1.4f).coerceIn(0f, 1f)
            }
            .shadow(elevation = 6.dp, shape = CircleShape, clip = false)
            .size(40.dp)
            .clip(CircleShape)
            .background(containerColor)
            .then(
                if (contourEnabled) {
                    Modifier.border(
                        width = 0.75.dp,
                        color = if (dark) Color.White.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.06f),
                        shape = CircleShape,
                    )
                } else {
                    Modifier
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (isRefreshing) {
            YukiLoadingIndicator(size = 22.dp, color = spinnerColor)
        } else {
            Canvas(modifier = Modifier.size(22.dp)) {
                val clamped = coordinator.progress.coerceIn(0f, 1f)
                val strokeWidth = size.minDimension * (7f / 84f)
                val diameter = size.minDimension * (76f / 84f)
                drawArc(
                    color = spinnerColor,
                    startAngle = -90f + clamped * 160f,
                    sweepAngle = (clamped * 280f).coerceAtLeast(18f),
                    useCenter = false,
                    topLeft = center - Offset(diameter / 2f, diameter / 2f),
                    size = Size(diameter, diameter),
                    alpha = 0.85f,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                )
            }
        }
    }
}
