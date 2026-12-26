package org.rouyashiki.yukisu.ui.kit

import android.graphics.BlurMaskFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.SweepGradient
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.itos.coui.theme.CouiTheme
import org.rouyashiki.yukisu.ui.motion.LocalYukiMotion
import org.rouyashiki.yukisu.ui.theme.HaloPalette

/**
 * Resolves the 5-stop luminous colors for a [HaloPalette].
 */
internal fun resolveHaloColors(
    palette: HaloPalette,
    themeAccent: Color,
    statusAccent: Color,
    secondaryStatusAccent: Color,
): List<Color> = when (palette) {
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

    val colors = remember(palette, themeAccent, statusAccent, secondaryStatusAccent) {
        resolveHaloColors(palette, themeAccent, statusAccent, secondaryStatusAccent)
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
    val swatchColors = remember(palette, themeAccent, statusAccent, secondaryStatusAccent) {
        val base = resolveHaloColors(palette, themeAccent, statusAccent, secondaryStatusAccent)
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
