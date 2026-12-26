package org.rouyashiki.yukisu.ui.screen.moreSettings.component

import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import com.itos.coui.dialog.CouiDialogDefaults
import com.itos.coui.theme.CouiColor
import com.itos.coui.theme.CouiTheme
import org.rouyashiki.yukisu.R
import org.rouyashiki.yukisu.ui.component.YukiIcon
import org.rouyashiki.yukisu.ui.component.performClickHapticFeedback
import org.rouyashiki.yukisu.ui.kit.YukiDialog
import org.rouyashiki.yukisu.ui.kit.YukiSingleChoiceDialog
import org.rouyashiki.yukisu.ui.kit.YukiSingleChoiceOption
import org.rouyashiki.yukisu.ui.screen.moreSettings.MoreSettingsHandlers
import org.rouyashiki.yukisu.ui.screen.moreSettings.state.MoreSettingsState
import org.rouyashiki.yukisu.ui.screen.moreSettings.util.LocaleHelper
import org.rouyashiki.yukisu.ui.theme.LocalYukiSurfaceStyle
import org.rouyashiki.yukisu.ui.theme.ThemeColors
import org.rouyashiki.yukisu.ui.theme.ThemeConfig

@Composable
fun MoreSettingsDialogs(
    state: MoreSettingsState,
    handlers: MoreSettingsHandlers,
) {
    SingleChoiceDialog(
        visible = state.showThemeModeDialog,
        title = stringResource(R.string.theme_mode),
        options = state.themeOptions,
        selectedIndex = state.themeMode,
        onOptionSelected = handlers::handleThemeModeChange,
        onDismiss = { state.showThemeModeDialog = false },
    )

    ConfirmDialog(
        visible = state.showDpiConfirmDialog,
        title = stringResource(R.string.dpi_confirm_title),
        message = stringResource(R.string.dpi_confirm_message, state.currentDpi, state.tempDpi),
        summaryText = stringResource(R.string.dpi_confirm_summary),
        confirmText = stringResource(R.string.confirm),
        dismissText = stringResource(R.string.cancel),
        onConfirm = { handlers.handleDpiApply() },
        onDismiss = {
            state.showDpiConfirmDialog = false
            state.tempDpi = state.currentDpi
        },
    )

    ThemeColorDialog(
        visible = state.showThemeColorDialog,
        onColorSelected = { theme ->
            handlers.handleThemeColorChange(theme)
            state.showThemeColorDialog = false
        },
        onDismiss = { state.showThemeColorDialog = false },
    )
}

@Composable
fun SingleChoiceDialog(
    title: String,
    options: List<String>,
    selectedIndex: Int,
    onOptionSelected: (Int) -> Unit,
    onDismiss: () -> Unit,
    visible: Boolean = true,
) {
    var everOpened by remember { mutableStateOf(visible) }
    if (visible) everOpened = true
    if (!everOpened) return
    YukiSingleChoiceDialog(
        visible = visible,
        title = title,
        options = options.mapIndexed { index, label ->
            YukiSingleChoiceOption(value = index, title = label)
        },
        selectedValue = selectedIndex,
        onSelect = onOptionSelected,
        onDismissRequest = onDismiss,
    )
}

@Composable
fun ConfirmDialog(
    title: String,
    message: String,
    summaryText: String? = null,
    confirmText: String = stringResource(R.string.confirm),
    dismissText: String = stringResource(R.string.cancel),
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    visible: Boolean = true,
) {
    var everOpened by remember { mutableStateOf(visible) }
    if (visible) everOpened = true
    if (!everOpened) return
    val fullMessage = if (!summaryText.isNullOrBlank()) "$message\n\n$summaryText" else message
    YukiDialog(
        visible = visible,
        title = title,
        message = fullMessage,
        confirmText = confirmText,
        onConfirm = onConfirm,
        dismissText = dismissText,
        onDismissRequest = onDismiss,
    )
}

