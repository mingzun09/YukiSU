package org.rouyashiki.yukisu.ui.activity.util

import android.os.SystemClock
import android.view.MotionEvent
import android.view.VelocityTracker
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FloatSpringSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.navigationevent.NavigationEvent
import com.itos.coui.shape.CouiShape
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.rouyashiki.yukisu.ui.motion.YukiMotion
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sign

/**
 * Pure COUI-Kit standard page transition & predictive back physics
 * (1:1 aligned with `com.itos.coui.navigation3.BackTransitions` & `BackMotionState`).
 */
internal object CouiNavigationDefaults {
    const val FORWARD_DURATION_MS = 300
    const val BACK_CLOSE_DURATION_MS = 300
    const val TAB_ENTER_SLIDE_MS = 240
    const val TAB_ENTER_FADE_MS = 200
    const val TAB_EXIT_SLIDE_MS = 160
    const val TAB_EXIT_FADE_MS = 130
    const val TAB_SCALE_FACTOR = 0.985f
    const val BACK_RELEASE_DURATION_MS = 320

    const val BACK_SCALE_FACTOR = 0.88f
    const val BACK_ENTERING_INITIAL_SCALE = 0.95f
    val BackDisplayMargin = 8.dp
    val NavigationTranslation = 96.dp

    val TabEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)
    val BackGestureEasing = CubicBezierEasing(0.1f, 0.1f, 0f, 1f)
    val BackCloseEasing = Easing { fraction ->
        val remaining = 1f - fraction.coerceIn(0f, 1f)
        1f - remaining * remaining * remaining
    }

    private val commitFirstSegment = CubicBezierEasing(
        0.05f / 0.166666f,
        0f,
        0.133333f / 0.166666f,
        0.06f / 0.4f,
    )
    private val commitSecondSegment = CubicBezierEasing(
        (0.208333f - 0.166666f) / (1f - 0.166666f),
        (0.82f - 0.4f) / (1f - 0.4f),
        (0.25f - 0.166666f) / (1f - 0.166666f),
        1f,
    )

    /** Pure-Kotlin piecewise Bezier equivalent of AOSP / COUI-Kit `BackCommitInterpolator`. */
    fun backCommitInterpolate(fraction: Float): Float {
        val x = fraction.coerceIn(0f, 1f)
        return if (x <= 0.166666f) {
            0.4f * commitFirstSegment.transform(x / 0.166666f)
        } else {
            0.4f + 0.6f * commitSecondSegment.transform((x - 0.166666f) / (1f - 0.166666f))
        }
    }

    val BackFlingSpring = FloatSpringSpec(dampingRatio = 0.75f, stiffness = 200f)
}

