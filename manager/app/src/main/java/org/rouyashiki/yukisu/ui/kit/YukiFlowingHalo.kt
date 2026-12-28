package org.rouyashiki.yukisu.ui.kit

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BlurMaskFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RuntimeShader
import android.graphics.SweepGradient
import android.net.Uri
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CornerBasedShape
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
import androidx.compose.ui.geometry.Size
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
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.itos.coui.shape.CouiShape
import com.itos.coui.theme.CouiTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.rouyashiki.yukisu.ui.motion.LocalYukiMotion
import org.rouyashiki.yukisu.ui.theme.HaloPalette
import org.rouyashiki.yukisu.ui.theme.ThemeConfig
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * 1:1 Android AGSL port of `WhiteBr1ck/agy-powertools` `ComposerWorkingBeam` (`BEAM_FRAG_SRC`):
 * - Exact arc-length perimeter parameterization (`perimeterParam` + `boundaryPoint`) so the beam
 *   orbits rounded cards at constant linear speed (`u_arc = 0.34`, 2.8s / speedScale per revolution).
 * - Three-layer optical model: razor-sharp rim (`crisp`), exponential inward glow (`halo`), and
 *   curved Gaussian blur convolution (`orbitGlowBlobs`) for authentic luminous border-beam bleed.
 */
