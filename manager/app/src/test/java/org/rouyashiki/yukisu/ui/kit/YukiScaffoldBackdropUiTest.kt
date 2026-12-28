package org.rouyashiki.yukisu.ui.kit

import android.app.Application
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.rouyashiki.yukisu.ui.motion.LocalYukiMotion
import org.rouyashiki.yukisu.ui.motion.YukiMotion
import org.rouyashiki.yukisu.ui.theme.KernelSUTheme
import org.rouyashiki.yukisu.ui.theme.LocalYukiVisualEffects
import org.rouyashiki.yukisu.ui.theme.YukiVisualEffects
import kotlin.test.assertNotNull
import kotlin.test.assertNotSame
import kotlin.test.assertNull
import kotlin.test.assertSame

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class YukiScaffoldBackdropUiTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun coldStartLazyPrimaryTabsPublishOwnBackdropOnFirstVisitWithoutReturningHome() {
        val sharedHost = SharedPageBackdropHost()
        val visited = mutableStateListOf("home")
        var activeTab by mutableStateOf("home")
        var blurEnabled by mutableStateOf(true)

        var displayRefreshRate = Float.NaN
        compose.setContent {
            displayRefreshRate = LocalView.current.display?.refreshRate ?: Float.NaN
            KernelSUTheme(showBackground = false) {
                CompositionLocalProvider(
                    LocalYukiMotion provides YukiMotion(enabled = false),
                    LocalSharedPageBackdropHost provides sharedHost,
                    LocalYukiVisualEffects provides YukiVisualEffects(
                        visualBlurEnabled = blurEnabled,
                        contourGlowEnabled = false,
                        animationBlurEnabled = false,
                    ),
                ) {
                    Box(Modifier.fillMaxSize().testTag("root")) {
                        for (tab in visited) {
                            key(tab) {
                                val isActive = tab == activeTab
                                val placement = if (isActive) {
                                    Modifier.fillMaxSize()
                                } else {
                                    Modifier.layout { _, _ -> layout(0, 0) {} }
                                }
                                CompositionLocalProvider(
                                    LocalIsPrimaryTabHost provides true,
                                    LocalIsActivePage provides isActive,
                                    LocalIsTabPlaced provides isActive,
                                ) {
                                    Box(placement) {
                                        YukiPageScaffold {
                                            Text("Tab $tab")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Trigger a real draw pass and flush snapshot notifications so drawWithContent executes.
        compose.onNodeWithTag("root").captureToImage()
        compose.waitForIdle()
        val homeBackdrop = assertNotNull(
            sharedHost.activeBackdrop,
            "Cold-start Home tab must publish its recorded CouiBackdrop after first draw (displayRefreshRate=$displayRefreshRate)",
        )

        // First cold-start visit to SuperUser (never returns to Home!)
        compose.runOnIdle {
            visited.add("superuser")
            activeTab = "superuser"
        }
        compose.onNodeWithTag("root").captureToImage()
        compose.waitForIdle()
        val superUserBackdrop = assertNotNull(sharedHost.activeBackdrop)
        assertNotSame(
            homeBackdrop,
            superUserBackdrop,
            "First cold-start visit to SuperUser must switch activeBackdrop away from Home",
        )

        // First cold-start visit to Module directly from SuperUser
        compose.runOnIdle {
            visited.add("module")
            activeTab = "module"
        }
        compose.onNodeWithTag("root").captureToImage()
        compose.waitForIdle()
        val moduleBackdrop = assertNotNull(sharedHost.activeBackdrop)
        assertNotSame(
            superUserBackdrop,
            moduleBackdrop,
            "First cold-start visit to Module must switch activeBackdrop away from SuperUser",
        )

        // First cold-start visit to Settings directly from Module
        compose.runOnIdle {
            visited.add("settings")
            activeTab = "settings"
        }
        compose.onNodeWithTag("root").captureToImage()
        compose.waitForIdle()
        val settingsBackdrop = assertNotNull(sharedHost.activeBackdrop)
        assertNotSame(
            moduleBackdrop,
            settingsBackdrop,
            "First cold-start visit to Settings must switch activeBackdrop away from Module",
        )

        // Returning to previously visited tab reuses its already-recorded CouiBackdrop immediately
        compose.runOnIdle { activeTab = "superuser" }
        compose.waitForIdle()
        assertSame(superUserBackdrop, sharedHost.activeBackdrop)

        // Toggling visual blur off and back on clears and cleanly re-publishes activeBackdrop
        compose.runOnIdle { blurEnabled = false }
        compose.waitForIdle()
        assertNull(sharedHost.activeBackdrop)

        compose.runOnIdle { blurEnabled = true }
        compose.onNodeWithTag("root").captureToImage()
        compose.waitForIdle()
        assertSame(superUserBackdrop, sharedHost.activeBackdrop)
    }
}