internal class CouiPageMotion(
    private val motion: YukiMotion,
    private val translationPx: Int,
    private val tabEnterTranslationPx: Int = (translationPx * 3) / 8,
    private val tabExitTranslationPx: Int = (translationPx * 5) / 24,
) {
    val enabled: Boolean get() = motion.enabled

    private val forwardFadeSpec = tween<Float>(
        durationMillis = CouiNavigationDefaults.FORWARD_DURATION_MS,
        easing = FastOutSlowInEasing,
    )
    private val forwardSlideSpec = tween<IntOffset>(
        durationMillis = CouiNavigationDefaults.FORWARD_DURATION_MS,
        easing = FastOutSlowInEasing,
    )
    private val backCloseFadeSpec = tween<Float>(
        durationMillis = CouiNavigationDefaults.BACK_CLOSE_DURATION_MS,
        easing = CouiNavigationDefaults.BackCloseEasing,
    )
    private val backCloseSlideSpec = tween<IntOffset>(
        durationMillis = CouiNavigationDefaults.BACK_CLOSE_DURATION_MS,
        easing = CouiNavigationDefaults.BackCloseEasing,
    )
    private val tabEnterSlideSpec = tween<IntOffset>(
        durationMillis = CouiNavigationDefaults.TAB_ENTER_SLIDE_MS,
        easing = CouiNavigationDefaults.TabEasing,
    )
    private val tabEnterFadeSpec = tween<Float>(
        durationMillis = CouiNavigationDefaults.TAB_ENTER_FADE_MS,
        easing = CouiNavigationDefaults.TabEasing,
    )
    private val tabExitSlideSpec = tween<IntOffset>(
        durationMillis = CouiNavigationDefaults.TAB_EXIT_SLIDE_MS,
        easing = CouiNavigationDefaults.TabEasing,
    )
    private val tabExitFadeSpec = tween<Float>(
        durationMillis = CouiNavigationDefaults.TAB_EXIT_FADE_MS,
        easing = CouiNavigationDefaults.TabEasing,
    )

    fun tabEnter(direction: Int = 0): EnterTransition = if (!enabled) {
        EnterTransition.None
    } else {
        val base = fadeIn(tabEnterFadeSpec) +
            scaleIn(
                animationSpec = tabEnterFadeSpec,
                initialScale = CouiNavigationDefaults.TAB_SCALE_FACTOR,
            )
        if (direction == 0 || tabEnterTranslationPx <= 0) {
            base
        } else {
            val offsetX = if (direction > 0) tabEnterTranslationPx else -tabEnterTranslationPx
            slideInHorizontally(animationSpec = tabEnterSlideSpec, initialOffsetX = { offsetX }) + base
        }
    }

    fun tabExit(direction: Int = 0): ExitTransition = if (!enabled) {
        ExitTransition.None
    } else {
        val base = fadeOut(tabExitFadeSpec) +
            scaleOut(
                animationSpec = tabExitFadeSpec,
                targetScale = CouiNavigationDefaults.TAB_SCALE_FACTOR,
            )
        if (direction == 0 || tabExitTranslationPx <= 0) {
            base
        } else {
            val offsetX = if (direction > 0) -tabExitTranslationPx else tabExitTranslationPx
            slideOutHorizontally(animationSpec = tabExitSlideSpec, targetOffsetX = { offsetX }) + base
        }
    }

    fun pushEnter(): EnterTransition = if (!enabled) {
        EnterTransition.None
    } else {
        slideInHorizontally(animationSpec = forwardSlideSpec, initialOffsetX = { translationPx }) +
            fadeIn(animationSpec = forwardFadeSpec)
    }

    fun pushExit(): ExitTransition = if (!enabled) {
        ExitTransition.None
    } else {
        slideOutHorizontally(animationSpec = forwardSlideSpec, targetOffsetX = { -translationPx })
    }

    fun popEnter(): EnterTransition = if (!enabled) {
        EnterTransition.None
    } else {
        slideInHorizontally(animationSpec = backCloseSlideSpec, initialOffsetX = { -translationPx })
    }

    fun popExit(): ExitTransition = if (!enabled) {
        ExitTransition.None
    } else {
        slideOutHorizontally(animationSpec = backCloseSlideSpec, targetOffsetX = { translationPx }) +
            fadeOut(animationSpec = backCloseFadeSpec)
    }
}

/**
 * Exact dual-page geometry for one frame of ColorOS 17 / COUI-Kit predictive back
 * (matching `com.itos.coui.navigation3.BackFrame`).
 */
internal data class BackFrame(
    val closing: Rect,
    val entering: Rect,
    val closingAlpha: Float = 1f,
    val scrimFraction: Float = 1f,
    val closingBlurPx: Float = 0f,
    val enteringBlurPx: Float = 0f,
)

private fun Rect.scaleCentered(scale: Float): Rect =
    Rect(
        left = center.x - width * scale / 2f,
        top = center.y - height * scale / 2f,
        right = center.x + width * scale / 2f,
        bottom = center.y + height * scale / 2f,
    )

