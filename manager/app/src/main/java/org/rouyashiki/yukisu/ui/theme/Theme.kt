package org.rouyashiki.yukisu.ui.theme

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.paint
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.core.content.edit
import androidx.core.net.toUri
import coil.compose.AsyncImagePainter
import coil.compose.rememberAsyncImagePainter
import com.itos.coui.effect.LocalCouiContourGlowEnabled
import com.itos.coui.theme.CouiColor
import com.itos.coui.theme.CouiColorScheme
import com.itos.coui.theme.CouiPresets
import com.itos.coui.theme.CouiTheme
import com.itos.coui.theme.LocalCouiDarkTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.rouyashiki.yukisu.ui.component.clickHapticFeedback
import org.rouyashiki.yukisu.ui.motion.LocalYukiMotion
import org.rouyashiki.yukisu.ui.motion.rememberYukiMotion
import java.io.File
import java.io.IOException

private const val VISUAL_BLUR_KEY = "coui_visual_blur"
private const val CONTOUR_GLOW_KEY = "coui_contour_glow"
private const val ANIMATION_BLUR_KEY = "coui_animation_blur"
private const val CARD_HALO_ENABLED_KEY = "coui_card_halo_enabled"
private const val CARD_HALO_PALETTE_KEY = "coui_card_halo_palette"
private const val CARD_HALO_SPEED_KEY = "coui_card_halo_speed"
private const val CARD_HALO_THICKNESS_KEY = "coui_card_halo_thickness"

internal data class CustomBackground(val uri: Uri)

@Stable
object ThemeConfig {
    internal var customBackground by mutableStateOf<CustomBackground?>(null)
    val customBackgroundUri: Uri? get() = customBackground?.uri
    var forceDarkMode by mutableStateOf<Boolean?>(null)
    var currentTheme by mutableStateOf<ThemeColors>(ThemeColors.Default)

    // ColorOS 17 Visual Effects (质感视效)
    var visualBlurEnabled by mutableStateOf(true)
    var contourGlowEnabled by mutableStateOf(true)
    var animationBlurEnabled by mutableStateOf(true)
    var cardHaloEnabled by mutableStateOf(false)
    var cardHaloPalette by mutableStateOf(HaloPalette.Aurora)
    var cardHaloSpeed by mutableFloatStateOf(1.0f)
    var cardHaloThickness by mutableFloatStateOf(1.0f)

    // 背景状态
    var isTransPrideUnlocked by mutableStateOf(false)
    var backgroundImageLoaded by mutableStateOf(false)
    var isThemeChanging by mutableStateOf(false)
    var preventBackgroundRefresh by mutableStateOf(false)

    private var lastDarkModeState: Boolean? = null

    fun detectThemeChange(currentDarkMode: Boolean): Boolean {
        val hasChanged = lastDarkModeState != null && lastDarkModeState != currentDarkMode
        lastDarkModeState = currentDarkMode
        return hasChanged
    }

    fun resetBackgroundState() {
        if (!preventBackgroundRefresh) {
            backgroundImageLoaded = false
        }
        isThemeChanging = true
    }

    fun updateTheme(
        theme: ThemeColors? = null,
        darkMode: Boolean? = null,
    ) {
        theme?.let { currentTheme = it }
        darkMode?.let { forceDarkMode = it }
    }

    fun reset() {
        customBackground = null
        forceDarkMode = null
        currentTheme = ThemeColors.Default
        visualBlurEnabled = true
        contourGlowEnabled = true
        animationBlurEnabled = true
        cardHaloEnabled = false
        cardHaloPalette = HaloPalette.Aurora
        cardHaloSpeed = 1.0f
        cardHaloThickness = 1.0f
        backgroundImageLoaded = false
        isThemeChanging = false
        preventBackgroundRefresh = false
        lastDarkModeState = null
    }
}

object ThemeManager {
    private const val PREFS_NAME = "theme_prefs"

    fun loadColorSettings(context: Context) {
        loadVisualEffects(context)
        loadThemeMode(context)
        loadThemeColors(context)
        if (!ThemeConfig.backgroundImageLoaded &&
            (!ThemeConfig.preventBackgroundRefresh || ThemeConfig.customBackground == null)
        ) {
            BackgroundManager.loadCustomBackground(context)
        }
    }

