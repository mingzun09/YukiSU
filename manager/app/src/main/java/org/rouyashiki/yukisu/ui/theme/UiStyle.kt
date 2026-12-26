package org.rouyashiki.yukisu.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.itos.coui.theme.CouiColor

/** True when window width >= 600.dp (tablet / unfolded foldable / desktop window). */
val LocalIsLargeScreen = staticCompositionLocalOf { false }

@Immutable
data class YukiSurfaceStyle(
    val isDark: Boolean = false,
    val isCustomBackgroundEnabled: Boolean = false,
    val cardAlpha: Float = 1f,
    val cardDim: Float = 0f,
    val isShadowEnabled: Boolean = true,
)

val LocalYukiSurfaceStyle = staticCompositionLocalOf { YukiSurfaceStyle() }

/**
 * Flowing light halo color palettes for the Home status card.
 */
enum class HaloPalette(val key: String) {
    Dynamic("dynamic"),
    Gemini("gemini"),
    Aurora("aurora"),
    Vibrant("vibrant"),
    Neon("neon"),
    Theme("theme"),
    Status("status");

    companion object {
        fun fromKey(key: String?): HaloPalette =
            entries.firstOrNull { it.key == key } ?: Aurora
    }
}

/**
 * ColorOS 17 Visual Effects (质感视效):
 * - [visualBlurEnabled]: real-time frosted glass / Kawase / progressive blur on bars, dialogs, sheets, menus.
 * - [contourGlowEnabled]: edge contour lighting & inner glow (`LocalCouiContourGlowEnabled`).
 * - [animationBlurEnabled]: dynamic foreground motion blur during page transitions, predictive back, and overlays.
 * - [cardHaloEnabled] / [cardHaloPalette] / [cardHaloSpeed] / [cardHaloThickness]:
 *   customizable flowing light halo around the Home status card.
 */
@Immutable
data class YukiVisualEffects(
    val visualBlurEnabled: Boolean = true,
    val contourGlowEnabled: Boolean = true,
    val animationBlurEnabled: Boolean = true,
    val cardHaloEnabled: Boolean = false,
    val cardHaloPalette: HaloPalette = HaloPalette.Aurora,
    val cardHaloSpeed: Float = 1.0f,
    val cardHaloThickness: Float = 1.0f,
)

val LocalYukiVisualEffects = staticCompositionLocalOf { YukiVisualEffects() }

@Immutable
data class YukiExtendedColors(
    val success: Color,
    val onSuccess: Color,
    val successContainer: Color,
    val onSuccessContainer: Color,
    val warning: Color,
    val onWarning: Color,
    val warningContainer: Color,
    val onWarningContainer: Color,
    val info: Color,
    val onInfo: Color,
    val infoContainer: Color,
    val onInfoContainer: Color,
    val danger: Color,
    val onDanger: Color,
    val dangerContainer: Color,
    val onDangerContainer: Color,
    val logVerbose: Color,
    val logDebug: Color,
    val logInfo: Color,
    val logWarn: Color,
    val logError: Color,
)

internal fun yukiExtendedColors(dark: Boolean): YukiExtendedColors = if (dark) {
    YukiExtendedColors(
        success = CouiColor.Night.GREEN,
        onSuccess = Color.White,
        successContainer = Color(0xFF102A16),
        onSuccessContainer = Color(0xFF8BE89C),
        warning = CouiColor.Night.ORANGE,
        onWarning = Color.White,
        warningContainer = Color(0xFF2B1D0C),
        onWarningContainer = Color(0xFFFFC98B),
        info = CouiColor.Night.BLUE,
        onInfo = Color.White,
        infoContainer = Color(0xFF0C1E38),
        onInfoContainer = Color(0xFF9AC7FF),
        danger = CouiColor.Night.RED,
        onDanger = Color.White,
        dangerContainer = Color(0xFF2D1214),
        onDangerContainer = Color(0xFFFF9B96),
        logVerbose = Color(0xFFCE93D8),
        logDebug = Color(0xFF9E9E9E),
        logInfo = CouiColor.Night.BLUE,
        logWarn = CouiColor.Night.ORANGE,
        logError = CouiColor.Night.RED,
    )
} else {
    YukiExtendedColors(
        success = CouiColor.Day.GREEN,
        onSuccess = Color.White,
        successContainer = Color(0xFFE6F6EA),
        onSuccessContainer = Color(0xFF0A5C1F),
        warning = CouiColor.Day.ORANGE,
        onWarning = Color.White,
        warningContainer = Color(0xFFFFF1E2),
        onWarningContainer = Color(0xFF8A4300),
        info = CouiColor.Day.BLUE,
        onInfo = Color.White,
        infoContainer = Color(0xFFE6F1FF),
        onInfoContainer = Color(0xFF0048A3),
        danger = CouiColor.Day.RED,
        onDanger = Color.White,
        dangerContainer = Color(0xFFFFEAEA),
        onDangerContainer = Color(0xFFA31214),
        logVerbose = Color(0xFF9C27B0),
        logDebug = Color(0xFF616161),
        logInfo = CouiColor.Day.BLUE,
        logWarn = CouiColor.Day.ORANGE,
        logError = CouiColor.Day.RED,
    )
}

val LocalYukiExtendedColors = staticCompositionLocalOf { yukiExtendedColors(dark = false) }
