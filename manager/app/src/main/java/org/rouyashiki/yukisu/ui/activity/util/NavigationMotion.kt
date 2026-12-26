package org.rouyashiki.yukisu.ui.activity.util

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.FloatSpringSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.IntOffset
import androidx.navigationevent.NavigationEvent
import org.rouyashiki.yukisu.ui.motion.YukiMotion
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sign

/**
 * Pure COUI-Kit standard page transition & predictive back physics
 * (aligned directly with `com.itos.coui.navigation3.BackTransitions` & `BackMotionState`).
 */
internal object CouiNavigationDefaults {
    const val FORWARD_DURATION_MS = 300
    const val BACK_CLOSE_DURATION_MS = 300
    const val TAB_ENTER_SLIDE_MS = 240
    const val TAB_ENTER_FADE_MS = 200
    const val TAB_EXIT_SLIDE_MS = 160
    const val TAB_EXIT_FADE_MS = 130
    const val TAB_SCALE_FACTOR = 0.985f
    const val BACK_RELEASE_DURATION_MS = 450

    const val BACK_SCALE_FACTOR = 0.85f
    const val BACK_ENTERING_INITIAL_SCALE = 0.95f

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

    /**
     * Directional ColorOS 17 primary tab entry transition:
     * - [direction] > 0: moving right across bottom tabs (incoming glides softly from right).
     * - [direction] < 0: moving left across bottom tabs (incoming glides softly from left).
     * - [direction] == 0: smooth crossfade + subtle scale-in fallback.
     */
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