    fun loadVisualEffects(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        ThemeConfig.visualBlurEnabled = prefs.getBoolean(VISUAL_BLUR_KEY, true)
        ThemeConfig.contourGlowEnabled = prefs.getBoolean(CONTOUR_GLOW_KEY, true)
        ThemeConfig.animationBlurEnabled = prefs.getBoolean(ANIMATION_BLUR_KEY, true)
        ThemeConfig.cardHaloEnabled = prefs.getBoolean(CARD_HALO_ENABLED_KEY, false)
        ThemeConfig.cardHaloPalette = HaloPalette.fromKey(prefs.getString(CARD_HALO_PALETTE_KEY, null))
        ThemeConfig.cardHaloSpeed = prefs.getFloat(CARD_HALO_SPEED_KEY, 1.0f).coerceIn(0.25f, 2.0f)
        ThemeConfig.cardHaloThickness = prefs.getFloat(CARD_HALO_THICKNESS_KEY, 1.0f).coerceIn(0.25f, 2.0f)
    }

    fun saveVisualBlurEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit {
            putBoolean(VISUAL_BLUR_KEY, enabled)
        }
        ThemeConfig.visualBlurEnabled = enabled
    }

    fun saveContourGlowEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit {
            putBoolean(CONTOUR_GLOW_KEY, enabled)
        }
        ThemeConfig.contourGlowEnabled = enabled
    }

    fun saveAnimationBlurEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit {
            putBoolean(ANIMATION_BLUR_KEY, enabled)
        }
        ThemeConfig.animationBlurEnabled = enabled
    }

    fun saveCardHaloEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit {
            putBoolean(CARD_HALO_ENABLED_KEY, enabled)
        }
        ThemeConfig.cardHaloEnabled = enabled
    }

    fun saveCardHaloPalette(context: Context, palette: HaloPalette) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit {
            putString(CARD_HALO_PALETTE_KEY, palette.key)
        }
        ThemeConfig.cardHaloPalette = palette
    }

    fun saveCardHaloSpeed(context: Context, speed: Float) {
        val clamped = speed.coerceIn(0.25f, 2.0f)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit {
            putFloat(CARD_HALO_SPEED_KEY, clamped)
        }
        ThemeConfig.cardHaloSpeed = clamped
    }

    fun saveCardHaloThickness(context: Context, thickness: Float) {
        val clamped = thickness.coerceIn(0.25f, 2.0f)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit {
            putFloat(CARD_HALO_THICKNESS_KEY, clamped)
        }
        ThemeConfig.cardHaloThickness = clamped
    }

    fun saveThemeMode(context: Context, forceDark: Boolean?) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit {
            putString(
                "theme_mode",
                when (forceDark) {
                    true -> "dark"
                    false -> "light"
                    null -> "system"
                },
            )
        }
        ThemeConfig.forceDarkMode = forceDark
    }

    fun loadThemeMode(context: Context) {
        val mode = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString("theme_mode", "system")

        ThemeConfig.forceDarkMode = when (mode) {
            "dark" -> true
            "light" -> false
            else -> null
        }
    }

    fun saveThemeColors(context: Context, themeName: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit {
            putString("theme_colors", themeName)
        }
        ThemeConfig.currentTheme = ThemeColors.fromName(themeName)
    }

    fun loadThemeColors(context: Context) {
        val themeName = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString("theme_colors", "default") ?: "default"
        ThemeConfig.currentTheme = ThemeColors.fromName(themeName)
    }

    fun unlockTransPride(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit {
            putBoolean("trans_pride_unlocked", true)
        }
        ThemeConfig.isTransPrideUnlocked = true
    }

    fun loadTransPrideState(context: Context) {
        val unlocked = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean("trans_pride_unlocked", false)
        ThemeConfig.isTransPrideUnlocked = unlocked
    }
}

object BackgroundManager {
    private const val TAG = "BackgroundManager"
    private val changes = Mutex()

    suspend fun saveAndApplyCustomBackground(context: Context, uri: Uri): Boolean = changes.withLock {
        var pendingFile: File? = null
        try {
            val background = withContext(Dispatchers.IO) {
                val file = File.createTempFile("custom_background_", ".jpg", context.filesDir)
                pendingFile = file
                context.contentResolver.openInputStream(uri)?.use { input ->
                    file.outputStream().use { output -> input.copyTo(output) }
                } ?: throw IOException("No image stream")
                val savedUri = file.toURI().toASCIIString().toUri()
                CustomBackground(savedUri)
            }
            applyBackground(context, background)
            pendingFile = null
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Could not save the custom background", e)
            false
        } finally {
            pendingFile?.delete()
        }
    }

    suspend fun clearCustomBackground(context: Context) = changes.withLock {
        applyBackground(context, null)
    }

