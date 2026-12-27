package org.rouyashiki.yukisu.ui.activity.util

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavBackStackEntryInfo
import androidx.navigationevent.NavigationEvent
import androidx.navigationevent.NavigationEventDispatcher
import androidx.navigationevent.NavigationEventDispatcherOwner
import androidx.navigationevent.NavigationEventHandler
import androidx.navigationevent.NavigationEventHistory
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.NavigationEventInput
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import androidx.navigationevent.compose.rememberNavigationEventDispatcherOwner
import org.rouyashiki.yukisu.ui.util.LocalNavigationLeaveGuard
import org.rouyashiki.yukisu.ui.util.NavigationLeaveGuard

internal data class BackTarget(val id: String, val route: String?)

internal interface BackGestureObserver {
    /**
     * Flushes any in-flight commit transition before starting a new gesture so `currentTarget`
     * is up-to-date. Returns true when an active commit was actually flushed and popped a route.
     */
    fun flushInFlightCommit(): Boolean = false

    /**
     * Schedules [onReady] after Compose commits one frame so NavHost's SeekableTransitionState
     * can settle a flushed pop onto the newly exposed entry before seeking the next gesture.
     */
    fun scheduleAfterNavSettle(onReady: () -> Unit) {
        onReady()
    }

    /** Returns true when a visual predictive-back session owns this gesture. */
    fun onStarted(event: NavigationEvent): Boolean
    fun onProgressed(event: NavigationEvent)

    /**
     * Finishes a visual predictive-back gesture and invokes [commitNavPop] when NavHost should pop.
     * Returns true if the observer took ownership of invoking [commitNavPop].
     */
    fun onCompleted(commitNavPop: () -> Unit): Boolean

    /**
     * Cancels a visual predictive-back gesture and invokes [cancelNavPop] when NavHost should reset.
     * Returns true if the observer took ownership of invoking [cancelNavPop].
     */
    fun onCancelled(cancelNavPop: () -> Unit): Boolean
}

internal class ForwardedBackInput(private val gestureObserver: BackGestureObserver? = null) : NavigationEventInput() {
    private var attached = false
    private var started = false
    private var pageGesture = false
    private var visualSessionActive = false
    /** Tracks whether `dispatchOnBackStarted` is currently open on the child dispatcher so it can NEVER lock out. */
    private var childGestureOpen = false
    /** Tracks whether the open child gesture is parked at `NAV_HOST_MOUNT_SEEK_PROGRESS` for visual rendering. */
    private var childParkedForVisual = false
    /** Monotonic token so a late cancel/commit callback from an older gesture can never cancel a newer one. */
    private var childGestureGeneration = 0
    /** Alternates NavHost's parked seek progress (`0.5f` / `0.51f`) so `LaunchedEffect(progress)` never coalesces. */
    private var parkSeekToggle = false
    var hasEnabledChildren = false
        private set
    var latestHistory: NavigationEventHistory? = null
        private set
    var onEnabledChanged: (Boolean) -> Unit = {}
    var onHistoryUpdated: (NavigationEventHistory) -> Unit = {}

    override fun onAdded(dispatcher: NavigationEventDispatcher) {
        attached = true
        childGestureOpen = false
        childParkedForVisual = false
        val history = dispatcher.history.value
        latestHistory = history
        onHistoryUpdated(history)
    }

    override fun onRemoved() {
        if (visualSessionActive) {
            gestureObserver?.onCancelled {}
        }
        visualSessionActive = false
        pageGesture = false
        childGestureOpen = false
        childParkedForVisual = false
        childGestureGeneration++
        attached = false
        started = false
        hasEnabledChildren = false
        onEnabledChanged(false)
    }

    override fun onHasEnabledHandlersChanged(hasEnabledHandlers: Boolean) {
        hasEnabledChildren = hasEnabledHandlers
        onEnabledChanged(hasEnabledHandlers)
    }

