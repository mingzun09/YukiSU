package org.rouyashiki.yukisu.ui.screen.moreSettings

import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.itos.coui.backdrop.CouiBackdrop
import com.itos.coui.backdrop.couiBackdrop
import com.itos.coui.backdrop.drawCouiBackdrop
import com.itos.coui.backdrop.rememberCouiBackdrop
import com.itos.coui.effect.CouiGlassPanelDefaults
import com.itos.coui.effect.couiButtonFeedback
import com.itos.coui.effect.couiGlassPanel
import com.itos.coui.effect.rememberCouiMaterialEffect
import com.itos.coui.icon.Icon as CouiIcon
import com.itos.coui.icons.CouiIcons
import com.itos.coui.shape.CouiCapsuleShape
import com.itos.coui.shape.CouiShape
import com.itos.coui.theme.CouiColor
import com.itos.coui.theme.CouiTheme
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import org.rouyashiki.yukisu.R
import org.rouyashiki.yukisu.ui.kit.HaloPaletteSwatch
import org.rouyashiki.yukisu.ui.kit.YukiBadge
import org.rouyashiki.yukisu.ui.kit.YukiCompactTopAppBar
import org.rouyashiki.yukisu.ui.kit.YukiControlGroup
import org.rouyashiki.yukisu.ui.kit.YukiItemPosition
import org.rouyashiki.yukisu.ui.kit.YukiPageScaffold
import org.rouyashiki.yukisu.ui.kit.YukiSection
import org.rouyashiki.yukisu.ui.kit.YukiSectionDivider
import org.rouyashiki.yukisu.ui.kit.YukiShapes
import org.rouyashiki.yukisu.ui.kit.YukiSlider
import org.rouyashiki.yukisu.ui.kit.YukiSwitchItem
import org.rouyashiki.yukisu.ui.kit.YukiTopBarBackButton
import org.rouyashiki.yukisu.ui.kit.canUseCouiDisplayEffects
import org.rouyashiki.yukisu.ui.kit.supportsCouiFloatingEffects
import org.rouyashiki.yukisu.ui.kit.yukiFlowingHalo
import org.rouyashiki.yukisu.ui.kit.yukiVerticalScroll
import org.rouyashiki.yukisu.ui.motion.YukiExpandableContent
import org.rouyashiki.yukisu.ui.theme.HaloPalette
import org.rouyashiki.yukisu.ui.theme.LocalYukiExtendedColors
import org.rouyashiki.yukisu.ui.theme.LocalYukiVisualEffects
import org.rouyashiki.yukisu.ui.theme.ThemeConfig
import org.rouyashiki.yukisu.ui.theme.saveAnimationBlurEnabled
import org.rouyashiki.yukisu.ui.theme.saveCardHaloEnabled
import org.rouyashiki.yukisu.ui.theme.saveCardHaloPalette
import org.rouyashiki.yukisu.ui.theme.saveCardHaloSpeed
import org.rouyashiki.yukisu.ui.theme.saveCardHaloThickness
import org.rouyashiki.yukisu.ui.theme.saveContourGlowEnabled
import org.rouyashiki.yukisu.ui.theme.saveVisualBlurEnabled
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Destination<RootGraph>
@Composable
fun VisualEffectsScreen(navigator: DestinationsNavigator) {
    val context = LocalContext.current
    val scrollState = rememberScrollState()
    val visualEffects = LocalYukiVisualEffects.current

    YukiPageScaffold(
        topBar = {
            YukiCompactTopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.visual_effects_title),
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                    )
                },
                navigationIcon = { YukiTopBarBackButton(onBack = { navigator.popBackStack() }) },
                windowInsets = WindowInsets.safeDrawing.only(
                    WindowInsetsSides.Top + WindowInsetsSides.Horizontal,
                ),
            )
        },
        contentWindowInsets = WindowInsets.safeDrawing.only(
            WindowInsetsSides.Top + WindowInsetsSides.Horizontal,
        ),
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .yukiVerticalScroll(scrollState)
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .padding(top = 8.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            YukiSection {
                YukiSwitchItem(
                    title = stringResource(R.string.visual_blur_title),
                    summary = stringResource(R.string.visual_blur_summary),
                    checked = ThemeConfig.visualBlurEnabled,
                    position = YukiItemPosition.First,
                    onCheckedChange = { context.saveVisualBlurEnabled(it) },
                )
                YukiSectionDivider(hasLeadingIcon = false)
                YukiSwitchItem(
                    title = stringResource(R.string.contour_glow_title),
                    summary = stringResource(R.string.contour_glow_summary),
                    checked = ThemeConfig.contourGlowEnabled,
                    position = YukiItemPosition.Middle,
                    onCheckedChange = { context.saveContourGlowEnabled(it) },
                )
                YukiControlGroup(
                    position = YukiItemPosition.Last,
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 18.dp),
                ) {
                    VisualEffectsLivePreview(
                        blurEnabled = visualEffects.visualBlurEnabled,
                        contourEnabled = visualEffects.contourGlowEnabled,
                    )
                }
            }

            YukiSection {
                YukiSwitchItem(
                    title = stringResource(R.string.animation_blur_title),
                    summary = stringResource(R.string.animation_blur_summary),
                    checked = ThemeConfig.animationBlurEnabled,
                    position = YukiItemPosition.Only,
                    onCheckedChange = { context.saveAnimationBlurEnabled(it) },
                )
            }

            CardHaloSettingsSection(
                enabled = visualEffects.cardHaloEnabled,
                palette = visualEffects.cardHaloPalette,
                speed = visualEffects.cardHaloSpeed,
                thickness = visualEffects.cardHaloThickness,
                onEnabledChange = { context.saveCardHaloEnabled(it) },
                onPaletteChange = { context.saveCardHaloPalette(it) },
                onSpeedChange = { context.saveCardHaloSpeed(it) },
                onThicknessChange = { context.saveCardHaloThickness(it) },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CardHaloSettingsSection(
    enabled: Boolean,
    palette: HaloPalette,
    speed: Float,
    thickness: Float,
    onEnabledChange: (Boolean) -> Unit,
    onPaletteChange: (HaloPalette) -> Unit,
    onSpeedChange: (Float) -> Unit,
    onThicknessChange: (Float) -> Unit,
) {
    val dark = CouiTheme.isDark
    val colors = CouiTheme.colorScheme
    val extendedColors = LocalYukiExtendedColors.current

    YukiSection(title = stringResource(R.string.card_halo_section_title)) {
        YukiSwitchItem(
            title = stringResource(R.string.card_halo_enable_title),
            summary = stringResource(R.string.card_halo_enable_summary),
            checked = enabled,
            position = if (enabled) YukiItemPosition.First else YukiItemPosition.Only,
            onCheckedChange = onEnabledChange,
        )

        YukiExpandableContent(visible = enabled, large = true) {
            Column {
                YukiSectionDivider(hasLeadingIcon = false)
                YukiControlGroup(
                    position = YukiItemPosition.Middle,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                ) {
                    Text(
                        text = stringResource(R.string.card_halo_palette_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Medium,
                        color = colors.onSurface,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.card_halo_palette_summary),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        HaloPalette.entries.forEach { option ->
                            val selected = option == palette
                            val interaction = remember { MutableInteractionSource() }
                            val label = when (option) {
                                HaloPalette.Dynamic -> stringResource(R.string.card_halo_palette_dynamic)
                                HaloPalette.Gemini -> stringResource(R.string.card_halo_palette_gemini)
                                HaloPalette.Aurora -> stringResource(R.string.card_halo_palette_aurora)
                                HaloPalette.Vibrant -> stringResource(R.string.card_halo_palette_vibrant)
                                HaloPalette.Neon -> stringResource(R.string.card_halo_palette_neon)
                                HaloPalette.Theme -> stringResource(R.string.card_halo_palette_theme)
                                HaloPalette.Status -> stringResource(R.string.card_halo_palette_status)
                            }
                            val chipBg = if (selected) {
                                colors.accent.copy(alpha = if (dark) 0.24f else 0.14f)
                            } else {
                                if (dark) Color(0x18FFFFFF) else Color(0x0A000000)
                            }
                            val chipBorder = if (selected) {
                                BorderStroke(1.2.dp, colors.controlAccent)
                            } else {
                                BorderStroke(0.75.dp, if (dark) Color(0x26FFFFFF) else Color(0x1A000000))
                            }
                            Row(
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 36.dp)
                                    .clip(CouiCapsuleShape)
                                    .background(chipBg)
                                    .border(chipBorder, CouiCapsuleShape)
                                    .couiButtonFeedback(dark, interaction)
                                    .selectable(
                                        selected = selected,
                                        interactionSource = interaction,
                                        indication = null,
                                        role = Role.RadioButton,
                                        onClick = { onPaletteChange(option) },
                                    )
                                    .padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                HaloPaletteSwatch(
                                    palette = option,
                                    themeAccent = colors.accent,
                                    statusAccent = extendedColors.info,
                                    secondaryStatusAccent = extendedColors.success,
                                    size = 14.dp,
                                )
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (selected) colors.onSurface else colors.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }

                YukiSectionDivider(hasLeadingIcon = false)
                YukiControlGroup(
                    position = YukiItemPosition.Middle,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.card_halo_speed_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.onSurface,
                        )
                        val speedLabel = if ((speed * 100f).roundToInt() % 10 == 0) {
                            String.format(Locale.US, "%.1fx", speed)
                        } else {
                            String.format(Locale.US, "%.2fx", speed)
                        }
                        Text(
                            text = speedLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.accentOnSurface,
                        )
                    }
                    YukiSlider(
                        value = speed,
                        onValueChange = { raw ->
                            val snapped = (raw * 20f).roundToInt() / 20f
                            onSpeedChange(snapped)
                        },
                        valueRange = 0.25f..2.0f,
                        steps = 34,
                        showTickMarks = false,
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.card_halo_thickness_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.onSurface,
                        )
                        Text(
                            text = "${(thickness * 100f).roundToInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.accentOnSurface,
                        )
                    }
                    YukiSlider(
                        value = thickness,
                        onValueChange = { raw ->
                            val snapped = (raw * 20f).roundToInt() / 20f
                            onThicknessChange(snapped)
                        },
                        valueRange = 0.25f..2.0f,
                        steps = 34,
                        showTickMarks = false,
                    )
                }

                YukiSectionDivider(hasLeadingIcon = false)
                YukiControlGroup(
                    position = YukiItemPosition.Last,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
                ) {
                    val previewOuterShape = remember { CouiShape(20.dp, 3f) }
                    val previewCardShape = YukiShapes.cardCouiShape()
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(previewOuterShape)
                            .background(if (dark) Color(0xFF14161C) else Color(0xFFE7EAEF))
                            .padding(horizontal = 16.dp, vertical = 18.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .yukiFlowingHalo(
                                    shape = previewCardShape,
                                    enabled = true,
                                    palette = palette,
                                    speed = speed,
                                    thicknessScale = thickness,
                                    statusAccent = extendedColors.info,
                                    secondaryStatusAccent = extendedColors.success,
                                )
                                .clip(previewCardShape)
                                .background(extendedColors.infoContainer)
                                .padding(horizontal = 18.dp, vertical = 16.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CouiCapsuleShape)
                                        .background(extendedColors.info.copy(alpha = if (dark) 0.24f else 0.14f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    CouiIcon(
                                        imageVector = CouiIcons.Filled.ShieldCheck,
                                        contentDescription = null,
                                        tint = extendedColors.info,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                                Spacer(modifier = Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text(
                                            text = stringResource(R.string.home_working),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = extendedColors.onInfoContainer,
                                        )
                                        YukiBadge(
                                            text = stringResource(R.string.home_kernel_mode_lkm),
                                            containerColor = extendedColors.info.copy(alpha = if (dark) 0.26f else 0.14f),
                                            contentColor = extendedColors.info,
                                        )
                                        YukiBadge(
                                            text = stringResource(R.string.home_auth_signature_tag),
                                            containerColor = extendedColors.success.copy(alpha = if (dark) 0.26f else 0.14f),
                                            contentColor = extendedColors.success,
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = stringResource(R.string.card_halo_preview_subtitle),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = extendedColors.onInfoContainer.copy(alpha = 0.78f),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Interactive ColorOS 17 visual effects preview card showing live glass blur & contour glow
 * over a warm alpine sunset backdrop (reacting immediately to the Visual Blur & Contour Glow toggles).
 */
@Composable
private fun VisualEffectsLivePreview(
    blurEnabled: Boolean,
    contourEnabled: Boolean,
) {
    val previewShape = remember { CouiShape(20.dp, 3f) }
    val backdrop = rememberCouiBackdrop()
    val dark = CouiTheme.isDark

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(216.dp)
            .clip(previewShape),
    ) {
        // Vibrant alpine sunset backdrop layer recorded strictly as a sibling source (never self-sampled).
        Canvas(
            modifier = Modifier
                .matchParentSize()
                .couiBackdrop(backdrop),
        ) {
            val w = size.width
            val h = size.height
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF1F2764),
                        Color(0xFF4C3C78),
                        Color(0xFF9F584A),
                        Color(0xFF282046),
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(w, h),
                ),
            )
            // Warm sunlit peak silhouette
            val peak = Path().apply {
                moveTo(w * 0.14f, h)
                lineTo(w * 0.46f, h * 0.10f)
                lineTo(w * 0.54f, h * 0.24f)
                lineTo(w * 0.68f, h * 0.18f)
                lineTo(w * 0.94f, h)
                close()
            }
            drawPath(
                path = peak,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color(0xFFFFA95C),
                        Color(0xFFD96945),
                        Color(0xFF6B3E52),
                    ),
                    start = Offset(w * 0.45f, h * 0.10f),
                    end = Offset(w * 0.65f, h),
                ),
            )
            // Atmospheric glow orb
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x99FFD49E), Color.Transparent),
                    center = Offset(w * 0.48f, h * 0.22f),
                    radius = h * 0.55f,
                ),
                radius = h * 0.55f,
                center = Offset(w * 0.48f, h * 0.22f),
            )
        }

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Left square frosted glass status card
            PreviewGlassTile(
                backdrop = backdrop,
                shape = remember { CouiShape(24.dp, 3f) },
                blurEnabled = blurEnabled,
                contourEnabled = contourEnabled,
                dark = dark,
                modifier = Modifier
                    .weight(1.02f)
                    .fillMaxHeight(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CouiShape(12.dp, 2.5f))
                                .background(Color.White.copy(alpha = 0.28f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            CouiIcon(
                                imageVector = CouiIcons.Filled.ShieldCheck,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        CouiIcon(
                            imageVector = CouiIcons.Filled.WandSpark,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.76f)
                                .height(10.dp)
                                .clip(CouiCapsuleShape)
                                .background(Color.White.copy(alpha = 0.48f)),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.50f)
                                .height(8.dp)
                                .clip(CouiCapsuleShape)
                                .background(Color.White.copy(alpha = 0.30f)),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CouiIcon(
                            imageVector = CouiIcons.Filled.Grid,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.9f),
                            modifier = Modifier.size(18.dp),
                        )
                        CouiIcon(
                            imageVector = CouiIcons.Filled.ShieldKey,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp),
                        )
                        CouiIcon(
                            imageVector = CouiIcons.Filled.Setting,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.9f),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            // Right stacked capsule + two mini tiles
            Column(
                modifier = Modifier
                    .weight(1.08f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                PreviewGlassTile(
                    backdrop = backdrop,
                    shape = CouiShape(28.dp, 2f),
                    blurEnabled = blurEnabled,
                    contourEnabled = contourEnabled,
                    dark = dark,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(0.95f),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color.White),
                            contentAlignment = Alignment.Center,
                        ) {
                            CouiIcon(
                                imageVector = CouiIcons.Filled.Bluetooth,
                                contentDescription = null,
                                tint = CouiColor.Day.BLUE,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.75f)
                                    .height(9.dp)
                                    .clip(CouiCapsuleShape)
                                    .background(Color.White.copy(alpha = 0.48f)),
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.55f)
                                    .height(7.dp)
                                    .clip(CouiCapsuleShape)
                                    .background(Color.White.copy(alpha = 0.30f)),
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1.05f),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    PreviewGlassTile(
                        backdrop = backdrop,
                        shape = remember { CouiShape(20.dp, 3f) },
                        blurEnabled = blurEnabled,
                        contourEnabled = contourEnabled,
                        dark = dark,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            CouiIcon(
                                imageVector = CouiIcons.Filled.Sun,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(22.dp),
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "17",
                                color = Color.White,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }

                    PreviewGlassTile(
                        backdrop = backdrop,
                        shape = remember { CouiShape(20.dp, 3f) },
                        blurEnabled = blurEnabled,
                        contourEnabled = contourEnabled,
                        dark = dark,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    ) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .border(3.5.dp, Color.White.copy(alpha = 0.85f), CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                CouiIcon(
                                    imageVector = CouiIcons.Filled.Battery,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PreviewGlassTile(
    backdrop: CouiBackdrop,
    shape: CouiShape,
    blurEnabled: Boolean,
    contourEnabled: Boolean,
    dark: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    val surfaceModifier = when {
        blurEnabled && supportsCouiFloatingEffects() && canUseCouiDisplayEffects() -> {
            modifier.couiGlassPanel(
                backdrop = backdrop,
                shape = shape,
                dark = dark,
                material = CouiGlassPanelDefaults.material(dark = dark, themeTint = Color.Transparent),
                contourGlowEnabled = contourEnabled,
            )
        }
        blurEnabled && Build.VERSION.SDK_INT >= 33 && canUseCouiDisplayEffects() -> {
            val optical = rememberCouiMaterialEffect(
                mix = Color(0x55FFFFFF),
                blend = Color(0x33FFFFFF),
            )
            modifier
                .drawCouiBackdrop(
                    backdrop = backdrop,
                    shape = { shape },
                    effects = {
                        val blurPx = with(density) { 18.dp.toPx() }
                        padding = ceil(blurPx)
                        renderEffect = RenderEffect.createChainEffect(
                            optical,
                            RenderEffect.createBlurEffect(blurPx, blurPx, Shader.TileMode.CLAMP),
                        ).asComposeRenderEffect()
                    },
                )
                .then(
                    if (contourEnabled) {
                        Modifier.border(1.dp, Color.White.copy(alpha = 0.42f), shape)
                    } else {
                        Modifier
                    },
                )
        }
        else -> {
            modifier
                .clip(shape)
                .background(Color(0xCC24262E))
                .then(
                    if (contourEnabled) {
                        Modifier.border(1.dp, Color.White.copy(alpha = 0.35f), shape)
                    } else {
                        Modifier
                    },
                )
        }
    }
    Box(modifier = surfaceModifier, contentAlignment = Alignment.Center) {
        content()
    }
}