    private fun applyBackground(context: Context, background: CustomBackground?) {
        context.getSharedPreferences("theme_prefs", Context.MODE_PRIVATE).edit {
            putString("custom_background", background?.uri?.toString())
            putBoolean("prevent_background_refresh", false)
        }
        ThemeConfig.customBackground = background
        ThemeConfig.backgroundImageLoaded = false
        ThemeConfig.preventBackgroundRefresh = false
    }

    fun loadCustomBackground(context: Context) {
        val prefs = context.getSharedPreferences("theme_prefs", Context.MODE_PRIVATE)
        val uri = prefs.getString("custom_background", null)?.toUri()
        val background = uri?.takeIf {
            it.scheme != ContentResolver.SCHEME_FILE || it.path?.let { path -> File(path).isFile } == true
        }?.let {
            CustomBackground(it)
        }
        val preventRefresh = prefs.getBoolean("prevent_background_refresh", false)
        ThemeConfig.preventBackgroundRefresh = preventRefresh
        if (!preventRefresh || ThemeConfig.customBackground != background) {
            ThemeConfig.customBackground = background
            ThemeConfig.backgroundImageLoaded = false
        }
    }
}

/**
 * Pure ColorOS 17 (COUI-Kit) theme host modeled directly on COUI-Kit's official `DemoTheme`:
 * - Uses native `CouiPresets.Dark` / `CouiPresets.Light` (pure `#000000` / `#F0F1F2` surfaces,
 *   zero MD3E dynamic wallpaper colors) with optional preset accent color override.
 * - Maps `MaterialTheme.colorScheme` 1:1 from the COUI palette so all Material/WebUI bridge
 *   elements share crisp ColorOS 17 neutral surfaces and accent hues.
 * - Installs `ProvideCouiMenuBackdrop`, `LocalCouiDarkTheme`, `LocalCouiContourGlowEnabled`,
 *   and `LocalYukiVisualEffects` (视觉模糊 / 流光轮廓 / 动画模糊).
 */
@Composable
fun KernelSUTheme(
    darkTheme: Boolean = when (ThemeConfig.forceDarkMode) {
        true -> true
        false -> false
        null -> isSystemInDarkTheme()
    },
    showBackground: Boolean = true,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val systemIsDark = isSystemInDarkTheme()
    val density = LocalDensity.current
    val windowWidthDp = with(density) { LocalWindowInfo.current.containerSize.width.toDp() }
    val isLargeScreen = windowWidthDp >= 600.dp

    ThemeInitializer(context = context, systemIsDark = systemIsDark)

    val customBgEnabled = CardConfig.isCustomBackgroundEnabled
    val couiScheme = remember(darkTheme, ThemeConfig.currentTheme, customBgEnabled, CardConfig.cardAlpha) {
        buildCouiColorScheme(
            dark = darkTheme,
            accentTheme = ThemeConfig.currentTheme,
            customBgEnabled = customBgEnabled,
            cardAlpha = CardConfig.cardAlpha,
        )
    }
    val extendedColors = remember(darkTheme) { yukiExtendedColors(darkTheme) }
    val materialColorScheme = remember(darkTheme, couiScheme, extendedColors) {
        mapCouiToMaterialColorScheme(dark = darkTheme, coui = couiScheme, extended = extendedColors)
    }

    val surfaceStyle = YukiSurfaceStyle(
        isDark = darkTheme,
        isCustomBackgroundEnabled = customBgEnabled,
        cardAlpha = CardConfig.cardAlpha,
        cardDim = CardConfig.cardDim,
        isShadowEnabled = CardConfig.isShadowEnabled,
    )
    val visualEffects = YukiVisualEffects(
        visualBlurEnabled = ThemeConfig.visualBlurEnabled,
        contourGlowEnabled = ThemeConfig.contourGlowEnabled,
        animationBlurEnabled = ThemeConfig.animationBlurEnabled,
        cardHaloEnabled = ThemeConfig.cardHaloEnabled,
        cardHaloPalette = ThemeConfig.cardHaloPalette,
        cardHaloSpeed = ThemeConfig.cardHaloSpeed,
        cardHaloThickness = ThemeConfig.cardHaloThickness,
    )

    SystemBarController(darkTheme)

    val currentContent by rememberUpdatedState(content)
    val currentShowBackground by rememberUpdatedState(showBackground)
    val currentDarkTheme by rememberUpdatedState(darkTheme)
    val scopedContent = remember {
        movableContentOf {
            // Do not wrap the entire app in a redundant full-screen CouiBackdrop recording layer;
            // YukiPageScaffold shares its single active page backdrop via ProvideCouiMenuBackdrop(backdrop).
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickHapticFeedback(),
            ) {
                if (currentShowBackground) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        BackgroundLayer(currentDarkTheme)
                        Box(modifier = Modifier.fillMaxSize().zIndex(1f)) {
                            currentContent()
                        }
                    }
                } else {
                    currentContent()
                }
            }
        }
    }

    val motion = rememberYukiMotion()
    val personalization = PersonalizationManager.config
    CompositionLocalProvider(
        LocalIsLargeScreen provides isLargeScreen,
        LocalYukiSurfaceStyle provides surfaceStyle,
        LocalYukiVisualEffects provides visualEffects,
        LocalYukiPersonalization provides personalization,
        LocalYukiExtendedColors provides extendedColors,
        LocalYukiMotion provides motion,
        LocalCouiDarkTheme provides darkTheme,
        LocalCouiContourGlowEnabled provides visualEffects.contourGlowEnabled,
    ) {
        MaterialTheme(
            colorScheme = materialColorScheme,
            typography = ExpressiveTypography,
            shapes = ExpressiveShapes,
            motionScheme = motion,
        ) {
            CompositionLocalProvider(
                LocalContentColor provides materialColorScheme.onBackground,
            ) {
                CouiTheme(
                    darkTheme = darkTheme,
                    colorScheme = couiScheme,
                    materialTint = Color.Transparent,
                    content = scopedContent,
                )
            }
        }
    }
}

