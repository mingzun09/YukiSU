package org.rouyashiki.yukisu.ui.screen.moreSettings

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.os.Build
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Opacity
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.lifecycleScope
import com.itos.coui.icons.CouiIcons
import com.itos.coui.theme.CouiColor
import com.itos.coui.theme.CouiTheme
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.generated.destinations.VisualEffectsScreenDestination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import com.yalantis.ucrop.UCrop
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.rouyashiki.yukisu.BuildConfig
import org.rouyashiki.yukisu.R
import org.rouyashiki.yukisu.ui.component.KsuIsValid
import org.rouyashiki.yukisu.ui.component.YukiIcon
import org.rouyashiki.yukisu.ui.kit.YukiButton
import org.rouyashiki.yukisu.ui.kit.YukiButtonStyle
import org.rouyashiki.yukisu.ui.kit.YukiCollapsibleTopAppBar
import org.rouyashiki.yukisu.ui.kit.YukiPageScaffold
import org.rouyashiki.yukisu.ui.kit.YukiSectionDivider
import org.rouyashiki.yukisu.ui.kit.YukiSegmentedControl
import org.rouyashiki.yukisu.ui.kit.YukiSlider
import org.rouyashiki.yukisu.ui.kit.YukiTopBarBackButton
import org.rouyashiki.yukisu.ui.kit.rememberYukiAppBarScrollBehavior
import org.rouyashiki.yukisu.ui.kit.rememberYukiCompensatedPadding
import org.rouyashiki.yukisu.ui.kit.yukiVerticalScroll
import org.rouyashiki.yukisu.ui.motion.LocalYukiMotion
import org.rouyashiki.yukisu.ui.motion.YukiExpandableContent
import org.rouyashiki.yukisu.ui.screen.moreSettings.component.ColorCircle
import org.rouyashiki.yukisu.ui.screen.moreSettings.component.LanguageSelectionDialog
import org.rouyashiki.yukisu.ui.screen.moreSettings.component.MoreSettingsDialogs
import org.rouyashiki.yukisu.ui.screen.moreSettings.component.MoreSettingsItemPosition
import org.rouyashiki.yukisu.ui.screen.moreSettings.component.SettingItem
import org.rouyashiki.yukisu.ui.screen.moreSettings.component.SettingsCard
import org.rouyashiki.yukisu.ui.screen.moreSettings.component.SettingsControlGroup
import org.rouyashiki.yukisu.ui.screen.moreSettings.component.SettingsDivider
import org.rouyashiki.yukisu.ui.screen.moreSettings.component.SwitchSettingItem
import org.rouyashiki.yukisu.ui.screen.moreSettings.state.MoreSettingsState
import org.rouyashiki.yukisu.ui.screen.moreSettings.util.LocaleHelper
import org.rouyashiki.yukisu.ui.theme.CardConfig
import org.rouyashiki.yukisu.ui.theme.LocalYukiSurfaceStyle
import org.rouyashiki.yukisu.ui.theme.ThemeColors
import org.rouyashiki.yukisu.ui.theme.ThemeConfig
import org.rouyashiki.yukisu.ui.util.FluidCloudManager
import kotlin.math.roundToInt

