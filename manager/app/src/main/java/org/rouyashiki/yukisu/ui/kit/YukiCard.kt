package org.rouyashiki.yukisu.ui.kit

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.itos.coui.effect.couiButtonFeedback
import com.itos.coui.icon.Icon as CouiIcon
import com.itos.coui.icons.CouiIcons
import com.itos.coui.theme.CouiTheme
import com.itos.coui.theme.LocalCouiContentColor
import org.rouyashiki.yukisu.R
import org.rouyashiki.yukisu.ui.component.toCouiIcon
import org.rouyashiki.yukisu.ui.theme.CardConfig
import org.rouyashiki.yukisu.ui.theme.LocalYukiExtendedColors
import org.rouyashiki.yukisu.ui.theme.LocalYukiPersonalization

enum class YukiCardVariant {
    Filled,
    Elevated,
    Tonal,
    Outlined,
}

/**
 * Pure ColorOS 17 (COUI-Kit) smooth squircle card (`CouiShape(24.dp, 3f)`):
 * uses [CouiTheme.colorScheme.card], COUI spring press feedback, custom wallpaper alpha,
 * and subtle ColorOS 17 contour rim lighting when `contourGlowEnabled` is on.
 */
@Composable
fun YukiCard(
    modifier: Modifier = Modifier,
    variant: YukiCardVariant = YukiCardVariant.Filled,
    containerColor: Color = Color.Unspecified,
    contentColor: Color = Color.Unspecified,
    shape: Shape = YukiShapes.card(),
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val couiColors = CouiTheme.colorScheme
    val dark = CouiTheme.isDark
    val outlineStroke = yukiCardOutlineStroke()
    val baseContainer = when {
        containerColor != Color.Unspecified -> containerColor.copy(
            alpha = if (CardConfig.isCustomBackgroundEnabled) {
                (containerColor.alpha * CardConfig.cardAlpha).coerceIn(0.15f, 1f)
            } else {
                containerColor.alpha
            },
        )
        variant == YukiCardVariant.Tonal -> couiColors.accent.copy(alpha = if (dark) 0.16f else 0.09f)
        else -> if (CardConfig.isCustomBackgroundEnabled) {
            couiColors.card.copy(alpha = (couiColors.card.alpha * CardConfig.cardAlpha).coerceIn(0.15f, 1f))
        } else {
            couiColors.card
        }
    }
    val resolvedContentColor = when {
        contentColor != Color.Unspecified -> contentColor
        containerColor != Color.Unspecified -> contentColorFor(containerColor).takeIf { it != Color.Unspecified }
            ?: couiColors.onSurface
        else -> couiColors.onSurface
    }
    val interaction = remember { MutableInteractionSource() }
    val borderMod = when {
        variant == YukiCardVariant.Outlined -> Modifier.border(BorderStroke(1.dp, couiColors.outlineVariant), shape)
        outlineStroke != null -> Modifier.border(outlineStroke, shape)
        else -> Modifier
    }
    val clickMod = if (onClick != null) {
        Modifier
            .couiButtonFeedback(dark, interaction, enabled, list = true)
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
    } else {
        Modifier
    }
    CompositionLocalProvider(
        LocalContentColor provides resolvedContentColor,
        LocalCouiContentColor provides resolvedContentColor,
    ) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .clip(shape)
                .background(baseContainer)
                .then(borderMod)
                .then(clickMod)
                .padding(contentPadding),
            content = content,
        )
    }
}

/**
 * Compact 2-column ColorOS 17 dashboard metric tile.
 */
@Composable
fun YukiMetricCard(
    label: String,
    value: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    accentColor: Color = Color.Unspecified,
    subtitle: String? = null,
    onClick: (() -> Unit)? = null,
) {
    val couiColors = CouiTheme.colorScheme
    val dark = CouiTheme.isDark
    val density = LocalYukiPersonalization.current.layoutDensity
    val resolvedAccent = if (accentColor != Color.Unspecified) accentColor else couiColors.accentOnSurface
    YukiCard(
        modifier = modifier,
        variant = YukiCardVariant.Filled,
        onClick = onClick,
        contentPadding = PaddingValues(
            horizontal = density.cardHorizontalPadding,
            vertical = density.cardVerticalPadding,
        ),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = couiColors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(YukiShapes.capsule())
                    .background(resolvedAccent.copy(alpha = if (dark) 0.20f else 0.12f)),
                contentAlignment = Alignment.Center,
            ) {
                CouiIcon(
                    imageVector = icon.toCouiIcon(),
                    contentDescription = null,
                    tint = resolvedAccent,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = couiColors.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (!subtitle.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = couiColors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Notice / warning banner card styled with ColorOS 17 semantic containers.
 */
@Composable
fun YukiNoticeCard(
    message: String,
    modifier: Modifier = Modifier,
    containerColor: Color = Color.Unspecified,
    contentColor: Color = Color.Unspecified,
    onClick: (() -> Unit)? = null,
    onDismiss: (() -> Unit)? = null,
) {
    val extended = LocalYukiExtendedColors.current
    val density = LocalYukiPersonalization.current.layoutDensity
    val resolvedContainer = if (containerColor != Color.Unspecified) containerColor else extended.dangerContainer
    val resolvedContent = when {
        contentColor != Color.Unspecified -> contentColor
        containerColor == Color.Unspecified -> extended.onDangerContainer
        else -> contentColorFor(resolvedContainer).takeIf { it != Color.Unspecified } ?: CouiTheme.colorScheme.onSurface
    }
    YukiCard(
        modifier = modifier,
        variant = YukiCardVariant.Elevated,
        containerColor = resolvedContainer,
        contentColor = resolvedContent,
        onClick = onClick,
        contentPadding = PaddingValues(
            horizontal = density.cardHorizontalPadding + 2.dp,
            vertical = density.cardVerticalPadding,
        ),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(modifier = Modifier.weight(1f)) {
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = LocalContentColor.current,
                )
            }
            if (onDismiss != null) {
                IconButton(onClick = onDismiss) {
                    CouiIcon(
                        imageVector = CouiIcons.Filled.Close,
                        contentDescription = stringResource(R.string.close),
                        tint = LocalContentColor.current,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}
