package org.rouyashiki.yukisu.ui.theme

import android.app.Application
import android.content.Context
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.test.junit4.v2.createComposeRule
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
import org.rouyashiki.yukisu.ui.screen.BottomBarDestination
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertSame
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34, 36], application = Application::class)
@GraphicsMode(GraphicsMode.Mode.LEGACY)
class UiPersonalizationConfigTest {
    @get:Rule
    val compose = createComposeRule()

    private val context: Context get() = RuntimeEnvironment.getApplication()
    private val settingsPrefs get() = context.getSharedPreferences(PersonalizationManager.PREFS_NAME, Context.MODE_PRIVATE)

    @Before
    fun setUp() {
        PersonalizationManager.resetInMemory()
        ThemeConfig.reset()
        CardConfig.reset()
        settingsPrefs.edit(commit = true) { clear() }
        context.getSharedPreferences("card_settings", Context.MODE_PRIVATE).edit(commit = true) { clear() }
    }

    @After
    fun tearDown() {
        PersonalizationManager.resetInMemory()
        ThemeConfig.reset()
        CardConfig.reset()
    }

    @Test
    fun defaultValuesMatchColorOs17Baseline() {
        val loaded = PersonalizationManager.load(context)
        assertEquals(UiPersonalizationConfig(), loaded)

        assertEquals(CardCornerStyle.Standard, loaded.cardCornerStyle)
        assertEquals(24, loaded.cardCornerStyle.radiusDp)
        assertEquals(LayoutDensity.Standard, loaded.layoutDensity)
        assertFalse(loaded.showCardOutline)
        assertEquals(NavBarStyle.IconAndLabel, loaded.navBarStyle)
        assertTrue(loaded.navBarStyle.showLabels)
        assertEquals(DefaultStartTab.Home, loaded.defaultStartTab)

        assertEquals("", loaded.customHomeTitle)
        assertEquals("", loaded.customHomeSlogan)
        assertEquals(HomeCardOrder.Standard, loaded.homeCardOrder)
        assertFalse(loaded.isSimpleMode)
        assertFalse(loaded.isKernelSimpleMode)
        assertFalse(loaded.isHideVersion)
        assertFalse(loaded.isHideOtherInfo)
        assertTrue(loaded.showQuickStatsCard)
        assertFalse(loaded.isHideLinkCard)
        assertFalse(loaded.hideVisionCard)
        assertFalse(loaded.hideDonateCard)
        assertFalse(loaded.hideLkmUpdateBanner)
        assertFalse(loaded.hideKernelReleaseInfo)
        assertFalse(loaded.hideAndroidVersionInfo)
        assertFalse(loaded.hideDeviceModelInfo)
        assertFalse(loaded.hideManagerVersionInfo)
        assertFalse(loaded.hideKsudInfo)
        assertFalse(loaded.hideWorkingModeInfo)
        assertFalse(loaded.hideSelinuxInfo)
        assertFalse(loaded.isHideSeccompStatus)
        assertFalse(loaded.isHideZygiskImplement)
        assertFalse(loaded.isHideMetaModuleImplement)

        assertFalse(loaded.isHideTagRow)
        assertFalse(loaded.showMoreModuleInfo)
        assertEquals(4, loaded.moduleDescriptionMaxLines)
        assertTrue(loaded.showModuleSize)
        assertTrue(loaded.showModuleId)
        assertTrue(loaded.showModuleAuthorAndVersion)
        assertTrue(loaded.showModuleRuntimeAndMountTags)

        assertFalse(loaded.hideAppPackageName)
        assertFalse(loaded.hideSuperUserCategoryBar)
        assertFalse(loaded.hideSuperUserStatusBadges)
        assertTrue(loaded.enableSuperUserSwipeActions)
    }