@SuppressLint("LocalContextConfigurationRead", "LocalContextResourcesRead", "ObsoleteSdkInt")
@OptIn(ExperimentalMaterial3Api::class)
@Destination<RootGraph>
@Composable
fun MoreSettingsScreen(
    navigator: DestinationsNavigator,
) {
    val scrollState = rememberScrollState()
    val scrollBehavior = rememberYukiAppBarScrollBehavior(scrollState)
    val context = LocalContext.current
    val activity = LocalActivity.current as ComponentActivity
    val coroutineScope = rememberCoroutineScope()
    val prefs = remember { context.getSharedPreferences("settings", Context.MODE_PRIVATE) }
    val systemIsDark = isSystemInDarkTheme()

    val settingsState = remember { MoreSettingsState(context, prefs, systemIsDark) }
    val settingsHandlers = remember(activity, settingsState) {
        MoreSettingsHandlers(context, prefs, settingsState, activity.lifecycleScope)
    }
    val couiColors = CouiTheme.colorScheme
    val cropToolbarColor = couiColors.surface
    val cropToolbarWidgetColor = couiColors.onSurface
    val cropAccentColor = couiColors.accent
    val cropToolbarTitle = stringResource(R.string.settings_custom_background)

    val cropImageLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        when (result.resultCode) {
            Activity.RESULT_OK -> {
                val croppedUri = result.data?.let(UCrop::getOutput)
                if (croppedUri != null) {
                    settingsHandlers.handleCustomBackground(croppedUri)
                } else {
                    Log.e("WallpaperCropper", "Crop completed without an output Uri")
                    Toast.makeText(context, R.string.operation_failed, Toast.LENGTH_SHORT).show()
                }
            }

            UCrop.RESULT_ERROR -> {
                val error = result.data?.let(UCrop::getError)
                Log.e("WallpaperCropper", "Failed to crop custom background", error)
                Toast.makeText(context, R.string.operation_failed, Toast.LENGTH_SHORT).show()
            }
        }
    }

    val pickImageLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent(),
    ) { uri ->
        uri?.let {
            try {
                cropImageLauncher.launch(
                    createWallpaperCropIntent(
                        context = context,
                        sourceUri = it,
                        toolbarTitle = cropToolbarTitle,
                        style = WallpaperCropStyle(
                            toolbarColor = cropToolbarColor.toArgb(),
                            toolbarWidgetColor = cropToolbarWidgetColor.toArgb(),
                            accentColor = cropAccentColor.toArgb(),
                            lightStatusBar = cropToolbarColor.luminance() > 0.5f,
                        ),
                    ),
                )
            } catch (error: Exception) {
                Log.e("WallpaperCropper", "Failed to launch custom background cropper", error)
                Toast.makeText(context, R.string.operation_failed, Toast.LENGTH_SHORT).show()
            }
        }
    }

    LaunchedEffect(Unit) {
        settingsHandlers.initializeSettings()
    }

    MoreSettingsDialogs(
        state = settingsState,
        handlers = settingsHandlers,
    )

    YukiPageScaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            YukiCollapsibleTopAppBar(
                title = stringResource(R.string.more_settings),
                navigationIcon = { YukiTopBarBackButton(onBack = { navigator.popBackStack() }) },
                scrollBehavior = scrollBehavior,
            )
        },
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
    ) { paddingValues ->
        val contentPadding = rememberYukiCompensatedPadding(scrollBehavior, paddingValues)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .yukiVerticalScroll(scrollState)
                .padding(contentPadding)
                .consumeWindowInsets(paddingValues)
                .padding(top = 8.dp, bottom = 28.dp),
        ) {
            AppearanceSettings(
                state = settingsState,
                handlers = settingsHandlers,
                pickImageLauncher = pickImageLauncher,
                coroutineScope = coroutineScope,
                onOpenVisualEffects = { navigator.navigate(VisualEffectsScreenDestination) },
            )

            Spacer(modifier = Modifier.height(12.dp))

            FluidCloudSettings(coroutineScope = coroutineScope)

            Spacer(modifier = Modifier.height(12.dp))

            CustomizationSettings(
                state = settingsState,
                handlers = settingsHandlers,
            )

            KsuIsValid {
                Spacer(modifier = Modifier.height(12.dp))
                AdvancedSettings(
                    state = settingsState,
                    handlers = settingsHandlers,
                )
            }
        }
    }
}

