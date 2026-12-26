package org.rouyashiki.yukisu.ui.kit

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BlurMaskFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.SweepGradient
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.itos.coui.theme.CouiTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.rouyashiki.yukisu.ui.motion.LocalYukiMotion
import org.rouyashiki.yukisu.ui.theme.HaloPalette
import org.rouyashiki.yukisu.ui.theme.ThemeConfig
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Extracts up to 3 visually distinct vibrant accent colors from an ARGB pixel buffer
 * (used when the user sets a custom background image). Returns an empty list if the image
 * has no usable chromatic pixels so callers fall back cleanly to system Monet dynamic colors.
 */
internal fun extractVibrantColorsFromPixels(pixels: IntArray): List<Color> {
    if (pixels.isEmpty()) return emptyList()
    val bucketCount = 12
    val weightSum = FloatArray(bucketCount)
    val rSum = FloatArray(bucketCount)
    val gSum = FloatArray(bucketCount)
    val bSum = FloatArray(bucketCount)
    val hsv = FloatArray(3)

    for (argb in pixels) {
        val alpha = (argb ushr 24) and 0xFF
        if (alpha < 128) continue
        android.graphics.Color.colorToHSV(argb, hsv)
        val s = hsv[1]
        val v = hsv[2]
        if (s < 0.22f || v < 0.18f || (v > 0.97f && s < 0.30f)) continue
        val bucket = (((hsv[0] % 360f) + 360f) % 360f / 30f).toInt().coerceIn(0, bucketCount - 1)
        val weight = s * s * (0.4f + 0.6f * v)
        weightSum[bucket] += weight
        rSum[bucket] += ((argb ushr 16) and 0xFF) * weight
        gSum[bucket] += ((argb ushr 8) and 0xFF) * weight
        bSum[bucket] += (argb and 0xFF) * weight
    }

    val ranked = (0 until bucketCount)
        .filter { weightSum[it] > 0.5f }
        .sortedByDescending { weightSum[it] }

    if (ranked.isEmpty()) return emptyList()

    val chosenBuckets = mutableListOf<Int>()
    for (bucket in ranked) {
        val isDistinct = chosenBuckets.all { prev ->
            val diff = abs(prev - bucket)
            minOf(diff, bucketCount - diff) >= 2
        }
        if (isDistinct) {
            chosenBuckets += bucket
            if (chosenBuckets.size == 3) break
        }
    }
    if (chosenBuckets.isEmpty()) chosenBuckets += ranked.first()

    return chosenBuckets.map { b ->
        val w = weightSum[b]
        val r = (rSum[b] / w).roundToInt().coerceIn(0, 255)
        val g = (gSum[b] / w).roundToInt().coerceIn(0, 255)
        val bl = (bSum[b] / w).roundToInt().coerceIn(0, 255)
        Color(android.graphics.Color.rgb(r, g, bl))
    }
}

private fun boostHaloVibrancy(color: Color, dark: Boolean): Color {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(color.toArgb(), hsv)
    hsv[1] = hsv[1].coerceIn(if (dark) 0.56f else 0.62f, 0.96f)
    hsv[2] = hsv[2].coerceIn(if (dark) 0.84f else 0.72f, 1.0f)
    return Color(android.graphics.Color.HSVToColor(hsv))
}

private fun shiftHaloHue(color: Color, deltaDeg: Float): Color {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(color.toArgb(), hsv)
    hsv[0] = ((hsv[0] + deltaDeg) % 360f + 360f) % 360f
    return Color(android.graphics.Color.HSVToColor(hsv))
}

/**
 * Expands 1..3 dynamic seed colors into a luminous 5-stop gradient suitable for the flowing halo.
 */
