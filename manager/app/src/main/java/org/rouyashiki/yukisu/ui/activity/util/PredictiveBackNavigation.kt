package org.rouyashiki.yukisu.ui.activity.util

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import com.ramcosta.composedestinations.animations.NavHostAnimatedDestinationStyle
import com.ramcosta.composedestinations.manualcomposablecalls.ManualComposableCallsBuilder
import com.ramcosta.composedestinations.manualcomposablecalls.composable
import com.ramcosta.composedestinations.rememberNavHostEngine
import com.ramcosta.composedestinations.spec.DestinationStyle
import com.ramcosta.composedestinations.spec.Direction
import com.ramcosta.composedestinations.spec.NavGraphSpec
import com.ramcosta.composedestinations.spec.NavHostEngine
import com.ramcosta.composedestinations.spec.TypedDestinationSpec
import org.rouyashiki.yukisu.ui.kit.LocalIsActivePage
import org.rouyashiki.yukisu.ui.motion.LocalYukiMotion
import org.rouyashiki.yukisu.ui.theme.BackgroundLayer
import org.rouyashiki.yukisu.ui.theme.LocalYukiSurfaceStyle
import org.rouyashiki.yukisu.ui.theme.LocalYukiVisualEffects

internal val LocalPredictiveBackEnabled = staticCompositionLocalOf { true }
private val LocalBackGestureState = staticCompositionLocalOf<BackGestureState?> { null }
private val LocalBottomBarRoutes = staticCompositionLocalOf<Set<String>> { emptySet() }

private val COUI_NAVIGATION_TRANSLATION = 96.dp
private val COUI_TAB_ENTER_TRANSLATION = 36.dp
private val COUI_TAB_EXIT_TRANSLATION = 20.dp

@Composable
fun rememberPredictiveBackNavHostEngine(
    bottomBarRoutes: Collection<String>,
    predictiveBackEnabled: Boolean,
): NavHostEngine {
    val delegate = rememberNavHostEngine()
    val enabled = rememberUpdatedState(predictiveBackEnabled)
    val orderedRoutes = remember(bottomBarRoutes) { bottomBarRoutes.toList() }
    return remember(delegate, orderedRoutes) {
        PredictiveBackNavHostEngine(delegate, orderedRoutes, enabled)
    }
}

private class PredictiveBackNavHostEngine(
    delegate: NavHostEngine,
    private val bottomBarRoutes: List<String>,
    private val predictiveBackEnabled: State<Boolean>,
) : NavHostEngine by delegate {
    @Composable
    override fun NavHost(
        modifier: Modifier,
        route: String,
        start: Direction,
        defaultTransitions: NavHostAnimatedDestinationStyle,
        navController: NavHostController,
        builder: NavGraphBuilder.() -> Unit,
    ) {
        YukiNavigationHost(
            navController = navController,
            startDestination = start.route,
            modifier = modifier,
            route = route,
            bottomBarRoutes = bottomBarRoutes,
            predictiveBackEnabled = predictiveBackEnabled.value,
            builder = builder,
        )
    }
}

