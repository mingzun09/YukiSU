package org.rouyashiki.yukisu.ui.activity.util

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.IntSize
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

private val COUI_NAVIGATION_TRANSLATION = CouiNavigationDefaults.NavigationTranslation
private val COUI_TAB_ENTER_TRANSLATION = 36.dp
private val COUI_TAB_EXIT_TRANSLATION = 20.dp

// Keep NavHost's SeekableTransitionState duration non-zero (matching COUI-Kit BackTransitions)
// so parking at progress = 0.5f keeps both outgoing and entering entries mounted while pixel
// geometry and commit timing are driven entirely by BackGestureState.
private val COUI_PREDICTIVE_MOUNT_ENTER = fadeIn(initialAlpha = 1f, animationSpec = tween(1))
private val COUI_PREDICTIVE_MOUNT_EXIT = fadeOut(targetAlpha = 1f, animationSpec = tween(1))

@Composable
fun rememberPredictiveBackNavHostEngine(
    bottomBarRoutes: Collection<String>,
    predictiveBackEnabled: Boolean,
    homeRoute: String? = null,
    onPrimaryTabBack: ((String?) -> Unit)? = null,
): NavHostEngine {
    val delegate = rememberNavHostEngine()
    val enabled = rememberUpdatedState(predictiveBackEnabled)
    val primaryBackState = rememberUpdatedState(onPrimaryTabBack)
    val orderedRoutes = remember(bottomBarRoutes) { bottomBarRoutes.toList() }
    return remember(delegate, orderedRoutes, homeRoute, onPrimaryTabBack != null) {
        PredictiveBackNavHostEngine(
            delegate = delegate,
            bottomBarRoutes = orderedRoutes,
            predictiveBackEnabled = enabled,
            homeRoute = homeRoute,
            onPrimaryTabBack = onPrimaryTabBack?.let { { route -> primaryBackState.value?.invoke(route) } },
        )
    }
}

