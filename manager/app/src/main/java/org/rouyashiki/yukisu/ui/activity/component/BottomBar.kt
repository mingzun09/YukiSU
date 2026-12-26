package org.rouyashiki.yukisu.ui.activity.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import com.itos.coui.backdrop.CouiBackdrop
import com.ramcosta.composedestinations.generated.NavGraphs
import com.ramcosta.composedestinations.utils.isRouteOnBackStackAsState
import com.ramcosta.composedestinations.utils.rememberDestinationsNavigator
import org.rouyashiki.yukisu.ui.activity.util.AppData
import org.rouyashiki.yukisu.ui.kit.YukiNavItem
import org.rouyashiki.yukisu.ui.kit.YukiNavigationChrome
import org.rouyashiki.yukisu.ui.screen.BottomBarDestination
import org.rouyashiki.yukisu.ui.theme.LocalYukiPersonalization
import org.rouyashiki.yukisu.ui.util.LocalNavigationLeaveGuard
import org.rouyashiki.yukisu.ui.viewmodel.rememberModuleViewModel

@Composable
fun BottomBar(
    navController: NavHostController,
    vertical: Boolean = false,
    visible: Boolean = true,
    backdrop: CouiBackdrop? = null,
) {
    val navigator = navController.rememberDestinationsNavigator()
    val navigationLeaveGuard = LocalNavigationLeaveGuard.current
    val currentRoute = navController.currentBackStackEntryAsState().value?.destination?.route
    val isFullFeatured by AppData.DataRefreshManager.isFullFeatured.collectAsState()
    val personalization = LocalYukiPersonalization.current
    val isHideOtherInfo = personalization.isHideOtherInfo
    val showLabels = personalization.navBarStyle.showLabels

    val superuserCount by AppData.DataRefreshManager.superuserCount.collectAsState()
    val moduleCount by AppData.DataRefreshManager.moduleCount.collectAsState()
    val pluginCount by AppData.DataRefreshManager.pluginCount.collectAsState()
    val moduleUpdateCount = rememberModuleViewModel().availableUpdateCount

    fun badgeCountOf(destination: BottomBarDestination) = when (destination) {
        BottomBarDestination.SuperUser -> superuserCount
        BottomBarDestination.Module -> if (moduleUpdateCount > 0) moduleUpdateCount else moduleCount
        BottomBarDestination.Plugin -> pluginCount
        else -> 0
    }

    val destinations = BottomBarDestination.entries.filter {
        isFullFeatured || !it.rootRequired
    }

    val backStackMatches = destinations.map { destination ->
        val onStack by navController.isRouteOnBackStackAsState(destination.direction)
        destination to onStack
    }
    val activeDestination = destinations.firstOrNull { it.direction.route == currentRoute }
        ?: backStackMatches.lastOrNull { it.second }?.first
        ?: destinations.firstOrNull()

    val items = destinations.map { destination ->
        YukiNavItem(
            id = destination,
            label = stringResource(destination.label),
            couiIcon = destination.couiOutlinedIcon(),
            couiSelectedIcon = destination.couiFilledIcon(),
            selected = destination == activeDestination,
            badgeCount = badgeCountOf(destination),
            showBadge = !isHideOtherInfo,
            isUpdateBadge = destination == BottomBarDestination.Module && moduleUpdateCount > 0,
        )
    }

    YukiNavigationChrome(
        items = items,
        vertical = vertical,
        visible = visible,
        showLabels = showLabels,
        backdrop = backdrop,
        onSelect = { item ->
            val destination = item.id
            if (currentRoute == destination.direction.route) return@YukiNavigationChrome
            navigationLeaveGuard.navigateOrIntercept(currentRoute) {
                val onStack = backStackMatches.firstOrNull { it.first == destination }?.second == true
                if (onStack) navigator.popBackStack(destination.direction, false)
                navigator.navigate(destination.direction) {
                    popUpTo(NavGraphs.root) { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                }
            }
        },
    )
}
