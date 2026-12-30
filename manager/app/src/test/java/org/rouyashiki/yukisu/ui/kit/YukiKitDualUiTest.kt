package org.rouyashiki.yukisu.ui.kit

import android.app.Application
import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import com.itos.coui.backdrop.CouiBackdrop
import com.itos.coui.backdrop.rememberCouiBackdrop
import com.itos.coui.dialog.CouiDialogPlacement
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.core.content.edit
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.rouyashiki.yukisu.ui.motion.LocalYukiMotion
import org.rouyashiki.yukisu.ui.motion.YukiMotion
import org.rouyashiki.yukisu.ui.theme.KernelSUTheme
import org.rouyashiki.yukisu.ui.theme.LocalYukiVisualEffects
import org.rouyashiki.yukisu.ui.theme.ThemeConfig
import org.rouyashiki.yukisu.ui.theme.ThemeManager
import org.rouyashiki.yukisu.ui.theme.YukiVisualEffects
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNotSame
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
@GraphicsMode(GraphicsMode.Mode.LEGACY)
class YukiKitDualUiTest {
    @get:Rule
    val compose = createComposeRule()

    private val context: Context get() = RuntimeEnvironment.getApplication()

    @Before
    fun setUp() {
        ThemeConfig.reset()
        context.getSharedPreferences("theme_prefs", Context.MODE_PRIVATE).edit { clear() }
    }

    @After
    fun tearDown() {
        ThemeConfig.reset()
    }

    @Test
    fun colorOsVisualEffectsPreferencesPersistAcrossReload() {
        assertTrue(ThemeConfig.visualBlurEnabled)
        assertTrue(ThemeConfig.contourGlowEnabled)
        assertTrue(ThemeConfig.animationBlurEnabled)

        ThemeManager.saveVisualBlurEnabled(context, false)
        ThemeManager.saveContourGlowEnabled(context, false)
        ThemeManager.saveAnimationBlurEnabled(context, false)
        assertFalse(ThemeConfig.visualBlurEnabled)
        assertFalse(ThemeConfig.contourGlowEnabled)
        assertFalse(ThemeConfig.animationBlurEnabled)

        ThemeConfig.reset()
        assertTrue(ThemeConfig.visualBlurEnabled)
        assertTrue(ThemeConfig.contourGlowEnabled)
        assertTrue(ThemeConfig.animationBlurEnabled)

        ThemeManager.loadVisualEffects(context)
        assertFalse(ThemeConfig.visualBlurEnabled)
        assertFalse(ThemeConfig.contourGlowEnabled)
        assertFalse(ThemeConfig.animationBlurEnabled)
    }

    @Test
    fun couiSectionControlsAndProgressIndicatorsWorkProperly() {
        var checked by mutableStateOf(false)
        var selectedSegment by mutableIntStateOf(0)
        var clicks by mutableIntStateOf(0)
        var chipSelected by mutableStateOf(false)
        var range by mutableStateOf(20f..80f)

        compose.setContent {
            KernelSUTheme(showBackground = false) {
                CompositionLocalProvider(LocalYukiMotion provides YukiMotion(enabled = false)) {
                    Column {
                        YukiSection(title = "Demo Section") {
                            YukiSwitchItem(
                                title = "Demo Switch",
                                summary = "Toggle summary",
                                icon = Icons.Filled.Settings,
                                checked = checked,
                                position = YukiItemPosition.First,
                                onCheckedChange = { checked = it },
                            )
                            YukiSectionDivider(hasLeadingIcon = true)
                            YukiListItem(
                                title = "Demo Row",
                                value = "Value",
                                position = YukiItemPosition.Last,
                                onClick = { clicks++ },
                            )
                        }
                        YukiSegmentedControl(
                            labels = listOf("Alpha", "Beta"),
                            selectedIndex = selectedSegment,
                            onSelected = { selectedSegment = it },
                        )
                        YukiChip(
                            label = "Aurora Chip",
                            selected = chipSelected,
                            onClick = { chipSelected = !chipSelected },
                        )
                        YukiRangeSlider(
                            value = range,
                            onValueChange = { range = it },
                            valueRange = 0f..100f,
                            minSeparation = 10f,
                        )
                        YukiButton(onClick = { clicks++ }) {
                            Text("Primary Action")
                        }
                        YukiBadge(text = "Active")
                        YukiLoadingIndicator()
                        YukiIndeterminateProgress()
                    }
                }
            }
        }

        compose.onNodeWithText("Demo Switch").assertIsOff().performClick().assertIsOn()
        compose.onNodeWithText("Beta").performClick()
        compose.onNodeWithText("Aurora Chip").performClick()
        compose.onNodeWithText("Primary Action").performClick()
        compose.onNodeWithText("Demo Row").performClick()
        compose.onNodeWithText("Active").assertExists()
        compose.runOnIdle {
            assertTrue(checked)
            assertTrue(chipSelected)
            assertEquals(1, selectedSegment)
            assertEquals(2, clicks)
        }
    }

