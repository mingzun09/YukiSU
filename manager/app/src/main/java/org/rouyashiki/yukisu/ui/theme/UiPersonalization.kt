package org.rouyashiki.yukisu.ui.theme

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import com.itos.coui.layout.CouiPageDefaults
import com.itos.coui.shape.CouiShape
import org.rouyashiki.yukisu.ui.screen.BottomBarDestination

/**
 * Global ColorOS 17 card corner presets.
 * All [CouiShape] instances are pre-allocated static singletons so list items and cards
 * never allocate new [CouiShape] objects during recomposition (120fps redline).
 */
enum class CardCornerStyle(
    val key: String,
    val radiusDp: Int,
    val cardShape: CouiShape,
    val mediumShape: CouiShape,
    val smallShape: CouiShape,
) {
    Compact(
        key = "compact",
        radiusDp = 16,
        cardShape = CouiShape(16.dp, 2.5f),
        mediumShape = CouiShape(12.dp, 2.5f),
        smallShape = CouiShape(10.dp, 2.5f),
    ),
    Standard(
        key = "standard",
        radiusDp = 24,
        cardShape = CouiPageDefaults.shape, // CouiShape(24.dp, 3f)
        mediumShape = CouiShape(18.dp, 2.5f),
        smallShape = CouiShape(12.dp, 2.5f),
    ),
    Soft(
        key = "soft",
        radiusDp = 28,
        cardShape = CouiShape(28.dp, 3f),
        mediumShape = CouiShape(22.dp, 3f),
        smallShape = CouiShape(14.dp, 2.5f),
    );

    companion object {
        fun fromKey(key: String?): CardCornerStyle =
            entries.firstOrNull { it.key == key } ?: Standard
    }
}

/**
 * Global layout density presets controlling card padding, section spacing, and list item spacing.
 */
enum class LayoutDensity(
    val key: String,
    val cardHorizontalPadding: Dp,
    val cardVerticalPadding: Dp,
    val rowVerticalPaddingDelta: Dp,
    val rowMinHeightDelta: Dp,
    val sectionSpacing: Dp,
    val listItemSpacing: Dp,
    val moduleItemSpacing: Dp,
    val homeRowMinHeight: Dp,
    val homeRowVerticalPadding: Dp,
    val homeStatusVerticalPadding: Dp,
    val homeStatusHorizontalPadding: Dp,
) {
    Compact(
        key = "compact",
        cardHorizontalPadding = 14.dp,
        cardVerticalPadding = 10.dp,
        rowVerticalPaddingDelta = (-4).dp,
        rowMinHeightDelta = (-6).dp,
        sectionSpacing = 8.dp,
        listItemSpacing = 8.dp,
        moduleItemSpacing = 8.dp,
        homeRowMinHeight = 48.dp,
        homeRowVerticalPadding = 7.dp,
        homeStatusVerticalPadding = 14.dp,
        homeStatusHorizontalPadding = 16.dp,
    ),
    Standard(
        key = "standard",
        cardHorizontalPadding = 16.dp,
        cardVerticalPadding = 14.dp,
        rowVerticalPaddingDelta = 0.dp,
        rowMinHeightDelta = 0.dp,
        sectionSpacing = 12.dp,
        listItemSpacing = 10.dp,
        moduleItemSpacing = 12.dp,
        homeRowMinHeight = 56.dp,
        homeRowVerticalPadding = 10.dp,
        homeStatusVerticalPadding = 18.dp,
        homeStatusHorizontalPadding = 20.dp,
    ),
    Comfortable(
        key = "comfortable",
        cardHorizontalPadding = 20.dp,
        cardVerticalPadding = 18.dp,
        rowVerticalPaddingDelta = 4.dp,
        rowMinHeightDelta = 8.dp,
        sectionSpacing = 16.dp,
        listItemSpacing = 14.dp,
        moduleItemSpacing = 16.dp,
        homeRowMinHeight = 64.dp,
        homeRowVerticalPadding = 13.dp,
        homeStatusVerticalPadding = 22.dp,
        homeStatusHorizontalPadding = 22.dp,
    );

    companion object {
        fun fromKey(key: String?): LayoutDensity =
            entries.firstOrNull { it.key == key } ?: Standard
    }
}

