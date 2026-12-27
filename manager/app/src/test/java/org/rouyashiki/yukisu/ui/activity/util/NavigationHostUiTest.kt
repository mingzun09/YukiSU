package org.rouyashiki.yukisu.ui.activity.util

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.compose.runtime.collectAsState
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigationevent.NavigationEvent
import androidx.navigationevent.NavigationEventDispatcher
import androidx.navigationevent.NavigationEventDispatcherOwner
import androidx.navigationevent.NavigationEventInput
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.rouyashiki.yukisu.ui.motion.LocalYukiMotion
import org.rouyashiki.yukisu.ui.motion.YukiMotion
import org.rouyashiki.yukisu.ui.theme.LocalYukiVisualEffects
import org.rouyashiki.yukisu.ui.theme.YukiVisualEffects
import org.rouyashiki.yukisu.ui.util.LocalNavigationLeaveGuard
import org.rouyashiki.yukisu.ui.util.NavigationLeaveGuard
import kotlin.math.abs
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34, 36], application = Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class NavigationHostUiTest {
    @get:Rule val compose = createComposeRule()
    private val owner = object : NavigationEventDispatcherOwner {
        override val navigationEventDispatcher = NavigationEventDispatcher()
    }
    private val input = GestureInput()
    private val leaveGuard = NavigationLeaveGuard()
    private lateinit var controller: NavHostController
    private var motionEnabled by mutableStateOf(true)

    @Test
    fun couiPushPopAndTabSwitchesSettleCleanly() {
        mount()
        compose.onNodeWithTag("open").performClick()
        frames(30)
        assertEquals("detail", controller.currentDestination?.route)
        assertFullPage("detail", bounds("viewport"))
        assertColor(Color.Red)

        compose.onNodeWithTag("back").performClick()
        frames(30)
        assertEquals("home", controller.currentDestination?.route)
        assertFullPage("home", bounds("viewport"))
        assertColor(Color.Blue)
    }

    @Test
    fun predictiveBackShrinksPageFromBothEdgesAndCancelsCleanly() {
        mount()
        openDetail()
        val full = bounds("detail")
        for (edge in listOf(NavigationEvent.EDGE_LEFT, NavigationEvent.EDGE_RIGHT)) {
            compose.runOnIdle { input.start(edge) }
            frames(2)
            compose.runOnIdle { input.progress(0.5f, edge) }
            frames(4)
            val preview = bounds("detail")
            assertTrue(preview.width < full.width * 0.96f, "Page did not shrink during predictive back")
            assertTrue(preview.height < full.height * 0.96f)
            assertColor(Color.Red)
            compose.runOnIdle { input.cancel() }
            frames(40)
            assertFullPage("detail", full)
            assertColor(Color.Red)
        }
    }

    @Test
    fun completingPredictiveGestureReturnsToPreviousRoute() {
        mount()
        repeat(2) {
            openDetail()
            compose.runOnIdle { input.start(NavigationEvent.EDGE_LEFT) }
            frames(2)
            compose.runOnIdle { input.progress(0.7f, NavigationEvent.EDGE_LEFT) }
            frames(3)
            compose.runOnIdle { input.complete() }
            frames(40)
            assertEquals("home", controller.currentDestination?.route)
            assertColor(Color.Blue)
        }
    }

    @Test
    fun leaveGuardInterceptsPredictiveBackAndRestoresCurrentPage() {
        mount()
        openDetail()
        val full = bounds("detail")
        val guardOwner = Any()
        compose.runOnIdle {
            leaveGuard.register(guardOwner, "detail") { _, intercepted -> intercepted() }
            input.start(NavigationEvent.EDGE_LEFT)
        }
        frames(2)
        compose.runOnIdle { input.progress(0.65f, NavigationEvent.EDGE_LEFT) }
        frames(3)
        compose.runOnIdle { input.complete() }
        frames(40)
        assertEquals("detail", controller.currentDestination?.route)
        assertFullPage("detail", full)
        assertColor(Color.Red)

        compose.runOnIdle { leaveGuard.unregister(guardOwner) }
        compose.onNodeWithTag("back").performClick()
        frames(30)
        assertColor(Color.Blue)
    }

    @Test
    fun disablingMotionCompletesNavigationImmediately() {
        mount()
        compose.runOnIdle { motionEnabled = false }
        compose.onNodeWithTag("open").performClick()
        frames(2)
        assertFullPage("detail", bounds("viewport"))
        assertColor(Color.Red)
        compose.onNodeWithTag("back").performClick()
        frames(4)
        assertColor(Color.Blue)
    }

    @Test
    fun predictiveBackWorksImmediatelyDuringInterruptedEnterAndAfterZeroCancel() {
        mount()
        val viewport = bounds("viewport")
        // Open detail and swipe back while pushEnter is still running
        compose.onNodeWithTag("open").performClick()
        frames(3)
        assertEquals("detail", controller.currentDestination?.route)

        compose.runOnIdle { input.start(NavigationEvent.EDGE_LEFT) }
        frames(1)
        compose.runOnIdle { input.progress(0.55f, NavigationEvent.EDGE_LEFT) }
        frames(2)
        val midEnterPreview = bounds("detail")
        assertTrue(
            midEnterPreview.width < viewport.width * 0.96f,
            "Predictive back must shrink even while enter transition is still running",
        )

        compose.runOnIdle { input.cancel() }
        frames(35)
        assertFullPage("detail", viewport)
        assertColor(Color.Red)

        // Zero-progress micro-cancel followed immediately by a full predictive back swipe
        compose.runOnIdle { input.start(NavigationEvent.EDGE_RIGHT) }
        frames(1)
        compose.runOnIdle { input.cancel() }
        frames(4)

        compose.runOnIdle { input.start(NavigationEvent.EDGE_RIGHT) }
        frames(1)
        compose.runOnIdle { input.progress(0.6f, NavigationEvent.EDGE_RIGHT) }
        frames(2)
        val secondPreview = bounds("detail")
        assertTrue(
            secondPreview.width < viewport.width * 0.96f,
            "Second predictive back swipe after zero-progress cancel did not shrink",
        )
        compose.runOnIdle { input.complete() }
        frames(40)
        assertEquals("home", controller.currentDestination?.route)
        assertColor(Color.Blue)
    }

    @Test
    fun rapidDoublePredictiveBackPopsTwoSecondaryPagesWithoutDroppingSecondGesture() {
        mount()
        openDetail()
        compose.onNodeWithTag("next").performClick()
        frames(30)
        assertEquals("third", controller.currentDestination?.route)
        assertColor(Color.Green)

        // Start & complete predictive back from third (Green) -> detail (Red)
        compose.runOnIdle { input.start(NavigationEvent.EDGE_RIGHT) }
        frames(2)
        compose.runOnIdle { input.progress(0.6f, NavigationEvent.EDGE_RIGHT) }
        frames(2)
        compose.runOnIdle { input.complete() }
        // Advance only 6 frames (still mid-commit of the release animation!) then swipe again
        frames(6)
        compose.runOnIdle { input.start(NavigationEvent.EDGE_RIGHT) }
        frames(2)
        compose.runOnIdle { input.progress(0.6f, NavigationEvent.EDGE_RIGHT) }
        frames(3)
        // Crucial regression check from real-device recording: already-popped `third` (Green) must
        // NEVER snap back opaque over `detail` (Red) while the second swipe is animating!
        val viewport = bounds("viewport")
        val pixelsMidSecondSwipe = compose.onNodeWithTag("viewport").captureToImage().toPixelMap()
        val detailCenter = pixelsMidSecondSwipe[(viewport.width * 0.42f).toInt(), (viewport.height * 0.5f).toInt()]
        assertTrue(
            detailCenter.red > 0.5f && detailCenter.green < 0.2f,
            "Mid second swipe must show shrinking detail (Red), NOT snapped-back third (Green); got $detailCenter",
        )
        val revealedHomeStrip = pixelsMidSecondSwipe[(viewport.width * 0.94f).toInt(), (viewport.height * 0.5f).toInt()]
        assertTrue(
            revealedHomeStrip.blue > 0.4f && revealedHomeStrip.green < 0.2f,
            "Mid second right-edge swipe must reveal home (Blue) on the right edge; got $revealedHomeStrip",
        )

        compose.runOnIdle { input.complete() }
        frames(45)

        assertEquals("home", controller.currentDestination?.route)
        assertColor(Color.Blue)
    }

    @Test
    fun idleOverlayNavHostPassesTouchesThroughToUnderlyingPrimaryTabLayer() {
        owner.navigationEventDispatcher.addInput(input)
        compose.mainClock.autoAdvance = false
        var underlyingClicks = 0
        compose.setContent {
            CompositionLocalProvider(
                LocalNavigationEventDispatcherOwner provides owner,
                LocalNavigationLeaveGuard provides leaveGuard,
                LocalYukiMotion provides YukiMotion(enabled = true),
                LocalYukiVisualEffects provides YukiVisualEffects(
                    visualBlurEnabled = false,
                    contourGlowEnabled = false,
                    animationBlurEnabled = false,
                ),
            ) {
                MaterialTheme {
                    controller = rememberNavController()
                    Box(Modifier.fillMaxSize()) {
                        // Z=0: Simulates persistent PrimaryTabsHost + BottomBar beneath Z=2 NavHost
                        Box(Modifier.fillMaxSize().background(Color.Blue)) {
                            Button(
                                onClick = { underlyingClicks++ },
                                modifier = Modifier.align(Alignment.Center).testTag("underlying-primary-btn"),
                            ) {
                                Text("Primary Tap")
                            }
                        }
                        // Z=2: Overlay YukiNavigationHost with empty primary-tab anchor
                        YukiNavigationHost(
                            navController = controller,
                            startDestination = "home",
                            predictiveBackEnabled = true,
                            bottomBarRoutes = setOf("home"),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            composable("home") { entry ->
                                YukiNavigationPage(entry.id, route = "home") {
                                    Box(Modifier.fillMaxSize())
                                }
                            }
                            composable("detail") { entry ->
                                YukiNavigationPage(entry.id, route = "detail") {
                                    Box(Modifier.fillMaxSize().background(Color.Red))
                                }
                            }
                        }
                    }
                }
            }
        }
        frames(3)
        compose.onNodeWithTag("underlying-primary-btn").performClick()
        frames(2)
        assertEquals(1, underlyingClicks, "Idle Z=2 NavHost must NOT intercept touches meant for Z=0 primary layer")
    }

    @Test
    fun predictiveBackFromSecondaryToUnplacedPrimaryLayerNeverFlashesWhite() {
        owner.navigationEventDispatcher.addInput(input)
        compose.mainClock.autoAdvance = false
        val sharedHost = SharedBackMotionHost()
        compose.setContent {
            CompositionLocalProvider(
                LocalNavigationEventDispatcherOwner provides owner,
                LocalNavigationLeaveGuard provides leaveGuard,
                LocalSharedBackMotionHost provides sharedHost,
                LocalYukiMotion provides YukiMotion(enabled = true),
                LocalYukiVisualEffects provides YukiVisualEffects(
                    visualBlurEnabled = false,
                    contourGlowEnabled = false,
                    animationBlurEnabled = false,
                ),
            ) {
                MaterialTheme {
                    controller = rememberNavController()
                    val visibleEntries by controller.visibleEntries.collectAsState()
                    val currentRoute = controller.currentBackStackEntryAsState().value?.destination?.route
                    val showPrimary = currentRoute == "home" ||
                        visibleEntries.any { it.destination.route == "home" } ||
                        sharedHost.enteringFrame != null
                    Box(Modifier.fillMaxSize().background(Color.White).testTag("viewport")) {
                        // Z=0: Persistent primary layer (unplaced while on secondary screen, revealed on swipe!)
                        val primaryMod = if (!showPrimary) {
                            Modifier.layout { _, _ -> layout(0, 0) {} }
                        } else {
                            Modifier.fillMaxSize()
                        }
                        Box(primaryMod.background(Color.Blue)) {
                            Button(
                                onClick = { controller.navigate("detail") },
                                modifier = Modifier.testTag("open-secondary"),
                            ) { Text("Open") }
                        }
                        // Z=2: Secondary overlay NavHost with transparent primary-tab anchor
                        YukiNavigationHost(
                            navController = controller,
                            startDestination = "home",
                            predictiveBackEnabled = true,
                            bottomBarRoutes = setOf("home"),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            composable("home") { entry ->
                                YukiNavigationPage(entry.id, route = "home") {
                                    Box(Modifier.fillMaxSize())
                                }
                            }
                            composable("detail") { entry ->
                                YukiNavigationPage(entry.id, route = "detail") {
                                    Box(Modifier.fillMaxSize().background(Color.Red).testTag("detail"))
                                }
                            }
                        }
                    }
                }
            }
        }
        frames(3)
        // Navigate to secondary screen -> Z=0 primary layer becomes unplaced
        compose.onNodeWithTag("open-secondary").performClick()
        frames(30)
        assertEquals("detail", controller.currentDestination?.route)

        // Start predictive back drag -> Z=0 Blue primary layer MUST appear behind Red card (never White!)
        compose.runOnIdle { input.start(NavigationEvent.EDGE_LEFT) }
        frames(2)
        compose.runOnIdle { input.progress(0.65f, NavigationEvent.EDGE_LEFT) }
        frames(3)
        val viewport = bounds("viewport")
        val pixelsMidDrag = compose.onNodeWithTag("viewport").captureToImage().toPixelMap()
        // Sample left-side revealed strip (10% from left, vertical center) where detail card moved right
        val revealedDragPixel = pixelsMidDrag[(viewport.width * 0.08f).toInt(), (viewport.height * 0.5f).toInt()]
        assertTrue(
            revealedDragPixel.blue > 0.4f && revealedDragPixel.red < 0.25f,
            "Mid-drag revealed region must show primary Blue layer (not white!), got $revealedDragPixel",
        )

        // Release to commit -> sample mid-commit (~220ms = 14 frames, after closing card fades out!)
        compose.runOnIdle { input.complete() }
        frames(14)
        val pixelsMidCommit = compose.onNodeWithTag("viewport").captureToImage().toPixelMap()
        val centerCommitPixel = pixelsMidCommit[(viewport.width * 0.5f).toInt(), (viewport.height * 0.5f).toInt()]
        assertTrue(
            centerCommitPixel.blue > 0.4f && centerCommitPixel.red < 0.25f,
            "Mid-commit center must show primary Blue layer (never white screen!), got $centerCommitPixel",
        )

        frames(35)
        assertEquals("home", controller.currentDestination?.route)
        assertColor(Color.Blue)
    }

    @Test
    fun coldStartAndResumeLifecycleKeepPredictiveBackActiveWithoutWindowCallbackChurn() {
        val lifecycleOwner = object : LifecycleOwner {
            val registry = LifecycleRegistry(this)
            override val lifecycle: Lifecycle get() = registry
        }
        val enabledEvents = mutableListOf<Boolean>()
        val probeInput = object : NavigationEventInput() {
            private var activeGesture = false

            override fun onHasEnabledHandlersChanged(hasEnabledHandlers: Boolean) {
                enabledEvents += hasEnabledHandlers
                // Match AOSP WindowOnBackInvokedDispatcher.removeCallbackInternal(): unregistering
                // an active OnBackAnimationCallback dispatches onBackCancelled() to the callback.
                if (!hasEnabledHandlers && activeGesture) {
                    activeGesture = false
                    dispatchOnBackCancelled()
                }
            }

            fun start(edge: Int) {
                activeGesture = true
                dispatchOnBackStarted(NavigationEvent(swipeEdge = edge))
            }

            fun progress(value: Float, edge: Int) =
                dispatchOnBackProgressed(NavigationEvent(progress = value, swipeEdge = edge))

            fun cancel() {
                activeGesture = false
                dispatchOnBackCancelled()
            }

            fun complete() {
                activeGesture = false
                dispatchOnBackCompleted()
            }
        }
        owner.navigationEventDispatcher.addInput(probeInput)
        compose.mainClock.autoAdvance = false
        lifecycleOwner.registry.currentState = Lifecycle.State.CREATED
        val sharedHost = SharedBackMotionHost()
        compose.setContent {
            CompositionLocalProvider(
                LocalLifecycleOwner provides lifecycleOwner,
                LocalNavigationEventDispatcherOwner provides owner,
                LocalNavigationLeaveGuard provides leaveGuard,
                LocalSharedBackMotionHost provides sharedHost,
                LocalYukiMotion provides YukiMotion(enabled = true),
                LocalYukiVisualEffects provides YukiVisualEffects(
                    visualBlurEnabled = false,
                    contourGlowEnabled = false,
                    animationBlurEnabled = false,
                ),
            ) {
                MaterialTheme {
                    controller = rememberNavController()
                    YukiNavigationHost(
                        navController = controller,
                        startDestination = "home",
                        predictiveBackEnabled = true,
                        bottomBarRoutes = setOf("home", "settings"),
                        homeRoute = "home",
                        onPrimaryTabBack = {
                            controller.navigate("home") {
                                popUpTo("home") { inclusive = false }
                                launchSingleTop = true
                            }
                        },
                        modifier = Modifier.fillMaxSize().testTag("viewport"),
                    ) {
                        composable("home") { entry ->
                            YukiNavigationPage(entry.id, route = "home") {
                                Box(Modifier.fillMaxSize().background(Color.Blue)) {
                                    Button(
                                        onClick = { controller.navigate("settings") },
                                        modifier = Modifier.testTag("go-settings"),
                                    ) { Text("Settings") }
                                }
                            }
                        }
                        composable("settings") { entry ->
                            YukiNavigationPage(entry.id, route = "settings") {
                                Box(Modifier.fillMaxSize().background(Color.Green)) {
                                    Button(
                                        onClick = { controller.navigate("more") },
                                        modifier = Modifier.testTag("go-more"),
                                    ) { Text("More") }
                                }
                            }
                        }
                        composable("more") { entry ->
                            YukiNavigationPage(entry.id, route = "more") {
                                Box(Modifier.fillMaxSize().background(Color.Red).testTag("more"))
                            }
                        }
                    }
                }
            }
        }
        // Cold start CREATED -> STARTED -> RESUMED
        compose.runOnIdle { lifecycleOwner.registry.currentState = Lifecycle.State.RESUMED }
        frames(3)
        assertEquals("home", controller.currentDestination?.route)

        // Navigate Home -> Settings -> MoreSettings; verify zero unregister/re-register across Settings -> More
        compose.onNodeWithTag("go-settings").performClick()
        frames(20)
        assertEquals("settings", controller.currentDestination?.route)
        enabledEvents.clear()
        compose.onNodeWithTag("go-more").performClick()
        frames(20)
        assertEquals("more", controller.currentDestination?.route)
        assertTrue(
            enabledEvents.none { !it },
            "Settings -> MoreSettings must keep OnBackInvokedCallback continuously registered, got $enabledEvents",
        )

        // Cold-start first predictive back swipe from right edge must shrink leftward cleanly
        val full = bounds("more")
        compose.runOnIdle { probeInput.start(NavigationEvent.EDGE_RIGHT) }
        frames(2)
        compose.runOnIdle { probeInput.progress(0.55f, NavigationEvent.EDGE_RIGHT) }
        frames(3)
        val preview = bounds("more")
        assertTrue(preview.width < full.width * 0.96f, "Cold-start right-edge swipe must shrink page")
        assertTrue(preview.left < (full.width - preview.width) / 2f, "Right-edge swipe must shift card leftward")

        // Cancel cleanly, then start another drag and simulate ON_STOP -> ON_START mid-gesture
        compose.runOnIdle { probeInput.cancel() }
        frames(35)
        assertFullPage("more", full)

        compose.runOnIdle {
            probeInput.start(NavigationEvent.EDGE_RIGHT)
            probeInput.progress(0.4f, NavigationEvent.EDGE_RIGHT)
        }
        frames(2)
        compose.runOnIdle { lifecycleOwner.registry.currentState = Lifecycle.State.CREATED }
        frames(2)
        compose.runOnIdle { lifecycleOwner.registry.currentState = Lifecycle.State.RESUMED }
        frames(3)

        compose.runOnIdle { probeInput.start(NavigationEvent.EDGE_LEFT) }
        frames(2)
        compose.runOnIdle { probeInput.progress(0.65f, NavigationEvent.EDGE_LEFT) }
        frames(3)
        val postResumePreview = bounds("more")
        assertTrue(postResumePreview.width < full.width * 0.96f, "Post-resume predictive back must still shrink")
        compose.runOnIdle { probeInput.complete() }
        frames(40)
        assertEquals("settings", controller.currentDestination?.route)

        // Back on Settings returns to Home via unified primary-tab handler
        compose.runOnIdle {
            probeInput.start(NavigationEvent.EDGE_LEFT)
            probeInput.complete()
        }
        frames(20)
        assertEquals("home", controller.currentDestination?.route)
    }

    private fun mount() {
        owner.navigationEventDispatcher.addInput(input)
        compose.mainClock.autoAdvance = false
        compose.setContent {
            CompositionLocalProvider(
                LocalNavigationEventDispatcherOwner provides owner,
                LocalNavigationLeaveGuard provides leaveGuard,
                LocalYukiMotion provides YukiMotion(enabled = motionEnabled),
                LocalYukiVisualEffects provides YukiVisualEffects(
                    visualBlurEnabled = false,
                    contourGlowEnabled = false,
                    animationBlurEnabled = false,
                ),
            ) {
                MaterialTheme {
                    controller = rememberNavController()
                    YukiNavigationHost(
                        navController = controller,
                        startDestination = "home",
                        predictiveBackEnabled = true,
                        bottomBarRoutes = setOf("home"),
                        modifier = Modifier.testTag("viewport"),
                    ) {
                        composable("home") { entry ->
                            YukiNavigationPage(entry.id, route = "home") {
                                Box(Modifier.fillMaxSize().background(Color.Blue).testTag("home")) {
                                    Button(onClick = { controller.navigate("detail") }, modifier = Modifier.testTag("open")) {
                                        Text("Open")
                                    }
                                }
                            }
                        }
                        composable("detail") { entry ->
                            YukiNavigationPage(entry.id, route = "detail") {
                                Box(Modifier.fillMaxSize().background(Color.Red).testTag("detail")) {
                                    Button(onClick = { controller.popBackStack() }, modifier = Modifier.testTag("back")) {
                                        Text("Back")
                                    }
                                    Button(onClick = { controller.navigate("third") }, modifier = Modifier.align(Alignment.TopEnd).testTag("next")) {
                                        Text("Next")
                                    }
                                }
                            }
                        }
                        composable("third") { entry ->
                            YukiNavigationPage(entry.id, route = "third") {
                                Box(Modifier.fillMaxSize().background(Color.Green).testTag("third")) {
                                    Button(onClick = { controller.popBackStack() }, modifier = Modifier.testTag("third-back")) {
                                        Text("Back")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        frames(3)
        assertColor(Color.Blue)
    }

    private fun openDetail() {
        compose.onNodeWithTag("open").performClick()
        frames(30)
        assertEquals("detail", controller.currentDestination?.route)
        assertColor(Color.Red)
    }

    private fun frames(count: Int) = repeat(count) {
        compose.mainClock.advanceTimeByFrame()
        compose.runOnIdle {}
    }

    private fun bounds(tag: String): Rect = compose.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot

    private fun assertFullPage(tag: String, expected: Rect) {
        val actual = bounds(tag)
        assertEquals(expected.width, actual.width, 1f)
        assertEquals(expected.height, actual.height, 1f)
        assertEquals(expected.left, actual.left, 1f)
    }

    private fun assertColor(expected: Color, pageTag: String? = null) {
        val viewport = bounds("viewport")
        val visible = pageTag?.let { bounds(it).intersect(viewport) } ?: viewport
        assertTrue(visible.width > viewport.width * 0.05f && visible.height > viewport.height * 0.05f)
        val pixels = compose.onNodeWithTag("viewport").captureToImage().toPixelMap()
        val actual = pixels[(visible.center.x - viewport.left).toInt(), (visible.center.y - viewport.top).toInt()]
        assertTrue(
            abs(expected.red - actual.red) < 0.05f &&
                abs(expected.green - actual.green) < 0.05f &&
                abs(expected.blue - actual.blue) < 0.05f,
            "The actual rendered page was $actual, expected $expected",
        )
    }

    private class GestureInput : NavigationEventInput() {
        fun start(edge: Int) = dispatchOnBackStarted(NavigationEvent(swipeEdge = edge))
        fun progress(value: Float, edge: Int) = dispatchOnBackProgressed(NavigationEvent(progress = value, swipeEdge = edge))
        fun cancel() = dispatchOnBackCancelled()
        fun complete() = dispatchOnBackCompleted()
    }
}