@Composable
internal fun AppearanceSettings(
    state: MoreSettingsState,
    handlers: MoreSettingsHandlers,
    pickImageLauncher: ActivityResultLauncher<String>,
    coroutineScope: CoroutineScope,
    onOpenVisualEffects: () -> Unit = {},
) {
    SettingsCard(title = stringResource(R.string.appearance_settings)) {
        SettingItem(
            icon = CouiIcons.Filled.WandSpark,
            title = stringResource(R.string.visual_effects_title),
            subtitle = stringResource(R.string.visual_effects_summary),
            groupPosition = MoreSettingsItemPosition.First,
            onClick = onOpenVisualEffects,
        )

        YukiSectionDivider(hasLeadingIcon = true)

        LanguageSetting(state = state)

        YukiSectionDivider(hasLeadingIcon = true)

        SwitchSettingItem(
            icon = CouiIcons.Filled.Back,
            title = stringResource(R.string.predictive_back_gesture),
            summary = stringResource(R.string.predictive_back_gesture_summary),
            checked = state.predictiveBackEnabled,
            onChange = handlers::handlePredictiveBackChange,
        )

        YukiSectionDivider(hasLeadingIcon = true)

        SettingItem(
            icon = CouiIcons.Filled.DarkLight,
            title = stringResource(R.string.theme_mode),
            subtitle = state.themeOptions[state.themeMode],
            onClick = { state.showThemeModeDialog = true },
        )

        YukiSectionDivider(hasLeadingIcon = true)

        ThemeColorSelection(state = state)

        SettingsDivider()

        DpiSettings(state = state, handlers = handlers)

        SettingsDivider()

        CustomBackgroundSettings(
            state = state,
            handlers = handlers,
            pickImageLauncher = pickImageLauncher,
            coroutineScope = coroutineScope,
        )
    }
}

@Composable
private fun FluidCloudSettings(coroutineScope: CoroutineScope) {
    val context = LocalContext.current
    var enabled by remember { mutableStateOf(FluidCloudManager.isEnabled(context)) }
    var promotedGranted by remember { mutableStateOf(FluidCloudManager.canPostPromoted(context)) }
    var notifGranted by remember { mutableStateOf(FluidCloudManager.hasNotificationPermission(context)) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        notifGranted = granted
        promotedGranted = FluidCloudManager.canPostPromoted(context)
        if (granted) {
            FluidCloudManager.showPreviewDemo(context, coroutineScope)
        }
    }

    LifecycleResumeEffect(Unit) {
        promotedGranted = FluidCloudManager.canPostPromoted(context)
        notifGranted = FluidCloudManager.hasNotificationPermission(context)
        onPauseOrDispose {}
    }

    SettingsCard(title = stringResource(R.string.fluid_cloud_section_title)) {
        SwitchSettingItem(
            icon = CouiIcons.Filled.Bell,
            title = stringResource(R.string.fluid_cloud_enable_title),
            summary = stringResource(R.string.fluid_cloud_enable_summary),
            checked = enabled,
            groupPosition = MoreSettingsItemPosition.First,
            onChange = { next ->
                enabled = next
                FluidCloudManager.setEnabled(context, next)
            },
        )

        YukiSectionDivider(hasLeadingIcon = true)

        val statusSummary = when {
            !notifGranted -> stringResource(R.string.fluid_cloud_status_need_notif)
            FluidCloudManager.isNativeFluidCloudSupported() && promotedGranted ->
                stringResource(R.string.fluid_cloud_status_granted)
            FluidCloudManager.isNativeFluidCloudSupported() ->
                stringResource(R.string.fluid_cloud_status_open_settings)
            else -> stringResource(R.string.fluid_cloud_status_compat)
        }
        SettingItem(
            icon = CouiIcons.Filled.ShieldCheck,
            title = stringResource(R.string.fluid_cloud_permission_title),
            subtitle = statusSummary,
            groupPosition = if (enabled) MoreSettingsItemPosition.Middle else MoreSettingsItemPosition.Last,
            onClick = { FluidCloudManager.openPromotionSettings(context) },
        )

        YukiExpandableContent(visible = enabled) {
            YukiSectionDivider(hasLeadingIcon = true)

            SettingItem(
                icon = CouiIcons.Filled.WandSpark,
                title = stringResource(R.string.fluid_cloud_preview_action),
                subtitle = stringResource(R.string.fluid_cloud_preview_action_summary),
                groupPosition = MoreSettingsItemPosition.Last,
                onClick = {
                    if (!notifGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        FluidCloudManager.showPreviewDemo(context, coroutineScope)
                        Toast.makeText(context, R.string.fluid_cloud_preview_sent, Toast.LENGTH_SHORT).show()
                    }
                },
            )
        }
    }
}