internal fun computeBackGestureFrame(
    bounds: Rect,
    margin: Float,
    enteringOffset: Float,
    cornerRadius: Float,
    swipeEdge: Int,
    progress: Float,
    touchDeltaY: Float,
    animationBlurEnabled: Boolean = false,
): BackFrame {
    val safeProgress = if (progress.isFinite()) progress.coerceIn(0f, 1f) else 0f
    val p = CouiNavigationDefaults.BackGestureEasing.transform(safeProgress)
    val closingTarget = bounds.scaleCentered(CouiNavigationDefaults.BACK_SCALE_FACTOR).let { centered ->
        // AOSP DefaultCrossActivityBackAnimation: shift closing surface away from the swiped edge
        // leaving an 8.dp margin (left-edge swipe shifts right; right-edge swipe shifts left).
        if (swipeEdge == NavigationEvent.EDGE_RIGHT) {
            centered.translate(bounds.left + margin - centered.left, 0f)
        } else {
            centered.translate(bounds.right - centered.right - margin, 0f)
        }
    }
    val closing = lerp(bounds, closingTarget, p)
    val halfHeight = (bounds.height / 2f).coerceAtLeast(1f)
    val yRatio = (abs(touchDeltaY) / halfHeight).coerceIn(0f, 1f)
    val yOffset = max(0f, (bounds.height - closing.height) / 2f - margin) *
        (1f - (1f - yRatio) * (1f - yRatio)) * sign(touchDeltaY)
    val direction = if (swipeEdge == NavigationEvent.EDGE_RIGHT) -1f else 1f
    val baseEnteringScale = if (bounds.height > 1f) {
        ((bounds.height - cornerRadius * 0.5f) / bounds.height).coerceIn(0.95f, 0.965f)
    } else {
        0.96f
    }
    val enteringScale = baseEnteringScale + (0.985f - baseEnteringScale) * p
    val maxShiftX = min(enteringOffset * 0.25f, bounds.width * 0.03f)
    val enteringShiftX = -direction * maxShiftX * (1f - 0.5f * p)
    val entering = bounds.scaleCentered(enteringScale).translate(enteringShiftX, 0f)
    return BackFrame(
        closing = closing.translate(0f, yOffset),
        entering = entering,
        closingAlpha = 1f,
        scrimFraction = 1f - 0.25f * p,
        // Keep closing page razor-sharp during live drag (matching AOSP CrossActivityBackAnimation
        // & COUI-Kit); apply optional animation blur only during post-commit release fade-out.
        closingBlurPx = 0f,
        enteringBlurPx = 0f,
    )
}

internal fun computeBackCommitFrame(
    start: BackFrame,
    bounds: Rect,
    enteringOffset: Float,
    swipeEdge: Int,
    timeFraction: Float,
    flingVelocity: Float,
    animationBlurEnabled: Boolean = false,
): BackFrame {
    val t = timeFraction.coerceIn(0f, 1f)
    val q = ((1.0 - cos(Math.PI * t)) / 2.0).toFloat()
    val e = CouiNavigationDefaults.backCommitInterpolate(q)
    val rawFlingScale = min(
        CouiNavigationDefaults.BackFlingSpring.getValueFromNanos(
            playTimeNanos = (t * CouiNavigationDefaults.BACK_RELEASE_DURATION_MS * 1_000_000L).toLong(),
            initialValue = 1f,
            targetValue = 1f,
            initialVelocity = -flingVelocity / 100f,
        ),
        1f,
    )
    // Smoothly converge the final 15% of release time so the handoff frame lands at exact 1.0x
    // bounds with zero residual snap when NavHost takes over.
    val settleMix = ((t - 0.85f) / 0.15f).coerceIn(0f, 1f)
    val flingScale = rawFlingScale + (1f - rawFlingScale) * settleMix
    val direction = if (swipeEdge == NavigationEvent.EDGE_RIGHT) -1f else 1f
    val commitTravel = max(enteringOffset, bounds.width * 0.22f)
    val closingEnd = bounds.translate(
        start.closing.left + direction * commitTravel,
        0f,
    )
    val closingAlpha = max(1f - 4.0f * q, 0f)
    return BackFrame(
        closing = lerp(start.closing, closingEnd, e).scaleCentered(flingScale),
        entering = lerp(start.entering, bounds, e).scaleCentered(flingScale),
        closingAlpha = closingAlpha,
        scrimFraction = (1f - q).coerceIn(0f, 1f),
        closingBlurPx = if (animationBlurEnabled && closingAlpha > 0.02f) 10f * q else 0f,
        enteringBlurPx = 0f,
    )
}

private fun safeUptimeMillis(): Long =
    runCatching { SystemClock.uptimeMillis() }.getOrElse { System.nanoTime() / 1_000_000L }

internal enum class BackGesturePhase { Dragging, Cancelling, Completing }