@Composable
internal fun YukiNavigationHost(
    navController: NavHostController,
    startDestination: String,
    modifier: Modifier = Modifier,
    route: String? = null,
    bottomBarRoutes: Collection<String> = emptyList(),
    predictiveBackEnabled: Boolean = true,
    builder: NavGraphBuilder.() -> Unit,
) {
    val density = LocalDensity.current
    val translationPx = with(density) { COUI_NAVIGATION_TRANSLATION.roundToPx() }
    val tabEnterPx = with(density) { COUI_TAB_ENTER_TRANSLATION.roundToPx() }
    val tabExitPx = with(density) { COUI_TAB_EXIT_TRANSLATION.roundToPx() }
    val motion by rememberUpdatedState(
        CouiPageMotion(
            motion = LocalYukiMotion.current,
            translationPx = translationPx,
            tabEnterTranslationPx = tabEnterPx,
            tabExitTranslationPx = tabExitPx,
        ),
    )
    val routeOrder = remember(bottomBarRoutes) {
        bottomBarRoutes.withIndex().associate { (idx, r) -> r to idx }
    }
    val bottomBarRouteSet = remember(bottomBarRoutes) { bottomBarRoutes.toSet() }
    fun tabDirection(fromRoute: String?, toRoute: String?): Int {
        val fromIdx = routeOrder[fromRoute] ?: return 0
        val toIdx = routeOrder[toRoute] ?: return 0
        return (toIdx - fromIdx).coerceIn(-1, 1)
    }
    val gestures = remember(navController) {
        BackGestureState(
            currentEntryId = { navController.currentBackStackEntry?.id },
            previousEntryId = { navController.previousBackStackEntry?.id },
        )
    }
    val dispatcherOwner = rememberGuardedNavigationDispatcher(navController, predictiveBackEnabled, gestures)

    LaunchedEffect(navController, gestures) {
        navController.visibleEntries.collect { entries ->
            val ids = entries.mapTo(mutableSetOf()) { it.id }
            gestures.retainVisibleEntries(ids)
        }
    }
    DisposableEffect(gestures) { onDispose { gestures.clear() } }

    CompositionLocalProvider(
        LocalPredictiveBackEnabled provides predictiveBackEnabled,
        LocalBackGestureState provides gestures,
        LocalBottomBarRoutes provides bottomBarRouteSet,
        LocalNavigationEventDispatcherOwner provides dispatcherOwner,
    ) {
        androidx.navigation.compose.NavHost(
            navController = navController,
            startDestination = startDestination,
            modifier = modifier.fillMaxSize(),
            route = route,
            contentAlignment = Alignment.Center,
            enterTransition = {
                if (gestures.session?.matches(initialState.id, targetState.id) == true) {
                    EnterTransition.None
                } else {
                    val from = initialState.destination.route
                    val to = targetState.destination.route
                    val isTabSwitch = from in bottomBarRouteSet && to in bottomBarRouteSet
                    if (isTabSwitch) motion.tabEnter(tabDirection(from, to)) else motion.pushEnter()
                }
            },
            exitTransition = {
                if (gestures.session?.matches(initialState.id, targetState.id) == true) {
                    ExitTransition.None
                } else {
                    val from = initialState.destination.route
                    val to = targetState.destination.route
                    val isTabSwitch = from in bottomBarRouteSet && to in bottomBarRouteSet
                    if (isTabSwitch) motion.tabExit(tabDirection(from, to)) else motion.pushExit()
                }
            },
            popEnterTransition = {
                if (gestures.session?.matches(initialState.id, targetState.id) == true) {
                    EnterTransition.None
                } else {
                    val from = initialState.destination.route
                    val to = targetState.destination.route
                    val isTabSwitch = from in bottomBarRouteSet && to in bottomBarRouteSet
                    if (isTabSwitch) motion.tabEnter(tabDirection(from, to)) else motion.popEnter()
                }
            },
            popExitTransition = {
                if (gestures.session?.matches(initialState.id, targetState.id) == true) {
                    ExitTransition.None
                } else {
                    val from = initialState.destination.route
                    val to = targetState.destination.route
                    val isTabSwitch = from in bottomBarRouteSet && to in bottomBarRouteSet
                    if (isTabSwitch) motion.tabExit(tabDirection(from, to)) else motion.popExit()
                }
            },
            predictivePopEnterTransition = { EnterTransition.None },
            predictivePopExitTransition = { ExitTransition.None },
            builder = builder,
        )
    }
}

fun ManualComposableCallsBuilder.predictiveBackSurfaces(
    navGraph: NavGraphSpec,
    page: @Composable (route: String?, contentModifier: Modifier, content: @Composable () -> Unit) -> Unit,
) {
    navGraph.destinations.forEach { destination ->
        if (destination.style is DestinationStyle.Default || destination.style is DestinationStyle.Animated) {
            predictiveBackSurface(destination, page)
        }
    }
    navGraph.nestedNavGraphs.forEach { predictiveBackSurfaces(it, page) }
}

private fun <T> ManualComposableCallsBuilder.predictiveBackSurface(
    destination: TypedDestinationSpec<T>,
    page: @Composable (route: String?, contentModifier: Modifier, content: @Composable () -> Unit) -> Unit,
) {
    composable(destination) {
        YukiNavigationPage(
            entryId = navBackStackEntry.id,
            route = navBackStackEntry.destination.route,
        ) {
            page(navBackStackEntry.destination.route, Modifier) { with(destination) { Content() } }
        }
    }
}