@Composable
fun LanguageSelectionDialog(
    visible: Boolean,
    onLanguageSelected: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var everOpened by remember { mutableStateOf(visible) }
    if (visible) everOpened = true
    if (!everOpened) return
    val context = LocalContext.current
    val resources = LocalResources.current
    val feedbackView = LocalView.current
    val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    if (visible && LocaleHelper.useSystemLanguageSettings) {
        LocaleHelper.launchSystemLanguageSettings(context)
        onDismiss()
        return
    }

    val supportedLocales = remember(resources.configuration) {
        val locales = mutableListOf<java.util.Locale>()
        locales.add(java.util.Locale.ROOT)
        val resourceDirs = listOf(
            "ar", "bg", "de", "fa", "fr", "hu", "in", "it",
            "ja", "ko", "pl", "pt-rBR", "ru", "th", "tr",
            "uk", "vi", "zh-rCN", "zh-rTW",
        )
        resourceDirs.forEach { dir ->
            try {
                val locale = when {
                    dir.contains("-r") -> {
                        val parts = dir.split("-r")
                        java.util.Locale.Builder()
                            .setLanguage(parts[0])
                            .setRegion(parts[1])
                            .build()
                    }
                    else -> java.util.Locale.Builder()
                        .setLanguage(dir)
                        .build()
                }
                val config = android.content.res.Configuration()
                config.setLocale(locale)
                val localizedContext = context.createConfigurationContext(config)
                val testString = localizedContext.getString(R.string.settings_language)
                val defaultString = resources.getString(R.string.settings_language)
                if (testString != defaultString || locale.language == "en") {
                    locales.add(locale)
                }
            } catch (_: Exception) {
                // Skip unsupported locales
            }
        }
        val sortedLocales = locales.drop(1).sortedBy { it.getDisplayName(it) }
        mutableListOf<java.util.Locale>().apply {
            add(locales.first())
            addAll(sortedLocales)
        }
    }

    val allOptions = supportedLocales.map { locale ->
        val tag = when {
            locale == java.util.Locale.ROOT -> "system"
            locale.country.isEmpty() -> locale.language
            else -> "${locale.language}_${locale.country}"
        }
        val displayName = if (locale == java.util.Locale.ROOT) {
            resources.getString(R.string.language_system_default)
        } else {
            locale.getDisplayName(locale)
        }
        YukiSingleChoiceOption(value = tag, title = displayName)
    }
    val currentLocale = prefs.getString("app_locale", "system") ?: "system"

    YukiSingleChoiceDialog(
        visible = visible,
        title = stringResource(R.string.settings_language),
        options = allOptions,
        selectedValue = currentLocale,
        onSelect = { newLocale ->
            feedbackView.performClickHapticFeedback()
            prefs.edit { putString("app_locale", newLocale) }
            onLanguageSelected(newLocale)
        },
        onDismissRequest = onDismiss,
    )
}

@Composable
fun ThemeColorDialog(
    visible: Boolean,
    onColorSelected: (ThemeColors) -> Unit,
    onDismiss: () -> Unit,
) {
    var everOpened by remember { mutableStateOf(visible) }
    if (visible) everOpened = true
    if (!everOpened) return
    val baseThemeColorOptions = listOf(
        stringResource(R.string.color_default) to ThemeColors.Default,
        stringResource(R.string.color_green) to ThemeColors.Green,
        stringResource(R.string.color_purple) to ThemeColors.Purple,
        stringResource(R.string.color_orange) to ThemeColors.Orange,
        stringResource(R.string.color_pink) to ThemeColors.Pink,
        stringResource(R.string.color_gray) to ThemeColors.Gray,
        stringResource(R.string.color_yellow) to ThemeColors.Yellow,
    )

    val themeColorOptions = if (ThemeConfig.isTransPrideUnlocked) {
        baseThemeColorOptions + (stringResource(R.string.color_trans_pride) to ThemeColors.TransPride)
    } else {
        baseThemeColorOptions
    }
    val isDark = LocalYukiSurfaceStyle.current.isDark

    YukiDialog(
        visible = visible,
        title = stringResource(R.string.choose_theme_color),
        onDismissRequest = onDismiss,
        confirmText = stringResource(R.string.cancel),
        onConfirm = onDismiss,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = CouiDialogDefaults.contentPadding),
        ) {
            themeColorOptions.forEach { (name, theme) ->
                val accentColor = if (theme == ThemeColors.Default) {
                    if (isDark) CouiColor.Night.BLUE else CouiColor.Day.BLUE
                } else {
                    if (isDark) theme.primaryDark else theme.primaryLight
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onColorSelected(theme) }
                        .padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(modifier = Modifier.padding(end = 12.dp)) {
                        ColorCircle(
                            color = accentColor,
                            isSelected = ThemeConfig.currentTheme::class == theme::class,
                        )
                    }
                    Text(name, color = CouiTheme.colorScheme.onSurface)
                    Spacer(modifier = Modifier.weight(1f))
                    if (ThemeConfig.currentTheme::class == theme::class) {
                        YukiIcon(
                            Icons.Default.Check,
                            contentDescription = null,
                            tint = CouiTheme.colorScheme.accentOnSurface,
                        )
                    }
                }
            }
        }
    }
}
