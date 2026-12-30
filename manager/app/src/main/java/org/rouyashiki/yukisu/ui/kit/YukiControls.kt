package org.rouyashiki.yukisu.ui.kit

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.TextFieldLabelScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.itos.coui.button.Button as CouiButton
import com.itos.coui.button.CouiButtonDefaults
import com.itos.coui.button.CouiButtonStyle
import com.itos.coui.checkbox.Checkbox as CouiCheckbox
import com.itos.coui.chip.Chip as CouiChip
import com.itos.coui.chip.CouiChipColors
import com.itos.coui.chip.CouiChipDefaults
import com.itos.coui.effect.CouiFloatingRenderer
import com.itos.coui.effect.couiButtonFeedback
import com.itos.coui.floatingactionbutton.Fab as CouiFab
import com.itos.coui.floatingtoolbar.CouiFloatingToolbarItem
import com.itos.coui.floatingtoolbar.FloatingToolbar as CouiFloatingToolbar
import com.itos.coui.icon.Icon as CouiIcon
import com.itos.coui.menu.CouiMenuItem
import com.itos.coui.menu.Menu as CouiMenu
import com.itos.coui.progressbar.ProgressBar as CouiProgressBar
import com.itos.coui.radiobutton.RadioButton as CouiRadioButton
import com.itos.coui.segmentbutton.SegmentedControl as CouiSegmentedControl
import com.itos.coui.shape.CouiCapsuleShape
import com.itos.coui.shape.CouiShape
import com.itos.coui.slider.RangeSlider as CouiRangeSlider
import com.itos.coui.slider.Slider as CouiSlider
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text as CouiText
import com.itos.coui.textfield.TextField as CouiTextField
import com.itos.coui.textfield.UnderlinedTextField as CouiUnderlinedTextField
import com.itos.coui.theme.CouiColor
import com.itos.coui.theme.CouiTheme
import org.rouyashiki.yukisu.ui.component.toCouiIcon
import org.rouyashiki.yukisu.ui.theme.LocalYukiExtendedColors
import org.rouyashiki.yukisu.ui.theme.LocalYukiVisualEffects

enum class YukiButtonStyle {
    Primary,
    Secondary,
    Tonal,
    Destructive,
    Text,
}

@Composable
fun YukiButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: YukiButtonStyle = YukiButtonStyle.Primary,
    enabled: Boolean = true,
    contentPadding: PaddingValues? = null,
    content: @Composable RowScope.() -> Unit,
) {
    val dark = CouiTheme.isDark
    val couiStyle = when (style) {
        YukiButtonStyle.Primary, YukiButtonStyle.Destructive -> CouiButtonStyle.Primary
        YukiButtonStyle.Secondary, YukiButtonStyle.Tonal -> CouiButtonStyle.Secondary
        YukiButtonStyle.Text -> CouiButtonStyle.Transparent
    }
    val colors = when (style) {
        YukiButtonStyle.Primary -> CouiButtonDefaults.primaryColors(dark)
        YukiButtonStyle.Destructive -> CouiButtonDefaults.primaryColors(
            if (dark) CouiColor.Night.RED else CouiColor.Day.RED,
        )
        YukiButtonStyle.Tonal -> {
            val accent = CouiTheme.colorSchemeFor(dark).controlAccent
            CouiButtonDefaults.secondaryColors(dark).copy(
                surface = accent.copy(alpha = if (dark) 0.20f else 0.12f),
                content = accent,
            )
        }
        YukiButtonStyle.Secondary -> CouiButtonDefaults.secondaryColors(dark)
        YukiButtonStyle.Text -> CouiButtonDefaults.transparentColors(dark).copy(
            content = CouiTheme.colorSchemeFor(dark).accentOnSurface,
        )
    }
    CouiButton(
        modifier = modifier,
        onClick = onClick,
        enabled = enabled,
        style = couiStyle,
        colors = colors,
        contentPadding = contentPadding ?: CouiButtonDefaults.contentPadding,
        content = content,
    )
}