/**
 * Bottom navigation bar / side rail label style.
 */
enum class NavBarStyle(val key: String) {
    IconAndLabel("icon_label"),
    IconOnly("icon_only");

    val showLabels: Boolean
        get() = this == IconAndLabel

    companion object {
        fun fromKey(key: String?): NavBarStyle =
            entries.firstOrNull { it.key == key } ?: IconAndLabel
    }
}

/**
 * Default start tab opened when launching the app cleanly (without an external deep-link intent).
 */
enum class DefaultStartTab(
    val key: String,
    val destination: BottomBarDestination,
) {
    Home("home", BottomBarDestination.Home),
    Plugin("plugin", BottomBarDestination.Plugin),
    SuperUser("superuser", BottomBarDestination.SuperUser),
    Module("module", BottomBarDestination.Module),
    Settings("settings", BottomBarDestination.Settings);

    fun resolveDestination(isFullFeatured: Boolean): BottomBarDestination {
        return if (destination.rootRequired && !isFullFeatured) {
            BottomBarDestination.Home
        } else {
            destination
        }
    }

    companion object {
        fun fromKey(key: String?): DefaultStartTab =
            entries.firstOrNull { it.key == key } ?: Home
    }
}

/**
 * Display ordering of primary cards on the Home screen.
 */
enum class HomeCardOrder(val key: String) {
    Standard("standard"),
    InfoFirst("info_first"),
    StatsFirst("stats_first");

    companion object {
        fun fromKey(key: String?): HomeCardOrder =
            entries.firstOrNull { it.key == key } ?: Standard
    }
}

@Immutable
data class UiPersonalizationConfig(
    // A. Global Layout & Surface
    val cardCornerStyle: CardCornerStyle = CardCornerStyle.Standard,
    val layoutDensity: LayoutDensity = LayoutDensity.Standard,
    val showCardOutline: Boolean = false,
    val navBarStyle: NavBarStyle = NavBarStyle.IconAndLabel,
    val defaultStartTab: DefaultStartTab = DefaultStartTab.Home,

    // B. Home Customization
    val customHomeTitle: String = "",
    val customHomeSlogan: String = "",
    val homeCardOrder: HomeCardOrder = HomeCardOrder.Standard,
    val isSimpleMode: Boolean = false,
    val isKernelSimpleMode: Boolean = false,
    val isHideVersion: Boolean = false,
    val isHideOtherInfo: Boolean = false,
    val showQuickStatsCard: Boolean = true,
    val isHideLinkCard: Boolean = false,
    val hideVisionCard: Boolean = false,
    val hideDonateCard: Boolean = false,
    val hideLkmUpdateBanner: Boolean = false,
    val hideKernelReleaseInfo: Boolean = false,
    val hideAndroidVersionInfo: Boolean = false,
    val hideDeviceModelInfo: Boolean = false,
    val hideManagerVersionInfo: Boolean = false,
    val hideKsudInfo: Boolean = false,
    val hideWorkingModeInfo: Boolean = false,
    val hideSelinuxInfo: Boolean = false,
    val isHideSeccompStatus: Boolean = false,
    val isHideZygiskImplement: Boolean = false,
    val isHideMetaModuleImplement: Boolean = false,

    // C. Module Display
    val isHideTagRow: Boolean = false,
    val showMoreModuleInfo: Boolean = false,
    val moduleDescriptionMaxLines: Int = DEFAULT_MODULE_DESCRIPTION_MAX_LINES,
    val showModuleSize: Boolean = true,
    val showModuleId: Boolean = true,
    val showModuleAuthorAndVersion: Boolean = true,
    val showModuleRuntimeAndMountTags: Boolean = true,

    // D. SuperUser Display
    val hideAppPackageName: Boolean = false,
    val hideSuperUserCategoryBar: Boolean = false,
    val hideSuperUserStatusBadges: Boolean = false,
    val enableSuperUserSwipeActions: Boolean = true,
) {
    companion object {
        const val MIN_MODULE_DESCRIPTION_LINES = 1
        const val MAX_MODULE_DESCRIPTION_LINES = 6
        const val DEFAULT_MODULE_DESCRIPTION_MAX_LINES = 4
    }
}

