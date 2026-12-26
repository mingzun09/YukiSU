package org.rouyashiki.yukisu.ui.kit

import androidx.compose.foundation.OverscrollEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.unit.Velocity
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.rouyashiki.yukisu.ui.component.YukiPullRefreshCoordinator
import org.rouyashiki.yukisu.ui.viewmodel.formatFileSize
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class YukiOverscrollPullRefreshTest {

    private class FakeCouiOverscrollEffect : OverscrollEffect {
        var translationY = 0f
        var applyToFlingCount = 0
        var lastFlingVelocity = Velocity.Zero
        private val dummyNode = object : Modifier.Node() {}

        override val isInProgress: Boolean
            get() = translationY != 0f

        override val node: DelegatableNode
            get() = dummyNode

        override fun applyToScroll(
            delta: Offset,
            source: NestedScrollSource,
            performScroll: (Offset) -> Offset,
        ): Offset {
            var remainingY = delta.y
            var pre = 0f
            if (source == NestedScrollSource.UserInput && translationY * remainingY < 0f) {
                val toEdge = -(translationY / 0.4f)
                pre = if (kotlin.math.abs(remainingY) >= kotlin.math.abs(toEdge)) toEdge else remainingY
                translationY = if (pre == toEdge) 0f else translationY + pre * 0.4f
                remainingY -= pre
            }
            val consumed = performScroll(Offset(delta.x, remainingY))
            val available = remainingY - consumed.y
            if (available != 0f) {
                translationY += available * 0.4f
            }
            return Offset(consumed.x, consumed.y + pre + available)
        }

        override suspend fun applyToFling(
            velocity: Velocity,
            performFling: suspend (Velocity) -> Velocity,
        ) {
            applyToFlingCount++
            lastFlingVelocity = velocity
            val _ = performFling(velocity)
            translationY = 0f
        }
    }

    @Test
    fun topDragStretchesOverscrollAndTriggersRefreshOnReleasePastThreshold() = runTest {
        val delegate = FakeCouiOverscrollEffect()
        val coordinator = YukiPullRefreshCoordinator(thresholdPx = 100f, scope = TestScope(testScheduler))
        var refreshCalls = 0
        var thresholdHaptics = 0
        coordinator.onRefresh = { refreshCalls++ }
        coordinator.onThresholdCrossed = { thresholdHaptics++ }

        val effect = CoordinatedCouiOverscrollEffect(
            delegate = delegate,
            scrollBehavior = null,
            pullCoordinator = coordinator,
            allowTopOverscroll = true,
        )

        // At top (list consumes 0), drag down 300px -> damped 120px (> 100px threshold)
        effect.applyToScroll(Offset(0f, 300f), NestedScrollSource.UserInput) { Offset.Zero }

        assertEquals(120f, delegate.translationY, 0.01f)
        assertEquals(120f, coordinator.pullVisualPx, 0.01f)
        assertEquals(1, thresholdHaptics)
        assertEquals(0, refreshCalls)

        // Release finger -> rebound runs and refresh triggers exactly once
        effect.applyToFling(Velocity.Zero) { Velocity.Zero }

        assertEquals(1, refreshCalls)
        assertEquals(1, delegate.applyToFlingCount)
        assertFalse(coordinator.isPulling)
    }

    @Test
    fun reverseUpwardDragRetractsPullIndicatorInLockstepWithoutSticking() = runTest {
        val delegate = FakeCouiOverscrollEffect()
        val coordinator = YukiPullRefreshCoordinator(thresholdPx = 100f, scope = TestScope(testScheduler))
        var refreshCalls = 0
        coordinator.onRefresh = { refreshCalls++ }

        val effect = CoordinatedCouiOverscrollEffect(
            delegate = delegate,
            scrollBehavior = null,
            pullCoordinator = coordinator,
            allowTopOverscroll = true,
        )

        // Drag down 200px at top -> 80px visual pull & overscroll
        effect.applyToScroll(Offset(0f, 200f), NestedScrollSource.UserInput) { Offset.Zero }
        assertEquals(80f, delegate.translationY, 0.01f)
        assertEquals(80f, coordinator.pullVisualPx, 0.01f)

        // Push back up 100px while still holding -> both drop to 40px
        effect.applyToScroll(Offset(0f, -100f), NestedScrollSource.UserInput) { Offset.Zero }
        assertEquals(40f, delegate.translationY, 0.01f)
        assertEquals(40f, coordinator.pullVisualPx, 0.01f)

        // Push back up another 150px (100px returns to edge, 50px scrolls list)
        effect.applyToScroll(Offset(0f, -150f), NestedScrollSource.UserInput) { available ->
            available
        }
        assertEquals(0f, delegate.translationY, 0.01f)
        assertFalse(coordinator.isPulling)

        // Releasing now must not trigger refresh
        effect.applyToFling(Velocity.Zero) { Velocity.Zero }
        assertEquals(0, refreshCalls)
    }

    @Test
    fun fastUpwardFlingPerformsTopSpringBounceWithoutActivatingPullToRefresh() = runTest {
        val delegate = FakeCouiOverscrollEffect()
        val coordinator = YukiPullRefreshCoordinator(thresholdPx = 100f, scope = TestScope(testScheduler))
        var refreshCalls = 0
        coordinator.onRefresh = { refreshCalls++ }

        val effect = CoordinatedCouiOverscrollEffect(
            delegate = delegate,
            scrollBehavior = null,
            pullCoordinator = coordinator,
            allowTopOverscroll = true,
        )

        // Simulate SideEffect fling hitting top boundary with 120px remaining
        effect.applyToScroll(Offset(0f, 120f), NestedScrollSource.SideEffect) { Offset.Zero }
        assertTrue(delegate.translationY > 0f, "Top fling must still spring-bounce overscroll")
        assertEquals(0f, coordinator.pullVisualPx, 0.01f)
        assertFalse(coordinator.isPulling)

        effect.applyToFling(Velocity(0f, 5000f)) { Velocity.Zero }
        assertEquals(0, refreshCalls)
        assertEquals(1, delegate.applyToFlingCount)
    }

    @Test
    fun formatFileSizeFormatsWithoutDecimalFormatAllocation() {
        assertEquals("0 KB", formatFileSize(0L))
        assertEquals("512 B", formatFileSize(512L))
        assertEquals("1 KB", formatFileSize(1024L))
        assertEquals("1.5 KB", formatFileSize(1536L))
        assertEquals("2.5 MB", formatFileSize((2.5 * 1024 * 1024).toLong()))
        assertEquals("1 GB", formatFileSize(1024L * 1024L * 1024L))
    }
}