@Composable
fun YukiCheckbox(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val toggleMod = if (onCheckedChange != null) {
        val interaction = remember { MutableInteractionSource() }
        Modifier
            .defaultMinSize(minWidth = 44.dp, minHeight = 44.dp)
            .toggleable(
                value = checked,
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.Checkbox,
                onValueChange = onCheckedChange,
            )
    } else {
        Modifier
    }
    Box(
        modifier = modifier.then(toggleMod),
        contentAlignment = Alignment.Center,
    ) {
        CouiCheckbox(checked = checked, enabled = enabled)
    }
}

@Composable
fun YukiRadioButton(
    selected: Boolean,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val selectMod = if (onClick != null) {
        val interaction = remember { MutableInteractionSource() }
        Modifier
            .defaultMinSize(minWidth = 44.dp, minHeight = 44.dp)
            .selectable(
                selected = selected,
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.RadioButton,
                onClick = onClick,
            )
    } else {
        Modifier
    }
    Box(
        modifier = modifier.then(selectMod),
        contentAlignment = Alignment.Center,
    ) {
        CouiRadioButton(selected = selected, enabled = enabled)
    }
}

@Composable
fun YukiSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    showTickMarks: Boolean = steps > 0,
    enabled: Boolean = true,
    hapticEnabled: Boolean = true,
    onValueChangeFinished: () -> Unit = {},
) {
    val coerced = value.coerceIn(valueRange)
    CouiSlider(
        modifier = modifier.fillMaxWidth(),
        value = coerced,
        onValueChange = onValueChange,
        valueRange = valueRange,
        steps = steps,
        showTickMarks = showTickMarks,
        enabled = enabled,
        hapticEnabled = hapticEnabled,
        onValueChangeFinished = onValueChangeFinished,
    )
}

/**
 * Pure COUI-Kit 17.0.3 dual-thumb range slider ([CouiRangeSlider]) with continuous / discrete
 * snapping, momentum fling, minimum separation enforcement, and over-pull spring rebound.
 */
@Composable
fun YukiRangeSlider(
    value: ClosedFloatingPointRange<Float>,
    onValueChange: (ClosedFloatingPointRange<Float>) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    minSeparation: Float = 0f,
    steps: Int = 0,
    showTickMarks: Boolean = steps > 0,
    enabled: Boolean = true,
    hapticEnabled: Boolean = true,
    onValueChangeFinished: () -> Unit = {},
) {
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0f)
    val safeMinSep = minSeparation.coerceIn(0f, span)
    val rawStart = minOf(value.start, value.endInclusive).coerceIn(valueRange)
    val rawEnd = maxOf(value.start, value.endInclusive).coerceIn(valueRange)
    val safeEnd = maxOf(rawEnd, (rawStart + safeMinSep).coerceAtMost(valueRange.endInclusive))
    val safeStart = minOf(rawStart, (safeEnd - safeMinSep).coerceAtLeast(valueRange.start))
    CouiRangeSlider(
        modifier = modifier.fillMaxWidth(),
        value = safeStart..safeEnd,
        onValueChange = onValueChange,
        valueRange = valueRange,
        minSeparation = safeMinSep,
        steps = steps.coerceAtLeast(0),
        showTickMarks = showTickMarks,
        enabled = enabled,
        hapticEnabled = hapticEnabled,
        onValueChangeFinished = onValueChangeFinished,
    )
}

/**
 * Pure COUI-Kit 17.0.3 standalone action/filter [CouiChip] with native drag-to-rebound physics,
 * focus outline, [CouiTextKind.Chip] typography, and optional selected highlight styling.
 */
