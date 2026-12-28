package org.rouyashiki.yukisu.ui.kit

import android.app.Application
import android.content.Context
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.rouyashiki.yukisu.ui.theme.CardCornerStyle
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
        ThemeConfig.reset()
    }

    @Test
    fun cardHaloIsDisabledByDefaultOnFreshPreferences() {
        val context: Context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("theme_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        ThemeConfig.cardHaloEnabled = true

        ThemeManager.loadVisualEffects(context)

        assertFalse(ThemeConfig.cardHaloEnabled)
        assertEquals(HaloPalette.Aurora, ThemeConfig.cardHaloPalette)
        assertEquals(1.0f, ThemeConfig.cardHaloSpeed)
        assertEquals(1.0f, ThemeConfig.cardHaloThickness)
    }

    @Test
    fun haloPaletteFromKeyMapsAllPalettesAndDefaultsToAurora() {
        HaloPalette.entries.forEach { palette ->
            assertEquals(palette, HaloPalette.fromKey(palette.key))
        }
        assertEquals(HaloPalette.Dynamic, HaloPalette.fromKey("dynamic"))
        assertEquals(HaloPalette.Aurora, HaloPalette.fromKey(null))
        assertEquals(HaloPalette.Aurora, HaloPalette.fromKey("unknown_key"))
    }

    @Test
    fun resolveHaloColorsMatchesAgyPowertoolsStopCounts() {
        val themeAccent = Color(0xFF2563EB)
        val statusAccent = Color(0xFFF59E0B)
        val secondaryStatus = Color(0xFF10B981)
        val dynamicStops = buildDynamicHaloStops(
            seeds = listOf(Color(0xFFEF4444), Color(0xFF06B6D4), Color(0xFFA855F7)),
            dark = true,
        )

        HaloPalette.entries.forEach { palette ->
            val colors = resolveHaloColors(
                palette = palette,
                themeAccent = themeAccent,
                statusAccent = statusAccent,
                secondaryStatusAccent = secondaryStatus,
                dynamicColors = dynamicStops,
            )
            assertTrue(colors.size in 4..8, "Palette $palette must return 4..8 stops, got ${colors.size}")
            assertTrue(colors.all { it.alpha > 0f }, "Palette $palette stops must have non-zero alpha")
        }

        assertEquals(6, resolveHaloColors(HaloPalette.Gemini, themeAccent, statusAccent, secondaryStatus).size)
        assertEquals(4, resolveHaloColors(HaloPalette.Aurora, themeAccent, statusAccent, secondaryStatus).size)
        assertEquals(5, resolveHaloColors(HaloPalette.Vibrant, themeAccent, statusAccent, secondaryStatus).size)
        assertEquals(4, resolveHaloColors(HaloPalette.Neon, themeAccent, statusAccent, secondaryStatus).size)

        val resolvedDynamic = resolveHaloColors(
            palette = HaloPalette.Dynamic,
            themeAccent = themeAccent,
            statusAccent = statusAccent,
            secondaryStatusAccent = secondaryStatus,
            dynamicColors = dynamicStops,
        )
        assertEquals(dynamicStops, resolvedDynamic)

        val themeStops = resolveHaloColors(HaloPalette.Theme, themeAccent, statusAccent, secondaryStatus)
        assertTrue(themeStops.any { it == themeAccent })

        val statusStops = resolveHaloColors(HaloPalette.Status, themeAccent, statusAccent, secondaryStatus)
        assertTrue(statusStops.any { it == statusAccent })
    }

    @Test
    fun extractVibrantColorsFromPixelsSeparatesDistinctHuesAndIgnoresGrayscale() {
        val grayOnly = IntArray(64) { android.graphics.Color.rgb(120, 120, 120) }
        assertTrue(extractVibrantColorsFromPixels(grayOnly).isEmpty())

        val mixed = IntArray(90) { index ->
            when {
                index < 30 -> android.graphics.Color.rgb(235, 64, 52)
                index < 60 -> android.graphics.Color.rgb(24, 198, 214)
                index < 80 -> android.graphics.Color.rgb(142, 68, 255)
                else -> android.graphics.Color.rgb(245, 245, 245)
            }
        }
        val extracted = extractVibrantColorsFromPixels(mixed)
        assertEquals(3, extracted.size)

        listOf(1, 2, 3).forEach { count ->
            val stops = buildDynamicHaloStops(extracted.take(count), dark = false)
            assertEquals(5, stops.size)
            assertTrue(stops.all { it.alpha == 1f })
        }
    }

    @Test
    fun themeManagerPersistsAndClampsAgyPowertoolsRanges() {
        val context: Context = ApplicationProvider.getApplicationContext()

        ThemeManager.saveCardHaloEnabled(context, true)
        ThemeManager.saveCardHaloPalette(context, HaloPalette.Dynamic)
        ThemeManager.saveCardHaloSpeed(context, 9.9f)
        ThemeManager.saveCardHaloThickness(context, 0.1f)

        assertTrue(ThemeConfig.cardHaloEnabled)
        assertEquals(HaloPalette.Dynamic, ThemeConfig.cardHaloPalette)
        assertEquals(2.0f, ThemeConfig.cardHaloSpeed)
        assertEquals(0.25f, ThemeConfig.cardHaloThickness)

        ThemeConfig.cardHaloEnabled = false
        ThemeConfig.cardHaloPalette = HaloPalette.Gemini
        ThemeConfig.cardHaloSpeed = 1.0f
        ThemeConfig.cardHaloThickness = 1.0f

        ThemeManager.loadVisualEffects(context)

        assertTrue(ThemeConfig.cardHaloEnabled)
        assertEquals(HaloPalette.Dynamic, ThemeConfig.cardHaloPalette)
        assertEquals(2.0f, ThemeConfig.cardHaloSpeed)
        assertEquals(0.25f, ThemeConfig.cardHaloThickness)
    }

    @Test
    fun resolveHaloCornerParamsTracksAllPersonalizationCouiShapesAndFallbacks() {
        val density = Density(density = 3.0f)
        val cardSize = Size(width = 1169f, height = 310f)

        // Every Personalization CardCornerStyle must sync BOTH radiusDp AND Lp cornerWeight
        for (style in CardCornerStyle.entries) {
            val params = resolveHaloCornerParams(style.cardShape, cardSize, density)
            assertEquals(
                style.cardShape.radius.value,
                params.radiusDp,
                0.001f,
                "Radius mismatch for CardCornerStyle.$style",
            )
            assertEquals(
                style.cardShape.cornerWeight,
                params.cornerWeight,
                0.001f,
                "Corner weight mismatch for CardCornerStyle.$style",
            )
        }

        // Standard Material RoundedCornerShape uses L2 circular corner weight (2.0)
        val roundedParams = resolveHaloCornerParams(RoundedCornerShape(14.dp), cardSize, density)
        assertEquals(14f, roundedParams.radiusDp, 0.001f)
        assertEquals(2.0f, roundedParams.cornerWeight, 0.001f)

        // Small card clamps radiusDp cleanly to half min dimension
        val tinyCard = Size(width = 300f, height = 60f) // 20dp tall -> max radius 10dp
        val clamped = resolveHaloCornerParams(CardCornerStyle.Soft.cardShape, tinyCard, density)
        assertEquals(10f, clamped.radiusDp, 0.001f)
        assertEquals(CardCornerStyle.Soft.cardShape.cornerWeight, clamped.cornerWeight, 0.001f)

        // Unknown non-corner shape falls back safely without NaN
        val fallback = resolveHaloCornerParams(RectangleShape, cardSize, density)
        assertEquals(24f, fallback.radiusDp, 0.001f)
        assertEquals(2.5f, fallback.cornerWeight, 0.001f)
    }
}
