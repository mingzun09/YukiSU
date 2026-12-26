package org.rouyashiki.yukisu.ui.activity.util

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.navigationevent.NavigationEvent
import androidx.navigationevent.NavigationEventDispatcher
import androidx.navigationevent.NavigationEventHandler
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.NavigationEventInput
import org.rouyashiki.yukisu.ui.motion.YukiMotion
import org.rouyashiki.yukisu.ui.util.NavigationLeaveGuard
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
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
    fun predictiveBackDraggingScalesToCouiAospTargetAndAppliesOptionalBlur() {
        val gestures = BackGestureState({ "detail" }, { "home" })
        gestures.onStarted(NavigationEvent(swipeEdge = NavigationEvent.EDGE_LEFT, touchY = 500f))
        gestures.onProgressed(NavigationEvent(progress = 0.5f, swipeEdge = NavigationEvent.EDGE_LEFT, touchY = 620f))
        val session = checkNotNull(gestures.session)

        val outgoingBlurOn = predictivePageTransform(session, outgoing = true, progress = 0.5f, animationBlurEnabled = true)
        val outgoingBlurOff = predictivePageTransform(session, outgoing = true, progress = 0.5f, animationBlurEnabled = false)
        assertTrue(outgoingBlurOn.scale in CouiNavigationDefaults.BACK_SCALE_FACTOR..1f)
        assertTrue(outgoingBlurOn.offsetXFraction > 0f)
        assertTrue(outgoingBlurOn.offsetYFraction > 0f)
        assertEquals(1f, outgoingBlurOn.alpha)
        assertTrue(outgoingBlurOn.blurRadiusPx > 0f)
        assertEquals(0f, outgoingBlurOff.blurRadiusPx)

        val incoming = predictivePageTransform(session, outgoing = false, progress = 0.5f, isDark = true)
        assertTrue(incoming.scale in CouiNavigationDefaults.BACK_ENTERING_INITIAL_SCALE..1f)
        assertTrue(incoming.dim > 0f)

        val fullDrag = predictivePageTransform(session, outgoing = true, progress = 1f)
        assertEquals(CouiNavigationDefaults.BACK_SCALE_FACTOR, fullDrag.scale, 0.001f)
    }

    @Test
    fun cancellingGestureReturnsSmoothlyToIdentityAndClearsOnSettle() {
        val gestures = BackGestureState({ "detail" }, { "home" })
        gestures.onStarted(NavigationEvent(swipeEdge = NavigationEvent.EDGE_LEFT))
        gestures.onProgressed(NavigationEvent(progress = 0.6f, swipeEdge = NavigationEvent.EDGE_LEFT))
        gestures.onCancelled()
        val session = checkNotNull(gestures.session)
        assertEquals(BackGesturePhase.Cancelling, session.phase)
        assertEquals(0.6f, session.releaseProgress)

        val rest = predictivePageTransform(session, outgoing = true, progress = 0f)
        assertEquals(1f, rest.scale, 0.0001f)
        assertEquals(0f, rest.offsetXFraction, 0.0001f)
        assertEquals(0f, rest.blurRadiusPx, 0.0001f)

        gestures.onPageSettled("detail")
        assertNull(gestures.session)
    }

    @Test
    fun completingGestureFadesOutOutgoingAndRevealsIncomingFully() {
        val gestures = BackGestureState({ "detail" }, { "home" })
        gestures.onStarted(NavigationEvent(swipeEdge = NavigationEvent.EDGE_RIGHT))
        gestures.onProgressed(NavigationEvent(progress = 0.6f, swipeEdge = NavigationEvent.EDGE_RIGHT))
        gestures.onCompleted()
        val session = checkNotNull(gestures.session)
        assertEquals(BackGesturePhase.Completing, session.phase)

        val outgoingEnd = predictivePageTransform(session, outgoing = true, progress = 1f)
        val incomingEnd = predictivePageTransform(session, outgoing = false, progress = 1f)
        assertEquals(0f, outgoingEnd.alpha, 0.0001f)
        assertEquals(1f, incomingEnd.scale, 0.0001f)
        assertEquals(0f, incomingEnd.dim, 0.0001f)
    }

    @Test
    fun dragProgressTracksReverseDragZeroCancelAndSessionIds() {
        val gestures = BackGestureState({ "detail" }, { "home" })
        gestures.onStarted(NavigationEvent(swipeEdge = NavigationEvent.EDGE_LEFT, progress = 0.05f))
        val firstId = checkNotNull(gestures.session).sessionId
        assertEquals(0.05f, gestures.dragProgress, 0.0001f)

        gestures.onProgressed(NavigationEvent(progress = 0.65f, swipeEdge = NavigationEvent.EDGE_LEFT))
        assertEquals(0.65f, gestures.dragProgress, 0.0001f)
        gestures.onProgressed(NavigationEvent(progress = 0.2f, swipeEdge = NavigationEvent.EDGE_LEFT))
        assertEquals(0.2f, gestures.dragProgress, 0.0001f)

        gestures.onProgressed(NavigationEvent(progress = 0f, swipeEdge = NavigationEvent.EDGE_LEFT))
        gestures.onCancelled()
        assertNull(gestures.session)
        assertEquals(0f, gestures.dragProgress, 0.0001f)

        // Recover defensively if progress arrives before start
        gestures.onProgressed(NavigationEvent(progress = 0.35f, swipeEdge = NavigationEvent.EDGE_RIGHT))
        val second = checkNotNull(gestures.session)
        assertTrue(second.sessionId > firstId)
        assertEquals(0.35f, gestures.dragProgress, 0.0001f)
    }

    @Test
    fun guardedBackHandlerRecoversAfterHostRestartAndStaleRouteTarget() {
        val childDispatcher = NavigationEventDispatcher()
        val parentDispatcher = NavigationEventDispatcher()
        val systemInput = object : NavigationEventInput() {
            fun start() = dispatchOnBackStarted(NavigationEvent(swipeEdge = NavigationEvent.EDGE_LEFT))
            fun complete() = dispatchOnBackCompleted()
        }
        val forwardInput = ForwardedBackInput()
        val leaveGuard = NavigationLeaveGuard()
        var current = BackTarget("detail-1", "detail")
        var completedCount = 0
        val childHandler = object : NavigationEventHandler<NavigationEventInfo>(
            NavigationEventInfo.None,
            isBackEnabled = true,
        ) {
            override fun onBackCompleted() {
                completedCount++
            }
        }
        // Register child handler BEFORE input to verify onAdded syncs enabled state
        childDispatcher.addHandler(childHandler)
        childDispatcher.addInput(forwardInput)
        val guarded = GuardedBackHandler(
            input = forwardInput,
            leaveGuard = leaveGuard,
            predictiveBackEnabled = { true },
            currentTarget = { current },
        )
        parentDispatcher.addInput(systemInput)
        parentDispatcher.addHandler(guarded)
        guarded.setHostStarted(true)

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
}