@Composable
internal fun AnimatedVisibilityScope.YukiNavigationPage(
    entryId: String,
    route: String? = null,
    content: @Composable () -> Unit,
) {
    val gestures = LocalBackGestureState.current
    val session = gestures?.session?.takeIf { it.contains(entryId) }
    val outgoing = session?.outgoingId == entryId
    val bottomBarRoutes = LocalBottomBarRoutes.current
    val isPrimaryTab = route != null && route in bottomBarRoutes
    val visualEffects = LocalYukiVisualEffects.current
    val surfaceStyle = LocalYukiSurfaceStyle.current
    val motionEnabled = LocalYukiMotion.current.enabled
    val animationBlurActive = visualEffects.animationBlurEnabled && motionEnabled

    val progress = key(gestures?.progressKey(entryId)) {
        transition.animateFloat(
            transitionSpec = { if (session != null) predictiveBackSpec() else snap() },
            label = "couiPredictiveBackProgress",
        ) { state ->
            if (session == null) {
                0f
            } else if (outgoing) {
                if (state == EnterExitState.PostExit) 1f else 0f
            } else {
                if (state == EnterExitState.PreEnter) 0f else 1f
            }
        }
    }

    // Lightweight ColorOS 17 Animation Blur during non-gesture secondary entry only
    // (avoids simultaneously running two full-screen 1272x2772 BlurEffect FBOs on push/pop).
    val transitionBlurPx by transition.animateFloat(
        transitionSpec = {
            if (animationBlurActive && session == null && !isPrimaryTab) {
                tween(durationMillis = 180, easing = FastOutSlowInEasing)
            } else {
                snap()
            }
        },
        label = "couiTransitionAnimationBlur",
    ) { state ->
        if (!animationBlurActive || session != null || isPrimaryTab) {
            0f
        } else {
            when (state) {
                EnterExitState.PreEnter -> 5f
                EnterExitState.Visible, EnterExitState.PostExit -> 0f
            }
        }
    }

    val cancelFallback = remember(session?.sessionId) { Animatable(0f) }
    var cancelFallbackDone by remember(session?.sessionId) { mutableStateOf(false) }

    LaunchedEffect(session?.sessionId, session?.phase) {
        val active = session ?: return@LaunchedEffect
        if (active.phase == BackGesturePhase.Cancelling) {
            cancelFallbackDone = false
            cancelFallback.snapTo(active.releaseProgress)
            val durationMs = (active.releaseProgress * 260f).toInt().coerceIn(80, 260)
            cancelFallback.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = durationMs, easing = FastOutSlowInEasing),
            )
            cancelFallbackDone = true
        }
    }

    LaunchedEffect(
        session,
        transition.currentState,
        transition.targetState,
        transition.isRunning,
        cancelFallbackDone,
    ) {
        val active = session ?: return@LaunchedEffect
        val cancelReady = active.phase != BackGesturePhase.Cancelling || cancelFallbackDone
        if (cancelReady &&
            transition.targetState == EnterExitState.Visible &&
            !transition.isRunning &&
            transition.currentState != EnterExitState.PreEnter
        ) {
            gestures.onPageSettled(entryId)
        }
    }

    val view = LocalView.current
    var screenShape by remember(view) { mutableStateOf(ScreenShape.fromInsets(view.rootWindowInsets)) }
    var viewportHeightPx by remember { mutableFloatStateOf(2400f) }
    var lastMeasuredWidth by remember { mutableIntStateOf(0) }
    var lastMeasuredHeight by remember { mutableIntStateOf(0) }
    val isActivePage = transition.targetState == EnterExitState.Visible

    fun effectiveProgress(): Float {
        val active = session ?: return 0f
        return when (active.phase) {
            BackGesturePhase.Dragging -> gestures.dragProgress
            BackGesturePhase.Cancelling -> {
                val fallback = if (cancelFallbackDone) 0f else {
                    if (cancelFallback.isRunning) cancelFallback.value else active.releaseProgress
                }
                maxOf(progress.value, fallback)
            }
            BackGesturePhase.Completing -> progress.value.coerceAtLeast(active.releaseProgress)
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .onGloballyPositioned { coords ->
                val w = coords.size.width
                val h = coords.size.height
                if (h > 0 && (w != lastMeasuredWidth || h != lastMeasuredHeight)) {
                    lastMeasuredWidth = w
                    lastMeasuredHeight = h
                    viewportHeightPx = h.toFloat()
                    screenShape = ScreenShape.fromInsets(view.rootWindowInsets)
                }
            }
            .graphicsLayer {
                if (session != null && (!isPrimaryTab || outgoing)) {
                    val currentProgress = effectiveProgress()
                    val current = predictivePageTransform(
                        session = session,
                        outgoing = outgoing,
                        progress = currentProgress,
                        viewportHeightPx = viewportHeightPx,
                        isDark = surfaceStyle.isDark,
                        animationBlurEnabled = animationBlurActive,
                    )
                    scaleX = current.scale
                    scaleY = current.scale
                    translationX = size.width * current.offsetXFraction
                    translationY = size.height * current.offsetYFraction
                    alpha = current.alpha
                    shape = screenShape
                    clip = true
                    shadowElevation = if (outgoing) 16.dp.toPx() * currentProgress else 0f
                    renderEffect = if (current.blurRadiusPx > 0.5f) {
                        BlurEffect(null, current.blurRadiusPx, current.blurRadiusPx, TileMode.Clamp)
                    } else {
                        null
                    }
                } else if (session == null) {
                    renderEffect = if (transitionBlurPx > 0.5f) {
                        BlurEffect(null, transitionBlurPx, transitionBlurPx, TileMode.Clamp)
                    } else {
                        null
                    }
                } else {
                    renderEffect = null
                }
            }
            .drawWithContent {
                drawContent()
                if (session != null && !outgoing) {
                    val dim = predictivePageTransform(
                        session = session,
                        outgoing = false,
                        progress = effectiveProgress(),
                        viewportHeightPx = viewportHeightPx,
                        isDark = surfaceStyle.isDark,
                        animationBlurEnabled = false,
                    ).dim
                    if (dim > 0f) drawRect(Color.Black, alpha = dim)
                }
            },
    ) {
        // Primary tabs are rendered persistently in PrimaryTabsHost beneath DestinationsNavHost (Z=0/Z=1);
        // never paint an opaque BackgroundLayer on their Z=2 NavHost anchor during predictive back!
        if (!isPrimaryTab) {
            BackgroundLayer(surfaceStyle.isDark)
        }
        CompositionLocalProvider(LocalIsActivePage provides isActivePage) {
            content()
        }
    }
}