val LocalYukiPersonalization = compositionLocalOf { UiPersonalizationConfig() }

private val KERNEL_SIMPLE_VERSION_REGEX = Regex("""\d+(\.\d+)*""")

/**
 * Formats the raw KernelSU full version string according to [simpleMode] reactively in the UI layer,
 * eliminating startup IO race conditions and stale cached strings when toggling the setting.
 */
fun formatKernelVersionText(rawFullVersion: String, simpleMode: Boolean): String {
    if (!simpleMode) return rawFullVersion
    return try {
        val startIndex = rawFullVersion.indexOf('v')
        if (startIndex >= 0) {
            val endIndex = rawFullVersion.indexOf('-', startIndex)
            val versionStr = if (endIndex > startIndex) {
                rawFullVersion.substring(startIndex, endIndex)
            } else {
                rawFullVersion.substring(startIndex)
            }
            "v" + (KERNEL_SIMPLE_VERSION_REGEX.find(versionStr)?.value ?: versionStr)
        } else {
            rawFullVersion
        }
    } catch (_: Exception) {
        rawFullVersion
    }
}

/**
 * Single reactive Compose Snapshot source of truth for all UI personalization settings.
 * Persists to `SharedPreferences("settings")` while maintaining 100% backward compatibility
 * with all legacy keys from prior YukiSU versions.
 */
object PersonalizationManager {
    const val PREFS_NAME = "settings"

    object Keys {
        // Legacy keys (preserved verbatim for 100% backward compatibility)
        const val IS_SIMPLE_MODE = "is_simple_mode"
        const val IS_KERNEL_SIMPLE_MODE = "is_kernel_simple_mode"
        const val IS_HIDE_VERSION = "is_hide_version"
        const val LEGACY_IS_HIDE_KSU_VERSION = "is_hide_ksu_version"
        const val IS_HIDE_OTHER_INFO = "is_hide_other_info"
        const val IS_HIDE_LINK_CARD = "is_hide_link_card"
        const val IS_HIDE_TAG_ROW = "is_hide_tag_row"
        const val SHOW_MORE_MODULE_INFO = "show_more_module_info"
        const val MODULE_DESCRIPTION_MAX_LINES = "module_description_max_lines"
        const val IS_HIDE_SECCOMP_STATUS = "is_hide_seccomp_status"
        const val LEGACY_IS_HIDE_SUSFS_STATUS = "is_hide_susfs_status"
        const val IS_HIDE_ZYGISK_IMPLEMENT = "is_hide_zygisk_Implement"
        const val LEGACY_IS_HIDE_ZYGISK_IMPLEMENT_LOWER = "is_hide_zygisk_implement"
        const val IS_HIDE_META_MODULE_IMPLEMENT = "is_hide_meta_module_Implement"
        const val LEGACY_IS_HIDE_METAMODULE_IMPLEMENT_LOWER = "is_hide_metamodule_implement"
        const val LEGACY_IS_HIDE_META_MODULE_IMPLEMENT_LOWER = "is_hide_meta_module_implement"

        // Global Layout & Surface
        const val CARD_CORNER_STYLE = "ui_card_corner_style"
        const val LAYOUT_DENSITY = "ui_layout_density"
        const val SHOW_CARD_OUTLINE = "ui_show_card_outline"
        const val NAV_BAR_STYLE = "ui_nav_bar_style"
        const val DEFAULT_START_TAB = "ui_default_start_tab"