@Composable
private fun CustomizationSettings(
    state: MoreSettingsState,
    handlers: MoreSettingsHandlers,
) {
    SettingsCard(title = stringResource(R.string.custom_settings)) {
        SwitchSettingItem(
            icon = CouiIcons.Filled.Info,
            title = stringResource(R.string.show_more_module_info),
            summary = stringResource(R.string.show_more_module_info_summary),
            checked = state.showMoreModuleInfo,
            groupPosition = MoreSettingsItemPosition.First,
            onChange = handlers::handleShowMoreModuleInfoChange,
        )

        YukiSectionDivider(hasLeadingIcon = true)

        ModuleDescriptionLinesSetting(state, handlers)

        YukiSectionDivider(hasLeadingIcon = true)

        SwitchSettingItem(
            icon = CouiIcons.Filled.GridSliders,
            title = stringResource(R.string.simple_mode),
            summary = stringResource(R.string.simple_mode_summary),
            checked = state.isSimpleMode,
            onChange = handlers::handleSimpleModeChange,
        )

        YukiSectionDivider(hasLeadingIcon = true)

        SwitchSettingItem(
            icon = CouiIcons.Filled.ShieldFlash,
            title = stringResource(R.string.kernel_simple_kernel),
            summary = stringResource(R.string.kernel_simple_kernel_summary),
            checked = state.isKernelSimpleMode,
            onChange = handlers::handleKernelSimpleModeChange,
        )

        HideOptionsSettings(state = state, handlers = handlers)
    }
}

@Composable
private fun ModuleDescriptionLinesSetting(
    state: MoreSettingsState,
    handlers: MoreSettingsHandlers,
) {
    SettingsControlGroup {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            YukiIcon(
                CouiIcons.Filled.BookOpen,
                contentDescription = null,
                tint = CouiTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.settings_module_description_max_lines),
                    style = MaterialTheme.typography.titleSmall,
                )
                Text(
                    text = stringResource(R.string.settings_module_description_max_lines_summary),
                    style = MaterialTheme.typography.bodySmall,
                    color = CouiTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = "${state.moduleDescriptionMaxLines} " + stringResource(R.string.unit_lines),
                style = MaterialTheme.typography.labelMedium,
            )
        }
        YukiSlider(
            value = state.moduleDescriptionMaxLines.toFloat(),
            onValueChange = { handlers.handleModuleDescriptionMaxLinesChange(it.roundToInt()) },
            valueRange = 1f..5f,
            steps = 3,
        )
    }
}

@Composable
private fun HideOptionsSettings(
    state: MoreSettingsState,
    handlers: MoreSettingsHandlers,
) {
    val hideIcon = CouiIcons.Filled.SquareEyeClosed
    YukiSectionDivider(hasLeadingIcon = true)
    SwitchSettingItem(
        icon = hideIcon,
        title = stringResource(R.string.hide_kernel_kernelsu_version),
        summary = stringResource(R.string.hide_kernel_kernelsu_version_summary),
        checked = state.isHideVersion,
        onChange = handlers::handleHideVersionChange,
    )

    YukiSectionDivider(hasLeadingIcon = true)
    SwitchSettingItem(
        icon = hideIcon,
        title = stringResource(R.string.hide_other_info),
        summary = stringResource(R.string.hide_other_info_summary),
        checked = state.isHideOtherInfo,
        onChange = handlers::handleHideOtherInfoChange,
    )

    YukiSectionDivider(hasLeadingIcon = true)
    SwitchSettingItem(
        icon = hideIcon,
        title = stringResource(R.string.hide_seccomp_status),
        summary = stringResource(R.string.hide_seccomp_status_summary),
        checked = state.isHideSeccompStatus,
        onChange = handlers::handleHideSeccompStatusChange,
    )

    YukiSectionDivider(hasLeadingIcon = true)
    SwitchSettingItem(
        icon = hideIcon,
        title = stringResource(R.string.hide_zygisk_implement),
        summary = stringResource(R.string.hide_zygisk_implement_summary),
        checked = state.isHideZygiskImplement,
        onChange = handlers::handleHideZygiskImplementChange,
    )

    YukiSectionDivider(hasLeadingIcon = true)
    SwitchSettingItem(
        icon = hideIcon,
        title = stringResource(R.string.hide_meta_module_implement),
        summary = stringResource(R.string.hide_meta_module_implement_summary),
        checked = state.isHideMetaModuleImplement,
        onChange = handlers::handleHideMetaModuleImplementChange,
    )

    YukiSectionDivider(hasLeadingIcon = true)
    SwitchSettingItem(
        icon = hideIcon,
        title = stringResource(R.string.hide_link_card),
        summary = stringResource(R.string.hide_link_card_summary),
        checked = state.isHideLinkCard,
        onChange = handlers::handleHideLinkCardChange,
    )

    YukiSectionDivider(hasLeadingIcon = true)
    SwitchSettingItem(
        icon = hideIcon,
        title = stringResource(R.string.hide_tag_card),
        summary = stringResource(R.string.hide_tag_card_summary),
        checked = state.isHideTagRow,
        groupPosition = MoreSettingsItemPosition.Last,
        onChange = handlers::handleHideTagRowChange,
    )
}

