package org.rouyashiki.yukisu.ui.screen

import android.app.Application
import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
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
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
@GraphicsMode(GraphicsMode.Mode.LEGACY)
class InstallFlowTest {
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
    fun resolveInstallNextStepHandlesOtaAutoDetectFallbackAndEmptySupportedKmis() {
        val supported = listOf("android15-6.6", "android16-6.12", "android17-6.18-kg6")

        // Auto-detected and supported -> proceed directly.
        val direct = resolveInstallNextStep(
            detectedKmi = "android16-6.12",
            supportedKmis = supported,
            customLkm = false,
        )
        assertEquals(NextStepResolution.Proceed("android16-6.12"), direct)

        // OTA inactive slot auto-detection failed -> must prompt KMI selection dialog.
        val otaFallback = resolveInstallNextStep(
            detectedKmi = "",
            supportedKmis = supported,
            customLkm = false,
        )
        assertEquals(
            NextStepResolution.PromptSelectKmi(options = supported, detectedKmi = null),
            otaFallback,
        )

        // OTA inactive slot has unsupported KMI -> must prompt with detected KMI context.
        val unsupportedDetected = resolveInstallNextStep(
            detectedKmi = "android17-6.18-kg7",
            supportedKmis = supported,
            customLkm = false,
        )
        assertEquals(
            NextStepResolution.PromptSelectKmi(
                options = supported,
                detectedKmi = "android17-6.18-kg7",
            ),
            unsupportedDetected,
        )

        // No bundled KMIs and no custom LKM -> explicit empty result (no silent deadlock).
        val noKmis = resolveInstallNextStep(
            detectedKmi = "",
            supportedKmis = emptyList(),
            customLkm = false,
        )
        assertIs<NextStepResolution.NoSupportedKmis>(noKmis)

        // No bundled KMIs, but custom local LKM selected and current kernel KMI known -> offer fallback.
        val customLkmFallback = resolveInstallNextStep(
            detectedKmi = "",
            supportedKmis = emptyList(),
            customLkm = true,
            fallbackCurrentKmi = "android16-6.12",
        )
        assertEquals(
            NextStepResolution.PromptSelectKmi(
                options = listOf("android16-6.12"),
                detectedKmi = null,
            ),
            customLkmFallback,
        )
    }

    @Test
    fun countActiveAdvancedOptionsOnlyCountsRealModifications() {
        assertEquals(
            0,
            countActiveAdvancedOptions(
                configOnly = false,
                blockModulesEnabled = false,
                blockModules = "",
                noPreinit = false,
                noCustomRc = false,
                forcedFeatures = emptyList(),
                embedLkmInBoot = false,
                directKernelMethod = true,
                forceBackup = false,
                allowForceBackup = false,
                allowShell = false,
                enableAdb = false,
                utsBootRepatch = false,
            ),
        )

        // Enabled blockModules switch with blank list should not be counted as active.
        assertEquals(
            0,
            countActiveAdvancedOptions(
                configOnly = false,
                blockModulesEnabled = true,
                blockModules = "   ",
                noPreinit = false,
                noCustomRc = false,
                forcedFeatures = emptyList(),
                embedLkmInBoot = false,
                directKernelMethod = true,
                forceBackup = false,
                allowForceBackup = false,
                allowShell = false,
                enableAdb = false,
                utsBootRepatch = false,
            ),
        )

        assertEquals(
            4,
            countActiveAdvancedOptions(
                configOnly = false,
                blockModulesEnabled = true,
                blockModules = "oplus_secure_guard",
                noPreinit = true,
                noCustomRc = false,
                forcedFeatures = listOf("su_compat=1"),
                embedLkmInBoot = false,
                directKernelMethod = true,
                forceBackup = false,
                allowForceBackup = false,
                allowShell = true,
                enableAdb = false,
                utsBootRepatch = false,
            ),
        )
    }

    @Test
    fun persistentSelectKmiDialogOpensSelectsAndReopensWithoutDeadlocking() {
        var visible by mutableStateOf(false)
        var kmis by mutableStateOf<List<String>>(emptyList())
        var message by mutableStateOf<String?>(null)
        val selected = mutableListOf<String>()

        compose.setContent {
            KernelSUTheme(showBackground = false) {
                CompositionLocalProvider(LocalYukiMotion provides YukiMotion(enabled = false)) {
                    SelectKmiDialog(
                        visible = visible,
                        kmis = kmis,
                        message = message,
                        onSelected = { picked ->
                            visible = false
                            selected += picked
                        },
                        onDismiss = { visible = false },
                    )
                }
            }
        }

        // Simulate OTA next click: options arrive dynamically, then dialog opens.
        compose.runOnIdle {
            kmis = listOf("android15-6.6", "android16-6.12")
            message = "Could not auto-detect KMI from the inactive slot."
        }
        compose.runOnIdle {
            visible = true
        }

        compose.onNodeWithText("Could not auto-detect KMI from the inactive slot.").assertExists()
        compose.onNodeWithText("android16-6.12").assertExists()
        compose.onNodeWithText("android16-6.12").performClick()
        compose.runOnIdle {
            assertEquals(listOf("android16-6.12"), selected)
            assertFalse(visible)
        }

        // Re-opening after dismiss/selection must work cleanly (no stuck state).
        compose.runOnIdle {
            visible = true
        }
        compose.onNodeWithText("android15-6.6").assertExists()
        compose.onNodeWithText("android15-6.6").performClick()
        compose.runOnIdle {
            assertEquals(listOf("android16-6.12", "android15-6.6"), selected)
            assertFalse(visible)
        }
    }
}