private fun buildCouiColorScheme(
    dark: Boolean,
    accentTheme: ThemeColors,
    customBgEnabled: Boolean,
    cardAlpha: Float,
): CouiColorScheme {
    val base = if (dark) CouiPresets.Dark else CouiPresets.Light
    val accented = if (accentTheme == ThemeColors.Default) {
        base
    } else {
        val accent = if (dark) accentTheme.primaryDark else accentTheme.primaryLight
        base.copy(
            accent = accent,
            accentOnSurface = accent,
            checkboxAccent = accent,
            menuCheckboxAccent = accent,
        )
    }
    return if (customBgEnabled) {
        accented.copy(
            card = accented.card.copy(
                alpha = (accented.card.alpha * cardAlpha).coerceIn(0.15f, 1f),
            ),
        )
    } else {
        accented
    }
}

private fun mapCouiToMaterialColorScheme(
    dark: Boolean,
    coui: CouiColorScheme,
    extended: YukiExtendedColors,
): ColorScheme {
    val inverse = if (dark) CouiPresets.Light else CouiPresets.Dark
    val errorColor = if (dark) CouiColor.Night.RED else CouiColor.Day.RED
    return (if (dark) darkColorScheme() else lightColorScheme()).copy(
        primary = coui.accent,
        onPrimary = coui.onAccent,
        primaryContainer = coui.accent.copy(alpha = if (dark) 0.22f else 0.12f),
        onPrimaryContainer = coui.accentOnSurface,
        inversePrimary = inverse.accent,
        secondary = coui.onSurfaceVariant,
        onSecondary = coui.surface,
        secondaryContainer = coui.container,
        onSecondaryContainer = coui.onSurface,
        tertiary = coui.accentOnSurface,
        onTertiary = coui.onAccent,
        tertiaryContainer = coui.container,
        onTertiaryContainer = coui.onSurface,
        error = errorColor,
        onError = Color.White,
        errorContainer = extended.dangerContainer,
        onErrorContainer = extended.onDangerContainer,
        background = coui.background,
        onBackground = coui.onSurface,
        surface = coui.surface,
        onSurface = coui.onSurface,
        surfaceVariant = coui.container,
        onSurfaceVariant = coui.onSurfaceVariant,
        surfaceTint = Color.Transparent,
        inverseSurface = inverse.surface,
        inverseOnSurface = inverse.onSurface,
        outline = coui.onSurfaceVariant,
        outlineVariant = coui.outlineVariant,
        surfaceBright = coui.container,
        surfaceDim = coui.background,
        surfaceContainer = coui.card,
        surfaceContainerLow = coui.surface,
        surfaceContainerLowest = coui.background,
        surfaceContainerHigh = coui.container,
        surfaceContainerHighest = coui.container,
    )
}

@Composable
private fun ThemeInitializer(context: Context, systemIsDark: Boolean) {
    val themeChanged = ThemeConfig.detectThemeChange(systemIsDark)

    LaunchedEffect(systemIsDark, themeChanged) {
        if (ThemeConfig.forceDarkMode == null && themeChanged) {
            Log.d("ThemeSystem", "系统主题变化: $systemIsDark")
            ThemeConfig.resetBackgroundState()

            if (!ThemeConfig.preventBackgroundRefresh) {
                BackgroundManager.loadCustomBackground(context)
            }

            CardConfig.apply {
                load(context)
                setThemeDefaults(systemIsDark)
                save(context)
            }
        }
    }

    LaunchedEffect(context) {
        CardConfig.load(context)
        ThemeManager.loadColorSettings(context)
        ThemeManager.loadTransPrideState(context)
        PersonalizationManager.load(context)
    }
}