@Composable
fun YukiChip(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    enabled: Boolean = true,
    shape: Shape = CouiCapsuleShape,
    icon: (@Composable () -> Unit)? = null,
) {
    val dark = CouiTheme.isDark
    val theme = CouiTheme.colorScheme
    val defaultColors = CouiChipDefaults.colors(dark)
    val chipColors: CouiChipColors = if (selected) {
        defaultColors.copy(
            container = theme.accent.copy(alpha = if (dark) 0.24f else 0.14f),
            content = theme.accentOnSurface,
        )
    } else {
        defaultColors
    }
    CouiChip(
        modifier = modifier,
        onClick = onClick,
        enabled = enabled,
        dark = dark,
        colors = chipColors,
        shape = shape,
        icon = icon,
    ) {
        CouiText(
            text = label,
            kind = CouiTextKind.Chip,
        )
    }
}

@Composable
fun YukiSegmentedControl(
    labels: List<String>,
    selectedIndex: Int,
    onSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    small: Boolean = false,
) {
    if (labels.isEmpty()) return
    val safeIndex = selectedIndex.coerceIn(labels.indices)
    CouiSegmentedControl(
        modifier = modifier.fillMaxWidth(),
        labels = labels,
        selectedIndex = safeIndex,
        onSelected = onSelected,
        enabled = enabled,
        small = small,
    )
}

data class YukiChipTabOption<T : Any>(
    val key: T,
    val label: String,
    val enabled: Boolean = true,
    val icon: (@Composable () -> Unit)? = null,
)

/**
 * Pure COUI-Kit horizontal chip tab selector:
 * crisp ColorOS 17 capsule tabs with `couiButtonFeedback` and zero offscreen backdrop overhead
 * inside scrolling lists for 120fps scroll fluidity.
 */
@Composable
fun <T : Any> YukiChipTabRow(
    items: List<YukiChipTabOption<T>>,
    selectedKey: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (items.isEmpty()) return
    val safeSelectedKey = items.firstOrNull { it.key == selectedKey }?.key ?: items.first().key
    val dark = CouiTheme.isDark
    val colors = CouiTheme.colorScheme
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items.forEach { item ->
            val selected = item.key == safeSelectedKey
            val bg = if (selected) colors.controlAccent else colors.card
            val fg = if (selected) Color.White else colors.onSurface
            val interaction = remember { MutableInteractionSource() }
            Row(
                modifier = Modifier
                    .defaultMinSize(minHeight = 38.dp)
                    .clip(CircleShape)
                    .background(bg)
                    .couiButtonFeedback(dark, interaction, item.enabled)
                    .selectable(
                        selected = selected,
                        interactionSource = interaction,
                        indication = null,
                        enabled = item.enabled,
                        role = Role.Tab,
                        onClick = { onSelect(item.key) },
                    )
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                item.icon?.invoke()
                CouiText(
                    text = item.label,
                    kind = CouiTextKind.Chip,
                    color = fg,
                    maxLines = 1,
                )
            }
        }
    }
}

data class YukiMenuEntry<T>(
    val value: T,
    val title: String,
    val icon: ImageVector? = null,
    val selected: Boolean = false,
    val enabled: Boolean = true,
    val dividerBefore: Boolean = false,
)

@Composable
fun <T> YukiDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    items: List<YukiMenuEntry<T>>,
    onItemClick: (YukiMenuEntry<T>) -> Unit,
    modifier: Modifier = Modifier,
    showSelectionCheckmark: Boolean = false,
) {
    val couiItems = items.map {
        CouiMenuItem(
            value = it.value,
            text = it.title,
            icon = it.icon?.toCouiIcon(),
            selected = it.selected,
            enabled = it.enabled,
            dividerBefore = it.dividerBefore,
        )
    }
    CouiMenu(
        modifier = modifier,
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        items = couiItems,
        showSelectionCheckmark = showSelectionCheckmark,
        onItemClick = { clicked ->
            items.firstOrNull { it.value == clicked.value }?.let(onItemClick)
        },
    )
}