        // Home Customization
        const val CUSTOM_HOME_TITLE = "ui_home_custom_title"
        const val CUSTOM_HOME_SLOGAN = "ui_home_custom_slogan"
        const val HOME_CARD_ORDER = "ui_home_card_order"
        const val SHOW_QUICK_STATS_CARD = "ui_home_show_quick_stats"
        const val HIDE_VISION_CARD = "ui_home_hide_vision_card"
        const val HIDE_DONATE_CARD = "ui_home_hide_donate_card"
        const val HIDE_LKM_UPDATE_BANNER = "ui_home_hide_lkm_update_banner"
        const val HIDE_KERNEL_RELEASE_INFO = "ui_home_hide_kernel_release"
        const val HIDE_ANDROID_VERSION_INFO = "ui_home_hide_android_version"
        const val HIDE_DEVICE_MODEL_INFO = "ui_home_hide_device_model"
        const val HIDE_MANAGER_VERSION_INFO = "ui_home_hide_manager_version"
        const val HIDE_KSUD_INFO = "ui_home_hide_ksud_info"
        const val HIDE_WORKING_MODE_INFO = "ui_home_hide_working_mode"
        const val HIDE_SELINUX_INFO = "ui_home_hide_selinux_info"

        // Module Display
        const val SHOW_MODULE_SIZE = "ui_module_show_size"
        const val SHOW_MODULE_ID = "ui_module_show_id"
        const val SHOW_MODULE_AUTHOR_VERSION = "ui_module_show_author_version"
        const val SHOW_MODULE_RUNTIME_MOUNT_TAGS = "ui_module_show_runtime_mount_tags"

        // SuperUser Display
        const val HIDE_APP_PACKAGE_NAME = "ui_su_hide_package_name"
        const val HIDE_SU_CATEGORY_BAR = "ui_su_hide_category_bar"
        const val HIDE_SU_STATUS_BADGES = "ui_su_hide_status_badges"
        const val ENABLE_SU_SWIPE_ACTIONS = "ui_su_enable_swipe_actions"

        internal val allPersonalizationKeys: List<String> = listOf(
            IS_SIMPLE_MODE,
            IS_KERNEL_SIMPLE_MODE,
            IS_HIDE_VERSION,
            LEGACY_IS_HIDE_KSU_VERSION,
            IS_HIDE_OTHER_INFO,
            IS_HIDE_LINK_CARD,
            IS_HIDE_TAG_ROW,
            SHOW_MORE_MODULE_INFO,
            MODULE_DESCRIPTION_MAX_LINES,
            IS_HIDE_SECCOMP_STATUS,
            LEGACY_IS_HIDE_SUSFS_STATUS,
            IS_HIDE_ZYGISK_IMPLEMENT,
            LEGACY_IS_HIDE_ZYGISK_IMPLEMENT_LOWER,
            IS_HIDE_META_MODULE_IMPLEMENT,
            LEGACY_IS_HIDE_METAMODULE_IMPLEMENT_LOWER,
            LEGACY_IS_HIDE_META_MODULE_IMPLEMENT_LOWER,
            CARD_CORNER_STYLE,
            LAYOUT_DENSITY,
            SHOW_CARD_OUTLINE,
            NAV_BAR_STYLE,
            DEFAULT_START_TAB,
            CUSTOM_HOME_TITLE,
            CUSTOM_HOME_SLOGAN,
            HOME_CARD_ORDER,
            SHOW_QUICK_STATS_CARD,
            HIDE_VISION_CARD,
            HIDE_DONATE_CARD,
            HIDE_LKM_UPDATE_BANNER,
            HIDE_KERNEL_RELEASE_INFO,
            HIDE_ANDROID_VERSION_INFO,
            HIDE_DEVICE_MODEL_INFO,
            HIDE_MANAGER_VERSION_INFO,
            HIDE_KSUD_INFO,
            HIDE_WORKING_MODE_INFO,
            HIDE_SELINUX_INFO,
            SHOW_MODULE_SIZE,
            SHOW_MODULE_ID,
            SHOW_MODULE_AUTHOR_VERSION,
            SHOW_MODULE_RUNTIME_MOUNT_TAGS,
            HIDE_APP_PACKAGE_NAME,
            HIDE_SU_CATEGORY_BAR,
            HIDE_SU_STATUS_BADGES,
            ENABLE_SU_SWIPE_ACTIONS,
        )
    }