    internal fun notifyEnabledHandlersChangedForTest(hasEnabledHandlers: Boolean) {
        onHasEnabledHandlersChanged(hasEnabledHandlers)
    }

    override fun onHistoryChanged(history: NavigationEventHistory) {
        latestHistory = history
        onHistoryUpdated(history)
    }

    fun flushInFlightCommit(): Boolean = gestureObserver?.flushInFlightCommit() == true

    private fun nextParkSeekProgress(): Float {
        parkSeekToggle = !parkSeekToggle
        return if (parkSeekToggle) NAV_HOST_MOUNT_SEEK_PROGRESS else NAV_HOST_MOUNT_SEEK_PROGRESS_ALT
    }

    private fun openChildVisualSeek(event: NavigationEvent) {
        childParkedForVisual = true
        childGestureOpen = true
        dispatchOnBackStarted(
            NavigationEvent(
                swipeEdge = event.swipeEdge,
                progress = nextParkSeekProgress(),
                touchX = event.touchX,
                touchY = event.touchY,
                frameTimeMillis = event.frameTimeMillis,
            ),
        )
    }

    private fun closeChildGestureCompleted(expectedGeneration: Int? = null) {
        if (expectedGeneration != null && expectedGeneration != childGestureGeneration) return
        val wasParked = childParkedForVisual
        childGestureOpen = false
        childParkedForVisual = false
        if (!attached) return
        if (wasParked) {
            dispatchOnBackProgressed(NavigationEvent(progress = 1f))
        }
        dispatchOnBackCompleted()
    }

    private fun closeChildGestureCancelled(expectedGeneration: Int? = null) {
        if (expectedGeneration != null && expectedGeneration != childGestureGeneration) return
        val wasOpen = childGestureOpen
        val wasParked = childParkedForVisual
        childGestureOpen = false
        childParkedForVisual = false
        if (!attached || !wasOpen) return
        if (wasParked) {
            dispatchOnBackProgressed(NavigationEvent(progress = 0f))
        }
        dispatchOnBackCancelled()
    }

    fun start(
        event: NavigationEvent,
        pageGesture: Boolean = false,
        deferChildMountAfterFlush: Boolean = false,
    ) {
        if (!attached) return
        // Ironclad AOSP invariant: never start a new child gesture while a prior one is still open.
        if (childGestureOpen) {
            closeChildGestureCancelled()
        }
        val generation = ++childGestureGeneration
        this.pageGesture = pageGesture
        if (pageGesture && gestureObserver != null) {
            val startedVisual = gestureObserver.onStarted(event)
            visualSessionActive = startedVisual
            if (startedVisual) {
                if (deferChildMountAfterFlush) {
                    // Wait 1 frame with inPredictiveBack == false so NavHost's SeekableTransitionState
                    // settles the flushed pop onto the newly exposed entry before mounting the next pair.
                    childParkedForVisual = false
                    childGestureOpen = false
                    gestureObserver.scheduleAfterNavSettle {
                        if (attached && started && visualSessionActive &&
                            childGestureGeneration == generation && !childGestureOpen
                        ) {
                            openChildVisualSeek(event)
                        }
                    }
                } else {
                    // Park NavHost SeekableTransitionState at a mid-seek so BOTH outgoing and incoming
                    // pages stay mounted without recomposing NavHost at 120Hz on every drag delta.
                    openChildVisualSeek(event)
                }
            } else {
                childParkedForVisual = false
                childGestureOpen = true
                dispatchOnBackStarted(event)
            }
        } else {
            visualSessionActive = false
            childParkedForVisual = false
            childGestureOpen = true
            dispatchOnBackStarted(event)
        }
        started = true
    }

    fun progress(event: NavigationEvent) {
        if (!attached || !started) return
        if (visualSessionActive) {
            gestureObserver?.onProgressed(event)
        } else if (childGestureOpen) {
            dispatchOnBackProgressed(event)
        }
    }