@Composable
fun YukiFab(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = Color.Unspecified,
    contentColor: Color = Color.Unspecified,
    foregroundComposition: Boolean = false,
    content: @Composable () -> Unit,
) {
    val dark = CouiTheme.isDark
    val hasBackdrop = LocalYukiHasCouiBackdrop.current
    val visualEffects = LocalYukiVisualEffects.current
    val renderer = remember {
        if (Build.VERSION.SDK_INT >= 34) runCatching { CouiFloatingRenderer.standalone() }.getOrNull() else null
    }
    val accent = if (containerColor != Color.Unspecified) {
        containerColor
    } else {
        CouiTheme.colorSchemeFor(dark).controlAccent
    }
    val fg = if (contentColor != Color.Unspecified) contentColor else Color.White
    if (visualEffects.visualBlurEnabled &&
        supportsCouiFloatingEffects() &&
        hasBackdrop &&
        renderer != null &&
        canUseCouiDisplayEffects()
    ) {
        CouiFab(
            modifier = modifier,
            onClick = onClick,
            renderer = renderer,
            contentColor = fg,
            foregroundComposition = foregroundComposition,
            content = content,
        )
    } else {
        val interaction = remember { MutableInteractionSource() }
        Box(
            modifier = modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(accent)
                .couiButtonFeedback(dark, interaction)
                .clickable(
                    interactionSource = interaction,
                    indication = null,
                    role = Role.Button,
                    onClick = onClick,
                ),
            contentAlignment = Alignment.Center,
        ) {
            content()
        }
    }
}

data class YukiToolbarAction<T : Any>(
    val value: T,
    val label: String,
    val icon: ImageVector,
    val enabled: Boolean = true,
)

@Composable
fun <T : Any> YukiFloatingToolbar(
    items: List<YukiToolbarAction<T>>,
    onItemClick: (T) -> Unit,
    visible: Boolean,
    modifier: Modifier = Modifier,
) {
    if (items.isEmpty()) return
    val visualEffects = LocalYukiVisualEffects.current
    if (visualEffects.visualBlurEnabled &&
        supportsCouiFloatingEffects() &&
        LocalYukiHasCouiBackdrop.current &&
        canUseCouiDisplayEffects()
    ) {
        val renderer = remember { runCatching { CouiFloatingRenderer.standalone() }.getOrNull() }
        if (renderer != null) {
            val couiItems = items.map {
                CouiFloatingToolbarItem(
                    value = it.value,
                    label = it.label,
                    icon = it.icon.toCouiIcon(),
                    enabled = it.enabled,
                )
            }
            CouiFloatingToolbar(
                modifier = modifier,
                items = couiItems,
                onItemClick = onItemClick,
                visible = visible,
                renderer = renderer,
            )
            return
        }
    }
    if (!visible) return
    val container = CouiTheme.colorScheme.container
    val fg = CouiTheme.colorScheme.onSurface
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = CouiCapsuleShape,
            color = container,
            contentColor = fg,
            shadowElevation = 6.dp,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                items.forEach { action ->
                    IconButton(
                        onClick = { onItemClick(action.value) },
                        enabled = action.enabled,
                    ) {
                        CouiIcon(
                            modifier = Modifier.size(22.dp),
                            imageVector = action.icon.toCouiIcon(),
                            contentDescription = action.label,
                        )
                    }
                }
            }
        }
    }
}

/**
 * ColorOS 17 capsule status/role pill badge (lightweight Box without Material3 Surface overhead).
 */