    @Test
    fun allSettingsPersistAndReloadAccurately() {
        val updated = PersonalizationManager.update(context) {
            UiPersonalizationConfig(
                cardCornerStyle = CardCornerStyle.Soft,
                layoutDensity = LayoutDensity.Compact,
                showCardOutline = true,
                navBarStyle = NavBarStyle.IconOnly,
                defaultStartTab = DefaultStartTab.Module,
                customHomeTitle = "  My YukiSU  ",
                customHomeSlogan = "  Pure ColorOS 17  ",
                homeCardOrder = HomeCardOrder.StatsFirst,
                isSimpleMode = true,
                isKernelSimpleMode = true,
                isHideVersion = true,
                isHideOtherInfo = true,
                showQuickStatsCard = false,
                isHideLinkCard = true,
                hideVisionCard = true,
                hideDonateCard = true,
                hideLkmUpdateBanner = true,
                hideKernelReleaseInfo = true,
                hideAndroidVersionInfo = true,
                hideDeviceModelInfo = true,
                hideManagerVersionInfo = true,
                hideKsudInfo = true,
                hideWorkingModeInfo = true,
                hideSelinuxInfo = true,
                isHideSeccompStatus = true,
                isHideZygiskImplement = true,
                isHideMetaModuleImplement = true,
                isHideTagRow = true,
                showMoreModuleInfo = true,
                moduleDescriptionMaxLines = 6,
                showModuleSize = false,
                showModuleId = false,
                showModuleAuthorAndVersion = false,
                showModuleRuntimeAndMountTags = false,
                hideAppPackageName = true,
                hideSuperUserCategoryBar = true,
                hideSuperUserStatusBadges = true,
                enableSuperUserSwipeActions = false,
            )
        }
        assertEquals("My YukiSU", updated.customHomeTitle)
        assertEquals("Pure ColorOS 17", updated.customHomeSlogan)

        PersonalizationManager.resetInMemory()
        assertEquals(UiPersonalizationConfig(), PersonalizationManager.config)

        val reloaded = PersonalizationManager.load(context)
        assertEquals(updated, reloaded)
    }

    @Test
    fun backwardCompatibilityWithAllLegacySharedPreferenceKeys() {
        // Legacy canonical keys used in prior YukiSU releases
        settingsPrefs.edit(commit = true) {
            putBoolean("is_simple_mode", true)
            putBoolean("is_kernel_simple_mode", true)
            putBoolean("is_hide_version", true)
            putBoolean("is_hide_other_info", true)
            putBoolean("is_hide_link_card", true)
            putBoolean("is_hide_tag_row", true)
            putBoolean("show_more_module_info", true)
            putInt("module_description_max_lines", 2)
            putBoolean("is_hide_seccomp_status", true)
            putBoolean("is_hide_zygisk_Implement", true)
            putBoolean("is_hide_meta_module_Implement", true)
        }

        val loaded = PersonalizationManager.load(context)
        assertTrue(loaded.isSimpleMode)
        assertTrue(loaded.isKernelSimpleMode)
        assertTrue(loaded.isHideVersion)
        assertTrue(loaded.isHideOtherInfo)
        assertTrue(loaded.isHideLinkCard)
        assertTrue(loaded.isHideTagRow)
        assertTrue(loaded.showMoreModuleInfo)
        assertEquals(2, loaded.moduleDescriptionMaxLines)
        assertTrue(loaded.isHideSeccompStatus)
        assertTrue(loaded.isHideZygiskImplement)
        assertTrue(loaded.isHideMetaModuleImplement)

        // Legacy alternate aliases (lowercase / historical names)
        settingsPrefs.edit(commit = true) {
            clear()
            putBoolean("is_hide_ksu_version", true)
            putBoolean("is_hide_susfs_status", true)
            putBoolean("is_hide_zygisk_implement", true)
            putBoolean("is_hide_metamodule_implement", true)
            putInt("module_description_max_lines", 99) // out-of-range clamping check
        }
        val aliasLoaded = PersonalizationManager.load(context)
        assertTrue(aliasLoaded.isHideVersion)
        assertTrue(aliasLoaded.isHideSeccompStatus)
        assertTrue(aliasLoaded.isHideZygiskImplement)
        assertTrue(aliasLoaded.isHideMetaModuleImplement)
        assertEquals(UiPersonalizationConfig.MAX_MODULE_DESCRIPTION_LINES, aliasLoaded.moduleDescriptionMaxLines)

        // Legacy card_alpha fallback in "settings" when "card_settings" is absent
        settingsPrefs.edit(commit = true) {
            putBoolean("is_custom_alpha_set", true)
            putFloat("card_alpha", 0.65f)
            putBoolean("is_custom_dim_set", true)
            putFloat("card_dim", 0.35f)
        }
        CardConfig.load(context)
        assertEquals(0.65f, CardConfig.cardAlpha, 0.001f)
        assertEquals(0.35f, CardConfig.cardDim, 0.001f)
    }

