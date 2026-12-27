package org.rouyashiki.yukisu.ui.activity.util

import android.annotation.SuppressLint
import android.content.Context
import android.view.RoundedCorner
import android.view.View
import android.view.WindowInsets
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.itos.coui.shape.CouiShape

internal data class ScreenShape(
    val topLeft: Float = 0f,
    val topRight: Float = 0f,
    val bottomRight: Float = 0f,
    val bottomLeft: Float = 0f,
) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        // Insets radii are pixels. DisplayShape may still contain a different resolution's path.
        return Outline.Rounded(
            RoundRect(
                left = 0f,
                top = 0f,
                right = size.width,
                bottom = size.height,
                topLeftCornerRadius = CornerRadius(topLeft),
                topRightCornerRadius = CornerRadius(topRight),
                bottomRightCornerRadius = CornerRadius(bottomRight),
                bottomLeftCornerRadius = CornerRadius(bottomLeft),
            ),
        )
    }

    companion object {
        private val FallbackCornerShape = CouiShape(24.dp)

        fun fromInsets(insets: WindowInsets?): ScreenShape {
            fun radius(position: Int) = insets?.getRoundedCorner(position)?.radius?.toFloat() ?: 0f
            return ScreenShape(
                topLeft = radius(RoundedCorner.POSITION_TOP_LEFT),
                topRight = radius(RoundedCorner.POSITION_TOP_RIGHT),
                bottomRight = radius(RoundedCorner.POSITION_BOTTOM_RIGHT),
                bottomLeft = radius(RoundedCorner.POSITION_BOTTOM_LEFT),
            )
        }

        /**
         * Resolves the real display corner radius in pixels using the same 3-tier strategy as
         * COUI-Kit's `PredictiveBackNavDisplay`:
         * 1. Android 12+ `WindowInsets.getRoundedCorner(...)`
         * 2. Legacy system `rounded_corner_radius_bottom` / `rounded_corner_radius` dimens
         * 3. Fallback `24.dp` converted to pixels (guarantees smooth corners even on cold-start
         *    Frame 0 before `rootWindowInsets` is populated).
         */
        fun resolveDeviceCornerRadiusPx(context: Context, view: View, density: Density): Float {
            val windowRadius = readWindowInsetsCornerRadiusPx(view)
            if (windowRadius > 0) return windowRadius.toFloat()
            val systemRadius = readSystemCornerRadiusPx(context)
            if (systemRadius > 0) return systemRadius.toFloat()
            return with(density) { 24.dp.toPx() }
        }

        fun resolveDeviceCornerShape(radiusPx: Float, density: Density): Shape {
            if (!radiusPx.isFinite() || radiusPx <= 0f) return FallbackCornerShape
            val radiusDp = with(density) { radiusPx.toDp() }
            return CouiShape(radiusDp)
        }

        private fun readWindowInsetsCornerRadiusPx(view: View): Int {
            val insets = view.rootWindowInsets ?: return 0
            return insets.getRoundedCorner(RoundedCorner.POSITION_TOP_LEFT)?.radius
                ?: insets.getRoundedCorner(RoundedCorner.POSITION_TOP_RIGHT)?.radius
                ?: insets.getRoundedCorner(RoundedCorner.POSITION_BOTTOM_LEFT)?.radius
                ?: insets.getRoundedCorner(RoundedCorner.POSITION_BOTTOM_RIGHT)?.radius
                ?: 0
        }

        @SuppressLint("DiscouragedApi")
        private fun readSystemCornerRadiusPx(context: Context): Int {
            val resources = context.resources
            val bottomCornerRadiusId = resources.getIdentifier(
                "rounded_corner_radius_bottom",
                "dimen",
                "android",
            )
            if (bottomCornerRadiusId > 0) {
                return resources.getDimensionPixelSize(bottomCornerRadiusId)
            }
            val cornerRadiusId = resources.getIdentifier(
                "rounded_corner_radius",
                "dimen",
                "android",
            )
            return if (cornerRadiusId > 0) {
                resources.getDimensionPixelSize(cornerRadiusId)
            } else {
                0
            }
        }
    }
}