private const val AGY_BEAM_AGSL_SRC = """
    const float PI = 3.14159265359;
    uniform float u_dpr;
    uniform float2 u_size;
    uniform float u_pad;
    uniform float u_radius;
    uniform float u_weight;
    uniform float u_phase;
    uniform float u_arc;
    uniform float u_glow;
    uniform float u_thickness;
    uniform float u_intensity;
    uniform float u_fade;
    uniform float u_dark;
    uniform int u_count;
    uniform float4 u_c0;
    uniform float4 u_c1;
    uniform float4 u_c2;
    uniform float4 u_c3;
    uniform float4 u_c4;
    uniform float4 u_c5;
    uniform float4 u_c6;
    uniform float4 u_c7;

    float safePow(float x, float p) {
        return x > 0.0 ? pow(x, p) : 0.0;
    }

    float lpNorm2(float2 v, float n) {
        if (n <= 2.001) return length(v);
        float s = safePow(v.x, n) + safePow(v.y, n);
        return s > 0.0 ? pow(s, 1.0 / n) : 0.0;
    }

    float cornerArcLen(float r, float n) {
        float t = clamp((n - 2.0) / (n + 1.0), 0.0, 1.0);
        return r * mix(PI * 0.5, 2.0, t);
    }

    float sdRoundedBox(float2 p, float2 hs, float r, float n) {
        float2 q = abs(p) - (hs - r);
        if (q.x > 0.0 && q.y > 0.0) {
            float dCorner = lpNorm2(q, n);
            if (n <= 2.001) return dCorner - r;
            float2 u = q / max(dCorner, 0.0001);
            float2 g = float2(safePow(u.x, n - 1.0), safePow(u.y, n - 1.0));
            return (dCorner - r) / max(length(g), 0.5);
        }
        return max(q.x, q.y) - r;
    }

    float perimeterParam(float2 p, float2 hs, float r, float n) {
        float2 ih = max(hs - r, float2(0.0));
        float q = cornerArcLen(r, n);
        float L = 4.0 * ih.x + 4.0 * ih.y + 4.0 * q;
        float baseBL = ih.y + q + 2.0 * ih.x;
        float baseL = baseBL + q;
        float baseTL = baseL + 2.0 * ih.y;
        float baseTR = baseTL + q + 2.0 * ih.x;
        float2 ap = abs(p);
        float s;
        if (ap.x > ih.x && ap.y > ih.y) {
            float2 v = ap - ih;
            float ang = atan(v.y, v.x);
            float u = ang / (PI * 0.5);
            if (p.x >= 0.0 && p.y >= 0.0) s = ih.y + q * u;
            else if (p.x < 0.0 && p.y >= 0.0) s = baseBL + q * (1.0 - u);
            else if (p.x < 0.0) s = baseTL + q * u;
            else s = baseTR + q * (1.0 - u);
        } else if ((hs.x - ap.x) < (hs.y - ap.y)) {
            if (p.x >= 0.0) s = p.y >= 0.0 ? p.y : L + p.y;
            else s = baseL + (ih.y - p.y);
        } else {
            if (p.y >= 0.0) s = ih.y + q + (ih.x - p.x);
            else s = baseTL + q + (p.x + ih.x);
        }
        return fract(s / max(L, 0.001));
    }

    float4 getColor(int idx) {
        if (idx <= 0) return u_c0;
        if (idx == 1) return u_c1;
        if (idx == 2) return u_c2;
        if (idx == 3) return u_c3;
        if (idx == 4) return u_c4;
        if (idx == 5) return u_c5;
        if (idx == 6) return u_c6;
        return u_c7;
    }

    float4 samplePalette(float t) {
        if (u_count <= 1) return u_c0;
        float x = clamp(t, 0.0, 1.0) * float(u_count - 1);
        int i = int(floor(x));
        if (i > u_count - 2) i = u_count - 2;
        float f = x - float(i);
        return mix(getColor(i), getColor(i + 1), f);
    }

    float2 superCornerDir(float a, float n) {
        float ca = max(cos(a), 0.0);
        float sa = max(sin(a), 0.0);
        float norm = max(lpNorm2(float2(ca, sa), n), 0.001);
        return float2(ca, sa) / norm;
    }

    float2 boundaryPoint(float s, float2 hs, float r, float n) {
        float2 ih = max(hs - r, float2(0.0));
        float q = cornerArcLen(r, n);
        float qq = max(q, 0.001);
        float L = 4.0 * ih.x + 4.0 * ih.y + 4.0 * q;
        s = s - L * floor(s / max(L, 0.001));
        float l = ih.y;
        if (s < l) return float2(hs.x, s); s -= l;
        l = q; if (s < l) {
            float2 dir = superCornerDir((s / qq) * (PI * 0.5), n);
            return float2(ih.x, ih.y) + r * dir;
        } s -= l;
        l = 2.0 * ih.x; if (s < l) return float2(ih.x - s, hs.y); s -= l;
        l = q; if (s < l) {
            float2 dir = superCornerDir((s / qq) * (PI * 0.5), n);
            return float2(-ih.x, ih.y) + r * float2(-dir.y, dir.x);
        } s -= l;
        l = 2.0 * ih.y; if (s < l) return float2(-hs.x, ih.y - s); s -= l;
        l = q; if (s < l) {
            float2 dir = superCornerDir((s / qq) * (PI * 0.5), n);
            return float2(-ih.x, -ih.y) + r * float2(-dir.x, -dir.y);
        } s -= l;
        l = 2.0 * ih.x; if (s < l) return float2(-ih.x + s, -hs.y); s -= l;
        l = q; if (s < l) {
            float2 dir = superCornerDir((s / qq) * (PI * 0.5), n);
            return float2(ih.x, -ih.y) + r * float2(dir.y, -dir.x);
        } s -= l;
        return float2(hs.x, -ih.y + s);
    }

    float4 orbitGlowBlobs(float2 p, float absSd, float2 hs, float r, float n, float sigmaBase) {
        float2 ih = max(hs - r, float2(0.0));
        float q = cornerArcLen(r, n);
        float L = 4.0 * ih.x + 4.0 * ih.y + 4.0 * q;
        float delta = u_arc * L / 32.0;
        float sigmaN = max(sigmaBase, 0.5);
        float sigmaT = max(sigmaN, 0.72 * delta);
        if (absSd > 3.0 * sigmaN) return float4(0.0);
        float inv2t2 = 0.5 / (sigmaT * sigmaT);
        float inv2n2 = 0.5 / (sigmaN * sigmaN);
        float norm = delta / (sigmaT * 2.50663);
        float start = 1.0 - u_arc;
        float4 acc = float4(0.0);
        float dn2 = absSd * absSd;
        for (int k = 0; k < 32; k++) {
            float t = (float(k) + 0.5) / 32.0;
            float sp = fract(start + t * u_arc + u_phase);
            float2 pt = boundaryPoint(sp * L, hs, r, n);
            float2 dv = p - pt;
            float d2 = dot(dv, dv);
            float dt2 = max(0.0, d2 - dn2);
            float g = exp(-(dt2 * inv2t2 + dn2 * inv2n2));
            if (g < 0.003) continue;
            float bell = pow(sin(PI * t), 1.6);
            float4 c4 = samplePalette(t);
            float v = g * norm * bell * clamp(c4.a, 0.0, 1.0);
            acc += float4(c4.rgb * v, v);
        }
        return acc;
    }

    half4 main(float2 fragCoord) {
        if (u_fade <= 0.001) return half4(0.0);
        float2 pos = fragCoord / max(u_dpr, 0.001);
        float2 hs = u_size * 0.5;
        float r = clamp(u_radius, 0.0, min(hs.x, hs.y));
        float n = max(u_weight, 2.0);
        float2 p = pos - hs;
        float thickness = clamp(u_thickness, 0.25, 2.0);
        float sd = sdRoundedBox(p, hs, r, n);
        if (sd > u_pad) return half4(0.0);
        float distIn = max(0.0, -sd);
        float outsideFade = min(max(u_pad - 0.4, 0.5), 4.4 * thickness);
        float outsideMask = 1.0 - smoothstep(0.0, outsideFade, max(0.0, sd));
        float insideMask = smoothstep(min(u_pad, 2.4 * thickness), -0.4 * thickness, sd);
        float4 acc = float4(0.0);
        float aParam = perimeterParam(p, hs, r, n);
        float tt = (fract(aParam - u_phase) - (1.0 - u_arc)) / u_arc;
        if (tt >= 0.0) {
            float profile = pow(sin(PI * clamp(tt, 0.0, 1.0)), 1.2);
            float crispBoost = mix(1.12, 1.0, u_dark);
            float crispInner = 0.45 * thickness;
            float crispOuter = max(crispInner + 0.55, 2.05 * thickness);
            float crisp = crispBoost * (1.0 - smoothstep(crispInner, crispOuter, abs(sd))) *
                smoothstep(max(0.75, 2.1 * thickness), -0.2 * thickness, sd);
            float haloWt = mix(0.46, 0.62, u_dark);
            float halo = haloWt * exp(-distIn / max(u_glow * 0.14, 0.25)) * outsideMask;
            float4 c4 = samplePalette(tt);
            float w = (crisp + halo) * profile * clamp(c4.a, 0.0, 1.0);
            acc += float4(c4.rgb * w, w);
        }
        float4 blobs = orbitGlowBlobs(p, abs(sd), hs, r, n, max(u_glow, 0.001) * 0.72);
        float blobGain = mix(0.32, 0.54, u_dark) * max(insideMask, 0.24 * outsideMask);
        acc += blobGain * blobs;
        float total = acc.a;
        if (total <= 0.0001) return half4(0.0);
        float3 rgb = acc.rgb / total;
        float alpha = clamp(total * u_intensity * u_fade, 0.0, 1.0);
        return half4(rgb * alpha, alpha);
    }
"""

