package org.rouyashiki.yukisu.ui.screen.moreSettings

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.itos.coui.icon.Icon as CouiIcon
import com.itos.coui.icons.CouiIcons
import com.itos.coui.shape.CouiShape
import com.itos.coui.theme.CouiTheme
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import org.rouyashiki.yukisu.R
import org.rouyashiki.yukisu.ui.kit.YukiBadge
import org.rouyashiki.yukisu.ui.kit.YukiButton
import org.rouyashiki.yukisu.ui.kit.YukiButtonStyle
import org.rouyashiki.yukisu.ui.kit.YukiCollapsibleTopAppBar
import org.rouyashiki.yukisu.ui.kit.YukiControlGroup
import org.rouyashiki.yukisu.ui.kit.YukiDialog
import org.rouyashiki.yukisu.ui.kit.YukiInputDialog
import org.rouyashiki.yukisu.ui.kit.YukiItemPosition
import org.rouyashiki.yukisu.ui.kit.YukiListItem
import org.rouyashiki.yukisu.ui.kit.YukiPageScaffold
import org.rouyashiki.yukisu.ui.kit.YukiSection
import org.rouyashiki.yukisu.ui.kit.YukiSectionDivider
import org.rouyashiki.yukisu.ui.kit.YukiSegmentedControl
import org.rouyashiki.yukisu.ui.kit.YukiSingleChoiceDialog
import org.rouyashiki.yukisu.ui.kit.YukiSingleChoiceOption
import org.rouyashiki.yukisu.ui.kit.YukiSlider
import org.rouyashiki.yukisu.ui.kit.YukiSwitchItem
import org.rouyashiki.yukisu.ui.kit.YukiTopBarBackButton
import org.rouyashiki.yukisu.ui.kit.plus
import org.rouyashiki.yukisu.ui.kit.rememberYukiAppBarScrollBehavior
import org.rouyashiki.yukisu.ui.kit.rememberYukiCompensatedPadding
import org.rouyashiki.yukisu.ui.kit.yukiCardOutlineStroke
import org.rouyashiki.yukisu.ui.kit.yukiVerticalScroll
import org.rouyashiki.yukisu.ui.motion.YukiExpandableContent
import org.rouyashiki.yukisu.ui.theme.CardConfig
import org.rouyashiki.yukisu.ui.theme.CardCornerStyle
import org.rouyashiki.yukisu.ui.theme.DefaultStartTab
import org.rouyashiki.yukisu.ui.theme.HomeCardOrder
import org.rouyashiki.yukisu.ui.theme.LayoutDensity
import org.rouyashiki.yukisu.ui.theme.LocalYukiExtendedColors
import org.rouyashiki.yukisu.ui.theme.LocalYukiPersonalization
import org.rouyashiki.yukisu.ui.theme.NavBarStyle
import org.rouyashiki.yukisu.ui.theme.PersonalizationManager
import org.rouyashiki.yukisu.ui.theme.UiPersonalizationConfig
import org.rouyashiki.yukisu.ui.theme.formatKernelVersionText
import kotlin.math.roundToInt

private val PreviewStageShape = CouiShape(20.dp, 3f)
private const val SAMPLE_RAW_KERNEL_VERSION = "v1.9.0-coui.10-g8a2f1c"