@Composable
private fun AdvancedSettings(
    state: MoreSettingsState,
    handlers: MoreSettingsHandlers,
) {
    SettingsCard(title = stringResource(R.string.advanced_settings)) {
        SwitchSettingItem(
            icon = CouiIcons.Filled.ShieldCheck,
            title = stringResource(R.string.selinux),
            summary = if (state.selinuxEnabled) {
                stringResource(R.string.selinux_enabled)
            } else {
                stringResource(R.string.selinux_disabled)
            },
            checked = state.selinuxEnabled,
            groupPosition = MoreSettingsItemPosition.First,
            onChange = handlers::handleSelinuxChange,
        )

        YukiSectionDivider(hasLeadingIcon = true)
        SwitchSettingItem(
            icon = CouiIcons.Filled.ShieldUser,
            title = stringResource(R.string.allow_any_dynamic_manager),
            summary = stringResource(R.string.allow_any_dynamic_manager_summary),
            checked = state.allowAnyDynamicManager,
            groupPosition = if (BuildConfig.DEBUG) {
                MoreSettingsItemPosition.Middle
            } else {
                MoreSettingsItemPosition.Last
            },
            onChange = handlers::handleAllowAnyDynamicManagerChange,
        )

        if (BuildConfig.DEBUG) {
            SettingsDivider()
            SwitchSettingItem(
                icon = CouiIcons.Filled.Lab,
                title = stringResource(R.string.enable_web_debugging),
                summary = stringResource(R.string.enable_web_debugging_summary),
                checked = state.enableWebDebugging,
                groupPosition = if (state.enableWebDebugging && state.webuiEngine == "wx") {
                    MoreSettingsItemPosition.Middle
                } else {
                    MoreSettingsItemPosition.Last
                },
                onChange = handlers::handleWebDebuggingChange,
            )

            YukiExpandableContent(visible = state.enableWebDebugging && state.webuiEngine == "wx") {
                Column {
                    YukiSectionDivider(hasLeadingIcon = true)
                    SwitchSettingItem(
                        icon = CouiIcons.Filled.ScanDocument,
                        title = stringResource(R.string.use_webuix_eruda),
                        summary = stringResource(R.string.use_webuix_eruda_summary),
                        checked = state.useWebUIXEruda,
                        groupPosition = MoreSettingsItemPosition.Last,
                        onChange = handlers::handleWebUIXErudaChange,
                    )
                }
            }
        }
    }
}

@Composable
private fun ThemeColorSelection(state: MoreSettingsState) {
    val isDark = LocalYukiSurfaceStyle.current.isDark
    val theme = ThemeConfig.currentTheme
    val accentColor = if (theme == ThemeColors.Default) {
        if (isDark) CouiColor.Night.BLUE else CouiColor.Day.BLUE
    } else {
        if (isDark) theme.primaryDark else theme.primaryLight
    }
    SettingItem(
        icon = CouiIcons.Filled.Sun,
        title = stringResource(R.string.theme_color),
        subtitle = when (theme) {
            is ThemeColors.Green -> stringResource(R.string.color_green)
            is ThemeColors.Purple -> stringResource(R.string.color_purple)
            is ThemeColors.Orange -> stringResource(R.string.color_orange)
            is ThemeColors.Pink -> stringResource(R.string.color_pink)
            is ThemeColors.Gray -> stringResource(R.string.color_gray)
            is ThemeColors.Yellow -> stringResource(R.string.color_yellow)
            is ThemeColors.TransPride -> stringResource(R.string.color_trans_pride)
            else -> stringResource(R.string.color_default)
        },
        onClick = { state.showThemeColorDialog = true },
        trailingContent = {
            ColorCircle(
                color = accentColor,
                isSelected = true,
                modifier = Modifier.padding(start = 8.dp),
            )
        },
    )
}