private const val AGY_BEAM_ARC = 0.34f
private const val AGY_BEAM_PERIOD_SEC = 2.8f
private const val AGY_BEAM_REST_PHASE = 0.62f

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
            Color(0xFF29E09E),
            Color(0xFF26BDFA),
            Color(0xFF7561FA),
            Color(0xFFDB70FA),
            Color(0xFF26BDFA),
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
 * Resolves exact `WhiteBr1ck/agy-powertools` `BEAM_PALETTES` stops (plus `Dynamic` wallpaper/background extraction).
 */
internal fun resolveHaloColors(
    palette: HaloPalette,
    themeAccent: Color,
    statusAccent: Color,
    secondaryStatusAccent: Color,
    dynamicColors: List<Color> = emptyList(),
): List<Color> = when (palette) {
    HaloPalette.Dynamic -> {
        if (dynamicColors.size >= 4) {
            dynamicColors.take(8)
        } else {
            buildDynamicHaloStops(
                seeds = dynamicColors.ifEmpty { listOf(themeAccent, statusAccent, secondaryStatusAccent) },
                dark = true,
            )
        }
    }
    HaloPalette.Gemini -> listOf(
        Color(0.26f, 0.52f, 0.96f, 1f),
        Color(0.61f, 0.45f, 0.80f, 1f),
        Color(0.92f, 0.26f, 0.21f, 1f),
        Color(0.98f, 0.55f, 0.20f, 1f),
        Color(0.98f, 0.74f, 0.02f, 1f),
        Color(0.20f, 0.66f, 0.33f, 1f),
    )
    HaloPalette.Aurora -> listOf(
        Color(0.16f, 0.88f, 0.62f, 1f),
        Color(0.15f, 0.74f, 0.98f, 1f),
        Color(0.46f, 0.38f, 0.98f, 1f),
        Color(0.86f, 0.44f, 0.98f, 1f),
    )
    HaloPalette.Vibrant -> listOf(
        Color(0.20f, 0.82f, 0.44f, 1f),
        Color(0.18f, 0.58f, 0.95f, 1f),
        Color(0.68f, 0.34f, 0.95f, 1f),
        Color(0.98f, 0.34f, 0.64f, 1f),
        Color(0.98f, 0.62f, 0.22f, 1f),
    )
    HaloPalette.Neon -> listOf(
        Color(0.00f, 0.84f, 0.98f, 1f),
        Color(0.28f, 0.40f, 1.00f, 1f),
        Color(0.82f, 0.20f, 0.98f, 1f),
        Color(0.98f, 0.20f, 0.58f, 1f),
    )
    HaloPalette.Theme -> {
        val hi = Color(
            red = min(1f, themeAccent.red * 1.18f + 0.12f),
            green = min(1f, themeAccent.green * 1.18f + 0.12f),
            blue = min(1f, themeAccent.blue * 1.18f + 0.12f),
            alpha = 1f,
        )
        listOf(
            themeAccent.copy(alpha = 0.32f),
            themeAccent.copy(alpha = 1f),
            hi,
            themeAccent.copy(alpha = 0.32f),
        )
    }
    HaloPalette.Status -> {
        val hi = Color(
            red = min(1f, statusAccent.red * 1.16f + 0.14f),
            green = min(1f, statusAccent.green * 1.16f + 0.14f),
            blue = min(1f, statusAccent.blue * 1.16f + 0.14f),
            alpha = 1f,
        )
        val mid = lerp(statusAccent, secondaryStatusAccent, 0.45f).copy(alpha = 1f)
        listOf(
            statusAccent.copy(alpha = 0.45f),
            statusAccent.copy(alpha = 1f),
            hi,
            mid.copy(alpha = 0.45f),
        )
    }
}