    var config by mutableStateOf(UiPersonalizationConfig())
        private set

    private fun prefs(context: Context): SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun SharedPreferences.getBooleanWithAliases(
        primaryKey: String,
        defaultValue: Boolean,
        vararg legacyAliases: String,
    ): Boolean {
        if (contains(primaryKey)) return getBoolean(primaryKey, defaultValue)
        for (alias in legacyAliases) {
            if (contains(alias)) return getBoolean(alias, defaultValue)
        }
        return defaultValue
    }

    fun load(context: Context): UiPersonalizationConfig {
        val sp = prefs(context)
        val loaded = UiPersonalizationConfig(
            // Global
            cardCornerStyle = CardCornerStyle.fromKey(sp.getString(Keys.CARD_CORNER_STYLE, null)),
            layoutDensity = LayoutDensity.fromKey(sp.getString(Keys.LAYOUT_DENSITY, null)),
            showCardOutline = sp.getBoolean(Keys.SHOW_CARD_OUTLINE, false),
            navBarStyle = NavBarStyle.fromKey(sp.getString(Keys.NAV_BAR_STYLE, null)),
            defaultStartTab = DefaultStartTab.fromKey(sp.getString(Keys.DEFAULT_START_TAB, null)),

            // Home
            customHomeTitle = sp.getString(Keys.CUSTOM_HOME_TITLE, "").orEmpty(),
            customHomeSlogan = sp.getString(Keys.CUSTOM_HOME_SLOGAN, "").orEmpty(),
            homeCardOrder = HomeCardOrder.fromKey(sp.getString(Keys.HOME_CARD_ORDER, null)),
            isSimpleMode = sp.getBoolean(Keys.IS_SIMPLE_MODE, false),
            isKernelSimpleMode = sp.getBoolean(Keys.IS_KERNEL_SIMPLE_MODE, false),
            isHideVersion = sp.getBooleanWithAliases(
                Keys.IS_HIDE_VERSION,
                false,
                Keys.LEGACY_IS_HIDE_KSU_VERSION,
            ),
            isHideOtherInfo = sp.getBoolean(Keys.IS_HIDE_OTHER_INFO, false),
            showQuickStatsCard = sp.getBoolean(Keys.SHOW_QUICK_STATS_CARD, true),
            isHideLinkCard = sp.getBoolean(Keys.IS_HIDE_LINK_CARD, false),
            hideVisionCard = sp.getBoolean(Keys.HIDE_VISION_CARD, false),
            hideDonateCard = sp.getBoolean(Keys.HIDE_DONATE_CARD, false),
            hideLkmUpdateBanner = sp.getBoolean(Keys.HIDE_LKM_UPDATE_BANNER, false),
            hideKernelReleaseInfo = sp.getBoolean(Keys.HIDE_KERNEL_RELEASE_INFO, false),
            hideAndroidVersionInfo = sp.getBoolean(Keys.HIDE_ANDROID_VERSION_INFO, false),
            hideDeviceModelInfo = sp.getBoolean(Keys.HIDE_DEVICE_MODEL_INFO, false),
            hideManagerVersionInfo = sp.getBoolean(Keys.HIDE_MANAGER_VERSION_INFO, false),
            hideKsudInfo = sp.getBoolean(Keys.HIDE_KSUD_INFO, false),
            hideWorkingModeInfo = sp.getBoolean(Keys.HIDE_WORKING_MODE_INFO, false),
            hideSelinuxInfo = sp.getBoolean(Keys.HIDE_SELINUX_INFO, false),
            isHideSeccompStatus = sp.getBooleanWithAliases(
                Keys.IS_HIDE_SECCOMP_STATUS,
                false,
                Keys.LEGACY_IS_HIDE_SUSFS_STATUS,
            ),
            isHideZygiskImplement = sp.getBooleanWithAliases(
                Keys.IS_HIDE_ZYGISK_IMPLEMENT,
                false,
                Keys.LEGACY_IS_HIDE_ZYGISK_IMPLEMENT_LOWER,
            ),
            isHideMetaModuleImplement = sp.getBooleanWithAliases(
                Keys.IS_HIDE_META_MODULE_IMPLEMENT,
                false,
                Keys.LEGACY_IS_HIDE_METAMODULE_IMPLEMENT_LOWER,
                Keys.LEGACY_IS_HIDE_META_MODULE_IMPLEMENT_LOWER,
            ),

            // Module
            isHideTagRow = sp.getBoolean(Keys.IS_HIDE_TAG_ROW, false),
            showMoreModuleInfo = sp.getBoolean(Keys.SHOW_MORE_MODULE_INFO, false),
            moduleDescriptionMaxLines = sp.getInt(
                Keys.MODULE_DESCRIPTION_MAX_LINES,
                UiPersonalizationConfig.DEFAULT_MODULE_DESCRIPTION_MAX_LINES,
            ).coerceIn(
                UiPersonalizationConfig.MIN_MODULE_DESCRIPTION_LINES,
                UiPersonalizationConfig.MAX_MODULE_DESCRIPTION_LINES,
            ),
            showModuleSize = sp.getBoolean(Keys.SHOW_MODULE_SIZE, true),
            showModuleId = sp.getBoolean(Keys.SHOW_MODULE_ID, true),
            showModuleAuthorAndVersion = sp.getBoolean(Keys.SHOW_MODULE_AUTHOR_VERSION, true),
            showModuleRuntimeAndMountTags = sp.getBoolean(Keys.SHOW_MODULE_RUNTIME_MOUNT_TAGS, true),

            // SuperUser
            hideAppPackageName = sp.getBoolean(Keys.HIDE_APP_PACKAGE_NAME, false),
            hideSuperUserCategoryBar = sp.getBoolean(Keys.HIDE_SU_CATEGORY_BAR, false),
            hideSuperUserStatusBadges = sp.getBoolean(Keys.HIDE_SU_STATUS_BADGES, false),
            enableSuperUserSwipeActions = sp.getBoolean(Keys.ENABLE_SU_SWIPE_ACTIONS, true),
        )
        config = loaded
        return loaded
    }