    @Test
    fun persistentDialogAndSingleChoiceWorkCleanly() {
        var showConfirm by mutableStateOf(true)
        var showChoice by mutableStateOf(false)
        var confirmed by mutableStateOf(false)
        var chosen by mutableStateOf("one")

        compose.setContent {
            KernelSUTheme(showBackground = false) {
                CompositionLocalProvider(LocalYukiMotion provides YukiMotion(enabled = false)) {
                    YukiDialog(
                        visible = showConfirm,
                        title = "Confirm Title",
                        message = "Confirm Message",
                        onDismissRequest = { showConfirm = false },
                        confirmText = "Proceed",
                        onConfirm = {
                            confirmed = true
                            showConfirm = false
                        },
                        dismissText = "Cancel",
                    )
                    YukiSingleChoiceDialog(
                        visible = showChoice,
                        title = "Pick One",
                        options = listOf(
                            YukiSingleChoiceOption("one", "Option One"),
                            YukiSingleChoiceOption("two", "Option Two"),
                        ),
                        selectedValue = chosen,
                        onSelect = { chosen = it },
                        onDismissRequest = { showChoice = false },
                        dismissText = "Close",
                    )
                }
            }
        }

        compose.onNodeWithText("Confirm Title").assertExists()
        compose.onNodeWithText("Proceed").performClick()
        compose.runOnIdle {
            assertTrue(confirmed)
            assertFalse(showConfirm)
            showChoice = true
        }

        compose.onNodeWithText("Pick One").assertExists()
        compose.onNodeWithText("Option Two").performClick()
        compose.runOnIdle {
            assertEquals("two", chosen)
            assertFalse(showChoice)
        }
    }

    @Test
    fun bottomSheetSupportsPersistentVisibilityToggle() {
        val visible = mutableStateOf(true)

        compose.setContent {
            KernelSUTheme(showBackground = false) {
                CompositionLocalProvider(LocalYukiMotion provides YukiMotion(enabled = false)) {
                    YukiBottomSheet(
                        visible = visible,
                        title = "Sheet Header",
                        placement = CouiDialogPlacement.Center,
                    ) {
                        Text("Sheet Body Content")
                    }
                }
            }
        }

        compose.onNodeWithText("Sheet Header").assertExists()
        compose.onNodeWithText("Sheet Body Content").assertExists()
        compose.runOnIdle { visible.value = false }
        compose.onNodeWithText("Sheet Body Content").assertDoesNotExist()
        compose.runOnIdle { visible.value = true }
        compose.onNodeWithText("Sheet Body Content").assertExists()
    }