internal data class HaloCornerParams(
    val radiusDp: Float,
    val cornerWeight: Float,
)

/**
 * Resolves exact corner radius (in dp) and Lp superellipse weight for [shape] so the AGSL
 * flowing halo hugs both ColorOS G2 [CouiShape] cards (16dp/2.5, 24dp/3.0, 28dp/3.0) and
 * standard Material [CornerBasedShape] cards with 0.00px contour mismatch.
 */
internal fun resolveHaloCornerParams(
    shape: Shape,
    size: Size,
    density: Density,
): HaloCornerParams {
    val dpr = density.density.coerceAtLeast(0.001f)
    val maxRadiusDp = (min(size.width, size.height) / dpr) * 0.5f
    val (rawRadiusDp, rawWeight) = when (shape) {
        is CouiShape -> shape.radius.value to shape.cornerWeight
        is CornerBasedShape -> (shape.topStart.toPx(size, density) / dpr) to 2.0f
        else -> 24f to 2.5f
    }
    val clampedRadius = if (maxRadiusDp > 0f && rawRadiusDp.isFinite()) {
        rawRadiusDp.coerceIn(0f, maxRadiusDp)
    } else {
        rawRadiusDp.takeIf { it.isFinite() && it >= 0f } ?: 24f
    }
    val clampedWeight = if (rawWeight.isFinite()) rawWeight.coerceIn(2.0f, 8.0f) else 2.0f
    return HaloCornerParams(radiusDp = clampedRadius, cornerWeight = clampedWeight)
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun RuntimeShader.setPaletteUniforms(colors: List<Color>) {
    val count = colors.size.coerceIn(1, 8)
    setIntUniform("u_count", count)
    val names = arrayOf("u_c0", "u_c1", "u_c2", "u_c3", "u_c4", "u_c5", "u_c6", "u_c7")
    for (i in 0 until 8) {
        val c = colors[i.coerceAtMost(count - 1)]
        setFloatUniform(names[i], c.red, c.green, c.blue, c.alpha)
    }
}

/**
 * Animated `agy-powertools` flowing border-beam halo along any rounded [shape] (including `CouiShape(24.dp, 3f)`):
 * - Android 13+ (API 33+): exact AGSL `RuntimeShader` port of `BEAM_FRAG_SRC` (arc-length constant speed,
 *   crisp rim + inward exponential halo + 32-tap curved Gaussian `orbitGlowBlobs`).
 * - Android 12 (API 31–32) / headless test fallback: cached Android `Path` + `SweepGradient` + `BlurMaskFilter`.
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
    val canDisplay = canUseCouiDisplayEffects()
    val animate = motionEnabled && canDisplay
    val currentSpeed by rememberUpdatedState(speed.coerceIn(0.25f, 2.0f))
    var phase by remember { mutableFloatStateOf(AGY_BEAM_REST_PHASE) }

    LaunchedEffect(animate) {
        if (!animate) {
            phase = AGY_BEAM_REST_PHASE
            return@LaunchedEffect
        }
        var lastNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                if (lastNanos != 0L) {
                    val dtSeconds = ((frameNanos - lastNanos).coerceAtMost(100_000_000L)) / 1_000_000_000f
                    phase = (phase + (dtSeconds * currentSpeed) / AGY_BEAM_PERIOD_SEC) % 1f
                }
                lastNanos = frameNanos
            }
        }
    }

    val colors = remember(palette, themeAccent, statusAccent, secondaryStatusAccent, dynamicColors) {
        resolveHaloColors(palette, themeAccent, statusAccent, secondaryStatusAccent, dynamicColors)
    }
    val clampedThickness = thicknessScale.coerceIn(0.25f, 2.0f)

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && canDisplay) {
        val beamShader = remember {
            runCatching { RuntimeShader(AGY_BEAM_AGSL_SRC) }.getOrNull()
        }
        if (beamShader != null) {
            return@composed this.drawWithCache {
                val dpr = density
                val wDp = size.width / dpr
                val hDp = size.height / dpr
                val padDp = maxOf(6f, ceil(4.4f * clampedThickness + 1.6f))
                val padPx = padDp * dpr
                val cornerParams = resolveHaloCornerParams(shape, size, this)
                val glowDp = (if (dark) 12.5f else 9.0f) * clampedThickness

                beamShader.setFloatUniform("u_dpr", dpr)
                beamShader.setFloatUniform("u_size", wDp, hDp)
                beamShader.setFloatUniform("u_pad", padDp)
                beamShader.setFloatUniform("u_radius", cornerParams.radiusDp)
                beamShader.setFloatUniform("u_weight", cornerParams.cornerWeight)
                beamShader.setFloatUniform("u_arc", AGY_BEAM_ARC)
                beamShader.setFloatUniform("u_glow", glowDp)
                beamShader.setFloatUniform("u_thickness", clampedThickness)
                beamShader.setFloatUniform("u_intensity", if (dark) 0.96f else 0.90f)
                beamShader.setFloatUniform("u_fade", 1.0f)
                beamShader.setFloatUniform("u_dark", if (dark) 1.0f else 0.0f)
                beamShader.setPaletteUniforms(colors)

                val beamPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = beamShader
                }

                onDrawWithContent {
                    drawContent()
                    beamShader.setFloatUniform("u_phase", phase)
                    beamPaint.shader = beamShader
                    drawIntoCanvas { canvas ->
                        canvas.nativeCanvas.drawRect(
                            -padPx,
                            -padPx,
                            size.width + padPx,
                            size.height + padPx,
                            beamPaint,
                        )
                    }
                }
            }
        }
    }

    // API 31–32 & headless test fallback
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
        val n = colors.size
        val sweepColors = IntArray(n + 4)
        val sweepPositions = FloatArray(n + 4)
        sweepColors[0] = transparent
        sweepPositions[0] = 0f
        sweepColors[1] = transparent
        sweepPositions[1] = 0.06f
        for (i in 0 until n) {
            sweepColors[i + 2] = colors[i].toArgb()
            sweepPositions[i + 2] = 0.12f + (0.34f * i / (n - 1).coerceAtLeast(1))
        }
        sweepColors[n + 2] = transparent
        sweepPositions[n + 2] = 0.54f
        sweepColors[n + 3] = transparent
        sweepPositions[n + 3] = 1f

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
            shaderMatrix.setRotate(((phase * 360f) + 342f) % 360f, cx, cy)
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
            .map { it.copy(alpha = 1f) }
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
