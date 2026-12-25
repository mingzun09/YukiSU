package org.rouyashiki.yukisu.ui.theme

import android.app.Application
import android.content.Context
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Update
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.core.content.edit
import com.itos.coui.theme.CouiPresets
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.rouyashiki.yukisu.ui.screen.SwitchItem
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34, 36], application = Application::class)
@GraphicsMode(GraphicsMode.Mode.LEGACY)
class ExpressiveThemeUpgradeTest {
    @get:Rule
    val compose = createComposeRule()

    private val context: Context get() = RuntimeEnvironment.getApplication()

    @Before
    fun prepare() {
        ThemeConfig.reset()
        context.getSharedPreferences("theme_prefs", Context.MODE_PRIVATE).edit { clear() }
        context.getSharedPreferences("settings", Context.MODE_PRIVATE).edit { clear() }
    }

    @After
    fun reset() {
        ThemeConfig.reset()
    }

    @Test
    fun freshInstallationUsesPureCouiLightThemeWithoutDynamicColor() {
        checkInstallation(firstRun = true, dark = false)
    }

    @Test
    fun darkModeUsesPureCouiDarkPaletteAndRetainsAccentOverride() {
        checkInstallation(firstRun = false, dark = true)
    }

    @Test
    fun visualEffectsPreferencesPersistAndLiveUpdateCompositionLocal() {
        var observed: YukiVisualEffects? = null
        compose.setContent {
            KernelSUTheme(showBackground = false) {
                val effects = LocalYukiVisualEffects.current
                SideEffect { observed = effects }
            }
        }
        compose.runOnIdle {
            assertEquals(YukiVisualEffects(true, true, true), observed)
        }

        compose.runOnIdle {
            ThemeManager.saveVisualBlurEnabled(context, false)
            ThemeManager.saveContourGlowEnabled(context, false)
            ThemeManager.saveAnimationBlurEnabled(context, false)
        }
        compose.runOnIdle {
            assertEquals(YukiVisualEffects(false, false, false), observed)
        }

        ThemeConfig.reset()
        ThemeManager.loadVisualEffects(context)
        assertFalse(ThemeConfig.visualBlurEnabled)
        assertFalse(ThemeConfig.contourGlowEnabled)
        assertFalse(ThemeConfig.animationBlurEnabled)
    }

    private fun checkInstallation(
        firstRun: Boolean,
        dark: Boolean,
    ) {
        context.getSharedPreferences("settings", Context.MODE_PRIVATE).edit {
            putBoolean("is_first_run", firstRun)
        }
        context.getSharedPreferences("theme_prefs", Context.MODE_PRIVATE).edit {
            putString("theme_mode", if (dark) "dark" else "light")
            putString("theme_colors", "default")
        }
        ThemeManager.loadColorSettings(context)

        val checked = mutableStateOf(false)
        var changes = 0
        var themeObserved = false
        val expectedPreset = if (dark) CouiPresets.Dark else CouiPresets.Light
        compose.setContent {
            KernelSUTheme(showBackground = false) {
                val typography = MaterialTheme.typography
                val shapes = MaterialTheme.shapes
                val colorScheme = MaterialTheme.colorScheme
                SideEffect {
                    assertEquals(ExpressiveTypography, typography)
                    assertEquals(ExpressiveShapes, shapes)
                    assertEquals(expectedPreset.accent, colorScheme.primary)
                    assertEquals(expectedPreset.background, colorScheme.background)
                    assertEquals(expectedPreset.card, colorScheme.surfaceContainer)
                    themeObserved = true
                }
                SwitchItem(
                    icon = Icons.Filled.Update,
                    title = "Check updates",
                    checked = checked.value,
                    onCheckedChange = {
                        checked.value = it
                        changes++
                    },
                )
            }
        }
        compose.onNodeWithText("Check updates").assertIsOff().performClick().assertIsOn()
        compose.onNodeWithText("Check updates").performClick().assertIsOff()
        compose.runOnIdle {
            assertTrue(themeObserved)
            assertEquals(2, changes)
            assertEquals(dark, ThemeConfig.forceDarkMode)
        }
    }
}
