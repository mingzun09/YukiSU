package org.rouyashiki.yukisu.ui.screen

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.outlined.Home
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import com.itos.coui.icons.CouiIcons
import com.ramcosta.composedestinations.generated.destinations.HomeScreenDestination
import com.ramcosta.composedestinations.generated.destinations.ModuleScreenDestination
import com.ramcosta.composedestinations.generated.destinations.PluginScreenDestination
import com.ramcosta.composedestinations.generated.destinations.SettingScreenDestination
import com.ramcosta.composedestinations.generated.destinations.SuperUserScreenDestination
import com.ramcosta.composedestinations.spec.DirectionDestinationSpec
import org.rouyashiki.yukisu.R

enum class BottomBarDestination(
    val direction: DirectionDestinationSpec,
    @param:StringRes val label: Int,
    val rootRequired: Boolean,
) {
    Home(HomeScreenDestination, R.string.home, false),
    Plugin(PluginScreenDestination, R.string.plugin, true),
    SuperUser(SuperUserScreenDestination, R.string.superuser, true),
    Module(ModuleScreenDestination, R.string.module, true),
    Settings(SettingScreenDestination, R.string.settings, false);

    @Composable
    fun couiOutlinedIcon(): ImageVector = when (this) {
        Home -> Icons.Outlined.Home
        Plugin -> CouiIcons.Outlined.WandSpark
        SuperUser -> CouiIcons.Filled.ShieldUser
        Module -> CouiIcons.Filled.Grid
        Settings -> CouiIcons.Outlined.Setting
    }

    @Composable
    fun couiFilledIcon(): ImageVector = when (this) {
        Home -> Icons.Filled.Home
        Plugin -> CouiIcons.Filled.WandSpark
        SuperUser -> CouiIcons.Filled.ShieldUser
        Module -> CouiIcons.Filled.Grid
        Settings -> CouiIcons.Filled.Setting
    }
}
