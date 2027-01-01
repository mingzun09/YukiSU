package org.rouyashiki.yukisu.ui.component

import android.app.Application
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.rouyashiki.yukisu.ui.kit.YukiAppBarScrollBehavior
import org.rouyashiki.yukisu.ui.kit.YukiCollapsibleTopAppBar
import org.rouyashiki.yukisu.ui.kit.YukiPageScaffold
import org.rouyashiki.yukisu.ui.kit.YukiSection
import org.rouyashiki.yukisu.ui.kit.YukiTopBarBackButton
import org.rouyashiki.yukisu.ui.kit.plus
import org.rouyashiki.yukisu.ui.kit.rememberYukiAppBarScrollBehavior
import org.rouyashiki.yukisu.ui.kit.rememberYukiCompensatedPadding
import org.rouyashiki.yukisu.ui.kit.yukiVerticalScroll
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
    fun upwardScrollAtTopAlwaysCollapsesTopBarBeforeBodyScrolls() {
        lateinit var behavior: YukiAppBarScrollBehavior
        lateinit var scrollState: ScrollState

        compose.setContent {
            scrollState = rememberScrollState(initial = 0)
            behavior = rememberYukiAppBarScrollBehavior(scrollState)
        }

        compose.runOnIdle {
            // Upward drag at the top must always be consumed by the collapsible top bar first
            // so the scroll container cannot move content underneath an expanded large title.
            val consumed = behavior.nestedScrollConnection.onPreScroll(
                available = Offset(0f, -40f),
                source = NestedScrollSource.UserInput,
            )
            assertTrue(consumed.y < 0f, "Expected top bar to consume upward drag at top")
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

    @Test
    fun collapsibleTopAppBarNeverOverlapsFirstSectionTitleAtRestOrAfterCollapseExpand() {
        lateinit var scrollState: ScrollState
        lateinit var behavior: YukiAppBarScrollBehavior

        compose.setContent {
            KernelSUTheme(showBackground = false) {
                CompositionLocalProvider(LocalCompactWindow provides false) {
                    scrollState = rememberScrollState()
                    behavior = rememberYukiAppBarScrollBehavior(scrollState)
                    YukiPageScaffold(
                        modifier = Modifier.nestedScroll(behavior.nestedScrollConnection),
                        topBar = {
                            YukiCollapsibleTopAppBar(
                                title = "更多设置",
                                navigationIcon = {
                                    YukiTopBarBackButton(onBack = {})
                                },
                                scrollBehavior = behavior,
                            )
                        },
                    ) { padding ->
                        val compensated = rememberYukiCompensatedPadding(behavior, padding)
                        val listPadding = compensated.plus(top = 8.dp, bottom = 28.dp)
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("scroll_body")
                                .yukiVerticalScroll(scrollState, scrollBehavior = behavior)
                                .padding(listPadding),
                        ) {
                            YukiSection(title = "外观设置") {
                                repeat(16) { idx ->
                                    Text("Item $idx", modifier = Modifier.padding(20.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        val titleBounds0 = compose.onNodeWithText("更多设置").getUnclippedBoundsInRoot()
        val sectionBounds0 = compose.onNodeWithText("外观设置").getUnclippedBoundsInRoot()
        assertTrue(
            sectionBounds0.top >= titleBounds0.bottom,
            "Section title (${sectionBounds0.top}) overlaps expanded top bar title (${titleBounds0.bottom})",
        )

        // Collapse via upward drag, then re-expand via downward drag.
        compose.onNodeWithTag("scroll_body").performTouchInput {
            swipeUp(startY = height * 0.7f, endY = height * 0.2f)
        }
        compose.waitForIdle()

        compose.onNodeWithTag("scroll_body").performTouchInput {
            swipeDown(startY = height * 0.2f, endY = height * 0.9f)
        }
        compose.waitForIdle()
        val titleBounds2 = compose.onNodeWithText("更多设置").getUnclippedBoundsInRoot()
        val sectionBounds2 = compose.onNodeWithText("外观设置").getUnclippedBoundsInRoot()
        assertTrue(
            sectionBounds2.top >= titleBounds2.bottom,
            "After re-expand, section title (${sectionBounds2.top}) overlaps expanded top bar title (${titleBounds2.bottom})",
        )
    }

    @Test
    fun settleExpandUpdatesBodyPaddingWhenTopBarGrowsWithoutContentTranslationChange() {
        lateinit var scrollState: ScrollState
        lateinit var behavior: YukiAppBarScrollBehavior

        compose.setContent {
            KernelSUTheme(showBackground = false) {
                CompositionLocalProvider(LocalCompactWindow provides false) {
                    scrollState = rememberScrollState()
                    behavior = rememberYukiAppBarScrollBehavior(scrollState)
                    YukiPageScaffold(
                        modifier = Modifier.nestedScroll(behavior.nestedScrollConnection),
                        topBar = {
                            YukiCollapsibleTopAppBar(
                                title = "更多设置",
                                navigationIcon = { YukiTopBarBackButton(onBack = {}) },
                                scrollBehavior = behavior,
                            )
                        },
                    ) { padding ->
                        val compensated = rememberYukiCompensatedPadding(behavior, padding)
                        val listPadding = compensated.plus(top = 8.dp, bottom = 28.dp)
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("settle_body")
                                .yukiVerticalScroll(scrollState, scrollBehavior = behavior)
                                .padding(listPadding),
                        ) {
                            YukiSection(title = "外观设置") {
                                repeat(16) { idx ->
                                    Text("Item $idx", modifier = Modifier.padding(20.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        val initSection = compose.onNodeWithText("外观设置").getUnclippedBoundsInRoot()
        compose.runOnIdle {
            behavior.nestedScrollConnection.onPreScroll(Offset(0f, -100f), NestedScrollSource.UserInput)
        }
        compose.waitForIdle()
        val colSection = compose.onNodeWithText("外观设置").getUnclippedBoundsInRoot()
        assertTrue(colSection.top < initSection.top, "Section should move up when top bar collapses")

        // Expand past 50% threshold and trigger settle() back to 0.
        compose.runOnIdle {
            behavior.nestedScrollConnection.onPostScroll(Offset.Zero, Offset(0f, 35f), NestedScrollSource.UserInput)
        }
        compose.waitForIdle()
        compose.runOnIdle {
            kotlinx.coroutines.runBlocking {
                behavior.nestedScrollConnection.onPostFling(
                    androidx.compose.ui.unit.Velocity.Zero,
                    androidx.compose.ui.unit.Velocity.Zero,
                )
            }
        }
        compose.waitForIdle()
        val finalSection = compose.onNodeWithText("外观设置").getUnclippedBoundsInRoot()
        val finalTitle = compose.onNodeWithText("更多设置").getUnclippedBoundsInRoot()
        assertEquals(initSection.top, finalSection.top, "Section top must return to expanded position after settle()")
        assertTrue(
            finalSection.top >= finalTitle.bottom,
            "Section (${finalSection.top}) must remain below expanded title (${finalTitle.bottom}) after settle()",
        )
    }
}