@Composable
fun YukiBadge(
    text: String,
    modifier: Modifier = Modifier,
    containerColor: Color = Color.Unspecified,
    contentColor: Color = Color.Unspecified,
) {
    val coui = CouiTheme.colorScheme
    val dark = CouiTheme.isDark
    val bg = if (containerColor != Color.Unspecified) {
        containerColor
    } else {
        coui.accent.copy(alpha = if (dark) 0.22f else 0.12f)
    }
    val fg = if (contentColor != Color.Unspecified) {
        contentColor
    } else {
        coui.accentOnSurface
    }
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(bg)
            .padding(horizontal = 8.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = fg,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private object CouiSpinnerDefaults {
    const val durationMillis = 1267
    const val lastKeyframe = 75f
    const val shortestArcKeyframe = 37f
    val trimFirst = CubicBezierEasing(.167f, .167f, .833f, 1f)
    val trimSecond = CubicBezierEasing(.167f, 0f, .833f, .833f)
}

/**
 * Pure ColorOS 17 circular arc loading spinner matching [com.itos.coui.dialog.LoadingDialog]'s
 * exact keyframe Bezier timing and stroke geometry (replaces all MD3E LoadingIndicator blobs).
 */
@Composable
fun YukiLoadingIndicator(
    modifier: Modifier = Modifier,
    size: Dp = 32.dp,
    color: Color = Color.Unspecified,
) {
    val resolvedColor = if (color != Color.Unspecified) {
        color
    } else {
        if (CouiTheme.isDark) Color.White else Color.Black
    }
    val frame by rememberInfiniteTransition(label = "CouiLoadingIndicator").animateFloat(
        initialValue = 0f,
        targetValue = CouiSpinnerDefaults.lastKeyframe + 1f,
        animationSpec = infiniteRepeatable(tween(CouiSpinnerDefaults.durationMillis, easing = LinearEasing)),
        label = "CouiSpinnerFrame",
    )
    Canvas(
        modifier = modifier
            .size(size)
            .semantics { progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate },
    ) {
        val current = frame.coerceAtMost(CouiSpinnerDefaults.lastKeyframe)
        val middle = CouiSpinnerDefaults.shortestArcKeyframe
        val trim: Float
        val offset: Float
        if (current <= middle) {
            val progress = current / middle
            trim = lerp(.24f, .86f, CouiSpinnerDefaults.trimFirst.transform(progress))
            offset = lerp(-90f, -41f, progress)
        } else {
            val progress = (current - middle) / (CouiSpinnerDefaults.lastKeyframe - middle)
            trim = lerp(.86f, .24f, CouiSpinnerDefaults.trimSecond.transform(progress))
            offset = lerp(-41f, 270f, progress)
        }
        val rotation = lerp(90f, 450f, current / CouiSpinnerDefaults.lastKeyframe)
        val diameter = this.size.minDimension * (78f / 84f)
        drawArc(
            color = resolvedColor,
            startAngle = rotation + offset + trim * 360f,
            sweepAngle = (1f - trim) * 360f,
            useCenter = false,
            topLeft = center - Offset(diameter / 2f, diameter / 2f),
            size = Size(diameter, diameter),
            alpha = 216f / 255f,
            style = Stroke(width = this.size.minDimension * (6f / 84f), cap = StrokeCap.Round),
        )
    }
}

/**
 * Pure ColorOS 17 sleek indeterminate capsule progress bar (replaces MD3E LinearWavyProgressIndicator).
 */
@Composable
fun YukiIndeterminateProgress(
    modifier: Modifier = Modifier,
    thickness: Dp = 4.dp,
    color: Color = Color.Unspecified,
) {
    val couiColor = if (color != Color.Unspecified) color else CouiTheme.colorScheme.controlAccent
    val trackColor = if (CouiTheme.isDark) Color(0x26FFFFFF) else Color(0x1A000000)
    val transition = rememberInfiniteTransition(label = "CouiIndeterminateProgress")
    val head by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1250, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "CouiProgressHead",
    )
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(thickness)
            .clip(CouiCapsuleShape)
            .semantics { progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate },
    ) {
        val radius = CornerRadius(size.height / 2f, size.height / 2f)
        drawRoundRect(color = trackColor, cornerRadius = radius)
        val segWidth = size.width * 0.34f
        val left = (head * size.width) - segWidth
        val clampedLeft = left.coerceIn(0f, size.width)
        val clampedRight = (left + segWidth).coerceIn(0f, size.width)
        val width = clampedRight - clampedLeft
        if (width > 0f) {
            drawRoundRect(
                color = couiColor,
                topLeft = Offset(clampedLeft, 0f),
                size = Size(width, size.height),
                cornerRadius = radius,
            )
        }
    }
}