private class PredictiveBackNavHostEngine(
    delegate: NavHostEngine,
    private val bottomBarRoutes: List<String>,
    private val predictiveBackEnabled: State<Boolean>,
    private val homeRoute: String?,
    private val onPrimaryTabBack: ((String?) -> Unit)?,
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
            homeRoute = homeRoute,
            onPrimaryTabBack = onPrimaryTabBack,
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
    homeRoute: String? = null,
    onPrimaryTabBack: ((String?) -> Unit)? = null,
    predictiveBackEnabled: Boolean = true,
    builder: NavGraphBuilder.() -> Unit,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val density = LocalDensity.current
    val windowSize = LocalWindowInfo.current.containerSize
    val scope = rememberCoroutineScope()
    val sharedHost = LocalSharedBackMotionHost.current
    val surfaceStyle = LocalYukiSurfaceStyle.current
    val visualEffects = LocalYukiVisualEffects.current
    val yukiMotion = LocalYukiMotion.current

    val translationPx = with(density) { COUI_NAVIGATION_TRANSLATION.roundToPx() }
    val marginPx = with(density) { CouiNavigationDefaults.BackDisplayMargin.toPx() }
    val tabEnterPx = with(density) { COUI_TAB_ENTER_TRANSLATION.roundToPx() }
    val tabExitPx = with(density) { COUI_TAB_EXIT_TRANSLATION.roundToPx() }

    val cornerRadiusPx = remember(context, view, view.rootWindowInsets, density) {
        ScreenShape.resolveDeviceCornerRadiusPx(context, view, density)
    }
    val cornerShape = remember(cornerRadiusPx, density) {
        ScreenShape.resolveDeviceCornerShape(cornerRadiusPx, density)
    }

    val motionEnabledState = rememberUpdatedState(yukiMotion.enabled)
    val animationBlurState = rememberUpdatedState(visualEffects.animationBlurEnabled && yukiMotion.enabled)
    val motion by rememberUpdatedState(
        CouiPageMotion(
            motion = yukiMotion,
            translationPx = translationPx,
            tabEnterTranslationPx = tabEnterPx,
            tabExitTranslationPx = tabExitPx,
        ),
    )
    val routeOrder = remember(bottomBarRoutes) {
        bottomBarRoutes.withIndex().associate { (idx, r) -> r to idx }
    }
    val bottomBarRouteSet = remember(bottomBarRoutes) { bottomBarRoutes.toSet() }
    val bottomBarRoutesState = rememberUpdatedState(bottomBarRouteSet)

    fun tabDirection(fromRoute: String?, toRoute: String?): Int {
        val fromIdx = routeOrder[fromRoute] ?: return 0
        val toIdx = routeOrder[toRoute] ?: return 0
        return (toIdx - fromIdx).coerceIn(-1, 1)
    }

    val gestures = remember(navController, scope, sharedHost) {
        BackGestureState(
            scope = scope,
            currentEntryId = { navController.currentBackStackEntry?.id },
            previousEntryId = { navController.previousBackStackEntry?.id },
            previousEntryRoute = { navController.previousBackStackEntry?.destination?.route },
            bottomBarRoutes = { bottomBarRoutesState.value },
            motionEnabled = { motionEnabledState.value },
            animationBlurEnabled = { animationBlurState.value },
            sharedHost = sharedHost,
        )
    }

    // Seed viewport bounds immediately on cold-start Frame 0 before onSizeChanged runs.
    SideEffect {
        gestures.marginPx = marginPx
        gestures.enteringOffsetPx = translationPx.toFloat()
        gestures.cornerRadiusPx = cornerRadiusPx
        gestures.cornerShape = cornerShape
        gestures.isDarkTheme = surfaceStyle.isDark
        if (gestures.viewportSize == IntSize.Zero) {
            val fallbackSize = when {
                windowSize.width > 0 && windowSize.height > 0 -> windowSize
                view.width > 0 && view.height > 0 -> IntSize(view.width, view.height)
                else -> IntSize.Zero
            }
            if (fallbackSize != IntSize.Zero) {
                gestures.viewportSize = fallbackSize
            }
        }
    }

    val dispatcherOwner = rememberGuardedNavigationDispatcher(
        navController = navController,
        predictiveBackEnabled = predictiveBackEnabled,
        bottomBarRoutes = bottomBarRouteSet,
        homeRoute = homeRoute,
        onPrimaryTabBack = onPrimaryTabBack,
        gestureObserver = gestures,
    )

    LaunchedEffect(navController, gestures) {
        navController.visibleEntries.collect { entries ->
            val ids = entries.mapTo(mutableSetOf()) { it.id }
            gestures.retainVisibleEntries(ids)
        }
    }
    DisposableEffect(gestures) { onDispose { gestures.clear() } }

    // CRITICAL: YukiNavigationHost sits at Z=2 above PrimaryTabsHost (Z=0) and BottomBar (Z=1) in
    // ManagerScaffold. Never attach an unconditional pointerInput modifier to NavHost, because any
    // PointerInputModifierNode at Z=2 intercepts Compose sibling hit-testing even without consume()
    // and blocks all taps/scrolls on Z=0/Z=1! Only mount the touch shield during active commit/cancel.
    val touchShieldModifier = if (gestures.isBlockingTouches()) {
        Modifier.pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) {
                    awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() }
                }
            }
        }
    } else {
        Modifier
    }

    CompositionLocalProvider(
        LocalPredictiveBackEnabled provides predictiveBackEnabled,
        LocalBackGestureState provides gestures,
        LocalBottomBarRoutes provides bottomBarRouteSet,
        LocalNavigationEventDispatcherOwner provides dispatcherOwner,
    ) {
        androidx.navigation.compose.NavHost(
            navController = navController,
            startDestination = startDestination,
            modifier = modifier
                .fillMaxSize()
                .onSizeChanged(gestures::resize)
                .then(touchShieldModifier),
            route = route,
            contentAlignment = Alignment.Center,
            enterTransition = {
                if (gestures.shouldSuppressTransition(initialState.id, targetState.id)) {
                    EnterTransition.None
                } else {
                    val from = initialState.destination.route
                    val to = targetState.destination.route
                    val isTabSwitch = from in bottomBarRouteSet && to in bottomBarRouteSet
                    if (isTabSwitch) motion.tabEnter(tabDirection(from, to)) else motion.pushEnter()
                }
            },
            exitTransition = {
                if (gestures.shouldSuppressTransition(initialState.id, targetState.id)) {
                    ExitTransition.None
                } else {
                    val from = initialState.destination.route
                    val to = targetState.destination.route
                    val isTabSwitch = from in bottomBarRouteSet && to in bottomBarRouteSet
                    if (isTabSwitch) motion.tabExit(tabDirection(from, to)) else motion.pushExit()
                }
            },
            popEnterTransition = {
                if (gestures.shouldSuppressTransition(initialState.id, targetState.id)) {
                    EnterTransition.None
                } else {
                    val from = initialState.destination.route
                    val to = targetState.destination.route
                    val isTabSwitch = from in bottomBarRouteSet && to in bottomBarRouteSet
                    if (isTabSwitch) motion.tabEnter(tabDirection(from, to)) else motion.popEnter()
                }
            },
            popExitTransition = {
                if (gestures.shouldSuppressTransition(initialState.id, targetState.id)) {
                    ExitTransition.None
                } else {
                    val from = initialState.destination.route
                    val to = targetState.destination.route
                    val isTabSwitch = from in bottomBarRouteSet && to in bottomBarRouteSet
                    if (isTabSwitch) motion.tabExit(tabDirection(from, to)) else motion.popExit()
                }
            },
            predictivePopEnterTransition = { COUI_PREDICTIVE_MOUNT_ENTER },
            predictivePopExitTransition = { COUI_PREDICTIVE_MOUNT_EXIT },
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
    val sharedHost = LocalSharedBackMotionHost.current
    val bottomBarRoutes = LocalBottomBarRoutes.current
    val isPrimaryTab = route != null && route in bottomBarRoutes
    val visualEffects = LocalYukiVisualEffects.current
    val surfaceStyle = LocalYukiSurfaceStyle.current
    val motionEnabled = LocalYukiMotion.current.enabled
    val animationBlurActive = visualEffects.animationBlurEnabled && motionEnabled

    // Lightweight ColorOS 17 Animation Blur during non-gesture secondary entry only
    // (avoids simultaneously running two full-screen BlurEffect FBOs on push/pop).
    // Use derivedStateOf + State<Float> read inside graphicsLayer so 120Hz drag/commit
    // frames trigger ZERO page recompositions.
    val hasActiveBackFrame by remember(gestures) {
        derivedStateOf { gestures?.renderFrame() != null }
    }
    val transitionBlurPxState = transition.animateFloat(
        transitionSpec = {
            if (animationBlurActive && !hasActiveBackFrame && !isPrimaryTab) {
                tween(durationMillis = 180, easing = FastOutSlowInEasing)
            } else {
                snap()
            }
        },
        label = "couiTransitionAnimationBlur",
    ) { state ->
        if (!animationBlurActive || hasActiveBackFrame || isPrimaryTab) {
            0f
        } else {
            when (state) {
                EnterExitState.PreEnter -> 5f
                EnterExitState.Visible, EnterExitState.PostExit -> 0f
            }
        }
    }

    LaunchedEffect(
        gestures?.handoffHold,
        transition.currentState,
        transition.targetState,
        transition.isRunning,
    ) {
        if (gestures?.handoffHold != null &&
            transition.targetState == EnterExitState.Visible &&
            !transition.isRunning &&
            transition.currentState != EnterExitState.PreEnter
        ) {
            gestures.onPageSettled(entryId)
        }
    }

    val isActivePage = transition.targetState == EnterExitState.Visible
    val scrimMax = if (surfaceStyle.isDark) 0.55f else 0.20f

    // When ManagerScaffold hosts PrimaryTabsHost (sharedHost != null), the Z=0+Z=1 primary layer
    // already renders the entering BackFrame + scrim directly; skip painting/scrimming the empty
    // Z=2 primary-tab anchor here so there is zero double-dimming or white-screen occlusion.
    val delegatePrimaryEnteringToHost = isPrimaryTab && sharedHost != null

    // Outer Box paints the unscaled inter-page scrim (matching COUI-Kit BackMotionScene) and
    // records lastRenderedFrame without invalidating the inner content layer on drag frames.
    Box(
        Modifier
            .fillMaxSize()
            .drawWithContent {
                drawContent()
                val frame = gestures?.renderFrame()
                val active = gestures?.session
                if (active != null && active.outgoingId == entryId && frame != null) {
                    active.lastRenderedFrame = frame
                }
                if (frame != null &&
                    gestures.isEnteringEntry(entryId) &&
                    !delegatePrimaryEnteringToHost
                ) {
                    val alpha = (scrimMax * frame.scrimFraction).coerceIn(0f, 1f)
                    if (alpha > 0.001f) {
                        drawRect(Color.Black, alpha = alpha)
                    }
                }
            },
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val frame = gestures?.renderFrame()
                    val isClosing = gestures?.isClosingEntry(entryId) == true
                    val isEntering = gestures?.isEnteringEntry(entryId) == true &&
                        !delegatePrimaryEnteringToHost
                    val rect = when {
                        frame == null -> null
                        isClosing -> frame.closing
                        isEntering -> frame.entering
                        else -> null
                    }
                    if (gestures != null && frame != null && rect != null && size.width > 0f && size.height > 0f) {
                        // Composite in page-local coordinates before fractional scaling so glass /
                        // backdrop patches never develop seams during predictive back (COUI-Kit).
                        compositingStrategy = CompositingStrategy.Offscreen
                        clip = true
                        shape = gestures.cornerShape
                        transformOrigin = TransformOrigin(0f, 0f)
                        translationX = rect.left
                        translationY = rect.top
                        scaleX = rect.width / size.width
                        scaleY = rect.height / size.height
                        val layerAlpha = if (isClosing) frame.closingAlpha else 1f
                        alpha = layerAlpha
                        shadowElevation = 0f
                        val blurPx = if (isClosing) frame.closingBlurPx else frame.enteringBlurPx
                        renderEffect = if (blurPx > 0.5f && layerAlpha > 0.02f) {
                            BlurEffect(null, blurPx, blurPx, TileMode.Clamp)
                        } else {
                            null
                        }
                    } else {
                        compositingStrategy = CompositingStrategy.Auto
                        clip = false
                        translationX = 0f
                        translationY = 0f
                        scaleX = 1f
                        scaleY = 1f
                        alpha = if (gestures?.isDismissedOutgoing(entryId) == true) 0f else 1f
                        shadowElevation = 0f
                        val blurPx = transitionBlurPxState.value
                        renderEffect = if (frame == null && blurPx > 0.5f) {
                            BlurEffect(null, blurPx, blurPx, TileMode.Clamp)
                        } else {
                            null
                        }
                    }
                },
        ) {
            // Primary tabs are rendered persistently in PrimaryTabsHost beneath DestinationsNavHost (Z=0/Z=1);
            // never paint an opaque BackgroundLayer on their Z=2 NavHost anchor!
            if (!isPrimaryTab) {
                BackgroundLayer(surfaceStyle.isDark)
            }
            CompositionLocalProvider(LocalIsActivePage provides isActivePage) {
                content()
            }
        }
    }
}