@Composable
private fun DpiSettings(
    state: MoreSettingsState,
    handlers: MoreSettingsHandlers,
) {
    SettingItem(
        icon = CouiIcons.Filled.MultiPhone,
        title = stringResource(R.string.app_dpi_title),
        subtitle = stringResource(R.string.app_dpi_summary),
        onClick = {},
        trailingContent = {
            Text(
                text = handlers.getDpiFriendlyName(state.tempDpi),
                style = MaterialTheme.typography.bodyMedium,
                color = CouiTheme.colorScheme.accentOnSurface,
            )
        },
    )
    DpiSliderControls(state = state, handlers = handlers)
}

@Composable
private fun DpiSliderControls(
    state: MoreSettingsState,
    handlers: MoreSettingsHandlers,
) {
    SettingsControlGroup {
        val sliderValue by animateFloatAsState(
            targetValue = state.tempDpi.toFloat(),
            animationSpec = LocalYukiMotion.current.effects(),
            label = "DPI Slider Animation",
        )
        YukiSlider(
            value = sliderValue,
            onValueChange = { newValue ->
                state.tempDpi = newValue.roundToInt()
                state.isDpiCustom = !state.dpiPresets.containsValue(state.tempDpi)
            },
            valueRange = 160f..600f,
            steps = 11,
        )

        Spacer(modifier = Modifier.height(8.dp))
        val presetEntries = state.dpiPresets.entries.toList()
        val selectedPresetIndex = presetEntries.indexOfFirst { it.value == state.tempDpi }
        YukiSegmentedControl(
            labels = presetEntries.map { it.key },
            selectedIndex = if (selectedPresetIndex >= 0) selectedPresetIndex else 0,
            onSelected = { idx ->
                val dpi = presetEntries[idx].value
                state.tempDpi = dpi
                state.isDpiCustom = false
            },
            small = true,
        )

        Text(
            text = if (state.isDpiCustom) {
                "${stringResource(R.string.dpi_size_custom)}: ${state.tempDpi}"
            } else {
                "${handlers.getDpiFriendlyName(state.tempDpi)}: ${state.tempDpi}"
            },
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(top = 8.dp),
        )

        YukiButton(
            onClick = { state.showDpiConfirmDialog = true },
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            enabled = state.tempDpi != state.currentDpi,
            style = YukiButtonStyle.Primary,
        ) {
            YukiIcon(
                Icons.Default.Check,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(stringResource(R.string.dpi_apply_settings))
        }
    }
}

@Composable
private fun CustomBackgroundSettings(
    state: MoreSettingsState,
    handlers: MoreSettingsHandlers,
    pickImageLauncher: ActivityResultLauncher<String>,
    coroutineScope: CoroutineScope,
) {
    val hasCustomBackground = ThemeConfig.customBackgroundUri != null
    SwitchSettingItem(
        icon = CouiIcons.Filled.Photo,
        title = stringResource(id = R.string.settings_custom_background),
        summary = stringResource(id = R.string.settings_custom_background_summary),
        checked = hasCustomBackground,
        groupPosition = if (hasCustomBackground) {
            MoreSettingsItemPosition.Middle
        } else {
            MoreSettingsItemPosition.Last
        },
        onChange = { isChecked ->
            if (isChecked) {
                pickImageLauncher.launch("image/*")
            } else {
                handlers.handleRemoveCustomBackground()
            }
        },
    )

    YukiExpandableContent(visible = hasCustomBackground, large = true) {
        Column {
            YukiSectionDivider(hasLeadingIcon = true)
            SettingItem(
                icon = CouiIcons.Outlined.Photo,
                title = stringResource(R.string.settings_change_background),
                subtitle = stringResource(R.string.settings_change_background_summary),
                groupPosition = MoreSettingsItemPosition.Middle,
                onClick = { pickImageLauncher.launch("image/*") },
            )

            BackgroundAdjustmentControls(
                state = state,
                handlers = handlers,
                coroutineScope = coroutineScope,
            )
        }
    }
}

@Composable
private fun BackgroundAdjustmentControls(
    state: MoreSettingsState,
    handlers: MoreSettingsHandlers,
    coroutineScope: CoroutineScope,
) {
    SettingsControlGroup(groupPosition = MoreSettingsItemPosition.Last) {
        AlphaSlider(state = state, handlers = handlers, coroutineScope = coroutineScope)
        DimSlider(state = state, handlers = handlers, coroutineScope = coroutineScope)
    }
}

@Composable
private fun AlphaSlider(
    state: MoreSettingsState,
    handlers: MoreSettingsHandlers,
    coroutineScope: CoroutineScope,
) {
    val accent = CouiTheme.colorScheme.accentOnSurface
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(bottom = 4.dp),
    ) {
        YukiIcon(
            Icons.Filled.Opacity,
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = accent,
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = stringResource(R.string.settings_card_alpha),
            style = MaterialTheme.typography.titleSmall,
        )
        Spacer(modifier = Modifier.weight(1f))
        Text(
            text = "${(state.cardAlpha * 100).roundToInt()}%",
            style = MaterialTheme.typography.labelMedium,
        )
    }

    val alphaSliderValue by animateFloatAsState(
        targetValue = state.cardAlpha,
        animationSpec = LocalYukiMotion.current.effects(),
        label = "Alpha Slider Animation",
    )
    YukiSlider(
        value = alphaSliderValue,
        onValueChange = { newValue -> handlers.handleCardAlphaChange(newValue) },
        valueRange = 0f..1f,
        steps = 20,
        showTickMarks = false,
        onValueChangeFinished = {
            coroutineScope.launch(Dispatchers.IO) {
                saveCardConfig(handlers.context)
            }
        },
    )
}