    fun complete() {
        if (!attached) {
            started = false
            pageGesture = false
            visualSessionActive = false
            childGestureOpen = false
            childParkedForVisual = false
            return
        }
        val observer = gestureObserver
        val ownsVisual = visualSessionActive && observer != null
        val generation = childGestureGeneration
        started = false
        pageGesture = false
        visualSessionActive = false
        if (ownsVisual) {
            var completedInvoked = false
            val handled = observer.onCompleted {
                if (!completedInvoked) {
                    completedInvoked = true
                    closeChildGestureCompleted(expectedGeneration = generation)
                }
            }
            if (!handled && !completedInvoked) {
                closeChildGestureCompleted(expectedGeneration = generation)
            }
        } else {
            closeChildGestureCompleted(expectedGeneration = generation)
        }
    }

    fun cancel() {
        val observer = gestureObserver
        val ownsVisual = visualSessionActive && observer != null
        val wasStarted = started
        val generation = childGestureGeneration
        started = false
        pageGesture = false
        visualSessionActive = false
        if (!attached) {
            childGestureOpen = false
            childParkedForVisual = false
            return
        }
        if (ownsVisual) {
            var cancelledInvoked = false
            val handled = observer.onCancelled {
                if (!cancelledInvoked) {
                    cancelledInvoked = true
                    closeChildGestureCancelled(expectedGeneration = generation)
                }
            }
            if (!handled && !cancelledInvoked) {
                closeChildGestureCancelled(expectedGeneration = generation)
            }
        } else if (wasStarted || childGestureOpen) {
            closeChildGestureCancelled(expectedGeneration = generation)
        }
    }

    companion object {
        internal const val NAV_HOST_MOUNT_SEEK_PROGRESS = 0.5f
        internal const val NAV_HOST_MOUNT_SEEK_PROGRESS_ALT = 0.51f
    }
}