@Destination<RootGraph>
@Composable
fun PersonalizationScreen(
    navigator: DestinationsNavigator,
) {
    val context = LocalContext.current
    val scrollState = rememberScrollState()
    val scrollBehavior = rememberYukiAppBarScrollBehavior(scrollState)
    val config = LocalYukiPersonalization.current

    var showStartTabDialog by remember { mutableStateOf(false) }
    var showCustomTitleDialog by remember { mutableStateOf(false) }
    var customTitleDraft by remember { mutableStateOf("") }
    var showCustomSloganDialog by remember { mutableStateOf(false) }
    var customSloganDraft by remember { mutableStateOf("") }
    var showResetDialog by remember { mutableStateOf(false) }

    val startTabLabels = mapOf(
        DefaultStartTab.Home to stringResource(R.string.home),
        DefaultStartTab.Plugin to stringResource(R.string.plugin),
        DefaultStartTab.SuperUser to stringResource(R.string.superuser),
        DefaultStartTab.Module to stringResource(R.string.module),
        DefaultStartTab.Settings to stringResource(R.string.settings),
    )

    // Persistent COUI Dialogs (never wrapped in `if`)
    YukiSingleChoiceDialog(
        visible = showStartTabDialog,
        title = stringResource(R.string.personalization_start_tab_title),
        options = DefaultStartTab.entries.map { tab ->
            YukiSingleChoiceOption(
                value = tab,
                title = startTabLabels[tab] ?: tab.name,
            )
        },
        selectedValue = config.defaultStartTab,
        onSelect = { selected ->
            PersonalizationManager.update(context) { it.copy(defaultStartTab = selected) }
        },
        onDismissRequest = { showStartTabDialog = false },
    )

    YukiInputDialog(
        visible = showCustomTitleDialog,
        title = stringResource(R.string.personalization_home_custom_title),
        message = stringResource(R.string.personalization_home_custom_title_hint),
        placeholder = stringResource(R.string.home_working),
        value = customTitleDraft,
        onValueChange = { customTitleDraft = it },
        onConfirm = {
            PersonalizationManager.update(context) { it.copy(customHomeTitle = customTitleDraft) }
            showCustomTitleDialog = false
        },
        onDismissRequest = { showCustomTitleDialog = false },
    )

    YukiInputDialog(
        visible = showCustomSloganDialog,
        title = stringResource(R.string.personalization_home_custom_slogan),
        message = stringResource(R.string.personalization_home_custom_slogan_hint),
        placeholder = stringResource(R.string.personalization_home_custom_slogan_hint),
        value = customSloganDraft,
        onValueChange = { customSloganDraft = it },
        onConfirm = {
            PersonalizationManager.update(context) { it.copy(customHomeSlogan = customSloganDraft) }
            showCustomSloganDialog = false
        },
        onDismissRequest = { showCustomSloganDialog = false },
    )

    YukiDialog(
        visible = showResetDialog,
        title = stringResource(R.string.personalization_reset_confirm_title),
        message = stringResource(R.string.personalization_reset_confirm_message),
        confirmText = stringResource(R.string.personalization_reset_confirm_action),
        dismissText = stringResource(R.string.cancel),
        destructive = true,
        onConfirm = {
            PersonalizationManager.resetAll(context)
            showResetDialog = false
            Toast.makeText(context, R.string.personalization_reset_done, Toast.LENGTH_SHORT).show()
        },
        onDismissRequest = { showResetDialog = false },
    )

    YukiPageScaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            YukiCollapsibleTopAppBar(
                title = stringResource(R.string.custom_settings),
                navigationIcon = { YukiTopBarBackButton(onBack = { navigator.popBackStack() }) },
                scrollBehavior = scrollBehavior,
            )
        },
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
    ) { paddingValues ->
        val contentPadding = rememberYukiCompensatedPadding(scrollBehavior, paddingValues)
        val listContentPadding = contentPadding.plus(top = 8.dp, bottom = 36.dp)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .yukiVerticalScroll(scrollState, scrollBehavior = scrollBehavior)
                .padding(listContentPadding)
                .consumeWindowInsets(paddingValues),
        ) {
            // Top Live Interactive Preview
            YukiSection(
                title = stringResource(R.string.personalization_preview_title),
                footer = stringResource(R.string.personalization_preview_subtitle),
            ) {
                YukiControlGroup(
                    position = YukiItemPosition.Only,
                    contentPadding = PaddingValues(14.dp),
                ) {
                    PersonalizationLivePreview(config = config)
                }
            }

            // A. Global Style & Structure
            GlobalLayoutSection(
                config = config,
                currentStartTabLabel = startTabLabels[config.defaultStartTab]
                    ?: stringResource(R.string.home),
                onCardCornerChange = { style ->
                    PersonalizationManager.update(context) { it.copy(cardCornerStyle = style) }
                },
                onLayoutDensityChange = { density ->
                    PersonalizationManager.update(context) { it.copy(layoutDensity = density) }
                },
                onCardOutlineChange = { enabled ->
                    PersonalizationManager.update(context) { it.copy(showCardOutline = enabled) }
                },
                onNavBarStyleChange = { style ->
                    PersonalizationManager.update(context) { it.copy(navBarStyle = style) }
                },
                onOpenStartTabPicker = { showStartTabDialog = true },
            )

            // B. Home Customization
            HomeCustomizationSection(
                config = config,
                onEditCustomTitle = {
                    customTitleDraft = config.customHomeTitle
                    showCustomTitleDialog = true
                },
                onEditCustomSlogan = {
                    customSloganDraft = config.customHomeSlogan
                    showCustomSloganDialog = true
                },
                onCardOrderChange = { order ->
                    PersonalizationManager.update(context) { it.copy(homeCardOrder = order) }
                },
                onUpdate = { transform -> PersonalizationManager.update(context, transform) },
            )

            // B2. Home System Info Card Fine-Grained Controls
            HomeInfoItemsSection(
                config = config,
                onUpdate = { transform -> PersonalizationManager.update(context, transform) },
            )

            // C. Module Page Display
            ModuleDisplaySection(
                config = config,
                onUpdate = { transform -> PersonalizationManager.update(context, transform) },
            )

            // D. SuperUser Page Display
            SuperUserDisplaySection(
                config = config,
                onUpdate = { transform -> PersonalizationManager.update(context, transform) },
            )

            // E. Reset All Personalization
            Spacer(modifier = Modifier.height(20.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            ) {
                YukiButton(
                    onClick = { showResetDialog = true },
                    modifier = Modifier.fillMaxWidth(),
                    style = YukiButtonStyle.Destructive,
                ) {
                    Text(stringResource(R.string.personalization_reset_all))
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PersonalizationLivePreview(
    config: UiPersonalizationConfig,
) {
    val dark = CouiTheme.isDark
    val colors = CouiTheme.colorScheme
    val extendedColors = LocalYukiExtendedColors.current
    val cardShape = config.cardCornerStyle.cardShape
    val mediumShape = config.cardCornerStyle.mediumShape
    val density = config.layoutDensity
    val outlineStroke = yukiCardOutlineStroke()
    val cardAlpha = if (CardConfig.isCustomBackgroundEnabled) {
        CardConfig.cardAlpha.coerceIn(0.18f, 1f)
    } else {
        1f
    }
    val stageBg = if (dark) Color(0xFF14161A) else Color(0xFFE9ECF1)
    val cardBorderMod = if (outlineStroke != null) Modifier.border(outlineStroke, cardShape) else Modifier
    val mediumBorderMod = if (outlineStroke != null) Modifier.border(outlineStroke, mediumShape) else Modifier

    val previewStatusCard: @Composable () -> Unit = {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(cardShape)
                .background(extendedColors.infoContainer.copy(alpha = extendedColors.infoContainer.alpha * cardAlpha))
                .then(cardBorderMod)
                .padding(
                    horizontal = (density.homeStatusHorizontalPadding - 4.dp).coerceAtLeast(12.dp),
                    vertical = (density.homeStatusVerticalPadding - 4.dp).coerceAtLeast(10.dp),
                ),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(extendedColors.info.copy(alpha = if (dark) 0.24f else 0.15f)),
                    contentAlignment = Alignment.Center,
                ) {
                    CouiIcon(
                        imageVector = CouiIcons.Filled.ShieldCheck,
                        contentDescription = null,
                        tint = extendedColors.info,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        itemVerticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = config.customHomeTitle.ifBlank { stringResource(R.string.home_working) },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = extendedColors.onInfoContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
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
                    if (config.customHomeSlogan.isNotBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = config.customHomeSlogan,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            color = extendedColors.onInfoContainer.copy(alpha = 0.88f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (!config.isHideVersion) {
                        Spacer(modifier = Modifier.height(2.dp))
                        val formattedVer = formatKernelVersionText(
                            SAMPLE_RAW_KERNEL_VERSION,
                            config.isKernelSimpleMode,
                        )
                        Text(
                            text = "$formattedVer (12345)",
                            style = MaterialTheme.typography.labelSmall,
                            color = extendedColors.onInfoContainer.copy(alpha = 0.74f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }

    val showPreviewStats = !config.isSimpleMode && !config.isHideOtherInfo && config.showQuickStatsCard
    val previewStatsRow: @Composable () -> Unit = {
        YukiExpandableContent(visible = showPreviewStats) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy((density.sectionSpacing - 2.dp).coerceAtLeast(6.dp)),
            ) {
                PreviewMetricTile(
                    label = stringResource(R.string.superuser),
                    value = "12",
                    accent = extendedColors.info,
                    shape = cardShape,
                    outlineStroke = outlineStroke,
                    cardAlpha = cardAlpha,
                    density = density,
                    modifier = Modifier.weight(1f),
                )
                PreviewMetricTile(
                    label = stringResource(R.string.module),
                    value = "8",
                    accent = extendedColors.success,
                    shape = cardShape,
                    outlineStroke = outlineStroke,
                    cardAlpha = cardAlpha,
                    density = density,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(PreviewStageShape)
            .background(stageBg)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy((density.sectionSpacing - 2.dp).coerceAtLeast(6.dp)),
    ) {
        if (config.homeCardOrder == HomeCardOrder.StatsFirst) {
            previewStatsRow()
            previewStatusCard()
        } else {
            previewStatusCard()
            previewStatsRow()
        }

        // Mini Module card preview reflecting corner radius, density, outline, author/version, desc lines & tags
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(mediumShape)
                .background(colors.card.copy(alpha = colors.card.alpha * cardAlpha))
                .then(mediumBorderMod)
                .padding(
                    horizontal = (density.cardHorizontalPadding - 2.dp).coerceAtLeast(12.dp),
                    vertical = (density.cardVerticalPadding - 3.dp).coerceAtLeast(8.dp),
                ),
        ) {
            Text(
                text = stringResource(R.string.personalization_preview_module_name),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (config.showModuleAuthorAndVersion) {
                Text(
                    text = "v1.2.0 · YukiSU",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.personalization_preview_module_desc),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
                maxLines = config.moduleDescriptionMaxLines,
                overflow = TextOverflow.Ellipsis,
            )
            val hasTags = config.showModuleId || config.showModuleSize || config.showModuleRuntimeAndMountTags
            if (!config.isHideTagRow && hasTags) {
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (config.showModuleId) {
                        YukiBadge(text = "sample_mod")
                    }
                    if (config.showModuleSize) {
                        YukiBadge(
                            text = "2.4 MB",
                            containerColor = colors.onSurfaceVariant.copy(alpha = if (dark) 0.18f else 0.10f),
                            contentColor = colors.onSurfaceVariant,
                        )
                    }
                    if (config.showModuleRuntimeAndMountTags) {
                        YukiBadge(
                            text = "Zygisk",
                            containerColor = extendedColors.successContainer,
                            contentColor = extendedColors.onSuccessContainer,
                        )
                    }
                }
            }
        }

        // Mini Bottom NavBar preview reflecting Icon+Label vs Icon-Only & badge dot visibility
        val navBg = if (dark) Color(0xFF202227) else Color.White
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(CircleShape)
                .background(navBg)
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PreviewMiniNavItem(
                icon = Icons.Filled.Home,
                label = stringResource(R.string.home),
                selected = true,
                showLabel = config.navBarStyle.showLabels,
                showDot = false,
            )
            PreviewMiniNavItem(
                icon = CouiIcons.Filled.ShieldUser,
                label = stringResource(R.string.superuser),
                selected = false,
                showLabel = config.navBarStyle.showLabels,
                showDot = !config.isHideOtherInfo,
            )
            PreviewMiniNavItem(
                icon = CouiIcons.Filled.Grid,
                label = stringResource(R.string.module),
                selected = false,
                showLabel = config.navBarStyle.showLabels,
                showDot = !config.isHideOtherInfo,
            )
            PreviewMiniNavItem(
                icon = CouiIcons.Filled.Setting,
                label = stringResource(R.string.settings),
                selected = false,
                showLabel = config.navBarStyle.showLabels,
                showDot = false,
            )
        }
    }
}

@Composable
private fun PreviewMetricTile(
    label: String,
    value: String,
    accent: Color,
    shape: CouiShape,
    outlineStroke: BorderStroke?,
    cardAlpha: Float,
    density: LayoutDensity,
    modifier: Modifier = Modifier,
) {
    val colors = CouiTheme.colorScheme
    Row(
        modifier = modifier
            .clip(shape)
            .background(colors.card.copy(alpha = colors.card.alpha * cardAlpha))
            .then(if (outlineStroke != null) Modifier.border(outlineStroke, shape) else Modifier)
            .padding(
                horizontal = (density.cardHorizontalPadding - 4.dp).coerceAtLeast(10.dp),
                vertical = (density.cardVerticalPadding - 4.dp).coerceAtLeast(8.dp),
            ),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = colors.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = accent,
        )
    }
}

@Composable
private fun PreviewMiniNavItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    selected: Boolean,
    showLabel: Boolean,
    showDot: Boolean,
) {
    val colors = CouiTheme.colorScheme
    val fg = if (selected) colors.accentOnSurface else colors.onSurfaceVariant
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            CouiIcon(
                imageVector = icon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(18.dp),
            )
            if (showDot) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(colors.controlAccent),
                )
            }
        }
        if (showLabel) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                color = fg,
                fontSize = 9.sp,
                lineHeight = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun GlobalLayoutSection(
    config: UiPersonalizationConfig,
    currentStartTabLabel: String,
    onCardCornerChange: (CardCornerStyle) -> Unit,
    onLayoutDensityChange: (LayoutDensity) -> Unit,
    onCardOutlineChange: (Boolean) -> Unit,
    onNavBarStyleChange: (NavBarStyle) -> Unit,
    onOpenStartTabPicker: () -> Unit,
) {
    val colors = CouiTheme.colorScheme
    val cornerStyles = CardCornerStyle.entries
    val densityOptions = LayoutDensity.entries
    val navBarStyles = NavBarStyle.entries

    YukiSection(title = stringResource(R.string.personalization_section_global)) {
        YukiControlGroup(position = YukiItemPosition.First) {
            Text(
                text = stringResource(R.string.personalization_card_corner_title),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Medium,
                color = colors.onSurface,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = stringResource(R.string.personalization_card_corner_summary),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(10.dp))
            YukiSegmentedControl(
                labels = listOf(
                    stringResource(R.string.personalization_corner_compact),
                    stringResource(R.string.personalization_corner_standard),
                    stringResource(R.string.personalization_corner_soft),
                ),
                selectedIndex = cornerStyles.indexOf(config.cardCornerStyle).coerceAtLeast(0),
                onSelected = { idx -> onCardCornerChange(cornerStyles[idx]) },
                small = true,
            )
        }

        YukiSectionDivider()

        YukiControlGroup {
            Text(
                text = stringResource(R.string.personalization_density_title),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Medium,
                color = colors.onSurface,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = stringResource(R.string.personalization_density_summary),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(10.dp))
            YukiSegmentedControl(
                labels = listOf(
                    stringResource(R.string.personalization_density_compact),
                    stringResource(R.string.personalization_density_standard),
                    stringResource(R.string.personalization_density_comfortable),
                ),
                selectedIndex = densityOptions.indexOf(config.layoutDensity).coerceAtLeast(0),
                onSelected = { idx -> onLayoutDensityChange(densityOptions[idx]) },
                small = true,
            )
        }

        YukiSectionDivider(hasLeadingIcon = true)

        YukiSwitchItem(
            icon = CouiIcons.Outlined.LayoutSpliced,
            title = stringResource(R.string.personalization_card_outline_title),
            summary = stringResource(R.string.personalization_card_outline_summary),
            checked = config.showCardOutline,
            onCheckedChange = onCardOutlineChange,
        )

        YukiSectionDivider()

        YukiControlGroup {
            Text(
                text = stringResource(R.string.personalization_navbar_style_title),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Medium,
                color = colors.onSurface,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = stringResource(R.string.personalization_navbar_style_summary),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(10.dp))
            YukiSegmentedControl(
                labels = listOf(
                    stringResource(R.string.personalization_navbar_icon_label),
                    stringResource(R.string.personalization_navbar_icon_only),
                ),
                selectedIndex = navBarStyles.indexOf(config.navBarStyle).coerceAtLeast(0),
                onSelected = { idx -> onNavBarStyleChange(navBarStyles[idx]) },
                small = true,
            )
        }

        YukiSectionDivider(hasLeadingIcon = true)

        YukiListItem(
            icon = CouiIcons.Filled.MultiPhone,
            title = stringResource(R.string.personalization_start_tab_title),
            subtitle = stringResource(R.string.personalization_start_tab_summary),
            value = currentStartTabLabel,
            position = YukiItemPosition.Last,
            onClick = onOpenStartTabPicker,
        )
    }
}

@Composable
private fun HomeCustomizationSection(
    config: UiPersonalizationConfig,
    onEditCustomTitle: () -> Unit,
    onEditCustomSlogan: () -> Unit,
    onCardOrderChange: (HomeCardOrder) -> Unit,
    onUpdate: ((UiPersonalizationConfig) -> UiPersonalizationConfig) -> Unit,
) {
    val colors = CouiTheme.colorScheme
    val orders = HomeCardOrder.entries
    val showIndividualLinkToggles = !config.isSimpleMode && !config.isHideLinkCard

    YukiSection(title = stringResource(R.string.personalization_section_home)) {
        YukiListItem(
            icon = CouiIcons.Filled.Pen,
            title = stringResource(R.string.personalization_home_custom_title),
            subtitle = config.customHomeTitle.ifBlank {
                stringResource(R.string.personalization_home_custom_title_default)
            },
            position = YukiItemPosition.First,
            onClick = onEditCustomTitle,
        )

        YukiSectionDivider(hasLeadingIcon = true)

        YukiListItem(
            icon = CouiIcons.Outlined.Pen,
            title = stringResource(R.string.personalization_home_custom_slogan),
            subtitle = config.customHomeSlogan.ifBlank {
                stringResource(R.string.personalization_home_custom_slogan_default)
            },
            onClick = onEditCustomSlogan,
        )

        YukiSectionDivider()

        YukiControlGroup {
            Text(
                text = stringResource(R.string.personalization_home_card_order_title),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Medium,
                color = colors.onSurface,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = stringResource(R.string.personalization_home_card_order_summary),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(10.dp))
            YukiSegmentedControl(
                labels = listOf(
                    stringResource(R.string.personalization_home_order_standard),
                    stringResource(R.string.personalization_home_order_info_first),
                    stringResource(R.string.personalization_home_order_stats_first),
                ),
                selectedIndex = orders.indexOf(config.homeCardOrder).coerceAtLeast(0),
                onSelected = { idx -> onCardOrderChange(orders[idx]) },
                small = true,
            )
        }

        YukiSectionDivider(hasLeadingIcon = true)

        YukiSwitchItem(
            icon = CouiIcons.Filled.GridSliders,
            title = stringResource(R.string.simple_mode),
            summary = stringResource(R.string.simple_mode_summary),
            checked = config.isSimpleMode,
            onCheckedChange = { enabled -> onUpdate { it.copy(isSimpleMode = enabled) } },
        )

        YukiSectionDivider(hasLeadingIcon = true)

        YukiSwitchItem(
            icon = CouiIcons.Filled.ShieldFlash,
            title = stringResource(R.string.kernel_simple_kernel),
            summary = stringResource(R.string.kernel_simple_kernel_summary),
            checked = config.isKernelSimpleMode,
            onCheckedChange = { enabled -> onUpdate { it.copy(isKernelSimpleMode = enabled) } },
        )

        YukiSectionDivider(hasLeadingIcon = true)

        YukiSwitchItem(
            icon = CouiIcons.Filled.SquareEyeClosed,
            title = stringResource(R.string.hide_kernel_kernelsu_version),
            summary = stringResource(R.string.hide_kernel_kernelsu_version_summary),
            checked = config.isHideVersion,
            onCheckedChange = { enabled -> onUpdate { it.copy(isHideVersion = enabled) } },
        )

        YukiSectionDivider(hasLeadingIcon = true)

        YukiSwitchItem(
            icon = CouiIcons.Filled.SquareEyeClosed,
            title = stringResource(R.string.hide_other_info),
            summary = stringResource(R.string.hide_other_info_summary),
            checked = config.isHideOtherInfo,
            onCheckedChange = { enabled -> onUpdate { it.copy(isHideOtherInfo = enabled) } },
        )

        YukiSectionDivider(hasLeadingIcon = true)

        YukiSwitchItem(
            icon = CouiIcons.Filled.Grid,
            title = stringResource(R.string.personalization_home_show_quick_stats),
            summary = stringResource(R.string.personalization_home_show_quick_stats_summary),
            checked = config.showQuickStatsCard,
            enabled = !config.isSimpleMode && !config.isHideOtherInfo,
            onCheckedChange = { enabled -> onUpdate { it.copy(showQuickStatsCard = enabled) } },
        )

        YukiSectionDivider(hasLeadingIcon = true)

        YukiSwitchItem(
            icon = CouiIcons.Filled.Info,
            title = stringResource(R.string.personalization_home_hide_lkm_banner),
            summary = stringResource(R.string.personalization_home_hide_lkm_banner_summary),
            checked = config.hideLkmUpdateBanner,
            onCheckedChange = { enabled -> onUpdate { it.copy(hideLkmUpdateBanner = enabled) } },
        )

        YukiSectionDivider(hasLeadingIcon = true)

        YukiSwitchItem(
            icon = CouiIcons.Filled.SquareEyeClosed,
            title = stringResource(R.string.hide_link_card),
            summary = stringResource(R.string.hide_link_card_summary),
            checked = config.isHideLinkCard,
            enabled = !config.isSimpleMode,
            position = if (showIndividualLinkToggles) YukiItemPosition.Middle else YukiItemPosition.Last,
            onCheckedChange = { enabled -> onUpdate { it.copy(isHideLinkCard = enabled) } },
        )

        YukiExpandableContent(visible = showIndividualLinkToggles) {
            Column {
                YukiSectionDivider(hasLeadingIcon = true)
                YukiSwitchItem(
                    icon = CouiIcons.Filled.WandSpark,
                    title = stringResource(R.string.personalization_home_hide_vision_card),
                    summary = stringResource(R.string.personalization_home_hide_vision_card_summary),
                    checked = config.hideVisionCard,
                    onCheckedChange = { enabled -> onUpdate { it.copy(hideVisionCard = enabled) } },
                )

                YukiSectionDivider(hasLeadingIcon = true)
                YukiSwitchItem(
                    icon = CouiIcons.Filled.CloudLink,
                    title = stringResource(R.string.personalization_home_hide_donate_card),
                    summary = stringResource(R.string.personalization_home_hide_donate_card_summary),
                    checked = config.hideDonateCard,
                    position = YukiItemPosition.Last,
                    onCheckedChange = { enabled -> onUpdate { it.copy(hideDonateCard = enabled) } },
                )
            }
        }
    }
}

@Composable
private fun HomeInfoItemsSection(
    config: UiPersonalizationConfig,
    onUpdate: ((UiPersonalizationConfig) -> UiPersonalizationConfig) -> Unit,
) {
    YukiSection(title = stringResource(R.string.personalization_section_home_info)) {
        YukiSwitchItem(
            icon = CouiIcons.Filled.ShieldFlash,
            title = stringResource(R.string.personalization_home_info_hide_kernel),
            checked = config.hideKernelReleaseInfo,
            position = YukiItemPosition.First,
            onCheckedChange = { enabled -> onUpdate { it.copy(hideKernelReleaseInfo = enabled) } },
        )
        YukiSectionDivider(hasLeadingIcon = true)
        YukiSwitchItem(
            icon = CouiIcons.Filled.PhoneStack,
            title = stringResource(R.string.personalization_home_info_hide_android),
            checked = config.hideAndroidVersionInfo,
            enabled = !config.isSimpleMode,
            onCheckedChange = { enabled -> onUpdate { it.copy(hideAndroidVersionInfo = enabled) } },
        )
        YukiSectionDivider(hasLeadingIcon = true)
        YukiSwitchItem(
            icon = CouiIcons.Filled.Phone,
            title = stringResource(R.string.personalization_home_info_hide_device),
            checked = config.hideDeviceModelInfo,
            onCheckedChange = { enabled -> onUpdate { it.copy(hideDeviceModelInfo = enabled) } },
        )
        YukiSectionDivider(hasLeadingIcon = true)
        YukiSwitchItem(
            icon = CouiIcons.Filled.SettingDetail,
            title = stringResource(R.string.personalization_home_info_hide_manager),
            checked = config.hideManagerVersionInfo,
            onCheckedChange = { enabled -> onUpdate { it.copy(hideManagerVersionInfo = enabled) } },
        )
        YukiSectionDivider(hasLeadingIcon = true)
        YukiSwitchItem(
            icon = CouiIcons.Filled.GridSliders,
            title = stringResource(R.string.personalization_home_info_hide_ksud),
            checked = config.hideKsudInfo,
            onCheckedChange = { enabled -> onUpdate { it.copy(hideKsudInfo = enabled) } },
        )
        YukiSectionDivider(hasLeadingIcon = true)
        YukiSwitchItem(
            icon = CouiIcons.Filled.CloudLink,
            title = stringResource(R.string.personalization_home_info_hide_working_mode),
            checked = config.hideWorkingModeInfo,
            enabled = !config.isSimpleMode,
            onCheckedChange = { enabled -> onUpdate { it.copy(hideWorkingModeInfo = enabled) } },
        )
        YukiSectionDivider(hasLeadingIcon = true)
        YukiSwitchItem(
            icon = CouiIcons.Filled.ShieldCheck,
            title = stringResource(R.string.personalization_home_info_hide_selinux),
            checked = config.hideSelinuxInfo,
            onCheckedChange = { enabled -> onUpdate { it.copy(hideSelinuxInfo = enabled) } },
        )
        YukiSectionDivider(hasLeadingIcon = true)
        YukiSwitchItem(
            icon = CouiIcons.Filled.PrivacyLock,
            title = stringResource(R.string.hide_seccomp_status),
            summary = stringResource(R.string.hide_seccomp_status_summary),
            checked = config.isHideSeccompStatus,
            onCheckedChange = { enabled -> onUpdate { it.copy(isHideSeccompStatus = enabled) } },
        )
        YukiSectionDivider(hasLeadingIcon = true)
        YukiSwitchItem(
            icon = CouiIcons.Filled.Lab,
            title = stringResource(R.string.hide_zygisk_implement),
            summary = stringResource(R.string.hide_zygisk_implement_summary),
            checked = config.isHideZygiskImplement,
            enabled = !config.isSimpleMode,
            onCheckedChange = { enabled -> onUpdate { it.copy(isHideZygiskImplement = enabled) } },
        )
        YukiSectionDivider(hasLeadingIcon = true)
        YukiSwitchItem(
            icon = CouiIcons.Filled.Grid,
            title = stringResource(R.string.hide_meta_module_implement),
            summary = stringResource(R.string.hide_meta_module_implement_summary),
            checked = config.isHideMetaModuleImplement,
            enabled = !config.isSimpleMode,
            position = YukiItemPosition.Last,
            onCheckedChange = { enabled -> onUpdate { it.copy(isHideMetaModuleImplement = enabled) } },
        )
    }
}

@Composable
private fun ModuleDisplaySection(
    config: UiPersonalizationConfig,
    onUpdate: ((UiPersonalizationConfig) -> UiPersonalizationConfig) -> Unit,
) {
    val colors = CouiTheme.colorScheme

    YukiSection(title = stringResource(R.string.personalization_section_module)) {
        YukiSwitchItem(
            icon = CouiIcons.Filled.Info,
            title = stringResource(R.string.show_more_module_info),
            summary = stringResource(R.string.show_more_module_info_summary),
            checked = config.showMoreModuleInfo,
            position = YukiItemPosition.First,
            onCheckedChange = { enabled -> onUpdate { it.copy(showMoreModuleInfo = enabled) } },
        )

        YukiSectionDivider(hasLeadingIcon = true)

        YukiControlGroup {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CouiIcon(
                    imageVector = CouiIcons.Filled.BookOpen,
                    contentDescription = null,
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.settings_module_description_max_lines),
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.onSurface,
                    )
                    Text(
                        text = stringResource(R.string.settings_module_description_max_lines_summary),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "${config.moduleDescriptionMaxLines} ${stringResource(R.string.unit_lines)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.accentOnSurface,
                )
            }
            YukiSlider(
                value = config.moduleDescriptionMaxLines.toFloat(),
                onValueChange = { raw ->
                    val lines = raw.roundToInt().coerceIn(
                        UiPersonalizationConfig.MIN_MODULE_DESCRIPTION_LINES,
                        UiPersonalizationConfig.MAX_MODULE_DESCRIPTION_LINES,
                    )
                    if (lines != config.moduleDescriptionMaxLines) {
                        onUpdate { it.copy(moduleDescriptionMaxLines = lines) }
                    }
                },
                valueRange = UiPersonalizationConfig.MIN_MODULE_DESCRIPTION_LINES.toFloat()..
                    UiPersonalizationConfig.MAX_MODULE_DESCRIPTION_LINES.toFloat(),
                steps = UiPersonalizationConfig.MAX_MODULE_DESCRIPTION_LINES -
                    UiPersonalizationConfig.MIN_MODULE_DESCRIPTION_LINES - 1,
            )
        }

        YukiSectionDivider(hasLeadingIcon = true)

        YukiSwitchItem(
            icon = CouiIcons.Filled.BookOpen,
            title = stringResource(R.string.personalization_module_show_author_version),
            summary = stringResource(R.string.personalization_module_show_author_version_summary),
            checked = config.showModuleAuthorAndVersion,
            onCheckedChange = { enabled -> onUpdate { it.copy(showModuleAuthorAndVersion = enabled) } },
        )

        YukiSectionDivider(hasLeadingIcon = true)

        YukiSwitchItem(
            icon = CouiIcons.Filled.SquareEyeClosed,
            title = stringResource(R.string.hide_tag_card),
            summary = stringResource(R.string.hide_tag_card_summary),
            checked = config.isHideTagRow,
            position = if (config.isHideTagRow) YukiItemPosition.Last else YukiItemPosition.Middle,
            onCheckedChange = { enabled -> onUpdate { it.copy(isHideTagRow = enabled) } },
        )

        YukiExpandableContent(visible = !config.isHideTagRow) {
            Column {
                YukiSectionDivider(hasLeadingIcon = true)
                YukiSwitchItem(
                    icon = CouiIcons.Filled.SettingDetail,
                    title = stringResource(R.string.personalization_module_show_id),
                    summary = stringResource(R.string.personalization_module_show_id_summary),
                    checked = config.showModuleId,
                    onCheckedChange = { enabled -> onUpdate { it.copy(showModuleId = enabled) } },
                )

                YukiSectionDivider(hasLeadingIcon = true)
                YukiSwitchItem(
                    icon = CouiIcons.Filled.Grid,
                    title = stringResource(R.string.personalization_module_show_size),
                    summary = stringResource(R.string.personalization_module_show_size_summary),
                    checked = config.showModuleSize,
                    onCheckedChange = { enabled -> onUpdate { it.copy(showModuleSize = enabled) } },
                )

                YukiSectionDivider(hasLeadingIcon = true)
                YukiSwitchItem(
                    icon = CouiIcons.Filled.Lab,
                    title = stringResource(R.string.personalization_module_show_runtime_mount),
                    summary = stringResource(R.string.personalization_module_show_runtime_mount_summary),
                    checked = config.showModuleRuntimeAndMountTags,
                    position = YukiItemPosition.Last,
                    onCheckedChange = { enabled -> onUpdate { it.copy(showModuleRuntimeAndMountTags = enabled) } },
                )
            }
        }
    }
}

@Composable
private fun SuperUserDisplaySection(
    config: UiPersonalizationConfig,
    onUpdate: ((UiPersonalizationConfig) -> UiPersonalizationConfig) -> Unit,
) {
    YukiSection(title = stringResource(R.string.personalization_section_superuser)) {
        YukiSwitchItem(
            icon = CouiIcons.Filled.SquareEyeClosed,
            title = stringResource(R.string.personalization_su_hide_package_name),
            summary = stringResource(R.string.personalization_su_hide_package_name_summary),
            checked = config.hideAppPackageName,
            position = YukiItemPosition.First,
            onCheckedChange = { enabled -> onUpdate { it.copy(hideAppPackageName = enabled) } },
        )

        YukiSectionDivider(hasLeadingIcon = true)

        YukiSwitchItem(
            icon = CouiIcons.Filled.ListFilter,
            title = stringResource(R.string.personalization_su_hide_category_bar),
            summary = stringResource(R.string.personalization_su_hide_category_bar_summary),
            checked = config.hideSuperUserCategoryBar,
            onCheckedChange = { enabled -> onUpdate { it.copy(hideSuperUserCategoryBar = enabled) } },
        )

        YukiSectionDivider(hasLeadingIcon = true)

        YukiSwitchItem(
            icon = CouiIcons.Filled.ShieldUser,
            title = stringResource(R.string.personalization_su_hide_status_badges),
            summary = stringResource(R.string.personalization_su_hide_status_badges_summary),
            checked = config.hideSuperUserStatusBadges,
            onCheckedChange = { enabled -> onUpdate { it.copy(hideSuperUserStatusBadges = enabled) } },
        )

        YukiSectionDivider(hasLeadingIcon = true)

        YukiSwitchItem(
            icon = CouiIcons.Filled.Transfer,
            title = stringResource(R.string.personalization_su_enable_swipe_actions),
            summary = stringResource(R.string.personalization_su_enable_swipe_actions_summary),
            checked = config.enableSuperUserSwipeActions,
            position = YukiItemPosition.Last,
            onCheckedChange = { enabled -> onUpdate { it.copy(enableSuperUserSwipeActions = enabled) } },
        )
    }
}