internal class BackGestureSession(
    val outgoingId: String,
    val incomingId: String,
    val incomingRoute: String?,
    val swipeEdge: Int,
    val bounds: Rect,
    val margin: Float,
    val enteringOffset: Float,
    val cornerRadius: Float,
    val initialTouchY: Float,
    val downTimeMillis: Long,
    val sessionId: Long,
    val animationBlurEnabled: Boolean,
) {
    private var velocityTracker: VelocityTracker? = runCatching { VelocityTracker.obtain() }.getOrNull()
    var phase by mutableStateOf(BackGesturePhase.Dragging)
    var rawProgress by mutableFloatStateOf(0f)
    var touchDeltaY by mutableFloatStateOf(0f)
    var releaseProgress by mutableFloatStateOf(0f)
    var frame by mutableStateOf(gestureFrame())
    var lastRenderedFrame: BackFrame? = null

    fun matches(fromId: String, toId: String) = outgoingId == fromId && incomingId == toId
    fun contains(entryId: String) = entryId == outgoingId || entryId == incomingId

    fun gestureFrame(): BackFrame = computeBackGestureFrame(
        bounds = bounds,
        margin = margin,
        enteringOffset = enteringOffset,
        cornerRadius = cornerRadius,
        swipeEdge = swipeEdge,
        progress = rawProgress,
        touchDeltaY = touchDeltaY,
        animationBlurEnabled = animationBlurEnabled,
    )

    fun update(event: NavigationEvent) {
        val nextProgress = if (event.progress.isFinite()) event.progress.coerceIn(0f, 1f) else 0f
        rawProgress = nextProgress
        touchDeltaY = if (event.touchY.isFinite() && initialTouchY.isFinite()) {
            event.touchY - initialTouchY
        } else {
            0f
        }
        frame = gestureFrame()
        val tracker = velocityTracker ?: return
        val time = event.frameTimeMillis.takeIf { it > 0L } ?: safeUptimeMillis()
        val _ = runCatching {
            val movement = MotionEvent.obtain(
                downTimeMillis,
                time,
                MotionEvent.ACTION_MOVE,
                CouiNavigationDefaults.BackGestureEasing.transform(nextProgress),
                0f,
                0,
            )
            tracker.addMovement(movement)
            movement.recycle()
        }
    }

    fun flingVelocity(): Float {
        val tracker = velocityTracker
        val velocity = if (tracker != null) {
            runCatching {
                tracker.computeCurrentVelocity(1000)
                tracker.xVelocity.takeIf { it.isFinite() } ?: 0f
            }.getOrDefault(0f)
        } else {
            0f
        }
        var result = velocity * 100f * (1f - CouiNavigationDefaults.BACK_SCALE_FACTOR) * 2f
        if (CouiNavigationDefaults.BackGestureEasing.transform(rawProgress) < 0.1f) {
            result = max(result, 120f)
        }
        return result.coerceIn(0f, 1000f)
    }

    fun recycle() {
        val _ = runCatching { velocityTracker?.recycle() }
        velocityTracker = null
    }
}

internal data class BackFrameHold(
    val frame: BackFrame,
    val outgoingId: String,
    val incomingId: String,
    val incomingRoute: String?,
    val committed: Boolean,
) {
    val settledId: String
        get() = if (committed) incomingId else outgoingId
}

/**
 * Shared predictive-back visual bridge between [YukiNavigationHost] (Z=2 secondary routes) and
 * [org.rouyashiki.yukisu.ui.activity.component.ManagerScaffold] (Z=0+Z=1 persistent primary tabs
 * + floating glass BottomBar), so secondary -> primary predictive back animates the real primary
 * tab + BottomBar as one seamless offscreen surface with zero glass seam artifacts.
 */
@Stable
class SharedBackMotionHost {
    internal var enteringFrame by mutableStateOf<BackFrame?>(null)
    internal var enteringPrimaryRoute by mutableStateOf<String?>(null)
    internal var cornerShape by mutableStateOf<Shape>(CouiShape(24.dp))
    internal var isDark by mutableStateOf(false)
}

internal val LocalSharedBackMotionHost = staticCompositionLocalOf<SharedBackMotionHost?> { null }

/**
 * Dedicated ColorOS 17 / COUI-Kit predictive-back motion controller:
 * - Decouples drag/commit/cancel physics completely from NavHost's `transition.animateFloat`,
 *   eliminating cold-start early-settle snaps and 120Hz NavHost recomposition overhead.
 * - Uses `VelocityTracker` + `BackCommitInterpolator` + `FloatSpringSpec(0.75f, 200f)` on commit,
 *   `spring(dampingRatio = 1f, stiffness = 1500f)` on cancel, and `BackFrameHold` across the
 *   zero-duration NavHost pop handoff so the final frame never flashes or jumps.
 */