@Composable
private fun DimSlider(
    state: MoreSettingsState,
    handlers: MoreSettingsHandlers,
    coroutineScope: CoroutineScope,
) {
    val accent = CouiTheme.colorScheme.accentOnSurface
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(top = 16.dp, bottom = 4.dp),
    ) {
        YukiIcon(
            CouiIcons.Filled.Sun,
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = accent,
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = stringResource(R.string.settings_card_dim),
            style = MaterialTheme.typography.titleSmall,
        )
        Spacer(modifier = Modifier.weight(1f))
        Text(
            text = "${(state.cardDim * 100).roundToInt()}%",
            style = MaterialTheme.typography.labelMedium,
        )
    }

    val dimSliderValue by animateFloatAsState(
        targetValue = state.cardDim,
        animationSpec = LocalYukiMotion.current.effects(),
        label = "Dim Slider Animation",
    )
    YukiSlider(
        value = dimSliderValue,
        onValueChange = { newValue -> handlers.handleCardDimChange(newValue) },
        valueRange = 0f..1f,
        steps = 20,
        showTickMarks = false,
        onValueChangeFinished = {
            coroutineScope.launch(Dispatchers.IO) {
                saveCardConfig(handlers.context)
            }
        },
    )
}

fun saveCardConfig(context: Context) {
    CardConfig.save(context)
}

@Composable
private fun LanguageSetting(state: MoreSettingsState) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val language = stringResource(id = R.string.settings_language)

    val currentLanguageDisplay = remember(state.currentAppLocale, resources.configuration) {
        val locale = state.currentAppLocale
        if (locale != null) {
            locale.getDisplayName(locale)
        } else {
            resources.getString(R.string.language_system_default)
        }
    }

    SettingItem(
        icon = CouiIcons.Outlined.Translate,
        title = language,
        subtitle = currentLanguageDisplay,
        groupPosition = MoreSettingsItemPosition.Middle,
        onClick = { state.showLanguageDialog = true },
    )

    LanguageSelectionDialog(
        visible = state.showLanguageDialog,
        onLanguageSelected = { _ ->
            state.currentAppLocale = LocaleHelper.getCurrentAppLocale(context)
            LocaleHelper.restartActivity(context)
        },
        onDismiss = { state.showLanguageDialog = false },
    )
}
