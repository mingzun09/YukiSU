package org.rouyashiki.yukisu.ui.kit

import android.app.Application
import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.test.core.app.ApplicationProvider
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.rouyashiki.yukisu.ui.theme.HaloPalette
import org.rouyashiki.yukisu.ui.theme.ThemeConfig
import org.rouyashiki.yukisu.ui.theme.ThemeManager
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class YukiFlowingHaloTest {

    @After
    fun resetThemeConfig() {
        ThemeConfig.cardHaloEnabled = true
        ThemeConfig.cardHaloPalette = HaloPalette.Aurora
        ThemeConfig.cardHaloSpeed = 1.0f
        ThemeConfig.cardHaloThickness = 1.0f
    }

    @Test
    fun haloPaletteFromKeyMapsAllPalettesAndDefaultsToAurora() {
        HaloPalette.entries.forEach { palette ->
            assertEquals(palette, HaloPalette.fromKey(palette.key))
        }
        assertEquals(HaloPalette.Aurora, HaloPalette.fromKey(null))
        assertEquals(HaloPalette.Aurora, HaloPalette.fromKey("unknown_key"))
    }

    @Test
    fun resolveHaloColorsProducesFiveOpaqueStopsPerPalette() {
        val themeAccent = Color(0xFF2563EB)
        val statusAccent = Color(0xFFF59E0B)
        val secondaryStatus = Color(0xFF10B981)

        HaloPalette.entries.forEach { palette ->
            val colors = resolveHaloColors(
                palette = palette,
                themeAccent = themeAccent,
                statusAccent = statusAccent,
                secondaryStatusAccent = secondaryStatus,
            )
            assertEquals(5, colors.size, "Palette $palette must return 5 stops")
            assertTrue(colors.all { it.alpha == 1f }, "Palette $palette stops should be opaque")
        }

        val themeStops = resolveHaloColors(HaloPalette.Theme, themeAccent, statusAccent, secondaryStatus)
        assertTrue(themeStops.contains(themeAccent))

        val statusStops = resolveHaloColors(HaloPalette.Status, themeAccent, statusAccent, secondaryStatus)
        assertTrue(statusStops.contains(statusAccent))
        assertTrue(statusStops.contains(secondaryStatus))
    }

    @Test
    fun themeManagerPersistsAndClampsHaloPreferences() {
        val context: Context = ApplicationProvider.getApplicationContext()

        ThemeManager.saveCardHaloEnabled(context, false)
        ThemeManager.saveCardHaloPalette(context, HaloPalette.Neon)
        ThemeManager.saveCardHaloSpeed(context, 9.9f)
        ThemeManager.saveCardHaloThickness(context, 0.1f)

        assertFalse(ThemeConfig.cardHaloEnabled)
        assertEquals(HaloPalette.Neon, ThemeConfig.cardHaloPalette)
        assertEquals(2.5f, ThemeConfig.cardHaloSpeed)
        assertEquals(0.5f, ThemeConfig.cardHaloThickness)

        // Mutate in-memory state and reload from SharedPreferences to verify persistence
        ThemeConfig.cardHaloEnabled = true
        ThemeConfig.cardHaloPalette = HaloPalette.Gemini
        ThemeConfig.cardHaloSpeed = 1.0f
        ThemeConfig.cardHaloThickness = 1.0f

        ThemeManager.loadVisualEffects(context)

        assertFalse(ThemeConfig.cardHaloEnabled)
        assertEquals(HaloPalette.Neon, ThemeConfig.cardHaloPalette)
        assertEquals(2.5f, ThemeConfig.cardHaloSpeed)
        assertEquals(0.5f, ThemeConfig.cardHaloThickness)
    }
}