@Composable
fun YukiLinearProgress(
    progress: Float,
    modifier: Modifier = Modifier,
    thickness: Dp = 6.dp,
    color: Color = Color.Unspecified,
) {
    val clamped = progress.coerceIn(0f, 1f)
    val couiColor = if (color != Color.Unspecified) color else CouiTheme.colorScheme.controlAccent
    if (supportsCouiShaderEffects() && canUseCouiDisplayEffects()) {
        CouiProgressBar(
            modifier = modifier.fillMaxWidth(),
            progress = clamped,
            playing = false,
            thickness = thickness,
            color = couiColor,
        )
    } else {
        val trackColor = if (CouiTheme.isDark) Color(0x26FFFFFF) else Color(0x1A000000)
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(thickness)
                .clip(CouiCapsuleShape)
                .background(trackColor),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(clamped)
                    .height(thickness)
                    .clip(CouiCapsuleShape)
                    .background(couiColor),
            )
        }
    }
}

/**
 * Pure COUI-Kit text input:
 * - Inside dialogs (`underlinedInCoui = true`): [CouiUnderlinedTextField] with clear bottom baseline & focus line.
 * - Inside cards / sections / forms (`underlinedInCoui = false`): ColorOS 17 filled input container
 *   (`CouiShape(14.dp, 2.5f)`, soft neutral fill, animated accent/error focus outline, clear title above).
 */
@Composable
fun YukiTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    placeholder: String? = null,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else 6,
    isError: Boolean = false,
    underlinedInCoui: Boolean = false,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    @Suppress("UNUSED_PARAMETER") onKeyboardAction: KeyboardActionHandler? = null,
    @Suppress("UNUSED_PARAMETER") textStyle: TextStyle = LocalTextStyle.current,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    @Suppress("UNUSED_PARAMETER") label: (@Composable TextFieldLabelScope.() -> Unit)? = null,
    supportingText: (@Composable () -> Unit)? = null,
    @Suppress("UNUSED_PARAMETER") shape: Shape = OutlinedTextFieldDefaults.shape,
    @Suppress("UNUSED_PARAMETER") colors: TextFieldColors = OutlinedTextFieldDefaults.colors(),
) {
    val dark = CouiTheme.isDark
    val couiColors = CouiTheme.colorScheme
    val extendedColors = LocalYukiExtendedColors.current
    Column(modifier = modifier.fillMaxWidth()) {
        if (underlinedInCoui) {
            CouiUnderlinedTextField(
                modifier = Modifier.fillMaxWidth(),
                value = value,
                onValueChange = onValueChange,
                enabled = enabled,
                readOnly = readOnly,
                minLines = minLines.coerceAtLeast(1),
                maxLines = if (singleLine) 1 else maxLines.coerceAtLeast(minLines),
                keyboardOptions = keyboardOptions,
                title = title,
                placeholder = placeholder,
                leading = leadingIcon,
                trailing = trailingIcon,
            )
        } else {
            val interactionSource = remember { MutableInteractionSource() }
            val focused by interactionSource.collectIsFocusedAsState()
            if (!title.isNullOrEmpty()) {
                CouiText(
                    text = title,
                    kind = CouiTextKind.ItemTitle,
                    color = if (enabled) couiColors.onSurface else couiColors.onSurfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.padding(start = 2.dp, bottom = 8.dp),
                )
            }
            val fieldShape = remember { CouiShape(14.dp, 2.5f) }
            val containerBg = if (dark) Color(0x16FFFFFF) else Color(0x0A000000)
            val borderColor by animateColorAsState(
                targetValue = when {
                    isError -> extendedColors.danger
                    focused -> couiColors.controlAccent
                    dark -> Color(0x28FFFFFF)
                    else -> Color(0x1F000000)
                },
                animationSpec = tween(160),
                label = "CouiTextFieldBorder",
            )
            val borderWidth = if (focused || isError) 1.5.dp else 0.8.dp
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(fieldShape)
                    .background(containerBg)
                    .border(BorderStroke(borderWidth, borderColor), fieldShape),
            ) {
                CouiTextField(
                    modifier = Modifier.fillMaxWidth(),
                    value = value,
                    onValueChange = onValueChange,
                    enabled = enabled,
                    readOnly = readOnly,
                    minLines = minLines.coerceAtLeast(1),
                    maxLines = if (singleLine) 1 else maxLines.coerceAtLeast(minLines),
                    keyboardOptions = keyboardOptions,
                    interactionSource = interactionSource,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                    placeholder = placeholder,
                    leading = leadingIcon,
                    trailing = trailingIcon,
                )
            }
        }
        if (supportingText != null) {
            Box(
                modifier = Modifier.padding(
                    start = if (underlinedInCoui) 16.dp else 4.dp,
                    end = if (underlinedInCoui) 16.dp else 4.dp,
                    top = 6.dp,
                ),
            ) {
                ProvideTextStyle(
                    MaterialTheme.typography.bodySmall.copy(
                        color = if (isError) extendedColors.danger else couiColors.onSurfaceVariant,
                    ),
                ) {
                    supportingText()
                }
            }
        }
    }
}