    fun update(
        context: Context,
        transform: (UiPersonalizationConfig) -> UiPersonalizationConfig,
    ): UiPersonalizationConfig {
        val rawNext = transform(config)
        val sanitized = rawNext.copy(
            customHomeTitle = rawNext.customHomeTitle.trim(),
            customHomeSlogan = rawNext.customHomeSlogan.trim(),
            moduleDescriptionMaxLines = rawNext.moduleDescriptionMaxLines.coerceIn(
                UiPersonalizationConfig.MIN_MODULE_DESCRIPTION_LINES,
                UiPersonalizationConfig.MAX_MODULE_DESCRIPTION_LINES,
            ),
        )
        config = sanitized
        persist(context, sanitized)
        return sanitized
    }

    private fun persist(context: Context, state: UiPersonalizationConfig) {
        prefs(context).edit {
            putString(Keys.CARD_CORNER_STYLE, state.cardCornerStyle.key)
            putString(Keys.LAYOUT_DENSITY, state.layoutDensity.key)
            putBoolean(Keys.SHOW_CARD_OUTLINE, state.showCardOutline)
            putString(Keys.NAV_BAR_STYLE, state.navBarStyle.key)
            putString(Keys.DEFAULT_START_TAB, state.defaultStartTab.key)

            putString(Keys.CUSTOM_HOME_TITLE, state.customHomeTitle)
            putString(Keys.CUSTOM_HOME_SLOGAN, state.customHomeSlogan)
            putString(Keys.HOME_CARD_ORDER, state.homeCardOrder.key)
            putBoolean(Keys.IS_SIMPLE_MODE, state.isSimpleMode)
            putBoolean(Keys.IS_KERNEL_SIMPLE_MODE, state.isKernelSimpleMode)
            putBoolean(Keys.IS_HIDE_VERSION, state.isHideVersion)
            putBoolean(Keys.IS_HIDE_OTHER_INFO, state.isHideOtherInfo)
            putBoolean(Keys.SHOW_QUICK_STATS_CARD, state.showQuickStatsCard)
            putBoolean(Keys.IS_HIDE_LINK_CARD, state.isHideLinkCard)
            putBoolean(Keys.HIDE_VISION_CARD, state.hideVisionCard)
            putBoolean(Keys.HIDE_DONATE_CARD, state.hideDonateCard)
            putBoolean(Keys.HIDE_LKM_UPDATE_BANNER, state.hideLkmUpdateBanner)
            putBoolean(Keys.HIDE_KERNEL_RELEASE_INFO, state.hideKernelReleaseInfo)
            putBoolean(Keys.HIDE_ANDROID_VERSION_INFO, state.hideAndroidVersionInfo)
            putBoolean(Keys.HIDE_DEVICE_MODEL_INFO, state.hideDeviceModelInfo)
            putBoolean(Keys.HIDE_MANAGER_VERSION_INFO, state.hideManagerVersionInfo)
            putBoolean(Keys.HIDE_KSUD_INFO, state.hideKsudInfo)
            putBoolean(Keys.HIDE_WORKING_MODE_INFO, state.hideWorkingModeInfo)
            putBoolean(Keys.HIDE_SELINUX_INFO, state.hideSelinuxInfo)
            putBoolean(Keys.IS_HIDE_SECCOMP_STATUS, state.isHideSeccompStatus)
            putBoolean(Keys.IS_HIDE_ZYGISK_IMPLEMENT, state.isHideZygiskImplement)
            putBoolean(Keys.IS_HIDE_META_MODULE_IMPLEMENT, state.isHideMetaModuleImplement)

            putBoolean(Keys.IS_HIDE_TAG_ROW, state.isHideTagRow)
            putBoolean(Keys.SHOW_MORE_MODULE_INFO, state.showMoreModuleInfo)
            putInt(Keys.MODULE_DESCRIPTION_MAX_LINES, state.moduleDescriptionMaxLines)
            putBoolean(Keys.SHOW_MODULE_SIZE, state.showModuleSize)
            putBoolean(Keys.SHOW_MODULE_ID, state.showModuleId)
            putBoolean(Keys.SHOW_MODULE_AUTHOR_VERSION, state.showModuleAuthorAndVersion)
            putBoolean(Keys.SHOW_MODULE_RUNTIME_MOUNT_TAGS, state.showModuleRuntimeAndMountTags)

            putBoolean(Keys.HIDE_APP_PACKAGE_NAME, state.hideAppPackageName)
            putBoolean(Keys.HIDE_SU_CATEGORY_BAR, state.hideSuperUserCategoryBar)
            putBoolean(Keys.HIDE_SU_STATUS_BADGES, state.hideSuperUserStatusBadges)
            putBoolean(Keys.ENABLE_SU_SWIPE_ACTIONS, state.enableSuperUserSwipeActions)
        }
    }

    fun resetAll(context: Context): UiPersonalizationConfig {
        val defaults = UiPersonalizationConfig()
        config = defaults
        prefs(context).edit {
            Keys.allPersonalizationKeys.forEach { remove(it) }
        }
        return defaults
    }

    internal fun resetInMemory() {
        config = UiPersonalizationConfig()
    }
}