    @Test
    fun reactiveComposeSnapshotUpdatesImmediatelyWithoutRestart() {
        var observed: UiPersonalizationConfig? = null
        compose.setContent {
            KernelSUTheme(showBackground = false) {
                val current = LocalYukiPersonalization.current
                SideEffect { observed = current }
            }
        }
        compose.runOnIdle {
            assertEquals(UiPersonalizationConfig(), observed)
        }

        compose.runOnIdle {
            PersonalizationManager.update(context) {
                it.copy(
                    cardCornerStyle = CardCornerStyle.Compact,
                    layoutDensity = LayoutDensity.Comfortable,
                    showCardOutline = true,
                    navBarStyle = NavBarStyle.IconOnly,
                    customHomeTitle = "Kernel Ready",
                    customHomeSlogan = "120Hz Smooth",
                    isHideTagRow = true,
                    moduleDescriptionMaxLines = 6,
                    hideAppPackageName = true,
                    enableSuperUserSwipeActions = false,
                )
            }
        }
        compose.runOnIdle {
            val latest = checkNotNull(observed)
            assertEquals(CardCornerStyle.Compact, latest.cardCornerStyle)
            assertEquals(LayoutDensity.Comfortable, latest.layoutDensity)
            assertTrue(latest.showCardOutline)
            assertEquals(NavBarStyle.IconOnly, latest.navBarStyle)
            assertEquals("Kernel Ready", latest.customHomeTitle)
            assertEquals("120Hz Smooth", latest.customHomeSlogan)
            assertTrue(latest.isHideTagRow)
            assertEquals(6, latest.moduleDescriptionMaxLines)
            assertTrue(latest.hideAppPackageName)
            assertFalse(latest.enableSuperUserSwipeActions)
        }

        compose.runOnIdle {
            PersonalizationManager.resetAll(context)
        }
        compose.runOnIdle {
            assertEquals(UiPersonalizationConfig(), observed)
        }
    }

    @Test
    fun resetAllRestoresDefaultsAndPreservesUnrelatedSettings() {
        settingsPrefs.edit(commit = true) {
            putInt("app_dpi", 420)
            putBoolean("check_update", false)
            putString("webui_engine", "wx")
            putBoolean("predictive_back", false)
        }
        PersonalizationManager.update(context) {
            it.copy(
                cardCornerStyle = CardCornerStyle.Compact,
                showCardOutline = true,
                isSimpleMode = true,
                isHideTagRow = true,
                hideAppPackageName = true,
                moduleDescriptionMaxLines = 1,
            )
        }

        val reset = PersonalizationManager.resetAll(context)
        assertEquals(UiPersonalizationConfig(), reset)
        assertEquals(UiPersonalizationConfig(), PersonalizationManager.load(context))

        // Unrelated app settings must remain intact
        assertEquals(420, settingsPrefs.getInt("app_dpi", 0))
        assertFalse(settingsPrefs.getBoolean("check_update", true))
        assertEquals("wx", settingsPrefs.getString("webui_engine", "default"))
        assertFalse(settingsPrefs.getBoolean("predictive_back", true))
    }

    @Test
    fun kernelVersionFormattingAndStartTabFallbackWorkAsExpected() {
        assertEquals(
            "v1.9.0-coui.10-g8a2f1c",
            formatKernelVersionText("v1.9.0-coui.10-g8a2f1c", simpleMode = false),
        )
        assertEquals(
            "v1.9.0",
            formatKernelVersionText("v1.9.0-coui.10-g8a2f1c", simpleMode = true),
        )
        assertEquals(
            "v1.9.0",
            formatKernelVersionText("v1.9.0", simpleMode = true),
        )

        // Root-required tabs fall back to Home when manager lacks full root features
        assertEquals(BottomBarDestination.Home, DefaultStartTab.Module.resolveDestination(isFullFeatured = false))
        assertEquals(BottomBarDestination.Home, DefaultStartTab.SuperUser.resolveDestination(isFullFeatured = false))
        assertEquals(BottomBarDestination.Home, DefaultStartTab.Plugin.resolveDestination(isFullFeatured = false))
        // Non-root Settings tab remains accessible even without root
        assertEquals(BottomBarDestination.Settings, DefaultStartTab.Settings.resolveDestination(isFullFeatured = false))
        // All tabs resolve directly when full-featured
        assertEquals(BottomBarDestination.Module, DefaultStartTab.Module.resolveDestination(isFullFeatured = true))
        assertEquals(BottomBarDestination.SuperUser, DefaultStartTab.SuperUser.resolveDestination(isFullFeatured = true))
        assertEquals(BottomBarDestination.Plugin, DefaultStartTab.Plugin.resolveDestination(isFullFeatured = true))

        // Static preset CouiShape instances are reused without allocation
        CardCornerStyle.entries.forEach { style ->
            assertSame(style.cardShape, CardCornerStyle.fromKey(style.key).cardShape)
            assertSame(style.mediumShape, CardCornerStyle.fromKey(style.key).mediumShape)
            assertSame(style.smallShape, CardCornerStyle.fromKey(style.key).smallShape)
        }
    }
}