/**
 * Pure COUI-Kit [TextFieldState] overload with ColorOS 17 filled input container.
 */
@Composable
fun YukiStateTextField(
    state: TextFieldState,
    modifier: Modifier = Modifier,
    title: String? = null,
    placeholder: String? = null,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    minLines: Int = 1,
    maxLines: Int = minLines,
    isError: Boolean = false,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    supportingText: (@Composable () -> Unit)? = null,
) {
    val dark = CouiTheme.isDark
    val couiColors = CouiTheme.colorScheme
    val extendedColors = LocalYukiExtendedColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val fieldShape = remember { CouiShape(14.dp, 2.5f) }
    val containerBg = if (dark) Color(0x16FFFFFF) else Color(0x0A000000)
    val borderColor by animateColorAsState(
        targetValue = when {
            isError -> extendedColors.danger
            focused -> couiColors.controlAccent
            dark -> Color(0x28FFFFFF)
            else -> Color(0x1F000000)
        },
        animationSpec = tween(160),
        label = "CouiStateTextFieldBorder",
    )
    val borderWidth = if (focused || isError) 1.5.dp else 0.8.dp
    Column(modifier = modifier.fillMaxWidth()) {
        if (!title.isNullOrEmpty()) {
            CouiText(
                text = title,
                kind = CouiTextKind.ItemTitle,
                color = if (enabled) couiColors.onSurface else couiColors.onSurfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.padding(start = 2.dp, bottom = 8.dp),
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(fieldShape)
                .background(containerBg)
                .border(BorderStroke(borderWidth, borderColor), fieldShape),
        ) {
            CouiTextField(
                modifier = Modifier.fillMaxWidth(),
                state = state,
                enabled = enabled,
                readOnly = readOnly,
                minLines = minLines.coerceAtLeast(1),
                maxLines = maxLines.coerceAtLeast(minLines),
                keyboardOptions = keyboardOptions,
                interactionSource = interactionSource,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                placeholder = placeholder,
            )
        }
        if (supportingText != null) {
            Box(modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 6.dp)) {
                ProvideTextStyle(
                    MaterialTheme.typography.bodySmall.copy(
                        color = if (isError) extendedColors.danger else couiColors.onSurfaceVariant,
                    ),
                ) {
                    supportingText()
                }
            }
        }
    }
}