internal fun buildDynamicHaloStops(seeds: List<Color>, dark: Boolean): List<Color> {
    if (seeds.isEmpty()) {
        return listOf(
            Color(0xFF4285F4),
            Color(0xFF38BDF8),
            Color(0xFF00E5FF),
            Color(0xFF2CE5A7),
            Color(0xFF6366F1),
        )
    }
    return when (seeds.size) {
        1 -> {
            val base = boostHaloVibrancy(seeds[0], dark)
            val left = shiftHaloHue(base, -38f)
            val right = shiftHaloHue(base, 38f)
            val peak = lerp(base, Color.White, if (dark) 0.30f else 0.22f)
            listOf(left, base, peak, right, base)
        }
        2 -> {
            val c0 = boostHaloVibrancy(seeds[0], dark)
            val c1 = boostHaloVibrancy(seeds[1], dark)
            val mid = lerp(c0, c1, 0.5f)
            val peak = lerp(c1, Color.White, if (dark) 0.26f else 0.18f)
            listOf(c0, mid, peak, c1, lerp(c0, c1, 0.72f))
        }
        else -> {
            val c0 = boostHaloVibrancy(seeds[0], dark)
            val c1 = boostHaloVibrancy(seeds[1], dark)
            val c2 = boostHaloVibrancy(seeds[2], dark)
            val peak = lerp(c1, Color.White, if (dark) 0.24f else 0.16f)
            listOf(c0, c1, peak, c2, lerp(c0, c2, 0.5f))
        }
    }
}

/**
 * Reads Android 12+ (API 31+) system wallpaper dynamic accent colors (Monet / ColorOS wallpaper palette).
 */
internal fun readSystemDynamicSeedColors(context: Context): List<Color> = runCatching {
    val a1 = Color(ContextCompat.getColor(context, android.R.color.system_accent1_400))
    val a2 = Color(ContextCompat.getColor(context, android.R.color.system_accent2_400))
    val a3 = Color(ContextCompat.getColor(context, android.R.color.system_accent3_400))
    // Put accent3 (complementary highlight) in the center for richer gradient contrast
    listOf(a1, a3, a2)
}.getOrDefault(emptyList())

private fun extractBackgroundSeedColors(context: Context, uri: Uri): List<Color> = runCatching {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    context.contentResolver.openInputStream(uri)?.use { stream ->
        BitmapFactory.decodeStream(stream, null, bounds)
    }
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching emptyList()

    var sampleSize = 1
    while (bounds.outWidth / sampleSize > 96 || bounds.outHeight / sampleSize > 96) {
        sampleSize *= 2
    }
    val decodeOpts = BitmapFactory.Options().apply {
        inSampleSize = sampleSize
        inPreferredConfig = Bitmap.Config.ARGB_8888
    }
    val bitmap = context.contentResolver.openInputStream(uri)?.use { stream ->
        BitmapFactory.decodeStream(stream, null, decodeOpts)
    } ?: return@runCatching emptyList()

    try {
        val pixels = IntArray(bitmap.width * bitmap.height)
        bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
        extractVibrantColorsFromPixels(pixels)
    } finally {
        bitmap.recycle()
    }
}.getOrDefault(emptyList())

@Composable
internal fun rememberDynamicHaloColors(
    themeAccent: Color,
    statusAccent: Color,
    secondaryStatusAccent: Color,
): List<Color> {
    val context = LocalContext.current
    val dark = CouiTheme.isDark
    val configuration = LocalConfiguration.current
    val customBgUri = ThemeConfig.customBackgroundUri

    val bgSeedColors by produceState<List<Color>>(initialValue = emptyList(), key1 = customBgUri) {
        value = if (customBgUri != null) {
            withContext(Dispatchers.IO) { extractBackgroundSeedColors(context, customBgUri) }
        } else {
            emptyList()
        }
    }

    val systemSeedColors = remember(context, configuration, dark) {
        readSystemDynamicSeedColors(context)
    }

    return remember(bgSeedColors, systemSeedColors, themeAccent, statusAccent, secondaryStatusAccent, dark) {
        val seeds = when {
            bgSeedColors.isNotEmpty() -> bgSeedColors
            systemSeedColors.isNotEmpty() -> systemSeedColors
            else -> listOf(themeAccent, statusAccent, secondaryStatusAccent)
        }
        buildDynamicHaloStops(seeds, dark = dark)
    }
}

