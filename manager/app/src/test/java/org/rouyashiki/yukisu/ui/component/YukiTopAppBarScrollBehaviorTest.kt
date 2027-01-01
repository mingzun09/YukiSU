package org.rouyashiki.yukisu.ui.component

import android.app.Application
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.layout.layout
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.rouyashiki.yukisu.ui.kit.YukiAppBarScrollBehavior
import org.rouyashiki.yukisu.ui.kit.YukiPageScaffold
import org.rouyashiki.yukisu.ui.kit.YukiSection
import org.rouyashiki.yukisu.ui.kit.rememberYukiAppBarScrollBehavior
import org.rouyashiki.yukisu.ui.theme.CardCornerStyle
import org.rouyashiki.yukisu.ui.theme.KernelSUTheme
import org.rouyashiki.yukisu.ui.theme.LayoutDensity
import org.rouyashiki.yukisu.ui.theme.LocalCompactWindow
import org.rouyashiki.yukisu.ui.theme.LocalYukiPersonalization
import org.rouyashiki.yukisu.ui.theme.UiPersonalizationConfig
import kotlin.test.assertEquals
import kotlin.test.assertTrue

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

    @Test
    fun scrollBehaviorDoesNotCollapseWhileTopOverscrollIsUnwinding() {
        lateinit var behavior: YukiAppBarScrollBehavior
        lateinit var scrollState: ScrollState
        var topOverscrolled = true

        compose.setContent {
            scrollState = rememberScrollState(initial = 0)
            behavior = rememberYukiAppBarScrollBehavior(scrollState)
            behavior.topOverscrollCheck = { topOverscrolled }
        }

        compose.runOnIdle {
            // While top overscroll is active at top of list, upward drag must unwind overscroll
            // rather than collapsing the large top bar.
            val blocked = behavior.nestedScrollConnection.onPreScroll(
                available = Offset(0f, -40f),
                source = NestedScrollSource.UserInput,
            )
            assertEquals(Offset.Zero, blocked)

            // Once overscroll finishes unwinding, upward drag collapses the top bar normally.
            topOverscrolled = false
            val consumed = behavior.nestedScrollConnection.onPreScroll(
                available = Offset(0f, -40f),
                source = NestedScrollSource.UserInput,
            )
            assertTrue(consumed.y < 0f, "Expected top bar to consume upward drag once overscroll ends")
        }
    }

    @Test
    fun yukiPageScaffoldMeasuresTopBarBeforeBodyOnSameFrame() {
        var topBarHeight by mutableStateOf(100.dp)
        val observedTopPaddingPx = mutableListOf<Int>()

        compose.setContent {
            KernelSUTheme(showBackground = false) {
                YukiPageScaffold(
                    topBar = {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(topBarHeight),
                        )
                    },
                ) { padding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .layout { measurable, constraints ->
                                observedTopPaddingPx += padding.calculateTopPadding().roundToPx()
                                val placeable = measurable.measure(constraints)
                                layout(placeable.width, placeable.height) {
                                    placeable.place(0, 0)
                                }
                            },
                    )
                }
            }
        }

        compose.runOnIdle {
            assertTrue(observedTopPaddingPx.isNotEmpty())
            // First measure pass must already see the measured topBar height (no 0px first-frame lag).
            assertTrue(
                observedTopPaddingPx.first() > 0,
                "Expected synchronous first-frame topBar height, got ${observedTopPaddingPx.first()}",
            )
            val initialPx = observedTopPaddingPx.last()
            observedTopPaddingPx.clear()
            topBarHeight = 52.dp
            assertTrue(initialPx > 0)
        }

        compose.runOnIdle {
            assertTrue(observedTopPaddingPx.isNotEmpty())
            // Every measure pass after topBarHeight shrinks must reflect the new smaller height immediately.
            assertEquals(
                observedTopPaddingPx.last(),
                observedTopPaddingPx.first(),
                "Expected same-frame height update without 1-frame stale topBarHeightPx lag: $observedTopPaddingPx",
            )
        }
    }

    @Test
    fun yukiSectionCustomPersonalizationKeepsGroupTitleStartAligned() {
        compose.setContent {
            KernelSUTheme(showBackground = false) {
                CompositionLocalProvider(
                    LocalYukiPersonalization provides UiPersonalizationConfig(
                        cardCornerStyle = CardCornerStyle.Compact,
                        layoutDensity = LayoutDensity.Compact,
                    ),
                ) {
                    Box(modifier = Modifier.width(360.dp)) {
                        YukiSection(title = "KernelSU 功能") {
                            Text("Row", modifier = Modifier.padding(16.dp))
                        }
                    }
                }
            }
        }

        val bounds = compose.onNodeWithText("KernelSU 功能").getUnclippedBoundsInRoot()
        assertTrue(
            bounds.left < 60.dp,
            "Expected section title to be start-aligned (~32.dp), but left was ${bounds.left}",
        )
    }
}