@Stable
internal class BackGestureState(
    private val scope: CoroutineScope,
    private val currentEntryId: () -> String?,
    private val previousEntryId: () -> String?,
    private val previousEntryRoute: () -> String? = { null },
    private val bottomBarRoutes: () -> Set<String> = { emptySet() },
    private val motionEnabled: () -> Boolean = { true },
    private val animationBlurEnabled: () -> Boolean = { true },
    private val sharedHost: SharedBackMotionHost? = null,
) : BackGestureObserver {
    var session by mutableStateOf<BackGestureSession?>(null)
        private set
    var handoffHold by mutableStateOf<BackFrameHold?>(null)
        private set
    var completedPair by mutableStateOf<Pair<String, String>?>(null)
        private set
    var cancelledPair by mutableStateOf<Pair<String, String>?>(null)
        private set
    /**
     * Outgoing entries whose commit has already completed/flushed and must stay invisible (`alpha = 0f`)
     * with suppressed exit transitions until NavHost's `visibleEntries` physically unmounts them.
     * Prevents a popped top page from snapping back opaque during rapid consecutive back swipes.
     */
    var dismissedOutgoingIds by mutableStateOf<Set<String>>(emptySet())
        private set

    var viewportSize: IntSize = IntSize.Zero
    var marginPx: Float = 24f
    var enteringOffsetPx: Float = 288f
    var cornerRadiusPx: Float = 72f
    var cornerShape: Shape = CouiShape(24.dp)
    var isDarkTheme: Boolean = false

    val dragProgress: Float
        get() = session?.rawProgress ?: 0f

    private var nextSessionId = 0L
    private var animationJob: Job? = null
    private var deferredMountJob: Job? = null
    private var pendingCommitAction: (() -> Unit)? = null
    private var pendingCancelAction: (() -> Unit)? = null

    fun renderFrame(): BackFrame? = session?.frame ?: handoffHold?.frame

    fun isClosingEntry(entryId: String): Boolean =
        (session?.outgoingId ?: handoffHold?.outgoingId) == entryId

    fun isEnteringEntry(entryId: String): Boolean =
        (session?.incomingId ?: handoffHold?.incomingId) == entryId

    fun isDismissedOutgoing(entryId: String): Boolean =
        completedPair?.first == entryId || entryId in dismissedOutgoingIds

    fun isBlockingTouches(): Boolean =
        session?.let { it.phase == BackGesturePhase.Completing || it.phase == BackGesturePhase.Cancelling } == true

    fun shouldSuppressTransition(fromId: String, toId: String): Boolean {
        if (session?.matches(fromId, toId) == true) return true
        if (fromId in dismissedOutgoingIds) return true
        if (completedPair == (fromId to toId)) return true
        if (cancelledPair == (fromId to toId)) return true
        return false
    }

    private fun syncSharedPrimaryHost() {
        val host = sharedHost ?: return
        val activeSession = session
        val activeHold = handoffHold
        val primaryRoutes = bottomBarRoutes()
        val incomingRoute = activeSession?.incomingRoute ?: activeHold?.incomingRoute
        val frame = renderFrame()
        if (frame != null && incomingRoute != null && incomingRoute in primaryRoutes) {
            host.cornerShape = cornerShape
            host.isDark = isDarkTheme
            host.enteringPrimaryRoute = incomingRoute
            host.enteringFrame = frame
        } else {
            host.enteringPrimaryRoute = null
            host.enteringFrame = null
        }
    }

    override fun flushInFlightCommit(): Boolean = flushInFlightCommitIfNeeded()

    override fun scheduleAfterNavSettle(onReady: () -> Unit) {
        deferredMountJob?.cancel()
        deferredMountJob = scope.launch {
            withFrameNanos { }
            onReady()
        }
    }

    override fun onStarted(event: NavigationEvent): Boolean {
        if (!motionEnabled()) return false
        if (event.swipeEdge == NavigationEvent.EDGE_NONE) return false

        // Rapid back-to-back gesture while previous commit is still animating: finish the in-flight
        // commit immediately so the first pop is never lost before starting the next gesture.
        flushInFlightCommitIfNeeded()

        val current = currentEntryId() ?: return false
        val previous = previousEntryId() ?: return false
        val bounds = resolveBounds() ?: return false

        animationJob?.cancel()
        animationJob = null
        deferredMountJob?.cancel()
        deferredMountJob = null
        val staleCancel = pendingCancelAction
        pendingCancelAction = null
        completedPair = null
        cancelledPair = null
        handoffHold = null
        session?.recycle()
        session = null
        staleCancel?.invoke()

        val startY = if (event.touchY.isFinite()) event.touchY else bounds.center.y
        val downTime = event.frameTimeMillis.takeIf { it > 0L } ?: safeUptimeMillis()
        val nextSession = BackGestureSession(
            outgoingId = current,
            incomingId = previous,
            incomingRoute = previousEntryRoute(),
            swipeEdge = event.swipeEdge,
            bounds = bounds,
            margin = marginPx,
            enteringOffset = enteringOffsetPx,
            cornerRadius = cornerRadiusPx,
            initialTouchY = startY,
            downTimeMillis = downTime,
            sessionId = ++nextSessionId,
            animationBlurEnabled = animationBlurEnabled(),
        )
        nextSession.update(event)
        session = nextSession
        syncSharedPrimaryHost()
        return true
    }

    override fun onProgressed(event: NavigationEvent) {
        val active = session
        if (active == null) {
            if (event.swipeEdge != NavigationEvent.EDGE_NONE) {
                onStarted(event)
            }
            return
        }
        if (active.phase != BackGesturePhase.Dragging) return
        active.update(event)
        syncSharedPrimaryHost()
    }

    override fun onCompleted(commitNavPop: () -> Unit): Boolean {
        val active = session ?: return false
        if (active.phase == BackGesturePhase.Completing) return true
        animationJob?.cancel()

        if (!motionEnabled()) {
            dismissedOutgoingIds = dismissedOutgoingIds + active.outgoingId
            completedPair = active.outgoingId to active.incomingId
            active.recycle()
            session = null
            handoffHold = null
            syncSharedPrimaryHost()
            commitNavPop()
            return true
        }

        active.phase = BackGesturePhase.Completing
        active.releaseProgress = active.rawProgress
        val start = active.lastRenderedFrame ?: active.frame
        val velocity = active.flingVelocity()
        active.frame = start
        syncSharedPrimaryHost()

        pendingCommitAction = commitNavPop
        animationJob = scope.launch {
            animate(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = CouiNavigationDefaults.BACK_RELEASE_DURATION_MS,
                    easing = LinearEasing,
                ),
            ) { value, _ ->
                active.frame = computeBackCommitFrame(
                    start = start,
                    bounds = active.bounds,
                    enteringOffset = active.enteringOffset,
                    swipeEdge = active.swipeEdge,
                    timeFraction = value,
                    flingVelocity = velocity,
                    animationBlurEnabled = active.animationBlurEnabled,
                )
                syncSharedPrimaryHost()
            }
            if (session === active) {
                finishCommit(active)
            }
        }
        return true
    }

    override fun onCancelled(cancelNavPop: () -> Unit): Boolean {
        val active = session ?: return false
        if (active.phase == BackGesturePhase.Completing || active.phase == BackGesturePhase.Cancelling) {
            return true
        }
        animationJob?.cancel()

        if (!motionEnabled() || active.rawProgress <= 0.001f) {
            cancelledPair = active.outgoingId to active.incomingId
            active.recycle()
            session = null
            handoffHold = null
            syncSharedPrimaryHost()
            cancelNavPop()
            return true
        }

        active.phase = BackGesturePhase.Cancelling
        active.releaseProgress = active.rawProgress
        pendingCancelAction = cancelNavPop
        animationJob = scope.launch {
            animate(
                initialValue = active.rawProgress,
                targetValue = 0f,
                animationSpec = spring(dampingRatio = 1f, stiffness = 1500f),
            ) { value, _ ->
                active.rawProgress = value.coerceIn(0f, 1f)
                active.frame = active.gestureFrame()
                syncSharedPrimaryHost()
            }
            if (session === active) {
                val cancelAction = pendingCancelAction
                pendingCancelAction = null
                cancelledPair = active.outgoingId to active.incomingId
                handoffHold = BackFrameHold(
                    frame = active.gestureFrame(),
                    outgoingId = active.outgoingId,
                    incomingId = active.incomingId,
                    incomingRoute = active.incomingRoute,
                    committed = false,
                )
                active.recycle()
                session = null
                animationJob = null
                syncSharedPrimaryHost()
                cancelAction?.invoke()
            }
        }
        return true
    }

    private fun finishCommit(active: BackGestureSession) {
        val commit = pendingCommitAction
        pendingCommitAction = null
        animationJob = null
        dismissedOutgoingIds = dismissedOutgoingIds + active.outgoingId
        completedPair = active.outgoingId to active.incomingId
        handoffHold = BackFrameHold(
            frame = active.frame,
            outgoingId = active.outgoingId,
            incomingId = active.incomingId,
            incomingRoute = active.incomingRoute,
            committed = true,
        )
        active.recycle()
        session = null
        syncSharedPrimaryHost()
        commit?.invoke()
    }

    private fun flushInFlightCommitIfNeeded(): Boolean {
        val active = session ?: return false
        if (active.phase != BackGesturePhase.Completing) return false
        animationJob?.cancel()
        finishCommit(active)
        return true
    }

    fun onPageSettled(entryId: String) {
        val hold = handoffHold
        if (hold != null && entryId == hold.settledId && entryId == currentEntryId()) {
            handoffHold = null
            completedPair = null
            cancelledPair = null
            syncSharedPrimaryHost()
        }
    }

    fun retainVisibleEntries(entryIds: Set<String>) {
        if (dismissedOutgoingIds.isNotEmpty()) {
            val remaining = dismissedOutgoingIds.filterTo(mutableSetOf()) { it in entryIds }
            if (remaining.size != dismissedOutgoingIds.size) {
                dismissedOutgoingIds = remaining
            }
        }
        val current = currentEntryId()
        val hold = handoffHold
        if (hold != null) {
            val settledPresent = hold.settledId in entryIds && current == hold.settledId
            val oldGone = if (hold.committed) hold.outgoingId !in entryIds else hold.incomingId !in entryIds
            if ((current != null && current != hold.settledId) || (settledPresent && oldGone)) {
                handoffHold = null
                completedPair = null
                cancelledPair = null
                syncSharedPrimaryHost()
            }
        }
        val active = session ?: return
        if (active.phase == BackGesturePhase.Completing) return
        if ((current != null && !active.contains(current)) ||
            (active.outgoingId !in entryIds && active.incomingId !in entryIds)
        ) {
            abort()
        }
    }

    fun resize(newSize: IntSize) {
        if (newSize.width <= 0 || newSize.height <= 0) return
        if (viewportSize != IntSize.Zero && viewportSize != newSize && session != null) {
            abort()
        }
        viewportSize = newSize
    }

    fun abort() {
        animationJob?.cancel()
        animationJob = null
        deferredMountJob?.cancel()
        deferredMountJob = null
        val commit = pendingCommitAction
        pendingCommitAction = null
        val cancel = pendingCancelAction
        pendingCancelAction = null
        val wasCommitting = session?.phase == BackGesturePhase.Completing
        val wasCancelling = session?.phase == BackGesturePhase.Cancelling
        session?.recycle()
        session = null
        handoffHold = null
        completedPair = null
        cancelledPair = null
        syncSharedPrimaryHost()
        if (wasCommitting) {
            commit?.invoke()
        } else if (wasCancelling) {
            cancel?.invoke()
        }
    }

    fun clear() {
        animationJob?.cancel()
        animationJob = null
        deferredMountJob?.cancel()
        deferredMountJob = null
        pendingCommitAction = null
        pendingCancelAction = null
        session?.recycle()
        session = null
        handoffHold = null
        completedPair = null
        cancelledPair = null
        dismissedOutgoingIds = emptySet()
        syncSharedPrimaryHost()
    }

    private fun resolveBounds(): Rect? {
        if (viewportSize.width <= 0 || viewportSize.height <= 0) return null
        return Rect(0f, 0f, viewportSize.width.toFloat(), viewportSize.height.toFloat())
    }
}