internal class GuardedBackHandler(
    private val input: ForwardedBackInput,
    private val leaveGuard: NavigationLeaveGuard,
    private val predictiveBackEnabled: () -> Boolean = { false },
    private val canPopPageBack: () -> Boolean = { true },
    private val isPrimaryTabRoute: (String?) -> Boolean = { false },
    private val isHomePrimaryTabRoute: (String?) -> Boolean = { false },
    private val onPrimaryTabBack: ((String?) -> Unit)? = null,
    private val currentTarget: () -> BackTarget?,
) : NavigationEventHandler<NavigationEventInfo>(NavigationEventInfo.None, isBackEnabled = false) {
    private var revision = 0
    private var pendingTarget: BackTarget? = null
    private var gestureTarget: BackTarget? = null
    private var ignoredGesture = false
    private var hostStarted = false
    private var childEnabled = false
    private var hasHistoryEntry = false
    private var lastAppliedHistory: NavigationEventHistory? = null

    init {
        childEnabled = input.hasEnabledChildren
        input.latestHistory?.let(::applyHistory)
        syncEnabled()
        input.onEnabledChanged = {
            childEnabled = it
            syncEnabled()
        }
        input.onHistoryUpdated = {
            applyHistory(it)
            syncEnabled()
        }
    }

    private fun applyHistory(history: NavigationEventHistory) {
        if (history === lastAppliedHistory) return
        lastAppliedHistory = history
        val index = history.currentIndex
        val entries = history.mergedHistory
        hasHistoryEntry = index in entries.indices
        setInfo(
            currentInfo = entries.getOrNull(index) ?: NavigationEventInfo.None,
            backInfo = if (index >= 0) entries.take(index) else emptyList(),
            forwardInfo = if (index >= 0) entries.drop(index + 1) else emptyList(),
        )
    }

    private fun hasLocalChildHandler(): Boolean =
        childEnabled && hasHistoryEntry && currentInfo !is NavBackStackEntryInfo

    private fun isNonHomePrimaryTab(route: String?): Boolean =
        onPrimaryTabBack != null && isPrimaryTabRoute(route) && !isHomePrimaryTabRoute(route)

    private fun isPageBackContext(): Boolean {
        if (currentInfo is NavBackStackEntryInfo) return true
        // Cold-start defense: only fall back to page-back when child history is completely empty
        // (before NavHost's initial history propagation). If any concrete non-NavHost handler
        // (including local NavigationEventInfo.None handlers like YukiFB) owns history, respect it.
        return !hasHistoryEntry && canPopPageBack()
    }

    private fun syncEnabled() {
        val route = currentTarget()?.route
        val localChildActive = hasLocalChildHandler()
        val handlePrimaryTabToHome = !localChildActive && isNonHomePrimaryTab(route)
        val blockedOnPrimaryTab = !localChildActive && isPrimaryTabRoute(route) && !handlePrimaryTabToHome
        val nextEnabled = hostStarted && (
            handlePrimaryTabToHome || (childEnabled && !blockedOnPrimaryTab)
        )
        if (isBackEnabled != nextEnabled) {
            isBackEnabled = nextEnabled
        }
    }

    fun syncState() {
        childEnabled = input.hasEnabledChildren
        input.latestHistory?.let(::applyHistory)
        syncEnabled()
    }

    override fun onBackStarted(event: NavigationEvent) {
        val flushedCommit = input.flushInFlightCommit()
        onTargetChanged()
        ignoredGesture = pendingTarget != null
        if (ignoredGesture) return
        cancelPending()
        val target = currentTarget()
        gestureTarget = target
        if (!hasLocalChildHandler() && isNonHomePrimaryTab(target?.route)) {
            // Non-Home primary tabs return directly to Home on commit without shrinking like a
            // pushed secondary page, while keeping OnBackInvokedCallback continuously registered.
            return
        }
        val isPageBack = isPageBackContext()
        val allowPredictiveVisual = isPageBack &&
            predictiveBackEnabled() &&
            event.swipeEdge != NavigationEvent.EDGE_NONE &&
            !isPrimaryTabRoute(target?.route)
        if (!isPageBack || allowPredictiveVisual) {
            input.start(
                event = event,
                pageGesture = allowPredictiveVisual,
                deferChildMountAfterFlush = flushedCommit && allowPredictiveVisual,
            )
            gestureTarget = currentTarget()
        }
    }

    override fun onBackProgressed(event: NavigationEvent) {
        onTargetChanged()
        if (!ignoredGesture && pendingTarget == null) input.progress(event)
    }

    override fun onBackCancelled() {
        if (ignoredGesture) {
            ignoredGesture = false
        } else if (pendingTarget == null) {
            cancelPending()
        }
    }

    override fun onBackCompleted() {
        onTargetChanged()
        if (ignoredGesture) {
            ignoredGesture = false
            return
        }
        if (pendingTarget != null) return
        val target = currentTarget()
        val primaryTabHandler = onPrimaryTabBack
        if (!hasLocalChildHandler() && primaryTabHandler != null && isNonHomePrimaryTab(target?.route)) {
            val activeTarget = target ?: return cancelPending()
            val requestRevision = ++revision
            pendingTarget = activeTarget
            fun finishPrimary(allowed: Boolean) {
                if (revision != requestRevision || pendingTarget != activeTarget) return
                pendingTarget = null
                gestureTarget = null
                revision++
                if (allowed && currentTarget()?.id == activeTarget.id) {
                    primaryTabHandler(activeTarget.route)
                }
            }
            leaveGuard.navigateOrIntercept(activeTarget.route, onIntercepted = { finishPrimary(false) }) {
                finishPrimary(true)
            }
            return
        }
        if (!isPageBackContext()) {
            gestureTarget = null
            input.complete()
            return
        }
        val activeTarget = target ?: return cancelPending()
        val requestRevision = ++revision
        pendingTarget = activeTarget
        fun finish(allowed: Boolean) {
            if (revision != requestRevision || pendingTarget != activeTarget) return
            pendingTarget = null
            gestureTarget = null
            revision++
            if (allowed && currentTarget()?.id == activeTarget.id) input.complete() else input.cancel()
        }
        leaveGuard.navigateOrIntercept(activeTarget.route, onIntercepted = { finish(false) }) {
            finish(true)
        }
    }

    fun cancelPending() {
        revision++
        pendingTarget = null
        gestureTarget = null
        input.cancel()
    }

    fun onTargetChanged() {
        val target = pendingTarget ?: gestureTarget
        if (target != null && target.id != currentTarget()?.id) {
            val ignoreTerminal = pendingTarget == null && gestureTarget != null
            cancelPending()
            if (ignoreTerminal) ignoredGesture = true
        }
        syncEnabled()
    }

    fun setHostStarted(started: Boolean) {
        hostStarted = started
        if (!started) {
            input.flushInFlightCommit()
            cancelPending()
            ignoredGesture = false
        } else {
            ignoredGesture = false
            onTargetChanged()
        }
        syncState()
    }
}