/**
 * Resolves the 5-stop luminous colors for a [HaloPalette].
 */
internal fun resolveHaloColors(
    palette: HaloPalette,
    themeAccent: Color,
    statusAccent: Color,
    secondaryStatusAccent: Color,
    dynamicColors: List<Color> = emptyList(),
): List<Color> = when (palette) {
    HaloPalette.Dynamic -> {
        if (dynamicColors.size >= 5) {
            dynamicColors.take(5)
        } else {
            buildDynamicHaloStops(
                seeds = dynamicColors.ifEmpty { listOf(themeAccent, statusAccent, secondaryStatusAccent) },
                dark = true,
            )
        }
    }
    HaloPalette.Gemini -> listOf(
        Color(0xFF4285F4),
        Color(0xFF9B72CB),
        Color(0xFFD96570),
        Color(0xFFF4B400),
        Color(0xFF34A853),
    )
    HaloPalette.Aurora -> listOf(
        Color(0xFF8B5CF6),
        Color(0xFF38BDF8),
        Color(0xFF00E5FF),
        Color(0xFF2CE5A7),
        Color(0xFF6366F1),
    )
    HaloPalette.Vibrant -> listOf(
        Color(0xFFFF6B9D),
        Color(0xFFFFB84D),
        Color(0xFF34D399),
        Color(0xFF38BDF8),
        Color(0xFFA78BFA),
    )
    HaloPalette.Neon -> listOf(
        Color(0xFFFF2E93),
        Color(0xFF00F0FF),
        Color(0xFFA855F7),
        Color(0xFFFF5DA2),
        Color(0xFF38BDF8),
    )
    HaloPalette.Theme -> {
        val bright = lerp(themeAccent, Color.White, 0.42f)
        val deep = lerp(themeAccent, Color(0xFF1D4ED8), 0.25f)
        listOf(deep, themeAccent, bright, themeAccent, deep)
    }
    HaloPalette.Status -> {
        val bright = lerp(statusAccent, Color.White, 0.35f)
        val mid = lerp(statusAccent, secondaryStatusAccent, 0.5f)
        listOf(statusAccent, bright, mid, secondaryStatusAccent, statusAccent)
    }
}

/**
 * Animated sweeping flowing light halo along any rounded [shape] (including `CouiShape(24.dp, 3f)`):
 * - Smoothly integrates rotation angle via `withFrameNanos` so live speed adjustments never jump phase.
 * - Uses cached Android `Path` + `SweepGradient` + reusable `Matrix` for zero per-frame allocations.
 * - Draws a soft `BlurMaskFilter` bloom aura plus a crisp luminous rim along the exact squircle perimeter.
 */