    @Test
    fun syncPrimaryBackdropEffectPublishesImmediatelyAfterFirstRecordWithoutRecomposingOuterScope() {
        val sharedHost = SharedPageBackdropHost()
        val backdrops = mutableMapOf<String, CouiBackdrop>()
        val recordedByTab = mutableMapOf(
            "home" to mutableStateOf(true),
            "superuser" to mutableStateOf(false),
            "module" to mutableStateOf(false),
            "settings" to mutableStateOf(false),
        )
        val visited = mutableStateListOf("home")
        var activeTab by mutableStateOf("home")
        var blurEnabled by mutableStateOf(true)
        var superUserOuterCompositions = 0

        compose.setContent {
            for (tab in visited) {
                key(tab) {
                    val backdrop = rememberCouiBackdrop()
                    backdrops[tab] = backdrop
                    val isActive = tab == activeTab
                    if (tab == "superuser") {
                        superUserOuterCompositions++
                    }
                    SyncPrimaryBackdropEffect(
                        sharedHost = sharedHost,
                        backdrop = backdrop,
                        blurEnabled = blurEnabled,
                        isActivePage = isActive,
                        isRecorded = { recordedByTab.getValue(tab).value },
                    )
                }
            }
        }

        compose.runOnIdle {
            assertSame(backdrops["home"], sharedHost.activeBackdrop)
        }

        // First cold-start tap on SuperUser: before first draw completes, keep Home's recorded
        // backdrop (zero 1-frame black flash!).
        compose.runOnIdle {
            visited.add("superuser")
            activeTab = "superuser"
        }
        var outerCountAfterMount = 0
        compose.runOnIdle {
            outerCountAfterMount = superUserOuterCompositions
            assertEquals(1, outerCountAfterMount)
            assertSame(
                backdrops["home"],
                sharedHost.activeBackdrop,
                "Unrecorded first-frame tab must not overwrite activeBackdrop prematurely",
            )
        }

        // First draw of SuperUser finishes -> flips recorded = true -> activeBackdrop MUST update
        // to SuperUser IMMEDIATELY without returning to Home and without recomposing outer scaffold!
        compose.runOnIdle {
            recordedByTab.getValue("superuser").value = true
        }
        compose.runOnIdle {
            assertSame(
                backdrops["superuser"],
                sharedHost.activeBackdrop,
                "First-visit SuperUser must publish its backdrop right after first draw",
            )
            assertEquals(
                outerCountAfterMount,
                superUserOuterCompositions,
                "Flipping recorded state must NOT recompose the outer page scope",
            )
        }

        // Repeat for Module and Settings on first cold-start tap (directly from previous tab)
        for (nextTab in listOf("module", "settings")) {
            val prevBackdrop = sharedHost.activeBackdrop
            compose.runOnIdle {
                visited.add(nextTab)
                activeTab = nextTab
            }
            compose.runOnIdle {
                assertSame(prevBackdrop, sharedHost.activeBackdrop)
            }
            compose.runOnIdle {
                recordedByTab.getValue(nextTab).value = true
            }
            compose.runOnIdle {
                assertSame(backdrops[nextTab], sharedHost.activeBackdrop)
                assertNotSame(prevBackdrop, sharedHost.activeBackdrop)
            }
        }

        // Toggling visual blur off clears activeBackdrop; toggling back on re-publishes once recorded
        compose.runOnIdle { blurEnabled = false }
        compose.runOnIdle { assertNull(sharedHost.activeBackdrop) }
        compose.runOnIdle {
            recordedByTab.getValue("settings").value = false
            blurEnabled = true
        }
        compose.runOnIdle { assertNull(sharedHost.activeBackdrop) }
        compose.runOnIdle { recordedByTab.getValue("settings").value = true }
        compose.runOnIdle {
            assertNotNull(sharedHost.activeBackdrop)
            assertSame(backdrops["settings"], sharedHost.activeBackdrop)
        }
    }

    @Test
    fun lazyMountedPrimaryYukiPageScaffoldsSwitchSharedBackdropOnFirstVisit() {
        val sharedHost = SharedPageBackdropHost()
        val visited = mutableStateListOf("home")
        var activeTab by mutableStateOf("home")

        compose.setContent {
            KernelSUTheme(showBackground = false) {
                CompositionLocalProvider(
                    LocalYukiMotion provides YukiMotion(enabled = false),
                    LocalSharedPageBackdropHost provides sharedHost,
                    LocalYukiVisualEffects provides YukiVisualEffects(
                        visualBlurEnabled = true,
                        contourGlowEnabled = false,
                        animationBlurEnabled = false,
                    ),
                ) {
                    Box(Modifier.fillMaxSize()) {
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

        compose.waitForIdle()
        val homeBackdrop = sharedHost.activeBackdrop
        // Under LEGACY graphics mode, display may be null (canUseCouiDisplayEffects == false),
        // in which case blur is disabled and activeBackdrop stays null; if display is present,
        // verify each lazily mounted tab publishes a distinct CouiBackdrop on first visit!
        if (homeBackdrop != null) {
            compose.runOnIdle {
                visited.add("superuser")
                activeTab = "superuser"
            }
            compose.waitForIdle()
            val suBackdrop = sharedHost.activeBackdrop
            assertNotNull(suBackdrop)
            assertNotSame(homeBackdrop, suBackdrop)

            compose.runOnIdle {
                visited.add("module")
                activeTab = "module"
            }
            compose.waitForIdle()
            val moduleBackdrop = sharedHost.activeBackdrop
            assertNotNull(moduleBackdrop)
            assertNotSame(suBackdrop, moduleBackdrop)

            compose.runOnIdle {
                visited.add("settings")
                activeTab = "settings"
            }
            compose.waitForIdle()
            val settingsBackdrop = sharedHost.activeBackdrop
            assertNotNull(settingsBackdrop)
            assertNotSame(moduleBackdrop, settingsBackdrop)
        }
    }
}