@Composable
internal fun rememberGuardedNavigationDispatcher(
    navController: NavHostController,
    predictiveBackEnabled: Boolean,
    bottomBarRoutes: Set<String> = emptySet(),
    homeRoute: String? = null,
    onPrimaryTabBack: ((String?) -> Unit)? = null,
    gestureObserver: BackGestureObserver? = null,
): NavigationEventDispatcherOwner {
    val parent = checkNotNull(LocalNavigationEventDispatcherOwner.current).navigationEventDispatcher
    val owner = rememberNavigationEventDispatcherOwner(parent = null)
    val dispatcher = owner.navigationEventDispatcher
    val leaveGuard = LocalNavigationLeaveGuard.current
    val input = remember(dispatcher, gestureObserver) { ForwardedBackInput(gestureObserver) }
    val enabled = rememberUpdatedState(predictiveBackEnabled)
    val primaryRoutes = rememberUpdatedState(bottomBarRoutes)
    val resolvedHomeRoute = rememberUpdatedState(homeRoute)
    val primaryTabBackCallback = rememberUpdatedState(onPrimaryTabBack)
    val handler = remember(input, leaveGuard, navController) {
        GuardedBackHandler(
            input = input,
            leaveGuard = leaveGuard,
            predictiveBackEnabled = { enabled.value },
            canPopPageBack = { navController.previousBackStackEntry != null },
            isPrimaryTabRoute = { route -> route != null && route in primaryRoutes.value },
            isHomePrimaryTabRoute = { route ->
                val home = resolvedHomeRoute.value
                home != null && route == home
            },
            onPrimaryTabBack = onPrimaryTabBack?.let { { route -> primaryTabBackCallback.value?.invoke(route) } },
            currentTarget = {
                navController.currentBackStackEntry?.let { BackTarget(it.id, it.destination.route) }
            },
        )
    }

    SideEffect {
        handler.syncState()
    }
    // Register on parent inside DisposableEffect (matching BackHandlerKt & NavHostEventHandlerKt
    // with ActivityFlags.isOnBackPressedLifecycleOrderMaintained = true) so lazily-mounted search
    // BackHandlers on primary tabs always keep higher LIFO priority across ON_STOP -> ON_START.
    DisposableEffect(parent, dispatcher, handler, input) {
        dispatcher.addInput(input)
        parent.addHandler(handler)
        handler.syncState()
        onDispose {
            handler.cancelPending()
            handler.remove()
            dispatcher.removeInput(input)
        }
    }
    LifecycleStartEffect(handler) {
        handler.setHostStarted(true)
        onStopOrDispose {
            handler.setHostStarted(false)
        }
    }
    LaunchedEffect(navController, handler) {
        navController.currentBackStackEntryFlow.collect { handler.onTargetChanged() }
    }
    return owner
}
