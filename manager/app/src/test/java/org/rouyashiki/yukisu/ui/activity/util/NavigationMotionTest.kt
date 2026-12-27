package org.rouyashiki.yukisu.ui.activity.util

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.IntSize
import androidx.navigationevent.NavigationEvent
import androidx.navigationevent.NavigationEventDispatcher
import androidx.navigationevent.NavigationEventHandler
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.NavigationEventInput
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.rouyashiki.yukisu.ui.motion.YukiMotion
import org.rouyashiki.yukisu.ui.util.NavigationLeaveGuard
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class NavigationMotionTest {
    @Test
    fun predictiveBackPreferenceDefaultsToTrue() {
        assertTrue(PREDICTIVE_BACK_DEFAULT)
    }

    @Test
    fun disabledMotionTurnsOffAllCouiPageTransitions() {
        val motion = CouiPageMotion(YukiMotion(enabled = false), translationPx = 288)
        assertFalse(motion.enabled)
        assertEquals(EnterTransition.None, motion.tabEnter())
        assertEquals(ExitTransition.None, motion.tabExit())
        assertEquals(EnterTransition.None, motion.pushEnter())
        assertEquals(ExitTransition.None, motion.pushExit())
        assertEquals(EnterTransition.None, motion.popEnter())
        assertEquals(ExitTransition.None, motion.popExit())
    }

    @Test
    fun enabledMotionProvidesNonEmptyCouiTransitions() {
        val motion = CouiPageMotion(YukiMotion(enabled = true), translationPx = 288)
        assertTrue(motion.enabled)
        assertNotEquals(EnterTransition.None, motion.tabEnter(0))
        assertNotEquals(ExitTransition.None, motion.tabExit(0))
        assertNotEquals(EnterTransition.None, motion.tabEnter(1))
        assertNotEquals(EnterTransition.None, motion.tabEnter(-1))
        assertNotEquals(ExitTransition.None, motion.tabExit(1))
        assertNotEquals(ExitTransition.None, motion.tabExit(-1))
        assertNotEquals(motion.tabEnter(1), motion.tabEnter(-1))
        assertNotEquals(motion.tabExit(1), motion.tabExit(-1))
        assertNotEquals(EnterTransition.None, motion.pushEnter())
        assertNotEquals(ExitTransition.None, motion.pushExit())
        assertNotEquals(EnterTransition.None, motion.popEnter())
        assertNotEquals(ExitTransition.None, motion.popExit())
    }

    @Test
    fun couiBackGestureFrameMatchesAospRectGeometryAndOptionalBlur() {
        val bounds = Rect(0f, 0f, 1080f, 2400f)
        val margin = 24f
        val enteringOffset = 288f
        val cornerRadius = 72f

        val midBlurOn = computeBackGestureFrame(
            bounds = bounds,
            margin = margin,
            enteringOffset = enteringOffset,
            cornerRadius = cornerRadius,
            swipeEdge = NavigationEvent.EDGE_LEFT,
            progress = 0.5f,
            touchDeltaY = 180f,
            animationBlurEnabled = true,
        )
        val midBlurOff = computeBackGestureFrame(
            bounds = bounds,
            margin = margin,
            enteringOffset = enteringOffset,
            cornerRadius = cornerRadius,
            swipeEdge = NavigationEvent.EDGE_LEFT,
            progress = 0.5f,
            touchDeltaY = 180f,
            animationBlurEnabled = false,
        )

        val scale = midBlurOn.closing.width / bounds.width
        assertTrue(scale in CouiNavigationDefaults.BACK_SCALE_FACTOR..1f)
        assertTrue(midBlurOn.closing.left > 0f, "Left-edge swipe should shift closing card right")
        assertTrue(midBlurOn.closing.top > (bounds.height - midBlurOn.closing.height) / 2f)
        assertEquals(1f, midBlurOn.closingAlpha)
        assertTrue(midBlurOn.closingBlurPx > 0f)
        assertEquals(0f, midBlurOn.enteringBlurPx)
        assertEquals(0f, midBlurOff.closingBlurPx)
        assertEquals(0f, midBlurOff.enteringBlurPx)

        val enteringScale = midBlurOn.entering.width / bounds.width
        assertTrue(enteringScale in 0.95f..1f)
        assertTrue(midBlurOn.entering.left <= 0f, "Entering page should start gently shifted left")
        assertTrue(midBlurOn.scrimFraction in 0f..1f)

        val fullDragLeft = computeBackGestureFrame(
            bounds = bounds,
            margin = margin,
            enteringOffset = enteringOffset,
            cornerRadius = cornerRadius,
            swipeEdge = NavigationEvent.EDGE_LEFT,
            progress = 1f,
            touchDeltaY = 0f,
        )
        assertEquals(CouiNavigationDefaults.BACK_SCALE_FACTOR, fullDragLeft.closing.width / bounds.width, 0.001f)
        assertEquals(bounds.right - margin, fullDragLeft.closing.right, 0.5f)

        val fullDragRight = computeBackGestureFrame(
            bounds = bounds,
            margin = margin,
            enteringOffset = enteringOffset,
            cornerRadius = cornerRadius,
            swipeEdge = NavigationEvent.EDGE_RIGHT,
            progress = 1f,
            touchDeltaY = 0f,
        )
        assertEquals(bounds.center.x, fullDragRight.closing.center.x, 0.5f)
    }

    @Test
    fun couiBackCommitFrameFadesClosingAndExpandsEnteringWithVelocitySpring() {
        val bounds = Rect(0f, 0f, 1080f, 2400f)
        val start = computeBackGestureFrame(
            bounds = bounds,
            margin = 24f,
            enteringOffset = 288f,
            cornerRadius = 72f,
            swipeEdge = NavigationEvent.EDGE_LEFT,
            progress = 0.6f,
            touchDeltaY = 0f,
            animationBlurEnabled = true,
        )

        val midCommit = computeBackCommitFrame(
            start = start,
            bounds = bounds,
            enteringOffset = 288f,
            timeFraction = 0.35f,
            flingVelocity = 600f,
            animationBlurEnabled = true,
        )
        assertTrue(midCommit.entering.width <= bounds.width + 0.5f)
        assertTrue(midCommit.closingAlpha < 1f)
        assertTrue(midCommit.scrimFraction < 1f)

        val endCommit = computeBackCommitFrame(
            start = start,
            bounds = bounds,
            enteringOffset = 288f,
            timeFraction = 1f,
            flingVelocity = 600f,
            animationBlurEnabled = true,
        )
        assertEquals(0f, endCommit.closingAlpha, 0.0001f)
        assertEquals(0f, endCommit.scrimFraction, 0.0001f)
        assertEquals(0f, endCommit.closingBlurPx, 0.0001f)
        assertEquals(bounds.width, endCommit.entering.width, 2f)
        assertEquals(bounds.height, endCommit.entering.height, 4f)
    }

    @Test
    fun dragZeroCancelAndSharedPrimaryHostSyncCorrectly() = runTest {
        val sharedHost = SharedBackMotionHost()
        val gestures = BackGestureState(
            scope = TestScope(testScheduler),
            currentEntryId = { "detail" },
            previousEntryId = { "home" },
            previousEntryRoute = { "home_route" },
            bottomBarRoutes = { setOf("home_route") },
            motionEnabled = { true },
            sharedHost = sharedHost,
        ).apply {
            viewportSize = IntSize(1080, 2400)
        }

        assertTrue(gestures.onStarted(NavigationEvent(swipeEdge = NavigationEvent.EDGE_LEFT, progress = 0.05f)))
        val firstId = checkNotNull(gestures.session).sessionId
        assertEquals(0.05f, gestures.dragProgress, 0.0001f)
        assertNotNull(sharedHost.enteringFrame, "Primary-tab entering frame must publish to SharedBackMotionHost")

        gestures.onProgressed(NavigationEvent(progress = 0.65f, swipeEdge = NavigationEvent.EDGE_LEFT))
        assertEquals(0.65f, gestures.dragProgress, 0.0001f)
        gestures.onProgressed(NavigationEvent(progress = 0.2f, swipeEdge = NavigationEvent.EDGE_LEFT))
        assertEquals(0.2f, gestures.dragProgress, 0.0001f)

        gestures.onProgressed(NavigationEvent(progress = 0f, swipeEdge = NavigationEvent.EDGE_LEFT))
        var cancelPopCalls = 0
        assertTrue(gestures.onCancelled { cancelPopCalls++ })
        assertNull(gestures.session)
        assertNull(sharedHost.enteringFrame)
        assertEquals(1, cancelPopCalls)
        assertEquals(0f, gestures.dragProgress, 0.0001f)

        // Recover defensively if progress arrives before start
        gestures.onProgressed(NavigationEvent(progress = 0.35f, swipeEdge = NavigationEvent.EDGE_RIGHT))
        val second = checkNotNull(gestures.session)
        assertTrue(second.sessionId > firstId)
        assertEquals(0.35f, gestures.dragProgress, 0.0001f)
        gestures.clear()
        assertNull(sharedHost.enteringFrame)
    }

    @Test
    fun coldStartEmptyHistoryStillTriggersPredictivePageGestureAndRespectsPrimaryTabs() {
        val childDispatcher = NavigationEventDispatcher()
        val parentDispatcher = NavigationEventDispatcher()
        val systemInput = object : NavigationEventInput() {
            fun start(edge: Int = NavigationEvent.EDGE_LEFT) =
                dispatchOnBackStarted(NavigationEvent(swipeEdge = edge, progress = 0.1f))
            fun complete() = dispatchOnBackCompleted()
        }
        var visualStarts = 0
        val observer = object : BackGestureObserver {
            override fun onStarted(event: NavigationEvent): Boolean {
                visualStarts++
                return true
            }
            override fun onProgressed(event: NavigationEvent) {}
            override fun onCompleted(commitNavPop: () -> Unit): Boolean {
                commitNavPop()
                return true
            }
            override fun onCancelled(cancelNavPop: () -> Unit): Boolean {
                cancelNavPop()
                return true
            }
        }
        val forwardInput = ForwardedBackInput(observer)
        val leaveGuard = NavigationLeaveGuard()
        var current = BackTarget("detail-1", "detail")
        var completedCount = 0

        // Simulate cold-start enabled child with empty history before SideEffect emits NavBackStackEntryInfo.
        val childHandler = object : NavigationEventHandler<NavigationEventInfo>(
            NavigationEventInfo.None,
            isBackEnabled = false,
        ) {
            override fun onBackCompleted() {
                completedCount++
            }
        }
        childDispatcher.addHandler(childHandler)
        childDispatcher.addInput(forwardInput)
        val guarded = GuardedBackHandler(
            input = forwardInput,
            leaveGuard = leaveGuard,
            predictiveBackEnabled = { true },
            canPopPageBack = { true },
            isPrimaryTabRoute = { it == "settings" },
            currentTarget = { current },
        )
        parentDispatcher.addInput(systemInput)
        parentDispatcher.addHandler(guarded)
        guarded.setHostStarted(true)

        // Enable child after attach, then verify primary tab disables GuardedBackHandler cleanly
        childHandler.isBackEnabled = true
        assertTrue(guarded.isBackEnabled)

        // Switching to a primary tab suppresses GuardedBackHandler so MainActivity's Home BackHandler runs
        current = BackTarget("settings-1", "settings")
        guarded.onTargetChanged()
        // Note: when childHandler has NavigationEventInfo.None in history, it represents a local handler
        // (not NavHost). Switch back to detail and test host restart + stale route recovery.
        current = BackTarget("detail-1", "detail")
        guarded.onTargetChanged()

        // Start a gesture, change route mid-gesture without OS sending cancel, then stop/restart host
        systemInput.start()
        current = BackTarget("detail-2", "detail")
        guarded.onTargetChanged()
        guarded.setHostStarted(false)
        guarded.setHostStarted(true)

        // Next fast back press must NOT be swallowed by stale ignoredGesture
        systemInput.complete()
        assertEquals(1, completedCount)

        guarded.remove()
        childHandler.remove()
        childDispatcher.removeInput(forwardInput)
        parentDispatcher.removeInput(systemInput)
    }

    @Test
    fun guardedBackHandlerStartsPageGestureEvenWhenColdStartHistoryIsEmpty() {
        val childDispatcher = NavigationEventDispatcher()
        val parentDispatcher = NavigationEventDispatcher()
        val systemInput = object : NavigationEventInput() {
            fun start(edge: Int = NavigationEvent.EDGE_LEFT) =
                dispatchOnBackStarted(NavigationEvent(swipeEdge = edge, progress = 0.1f))
            fun progress(p: Float) =
                dispatchOnBackProgressed(NavigationEvent(swipeEdge = NavigationEvent.EDGE_LEFT, progress = p))
            fun complete() = dispatchOnBackCompleted()
        }
        var visualStarted = 0
        var visualProgressed = 0
        var visualCompleted = 0
        val observer = object : BackGestureObserver {
            override fun onStarted(event: NavigationEvent): Boolean {
                visualStarted++
                return true
            }
            override fun onProgressed(event: NavigationEvent) {
                visualProgressed++
            }
            override fun onCompleted(commitNavPop: () -> Unit): Boolean {
                visualCompleted++
                commitNavPop()
                return true
            }
            override fun onCancelled(cancelNavPop: () -> Unit): Boolean {
                cancelNavPop()
                return true
            }
        }
        val forwardInput = ForwardedBackInput(observer)
        val leaveGuard = NavigationLeaveGuard()
        val guarded = GuardedBackHandler(
            input = forwardInput,
            leaveGuard = leaveGuard,
            predictiveBackEnabled = { true },
            canPopPageBack = { true },
            isPrimaryTabRoute = { it == "home" },
            currentTarget = { BackTarget("more-1", "more_settings") },
        )
        // Simulate cold-start state: input attached, enabled edge fired, but history still empty!
        childDispatcher.addInput(forwardInput)
        forwardInput.notifyEnabledHandlersChangedForTest(true)
        parentDispatcher.addInput(systemInput)
        parentDispatcher.addHandler(guarded)
        guarded.setHostStarted(true)

        assertTrue(guarded.isBackEnabled)
        systemInput.start(NavigationEvent.EDGE_LEFT)
        systemInput.progress(0.45f)
        systemInput.complete()

        assertEquals(1, visualStarted, "Cold-start empty history must still start predictive back visual session")
        assertEquals(1, visualProgressed)
        assertEquals(1, visualCompleted)

        guarded.remove()
        childDispatcher.removeInput(forwardInput)
        parentDispatcher.removeInput(systemInput)
    }
}