@Composable
internal fun BackgroundLayer(darkTheme: Boolean = ThemeConfig.forceDarkMode ?: isSystemInDarkTheme()) {
    val baseBg = CouiTheme.colorSchemeFor(darkTheme).background
    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(-2f)
            .background(baseBg),
    )

    ThemeConfig.customBackgroundUri?.let { uri ->
        CustomBackgroundLayer(uri = uri, darkTheme = darkTheme)
    }
}

@Composable
private fun CustomBackgroundLayer(uri: Uri, darkTheme: Boolean) {
    val painter = rememberAsyncImagePainter(
        model = uri,
        onError = { error ->
            Log.e("ThemeSystem", "背景加载失败: ${error.result.throwable.message}")
            if (ThemeConfig.customBackgroundUri == uri) {
                ThemeConfig.customBackground = null
                ThemeConfig.backgroundImageLoaded = false
            }
        },
        onSuccess = {
            if (ThemeConfig.customBackgroundUri == uri) {
                ThemeConfig.backgroundImageLoaded = true
                ThemeConfig.isThemeChanging = false
            }
        },
    )

    val transition = updateTransition(
        targetState = ThemeConfig.backgroundImageLoaded,
        label = "backgroundTransition",
    )

    val motion = LocalYukiMotion.current
    val alpha by transition.animateFloat(
        label = "backgroundAlpha",
        transitionSpec = { motion.effects() },
    ) { loaded -> if (loaded) 1f else 0f }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(-1f)
            .alpha(alpha),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .paint(painter = painter, contentScale = ContentScale.Crop)
                .graphicsLayer {
                    this.alpha = (painter.state as? AsyncImagePainter.State.Success)?.let { 1f } ?: 0f
                },
        )
        BackgroundOverlay(darkTheme = darkTheme)
    }
}

@Composable
private fun BackgroundOverlay(darkTheme: Boolean) {
    val dimFactor = CardConfig.cardDim

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                if (darkTheme) {
                    Color.Black.copy(alpha = 0.3f + dimFactor * 0.4f)
                } else {
                    Color.White.copy(alpha = 0.05f + dimFactor * 0.3f)
                },
            ),
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        Color.Transparent,
                        if (darkTheme) {
                            Color.Black.copy(alpha = 0.2f + dimFactor * 0.2f)
                        } else {
                            Color.Black.copy(alpha = 0.05f + dimFactor * 0.1f)
                        },
                    ),
                    radius = 1000f,
                ),
            ),
    )
}

@Composable
private fun SystemBarController(darkMode: Boolean) {
    val context = LocalContext.current
    val activity = context as? ComponentActivity ?: return

    SideEffect {
        activity.enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(
                Color.Transparent.toArgb(),
                Color.Transparent.toArgb(),
            ) { darkMode },
            navigationBarStyle = if (darkMode) {
                SystemBarStyle.dark(Color.Transparent.toArgb())
            } else {
                SystemBarStyle.light(
                    Color.Transparent.toArgb(),
                    Color.Transparent.toArgb(),
                )
            },
        )
    }
}

fun Context.saveVisualBlurEnabled(enabled: Boolean) {
    ThemeManager.saveVisualBlurEnabled(this, enabled)
}

fun Context.saveContourGlowEnabled(enabled: Boolean) {
    ThemeManager.saveContourGlowEnabled(this, enabled)
}

fun Context.saveAnimationBlurEnabled(enabled: Boolean) {
    ThemeManager.saveAnimationBlurEnabled(this, enabled)
}

fun Context.saveCardHaloEnabled(enabled: Boolean) {
    ThemeManager.saveCardHaloEnabled(this, enabled)
}

fun Context.saveCardHaloPalette(palette: HaloPalette) {
    ThemeManager.saveCardHaloPalette(this, palette)
}

fun Context.saveCardHaloSpeed(speed: Float) {
    ThemeManager.saveCardHaloSpeed(this, speed)
}

fun Context.saveCardHaloThickness(thickness: Float) {
    ThemeManager.saveCardHaloThickness(this, thickness)
}

fun Context.saveThemeMode(forceDark: Boolean?) {
    ThemeManager.saveThemeMode(this, forceDark)
}

fun Context.saveThemeColors(themeName: String) {
    ThemeManager.saveThemeColors(this, themeName)
}