fun Modifier.yukiFlowingHalo(
    shape: Shape,
    enabled: Boolean,
    palette: HaloPalette,
    speed: Float = 1.0f,
    thicknessScale: Float = 1.0f,
    statusAccent: Color = Color(0xFF3B82F6),
    secondaryStatusAccent: Color = Color(0xFF22C55E),
): Modifier = composed {
    if (!enabled) return@composed this

    val dark = CouiTheme.isDark
    val themeAccent = CouiTheme.colorScheme.accent
    val dynamicColors = if (palette == HaloPalette.Dynamic) {
        rememberDynamicHaloColors(
            themeAccent = themeAccent,
            statusAccent = statusAccent,
            secondaryStatusAccent = secondaryStatusAccent,
        )
    } else {
        emptyList()
    }
    val motionEnabled = LocalYukiMotion.current.enabled
    val animate = motionEnabled && canUseCouiDisplayEffects()
    val currentSpeed by rememberUpdatedState(speed.coerceIn(0.3f, 2.5f))
    var angleDeg by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(animate) {
        if (!animate) {
            angleDeg = 0f
            return@LaunchedEffect
        }
        var lastNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                if (lastNanos != 0L) {
                    val dtSeconds = ((frameNanos - lastNanos).coerceAtMost(50_000_000L)) / 1_000_000_000f
                    angleDeg = (angleDeg + dtSeconds * 96f * currentSpeed) % 360f
                }
                lastNanos = frameNanos
            }
        }
    }

    val colors = remember(palette, themeAccent, statusAccent, secondaryStatusAccent, dynamicColors) {
        resolveHaloColors(palette, themeAccent, statusAccent, secondaryStatusAccent, dynamicColors)
    }
    val clampedThickness = thicknessScale.coerceIn(0.5f, 2.0f)

    this.drawWithCache {
        val outline = shape.createOutline(size, layoutDirection, this)
        val composePath = if (outline is Outline.Generic) {
            outline.path
        } else {
            Path().apply { addOutline(outline) }
        }
        val nativePath = composePath.asAndroidPath()
        val cx = size.width * 0.5f
        val cy = size.height * 0.5f

        val coreWidthPx = (2.1f * clampedThickness).dp.toPx()
        val bloomWidthPx = (5.4f * clampedThickness).dp.toPx()
        val bloomRadiusPx = (5.0f * clampedThickness).dp.toPx().coerceAtLeast(1f)

        val transparent = android.graphics.Color.TRANSPARENT
        // Center the luminous sweeping comet arc smoothly around the perimeter (~58% lit, ~42% quiet)
        val sweepColors = intArrayOf(
            transparent,
            transparent,
            colors[0].copy(alpha = 0.72f).toArgb(),
            colors[1].toArgb(),
            colors[2].toArgb(),
            colors[3].toArgb(),
            colors[4].copy(alpha = 0.72f).toArgb(),
            transparent,
            transparent,
        )
        val sweepPositions = floatArrayOf(
            0.00f,
            0.06f,
            0.14f,
            0.22f,
            0.30f,
            0.38f,
            0.46f,
            0.54f,
            1.00f,
        )
        val shader = SweepGradient(cx, cy, sweepColors, sweepPositions)
        val shaderMatrix = Matrix()

        val bloomPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = bloomWidthPx
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            alpha = if (dark) 178 else 156
            maskFilter = BlurMaskFilter(bloomRadiusPx, BlurMaskFilter.Blur.NORMAL)
            this.shader = shader
        }
        val corePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = coreWidthPx
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            alpha = if (dark) 246 else 238
            this.shader = shader
        }

        onDrawWithContent {
            drawContent()
            // Sweep peak is at 0.30 (108°); offset by +342° (-18°) so rest position centers on the bottom edge (90°).
            shaderMatrix.setRotate((angleDeg + 342f) % 360f, cx, cy)
            shader.setLocalMatrix(shaderMatrix)
            bloomPaint.shader = shader
            corePaint.shader = shader
            drawIntoCanvas { canvas ->
                val nativeCanvas = canvas.nativeCanvas
                nativeCanvas.drawPath(nativePath, bloomPaint)
                nativeCanvas.drawPath(nativePath, corePaint)
            }
        }
    }
}

/**
 * Circular color-wheel / solid swatch preview dot matching the palette chips in VisualEffectsScreen.
 */
@Composable
fun HaloPaletteSwatch(
    palette: HaloPalette,
    themeAccent: Color,
    statusAccent: Color,
    secondaryStatusAccent: Color,
    modifier: Modifier = Modifier,
    size: Dp = 14.dp,
) {
    val dynamicColors = if (palette == HaloPalette.Dynamic) {
        rememberDynamicHaloColors(
            themeAccent = themeAccent,
            statusAccent = statusAccent,
            secondaryStatusAccent = secondaryStatusAccent,
        )
    } else {
        emptyList()
    }
    val swatchColors = remember(palette, themeAccent, statusAccent, secondaryStatusAccent, dynamicColors) {
        val base = resolveHaloColors(palette, themeAccent, statusAccent, secondaryStatusAccent, dynamicColors)
        base + base.first()
    }
    Canvas(modifier = modifier.size(size)) {
        if (palette == HaloPalette.Theme) {
            drawCircle(color = themeAccent)
        } else {
            drawCircle(brush = Brush.sweepGradient(swatchColors))
        }
    }
}
