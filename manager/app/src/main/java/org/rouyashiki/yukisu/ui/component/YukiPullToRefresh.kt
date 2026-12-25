package org.rouyashiki.yukisu.ui.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshState
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.itos.coui.shape.CouiShape
import com.itos.coui.theme.CouiTheme
import org.rouyashiki.yukisu.ui.kit.YukiLoadingIndicator
import org.rouyashiki.yukisu.ui.theme.LocalYukiVisualEffects

/**
 * Pure ColorOS 17 pull-to-refresh container:
 * replaces the Material 3 Expressive 12-petal wavy loading ball with a crisp ColorOS 17
 * circular disc and COUI native keyframe arc spinner.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun YukiPullToRefreshBox(
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val state = rememberPullToRefreshState()

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        modifier = modifier,
        state = state,
        indicator = {
            CouiPullToRefreshIndicator(
                state = state,
                isRefreshing = isRefreshing,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 12.dp),
            )
        },
        content = content,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CouiPullToRefreshIndicator(
    state: PullToRefreshState,
    isRefreshing: Boolean,
    modifier: Modifier = Modifier,
) {
    val fraction = state.distanceFraction.coerceIn(0f, 1.5f)
    if (!isRefreshing && fraction <= 0.02f) return

    val dark = CouiTheme.isDark
    val colors = CouiTheme.colorScheme
    val contourEnabled = LocalYukiVisualEffects.current.contourGlowEnabled
    val shape = CouiShape(20.dp, 2f)
    val containerColor = if (dark) Color(0xFF26282E) else Color.White
    val spinnerColor = colors.onSurface
    val visibleScale = if (isRefreshing) 1f else fraction.coerceIn(0f, 1f)
    val visibleAlpha = if (isRefreshing) 1f else (fraction * 1.4f).coerceIn(0f, 1f)
    val translateYPx = if (isRefreshing) 18f else (fraction.coerceAtMost(1.25f) * 56f)

    Box(
        modifier = modifier
            .graphicsLayer {
                translationY = translateYPx
                scaleX = visibleScale
                scaleY = visibleScale
                alpha = visibleAlpha
            }
            .shadow(elevation = 6.dp, shape = shape, clip = false)
            .size(40.dp)
            .clip(shape)
            .background(containerColor)
            .then(
                if (contourEnabled) {
                    Modifier.border(
                        width = 0.75.dp,
                        color = if (dark) Color.White.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.06f),
                        shape = shape,
                    )
                } else {
                    Modifier
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (isRefreshing) {
            YukiLoadingIndicator(size = 22.dp, color = spinnerColor)
        } else {
            val clamped = fraction.coerceIn(0f, 1f)
            Canvas(modifier = Modifier.size(22.dp)) {
                val strokeWidth = size.minDimension * (7f / 84f)
                val diameter = size.minDimension * (76f / 84f)
                drawArc(
                    color = spinnerColor,
                    startAngle = -90f + clamped * 160f,
                    sweepAngle = (clamped * 280f).coerceAtLeast(18f),
                    useCenter = false,
                    topLeft = center - Offset(diameter / 2f, diameter / 2f),
                    size = Size(diameter, diameter),
                    alpha = 0.85f,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                )
            }
        }
    }
}