    /**
     * Directional ColorOS 17 primary tab exit transition with gentle opposite parallax drift.
     */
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

internal enum class BackGesturePhase { Dragging, Cancelling, Completing }

internal data class BackGestureSession(
    val outgoingId: String,
    val incomingId: String,
    val swipeEdge: Int,
    val phase: BackGesturePhase = BackGesturePhase.Dragging,
    val releaseProgress: Float = 0f,
    val initialTouchY: Float = 0f,
    val currentTouchY: Float = 0f,
    val sessionId: Long = 0L,
) {
    fun matches(fromId: String, toId: String) = outgoingId == fromId && incomingId == toId
    fun contains(entryId: String) = entryId == outgoingId || entryId == incomingId

    val touchDeltaY: Float
        get() = if (initialTouchY.isFinite() && currentTouchY.isFinite()) currentTouchY - initialTouchY else 0f
}

internal class BackGestureState(
    private val currentEntryId: () -> String?,
    private val previousEntryId: () -> String?,
) : BackGestureObserver {
    var session by mutableStateOf<BackGestureSession?>(null)
        private set
    var dragProgress by mutableFloatStateOf(0f)
        private set
    private var nextSessionId = 0L
    private val progressKeys = mutableMapOf<String, Pair<String, String>>()

    fun progressKey(entryId: String): Pair<String, String>? =
        if (entryId == currentEntryId() || session?.contains(entryId) == true) progressKeys[entryId] else null

    override fun onStarted(event: NavigationEvent) {
        val current = currentEntryId() ?: return
        val previous = previousEntryId() ?: return
        val progressKey = current to previous
        progressKeys[current] = progressKey
        progressKeys[previous] = progressKey
        val initialProgress = if (event.progress.isFinite()) event.progress.coerceIn(0f, 1f) else 0f
        dragProgress = initialProgress
        val startY = if (event.touchY.isFinite()) event.touchY else 0f
        session = BackGestureSession(
            outgoingId = current,
            incomingId = previous,
            swipeEdge = event.swipeEdge,
            initialTouchY = startY,
            currentTouchY = startY,
            sessionId = ++nextSessionId,
        )
    }

    override fun onProgressed(event: NavigationEvent) {
        val nextProgress = if (event.progress.isFinite()) event.progress.coerceIn(0f, 1f) else 0f
        dragProgress = nextProgress
        val active = session
        if (active == null) {
            onStarted(event)
            return
        }
        if (event.touchY.isFinite() && active.currentTouchY != event.touchY) {
            session = active.copy(currentTouchY = event.touchY)
        }
    }

    override fun onCompleted() {
        session = session?.copy(phase = BackGesturePhase.Completing, releaseProgress = dragProgress)
    }

    override fun onCancelled() {
        val active = session ?: return
        if (dragProgress <= 0.001f) {
            dragProgress = 0f
            session = null
        } else {
            session = active.copy(phase = BackGesturePhase.Cancelling, releaseProgress = dragProgress)
        }
    }

    fun onPageSettled(entryId: String) {
        val active = session ?: return
        if (active.phase == BackGesturePhase.Dragging) return
        val current = currentEntryId()
        if (entryId == current && active.contains(entryId)) {
            dragProgress = 0f
            session = null
        }
    }

    fun retainVisibleEntries(entryIds: Set<String>) {
        progressKeys.keys.removeAll { it !in entryIds && it != currentEntryId() }
        val active = session ?: return
        val current = currentEntryId()
        if ((current != null && !active.contains(current)) ||
            (active.outgoingId !in entryIds && active.incomingId !in entryIds)
        ) {
            dragProgress = 0f
            session = null
        }
    }

    fun clear() {
        dragProgress = 0f
        session = null
        progressKeys.clear()
    }
}

internal fun <T> predictiveBackSpec(): FiniteAnimationSpec<T> =
    tween(CouiNavigationDefaults.BACK_RELEASE_DURATION_MS, easing = LinearEasing)

internal data class PredictivePageTransform(
    val scale: Float = 1f,
    val offsetXFraction: Float = 0f,
    val offsetYFraction: Float = 0f,
    val alpha: Float = 1f,
    val dim: Float = 0f,
    val blurRadiusPx: Float = 0f,
)

/**
 * Computes COUI-Kit standard `CouiBackPreset.AOSP` predictive-back geometry + ColorOS 17 motion blur:
 * - Outgoing card scales smoothly to `0.85f` with `CubicBezierEasing(0.1f, 0.1f, 0f, 1f)`,
 *   tracks finger Y offset, and settles smoothly with `BackCommitInterpolator` on release.
 * - Entering page underneath reveals from `0.95f` scale shifted subtly left with scrim dimming.
 * - Optional ColorOS 17 Animation Blur gently blurs the outgoing surface during fast release.
 */
internal fun predictivePageTransform(
    session: BackGestureSession,
    outgoing: Boolean,
    progress: Float,
    viewportHeightPx: Float = 2400f,
    isDark: Boolean = true,
    animationBlurEnabled: Boolean = true,
): PredictivePageTransform {
    val raw = progress.coerceIn(0f, 1f)
    val eased = CouiNavigationDefaults.BackGestureEasing.transform(raw)
    val direction = when (session.swipeEdge) {
        NavigationEvent.EDGE_LEFT -> 1
        NavigationEvent.EDGE_RIGHT -> -1
        else -> 1
    }
    val scrimMax = if (isDark) 0.55f else 0.20f

    if (!outgoing) {
        val enteringScale = if (session.phase == BackGesturePhase.Completing) {
            val remaining = (1f - session.releaseProgress).coerceAtLeast(0.001f)
            val commitFraction = ((raw - session.releaseProgress) / remaining).coerceIn(0f, 1f)
            val q = ((1.0 - cos(Math.PI * commitFraction)) / 2.0).toFloat()
            val e = CouiNavigationDefaults.backCommitInterpolate(q)
            val startScale = CouiNavigationDefaults.BACK_ENTERING_INITIAL_SCALE
            startScale + (1f - startScale) * e
        } else {
            CouiNavigationDefaults.BACK_ENTERING_INITIAL_SCALE +
                (1f - CouiNavigationDefaults.BACK_ENTERING_INITIAL_SCALE) * eased * 0.25f
        }
        val offsetFraction = -direction * 0.04f * (1f - eased)
        val dimAlpha = scrimMax * (1f - raw)
        val blurPx = if (animationBlurEnabled && raw > 0.02f && raw < 0.98f) {
            (1f - raw) * 8f
        } else {
            0f
        }
        return PredictivePageTransform(
            scale = enteringScale,
            offsetXFraction = offsetFraction,
            dim = dimAlpha,
            blurRadiusPx = blurPx,
        )
    }

    val scale = 1f - (1f - CouiNavigationDefaults.BACK_SCALE_FACTOR) * eased
    val marginFraction = 0.02f
    val targetOffset = if (session.swipeEdge == NavigationEvent.EDGE_RIGHT) {
        0f
    } else {
        (1f - scale) / 2f - marginFraction
    }
    val yRatio = if (viewportHeightPx > 1f) {
        (abs(session.touchDeltaY) / (viewportHeightPx / 2f)).coerceIn(0f, 1f)
    } else {
        0f
    }
    val maxYFraction = max(0f, (1f - scale) / 2f - marginFraction)
    val yOffsetFraction = maxYFraction * (1f - (1f - yRatio) * (1f - yRatio)) * sign(session.touchDeltaY)

    if (session.phase == BackGesturePhase.Cancelling && session.releaseProgress > 0f) {
        val remaining = (raw / session.releaseProgress).coerceIn(0f, 1f)
        return PredictivePageTransform(
            scale = 1f - (1f - scale) * remaining,
            offsetXFraction = targetOffset * remaining,
            offsetYFraction = yOffsetFraction * remaining,
            alpha = 1f,
            blurRadiusPx = 0f,
        )
    }

    if (session.phase == BackGesturePhase.Completing) {
        val remaining = (1f - session.releaseProgress).coerceAtLeast(0.001f)
        val commitFraction = ((raw - session.releaseProgress) / remaining).coerceIn(0f, 1f)
        val q = ((1.0 - cos(Math.PI * commitFraction)) / 2.0).toFloat()
        val e = CouiNavigationDefaults.backCommitInterpolate(q)
        val exitAlpha = max(1f - 3.2f * q, 0f)
        val blurPx = if (animationBlurEnabled) 18f * q else 0f
        return PredictivePageTransform(
            scale = scale * (1f - 0.05f * e),
            offsetXFraction = targetOffset + direction * 0.14f * e,
            offsetYFraction = yOffsetFraction * (1f - e),
            alpha = exitAlpha,
            blurRadiusPx = blurPx,
        )
    }

    val dragBlur = if (animationBlurEnabled) 4f * eased else 0f
    return PredictivePageTransform(
        scale = scale,
        offsetXFraction = targetOffset * eased,
        offsetYFraction = yOffsetFraction * eased,
        alpha = 1f,
        blurRadiusPx = dragBlur,
    )
}
