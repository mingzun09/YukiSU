package org.rouyashiki.yukisu.ui.component

import android.app.Application
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.rouyashiki.yukisu.ui.kit.YukiAppBarScrollBehavior
import org.rouyashiki.yukisu.ui.kit.rememberYukiAppBarScrollBehavior
import org.rouyashiki.yukisu.ui.theme.LocalCompactWindow
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
@GraphicsMode(GraphicsMode.Mode.LEGACY)
class YukiTopAppBarScrollBehaviorTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun appBarScrollBehaviorStartsExpandedWithZeroCollapsedFraction() {
        lateinit var behavior: YukiAppBarScrollBehavior
        compose.setContent {
            CompositionLocalProvider(LocalCompactWindow provides true) {
                behavior = rememberYukiAppBarScrollBehavior()
            }
        }
        compose.runOnIdle {
            assertEquals(0f, behavior.collapsedFraction)
            val insets = PaddingValues(top = 64.dp, bottom = 16.dp)
            val compensated = behavior.contentPadding(insets, Density(1f))
            assertEquals(16.dp, compensated.calculateBottomPadding())
        }
    }
}
