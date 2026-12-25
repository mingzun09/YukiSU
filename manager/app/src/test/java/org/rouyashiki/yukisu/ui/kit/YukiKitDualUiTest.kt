package org.rouyashiki.yukisu.ui.kit

import android.app.Application
import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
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
import org.rouyashiki.yukisu.ui.theme.ThemeConfig
import org.rouyashiki.yukisu.ui.theme.ThemeManager
import kotlin.test.assertEquals
import kotlin.test.assertFalse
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
        compose.onNodeWithText("Primary Action").performClick()
        compose.onNodeWithText("Demo Row").performClick()
        compose.onNodeWithText("Active").assertExists()
        compose.runOnIdle {
            assertTrue(checked)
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
}
