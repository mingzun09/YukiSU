package org.rouyashiki.yukisu.ui.screen

import android.annotation.SuppressLint
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.itos.coui.effect.couiButtonFeedback
import com.itos.coui.icon.Icon as CouiIcon
import com.itos.coui.icons.CouiIcons
import com.itos.coui.shape.CouiCapsuleShape
import com.itos.coui.shape.CouiShape
import com.itos.coui.theme.CouiTheme
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.generated.destinations.AppProfileScreenDestination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import org.rouyashiki.yukisu.Natives
import org.rouyashiki.yukisu.R
import org.rouyashiki.yukisu.ui.motion.LocalYukiMotion
import org.rouyashiki.yukisu.ui.motion.MotionRole
import org.rouyashiki.yukisu.ui.component.YukiPullToRefreshBox
import org.rouyashiki.yukisu.ui.kit.LocalTabBottomPadding
import org.rouyashiki.yukisu.ui.kit.YukiBadge
import org.rouyashiki.yukisu.ui.kit.YukiBottomSheet
import org.rouyashiki.yukisu.ui.kit.YukiCheckbox
import org.rouyashiki.yukisu.ui.kit.YukiChipTabOption
import org.rouyashiki.yukisu.ui.kit.YukiChipTabRow
import org.rouyashiki.yukisu.ui.kit.YukiFab
import org.rouyashiki.yukisu.ui.kit.YukiFloatingToolbar
import org.rouyashiki.yukisu.ui.kit.YukiLoadingIndicator
import org.rouyashiki.yukisu.ui.kit.YukiPageScaffold
import org.rouyashiki.yukisu.ui.kit.YukiSearchTopAppBar
import org.rouyashiki.yukisu.ui.kit.YukiSectionDivider
import org.rouyashiki.yukisu.ui.kit.YukiSegmentedControl
import org.rouyashiki.yukisu.ui.kit.YukiShapes
import org.rouyashiki.yukisu.ui.kit.YukiToolbarAction
import org.rouyashiki.yukisu.ui.kit.YukiTopBarIconButton
import org.rouyashiki.yukisu.ui.kit.plus
import org.rouyashiki.yukisu.ui.kit.rememberYukiLazyOverscroll
import org.rouyashiki.yukisu.ui.kit.yukiCardOutlineStroke
import org.rouyashiki.yukisu.ui.theme.CardConfig
import org.rouyashiki.yukisu.ui.theme.LocalYukiExtendedColors
import org.rouyashiki.yukisu.ui.theme.LocalYukiPersonalization
import org.rouyashiki.yukisu.ui.util.rememberSnackbarController
import org.rouyashiki.yukisu.ui.util.module.ModuleModify
import org.rouyashiki.yukisu.ui.viewmodel.AppCategory
import org.rouyashiki.yukisu.ui.viewmodel.SortType
import org.rouyashiki.yukisu.ui.viewmodel.SuperUserViewModel
import org.rouyashiki.yukisu.ui.viewmodel.appGroupComparator
import org.rouyashiki.yukisu.ui.viewmodel.RECENT_APP_WINDOW_MILLIS
import org.rouyashiki.yukisu.ui.viewmodel.isRecentApp
import org.rouyashiki.yukisu.ui.viewmodel.recentAppComparator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first
import kotlin.math.abs

data class BottomSheetMenuItem(
    val icon: ImageVector,
    val titleRes: Int,
    val onClick: () -> Unit
)

private enum class AppSwipeAction {
    GrantRoot,
    UmountModules
}

private enum class SuperUserBatchAction { Allow, Deny, Umount, DisableUmount, Cancel }

@OptIn(ExperimentalMaterial3Api::class)
@Destination<RootGraph>
@Composable
fun SuperUserScreen(navigator: DestinationsNavigator) {
    val viewModel = viewModel<SuperUserViewModel>()
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val context = LocalContext.current
    val snackBarHostState = rememberSnackbarController()

    val showBottomSheet = remember { mutableStateOf(false) }

    val backupLauncher = ModuleModify.rememberAllowlistBackupLauncher(
        context,
        snackBarHostState,
        viewModel
    )
    val restoreLauncher = ModuleModify.rememberAllowlistRestoreLauncher(
        context,
        snackBarHostState,
        viewModel
    )

    LaunchedEffect(navigator) {
        viewModel.search = ""
    }

    LaunchedEffect(viewModel.selectedApps, viewModel.showBatchActions) {
        if (viewModel.showBatchActions && viewModel.selectedApps.isEmpty()) {
            viewModel.showBatchActions = false
        }
    }

    val filteredAndSortedAppGroups = remember(
        viewModel.appGroupList,
        viewModel.selectedCategory,
        viewModel.currentSortType,
        viewModel.search,
        viewModel.showSystemApps
    ) {
        var groups = viewModel.appGroupList

        groups = when (viewModel.selectedCategory) {
            AppCategory.ALL -> groups
            AppCategory.ROOT -> groups.filter { it.allowSu || it.isDynamicManager }
            AppCategory.CUSTOM -> groups.filter { !it.allowSu && !it.isDynamicManager && it.hasCustomProfile }
            AppCategory.DEFAULT -> groups.filter { !it.allowSu && !it.isDynamicManager && !it.hasCustomProfile }
        }

        groups.sortedWith(compareBy(appGroupComparator(viewModel.currentSortType)) { it.sortKey })
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(filteredAndSortedAppGroups, lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (isActive) {
                val now = System.currentTimeMillis()
                nowMillis = now
                val nextExpiry = filteredAndSortedAppGroups
                    .filter { isRecentApp(it.sortKey, now) }
                    .minOfOrNull { it.sortKey.latestInstallOrUpdateTime + RECENT_APP_WINDOW_MILLIS }
                    ?: break
                delay((nextExpiry - now).coerceAtLeast(1L))
            }
        }
    }
    val (recentAppGroups, otherGroups) = remember(filteredAndSortedAppGroups, nowMillis) {
        val (recent, others) = filteredAndSortedAppGroups.partition {
            isRecentApp(it.sortKey, nowMillis)
        }
        recent.sortedWith(compareBy(recentAppComparator()) { it.sortKey }) to others
    }
    val displayedAppGroups = remember(recentAppGroups, otherGroups) {
        recentAppGroups + otherGroups
    }

    val appCounts = remember(viewModel.appGroupList, viewModel.showSystemApps) {
        var rootCount = 0
        var customCount = 0
        var defaultCount = 0
        for (group in viewModel.appGroupList) {
            when {
                group.allowSu || group.isDynamicManager -> rootCount++
                group.hasCustomProfile -> customCount++
                else -> defaultCount++
            }
        }
        mapOf(
            AppCategory.ALL to viewModel.appGroupList.size,
            AppCategory.ROOT to rootCount,
            AppCategory.CUSTOM to customCount,
            AppCategory.DEFAULT to defaultCount,
        )
    }

    val tabBottomPadding = LocalTabBottomPadding.current
    val inBatchMode = viewModel.showBatchActions && viewModel.selectedApps.isNotEmpty()
    val motion = LocalYukiMotion.current
    val grantLabel = stringResource(R.string.grant_authorization)
    val denyLabel = stringResource(R.string.deny_authorization)
    val umountLabel = stringResource(R.string.unmount_modules)
    val disableUmountLabel = stringResource(R.string.disable_unmount)
    val cancelLabel = stringResource(R.string.cancel)
    val allowIcon = CouiIcons.Filled.ShieldCheck
    val denyIcon = CouiIcons.Filled.PrivacyLock
    val umountIcon = CouiIcons.Filled.SquareEyeClosed
    val disableUmountIcon = CouiIcons.Filled.CloudData
    val cancelIcon = CouiIcons.Filled.Close
    val batchToolbarItems = remember(
        grantLabel,
        denyLabel,
        umountLabel,
        disableUmountLabel,
        cancelLabel,
        allowIcon,
        denyIcon,
        umountIcon,
        disableUmountIcon,
        cancelIcon,
    ) {
        listOf(
            YukiToolbarAction(SuperUserBatchAction.Allow, grantLabel, allowIcon),
            YukiToolbarAction(SuperUserBatchAction.Deny, denyLabel, denyIcon),
            YukiToolbarAction(SuperUserBatchAction.Umount, umountLabel, umountIcon),
            YukiToolbarAction(SuperUserBatchAction.DisableUmount, disableUmountLabel, disableUmountIcon),
            YukiToolbarAction(SuperUserBatchAction.Cancel, cancelLabel, cancelIcon),
        )
    }

    YukiPageScaffold(
        topBar = {
            YukiSearchTopAppBar(
                title = stringResource(R.string.superuser),
                titleContent = { TopBarTitle(viewModel.selectedCategory, appCounts) },
                searchText = viewModel.search,
                onSearchTextChange = { viewModel.search = it },
                onClearClick = { viewModel.search = "" },
                actions = {
                    YukiTopBarIconButton(
                        onClick = { showBottomSheet.value = true },
                        icon = CouiIcons.Filled.More,
                        contentDescription = stringResource(id = R.string.settings),
                    )
                },
            )
        },
        bottomBar = {
            Box(modifier = Modifier.padding(bottom = tabBottomPadding)) {
                YukiFloatingToolbar(
                    items = batchToolbarItems,
                    visible = inBatchMode,
                    onItemClick = { action ->
                        when (action) {
                            SuperUserBatchAction.Allow -> scope.launch { viewModel.updateBatchPermissions(true) }
                            SuperUserBatchAction.Deny -> scope.launch { viewModel.updateBatchPermissions(false) }
                            SuperUserBatchAction.Umount -> scope.launch {
                                viewModel.updateBatchPermissions(allowSu = false, umountModules = true)
                            }
                            SuperUserBatchAction.DisableUmount -> scope.launch {
                                viewModel.updateBatchPermissions(allowSu = false, umountModules = false)
                            }
                            SuperUserBatchAction.Cancel -> {
                                viewModel.selectedApps = emptySet()
                                viewModel.showBatchActions = false
                            }
                        }
                    },
                )
            }
        },
        snackbarHost = { SnackbarHost(snackBarHostState.hostState) },
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
        floatingActionButton = {
            val showScrollTopFab by remember(listState) {
                derivedStateOf { listState.firstVisibleItemIndex > 4 }
            }
            AnimatedVisibility(
                visible = !inBatchMode && showScrollTopFab,
                enter = fadeIn(motion.effects()) + scaleIn(motion.spatial(MotionRole.Scale), initialScale = 0.8f),
                exit = fadeOut(motion.effects()) + scaleOut(motion.effects(), targetScale = 0.8f),
            ) {
                Box(modifier = Modifier.padding(bottom = tabBottomPadding)) {
                    YukiFab(
                        onClick = {
                            scope.launch {
                                if (motion.enabled) listState.animateScrollToItem(0) else listState.scrollToItem(0)
                            }
                        },
                    ) {
                        CouiIcon(
                            imageVector = CouiIcons.Filled.Back,
                            contentDescription = stringResource(R.string.scroll_to_top),
                            modifier = Modifier
                                .size(22.dp)
                                .rotate(90f),
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        SuperUserContent(
            innerPadding = innerPadding,
            floatingBottomPadding = tabBottomPadding,
            viewModel = viewModel,
            appCounts = appCounts,
            filteredAndSortedAppGroups = displayedAppGroups,
            recentAppCount = recentAppGroups.size,
            listState = listState,
            navigator = navigator,
            scope = scope,
        )
    }

    // Persistent BottomSheet (never wrapped in `if (showBottomSheet)`)
    SuperUserBottomSheet(
        visible = showBottomSheet,
        viewModel = viewModel,
        appCounts = appCounts,
        backupLauncher = backupLauncher,
        restoreLauncher = restoreLauncher,
        scope = scope,
        listState = listState,
    )
}

@Composable
private fun TopBarTitle(
    selectedCategory: AppCategory,
    appCounts: Map<AppCategory, Int>,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = stringResource(R.string.superuser),
            fontWeight = FontWeight.SemiBold,
        )

        if (selectedCategory != AppCategory.ALL) {
            YukiBadge(
                text = "${stringResource(selectedCategory.displayNameRes)} (${appCounts[selectedCategory] ?: 0})",
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SuperUserContent(
    innerPadding: PaddingValues,
    floatingBottomPadding: androidx.compose.ui.unit.Dp,
    viewModel: SuperUserViewModel,
    appCounts: Map<AppCategory, Int>,
    filteredAndSortedAppGroups: List<SuperUserViewModel.AppGroup>,
    recentAppCount: Int,
    listState: androidx.compose.foundation.lazy.LazyListState,
    navigator: DestinationsNavigator,
    scope: CoroutineScope,
) {
    val allLabel = stringResource(AppCategory.ALL.displayNameRes)
    val rootLabel = stringResource(AppCategory.ROOT.displayNameRes)
    val customLabel = stringResource(AppCategory.CUSTOM.displayNameRes)
    val defaultLabel = stringResource(AppCategory.DEFAULT.displayNameRes)
    val categoryTabs = remember(appCounts, allLabel, rootLabel, customLabel, defaultLabel) {
        listOf(
            YukiChipTabOption(AppCategory.ALL, "$allLabel (${appCounts[AppCategory.ALL] ?: 0})"),
            YukiChipTabOption(AppCategory.ROOT, "$rootLabel (${appCounts[AppCategory.ROOT] ?: 0})"),
            YukiChipTabOption(AppCategory.CUSTOM, "$customLabel (${appCounts[AppCategory.CUSTOM] ?: 0})"),
            YukiChipTabOption(AppCategory.DEFAULT, "$defaultLabel (${appCounts[AppCategory.DEFAULT] ?: 0})"),
        )
    }
    val personalization = LocalYukiPersonalization.current
    val layoutDensity = personalization.layoutDensity
    val listContentPadding = innerPadding.plus(
        start = 16.dp,
        end = 16.dp,
        top = 8.dp,
        bottom = floatingBottomPadding + 24.dp,
    )
    YukiPullToRefreshBox(
        modifier = Modifier.fillMaxSize(),
        indicatorPadding = innerPadding,
        onRefresh = { scope.launch { viewModel.fetchAppList(forceRefresh = true) } },
        isRefreshing = viewModel.isRefreshing,
    ) {
        val overscroll = rememberYukiLazyOverscroll()
        LazyColumn(
            state = listState,
            overscrollEffect = overscroll,
            modifier = Modifier
                .fillMaxSize()
                .consumeWindowInsets(innerPadding),
            contentPadding = listContentPadding,
            verticalArrangement = Arrangement.spacedBy(layoutDensity.listItemSpacing),
        ) {
            if (!personalization.hideSuperUserCategoryBar) {
                item(key = "category_tabs", contentType = "category_tabs") {
                    YukiChipTabRow(
                        items = categoryTabs,
                        selectedKey = viewModel.selectedCategory,
                        onSelect = { category ->
                            viewModel.updateSelectedCategory(category)
                            scope.launch { listState.scrollToItem(0) }
                        },
                        modifier = Modifier.padding(bottom = 4.dp),
                    )
                }
            }
            val recentGroups = if (recentAppCount > 0) filteredAndSortedAppGroups.subList(0, recentAppCount) else emptyList()
            val regularGroups = if (recentAppCount > 0) {
                filteredAndSortedAppGroups.subList(recentAppCount, filteredAndSortedAppGroups.size)
            } else {
                filteredAndSortedAppGroups
            }
            if (recentGroups.isNotEmpty()) {
                item(key = "recent_apps", contentType = "section_header") {
                    Text(
                        text = stringResource(R.string.recently_installed_or_updated),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, bottom = 8.dp)
                            .semantics { heading() }
                    )
                }
                items(
                    items = recentGroups,
                    key = { "${it.uid}-${it.mainApp.displayIdentifier}" },
                    contentType = { "app_group" },
                ) { appGroup ->
                    AppGroupItem(
                        appGroup = appGroup,
                        showBatchActions = viewModel.showBatchActions,
                        isSelected = viewModel.showBatchActions && appGroup.displayIdentifiers.any { viewModel.selectedApps.contains(it) },
                        hidePackageName = personalization.hideAppPackageName,
                        hideStatusBadges = personalization.hideSuperUserStatusBadges,
                        enableSwipeActions = personalization.enableSuperUserSwipeActions,
                        onToggleSelection = {
                            appGroup.displayIdentifiers.forEach { viewModel.toggleAppSelection(it) }
                        },
                        onClick = {
                            if (viewModel.showBatchActions) {
                                appGroup.displayIdentifiers.forEach { viewModel.toggleAppSelection(it) }
                            } else {
                                navigator.navigate(AppProfileScreenDestination(appGroup.mainApp))
                            }
                        },
                        onLongClick = {
                            if (!viewModel.showBatchActions) {
                                viewModel.toggleBatchMode()
                                appGroup.displayIdentifiers.forEach { viewModel.toggleAppSelection(it) }
                            }
                        },
                        onSwipeGrantRoot = {
                            viewModel.updateGroupPermission(
                                appGroup = appGroup,
                                allowSu = !appGroup.allowSu,
                            )
                        },
                        onSwipeUmount = {
                            viewModel.updateGroupPermission(
                                appGroup = appGroup,
                                allowSu = false,
                                umountModules = !appGroup.shouldUmount,
                            )
                        },
                    )
                }
                if (regularGroups.isNotEmpty()) {
                    item(key = "other_apps", contentType = "section_header") {
                        Text(
                            text = stringResource(R.string.other_apps),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, top = 16.dp, bottom = 8.dp)
                                .semantics { heading() }
                        )
                    }
                }
            }
            items(
                items = regularGroups,
                key = { "${it.uid}-${it.mainApp.displayIdentifier}" },
                contentType = { "app_group" },
            ) { appGroup ->
                AppGroupItem(
                    appGroup = appGroup,
                    showBatchActions = viewModel.showBatchActions,
                    isSelected = viewModel.showBatchActions && appGroup.displayIdentifiers.any { viewModel.selectedApps.contains(it) },
                    hidePackageName = personalization.hideAppPackageName,
                    hideStatusBadges = personalization.hideSuperUserStatusBadges,
                    enableSwipeActions = personalization.enableSuperUserSwipeActions,
                    onToggleSelection = {
                        appGroup.displayIdentifiers.forEach { viewModel.toggleAppSelection(it) }
                    },
                    onClick = {
                        if (viewModel.showBatchActions) {
                            appGroup.displayIdentifiers.forEach { viewModel.toggleAppSelection(it) }
                        } else {
                            navigator.navigate(AppProfileScreenDestination(appGroup.mainApp))
                        }
                    },
                    onLongClick = {
                        if (!viewModel.showBatchActions) {
                            viewModel.toggleBatchMode()
                            appGroup.displayIdentifiers.forEach { viewModel.toggleAppSelection(it) }
                        }
                    },
                    onSwipeGrantRoot = {
                        viewModel.updateGroupPermission(
                            appGroup = appGroup,
                            allowSu = !appGroup.allowSu,
                        )
                    },
                    onSwipeUmount = {
                        viewModel.updateGroupPermission(
                            appGroup = appGroup,
                            allowSu = false,
                            umountModules = !appGroup.shouldUmount,
                        )
                    },
                )
            }

            if (filteredAndSortedAppGroups.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier.fillMaxWidth().height(400.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if ((viewModel.isRefreshing || viewModel.appGroupList.isEmpty()) && viewModel.search.isEmpty()) {
                            LoadingAnimation(isLoading = true)
                        } else {
                            EmptyState(
                                selectedCategory = viewModel.selectedCategory,
                                isSearchEmpty = viewModel.search.isNotEmpty()
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SuperUserBottomSheet(
    visible: androidx.compose.runtime.MutableState<Boolean>,
    viewModel: SuperUserViewModel,
    appCounts: Map<AppCategory, Int>,
    backupLauncher: androidx.activity.result.ActivityResultLauncher<android.content.Intent>,
    restoreLauncher: androidx.activity.result.ActivityResultLauncher<android.content.Intent>,
    scope: CoroutineScope,
    listState: androidx.compose.foundation.lazy.LazyListState,
) {
    val motion = LocalYukiMotion.current
    val refreshIcon = CouiIcons.Filled.Transfer
    val hideSysIcon = CouiIcons.Filled.SquareEyeClosed
    val showSysIcon = CouiIcons.Filled.Grid
    val backupIcon = CouiIcons.Filled.CloudData
    val restoreIcon = org.rouyashiki.yukisu.ui.component.YukiCouiIcons.Update
    val bottomSheetMenuItems = remember(viewModel.showSystemApps, refreshIcon, hideSysIcon, showSysIcon, backupIcon, restoreIcon) {
        listOf(
            BottomSheetMenuItem(
                icon = refreshIcon,
                titleRes = R.string.refresh,
                onClick = {
                    scope.launch {
                        viewModel.fetchAppList(forceRefresh = true)
                        visible.value = false
                    }
                },
            ),
            BottomSheetMenuItem(
                icon = if (viewModel.showSystemApps) hideSysIcon else showSysIcon,
                titleRes = if (viewModel.showSystemApps) R.string.hide_system_apps else R.string.show_system_apps,
                onClick = {
                    viewModel.updateShowSystemApps(!viewModel.showSystemApps)
                    visible.value = false
                },
            ),
            BottomSheetMenuItem(
                icon = backupIcon,
                titleRes = R.string.backup_allowlist,
                onClick = {
                    backupLauncher.launch(ModuleModify.createAllowlistBackupIntent())
                    visible.value = false
                },
            ),
            BottomSheetMenuItem(
                icon = restoreIcon,
                titleRes = R.string.restore_allowlist,
                onClick = {
                    restoreLauncher.launch(ModuleModify.createAllowlistRestoreIntent())
                    visible.value = false
                },
            ),
        )
    }

    YukiBottomSheet(
        visible = visible,
        title = stringResource(R.string.menu_options),
        trailingActionLabel = stringResource(R.string.close),
    ) {
        BottomSheetContent(
            menuItems = bottomSheetMenuItems,
            currentSortType = viewModel.currentSortType,
            onSortTypeChanged = { newSortType ->
                viewModel.updateCurrentSortType(newSortType)
                scope.launch {
                    listState.scrollToItem(0)
                    visible.value = false
                }
            },
            selectedCategory = viewModel.selectedCategory,
            onCategorySelected = { newCategory ->
                viewModel.updateSelectedCategory(newCategory)
                scope.launch {
                    if (motion.enabled) listState.animateScrollToItem(0) else listState.scrollToItem(0)
                    visible.value = false
                }
            },
            appCounts = appCounts,
        )
    }
}

@Composable
private fun BottomSheetContent(
    menuItems: List<BottomSheetMenuItem>,
    currentSortType: SortType,
    onSortTypeChanged: (SortType) -> Unit,
    selectedCategory: AppCategory,
    onCategorySelected: (AppCategory) -> Unit,
    appCounts: Map<AppCategory, Int>,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 24.dp),
    ) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(4),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 120.dp),
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(menuItems, key = { it.titleRes }) { menuItem ->
                BottomSheetMenuItemView(menuItem = menuItem)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        YukiSectionDivider(startIndent = 20.dp, endIndent = 20.dp)

        Text(
            text = stringResource(R.string.sort_options),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = CouiTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
        )

        val sortOptions = SortType.entries
        Box(modifier = Modifier.padding(horizontal = 16.dp)) {
            YukiSegmentedControl(
                labels = sortOptions.map { stringResource(it.displayNameRes) },
                selectedIndex = sortOptions.indexOf(currentSortType).coerceAtLeast(0),
                onSelected = { idx -> onSortTypeChanged(sortOptions[idx]) },
                small = true,
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
        YukiSectionDivider(startIndent = 20.dp, endIndent = 20.dp)

        Text(
            text = stringResource(R.string.app_categories),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = CouiTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
        )

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 220.dp),
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(AppCategory.entries.toTypedArray(), key = { it.persistKey }) { category ->
                CategoryChip(
                    category = category,
                    isSelected = selectedCategory == category,
                    onClick = { onCategorySelected(category) },
                    appCount = appCounts[category] ?: 0,
                )
            }
        }
    }
}

@Composable
private fun CategoryChip(
    category: AppCategory,
    isSelected: Boolean,
    onClick: () -> Unit,
    appCount: Int,
    modifier: Modifier = Modifier,
) {
    val dark = CouiTheme.isDark
    val colors = CouiTheme.colorScheme
    val interactionSource = remember { MutableInteractionSource() }
    val bg = if (isSelected) {
        colors.accent.copy(alpha = if (dark) 0.22f else 0.12f)
    } else {
        colors.card
    }
    val fg = if (isSelected) colors.accentOnSurface else colors.onSurface
    val subFg = if (isSelected) colors.accentOnSurface.copy(alpha = 0.8f) else colors.onSurfaceVariant

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(CouiShape(16.dp, 2.5f))
            .background(bg)
            .couiButtonFeedback(dark, interactionSource, list = true)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(category.displayNameRes),
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                ),
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (isSelected) {
                CouiIcon(
                    imageVector = CouiIcons.Filled.ShieldCheck,
                    contentDescription = stringResource(R.string.selected),
                    tint = colors.accentOnSurface,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
        Text(
            text = "$appCount apps",
            style = MaterialTheme.typography.labelSmall,
            color = subFg,
        )
    }
}

@Composable
private fun BottomSheetMenuItemView(menuItem: BottomSheetMenuItem) {
    val dark = CouiTheme.isDark
    val colors = CouiTheme.colorScheme
    val interactionSource = remember { MutableInteractionSource() }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CouiShape(14.dp, 2f))
            .couiButtonFeedback(dark, interactionSource)
            .clickable(interactionSource = interactionSource, indication = null) { menuItem.onClick() }
            .padding(vertical = 6.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(CouiCapsuleShape)
                .background(colors.accent.copy(alpha = if (dark) 0.20f else 0.12f)),
            contentAlignment = Alignment.Center,
        ) {
            CouiIcon(
                imageVector = menuItem.icon,
                contentDescription = stringResource(menuItem.titleRes),
                tint = colors.accentOnSurface,
                modifier = Modifier.size(22.dp),
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = stringResource(menuItem.titleRes),
            style = MaterialTheme.typography.labelSmall,
            color = colors.onSurface,
            textAlign = TextAlign.Center,
            maxLines = 2,
        )
    }
}

@Composable
private fun LoadingAnimation(
    modifier: Modifier = Modifier,
    isLoading: Boolean = true,
) {
    val motion = LocalYukiMotion.current
    AnimatedVisibility(
        visible = isLoading,
        enter = fadeIn(motion.effects()) + scaleIn(motion.spatial(MotionRole.Scale)),
        exit = fadeOut(motion.effects()) + scaleOut(motion.effects()),
        modifier = modifier,
    ) {
        Box(
            modifier = Modifier.padding(16.dp),
            contentAlignment = Alignment.Center,
        ) {
            YukiLoadingIndicator(size = 34.dp)
        }
    }
}

@Composable
@SuppressLint("ModifierParameter")
private fun EmptyState(
    selectedCategory: AppCategory,
    modifier: Modifier = Modifier,
    isSearchEmpty: Boolean = false,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier,
    ) {
        CouiIcon(
            imageVector = if (isSearchEmpty) CouiIcons.Outlined.Search else CouiIcons.Filled.Grid,
            contentDescription = null,
            tint = CouiTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
            modifier = Modifier.size(64.dp),
        )
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = if (isSearchEmpty || selectedCategory == AppCategory.ALL) {
                stringResource(R.string.no_apps_found)
            } else {
                stringResource(R.string.no_apps_in_category)
            },
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodyMedium,
            color = CouiTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun SwipeActionContainer(
    enabled: Boolean,
    onSwipeLeft: suspend () -> Boolean,
    onSwipeRight: suspend () -> Boolean,
    content: @Composable () -> Unit
) {
    val density = LocalDensity.current
    val hapticFeedback = LocalHapticFeedback.current
    val actionThresholdPx = remember(density) { with(density) { 132.dp.toPx() } }
    val maxRevealPx = remember(density) { with(density) { 148.dp.toPx() } }
    val extendedColors = LocalYukiExtendedColors.current
    val rootBackgroundColor = extendedColors.successContainer
    val rootContentColor = extendedColors.onSuccessContainer
    val umountBackgroundColor = extendedColors.dangerContainer
    val umountContentColor = extendedColors.onDangerContainer
    val containerShape = YukiShapes.medium()
    val scope = rememberCoroutineScope()
    var targetOffsetX by remember { mutableFloatStateOf(0f) }
    var gestureAction by remember { mutableStateOf<AppSwipeAction?>(null) }
    var isDragging by remember { mutableStateOf(false) }
    val motion by rememberUpdatedState(LocalYukiMotion.current)
    var revealingAction by remember { mutableStateOf(false) }
    val offsetX by animateFloatAsState(
        targetValue = targetOffsetX,
        animationSpec = when {
            isDragging -> snap()
            revealingAction -> motion.effects()
            else -> motion.spatial(expanding = false)
        },
        label = "appSwipeOffset"
    )
    val renderedOffsetX = if (motion.enabled) offsetX else targetOffsetX
    val action = gestureAction
    val actionDistance = when (action) {
        AppSwipeAction.UmountModules -> -renderedOffsetX
        AppSwipeAction.GrantRoot -> renderedOffsetX
        null -> 0f
    }
    val actionProgress = (actionDistance / actionThresholdPx).coerceIn(0f, 1f)
    val remainingProgress = 1f - actionProgress
    val backgroundAlpha = 1f - remainingProgress * remainingProgress
    val backgroundColor = when (action) {
        AppSwipeAction.GrantRoot -> rootBackgroundColor.copy(alpha = backgroundAlpha)
        AppSwipeAction.UmountModules -> umountBackgroundColor.copy(alpha = backgroundAlpha)
        null -> Color.Transparent
    }
    val contentColor = when (action) {
        AppSwipeAction.GrantRoot -> rootContentColor
        AppSwipeAction.UmountModules -> umountContentColor
        null -> Color.Transparent
    }

    fun updateSwipeOffset(rawOffset: Float) {
        targetOffsetX = rawOffset.coerceIn(-maxRevealPx, maxRevealPx)
        gestureAction = when {
            targetOffsetX < 0f -> AppSwipeAction.UmountModules
            targetOffsetX > 0f -> AppSwipeAction.GrantRoot
            else -> null
        }
    }

    Box(
        modifier = if (action != null && actionProgress > 0f) {
            Modifier
                .fillMaxWidth()
                .clip(containerShape)
                .background(backgroundColor)
        } else {
            Modifier.fillMaxWidth()
        },
    ) {
        if (action != null && actionProgress > 0f) {
            SwipeActionHint(
                action = action,
                contentColor = contentColor.copy(alpha = 0.45f + actionProgress * 0.55f),
                modifier = Modifier
                    .matchParentSize()
                    .padding(horizontal = 24.dp)
            )
        }

        val currentOnSwipeLeft by rememberUpdatedState(onSwipeLeft)
        val currentOnSwipeRight by rememberUpdatedState(onSwipeRight)
        Box(
            modifier = Modifier
                .graphicsLayer { translationX = renderedOffsetX }
                .fillMaxWidth()
                .pointerInput(enabled) {
                    if (!enabled) return@pointerInput

                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        var pointerId = down.id
                        var totalX = 0f
                        var totalY = 0f
                        var horizontalLocked = false
                        var thresholdHapticSent = false

                        while (!horizontalLocked) {
                            val event = awaitPointerEvent(PointerEventPass.Main)
                            val change = event.changes.firstOrNull { it.id == pointerId }
                                ?: event.changes.firstOrNull { it.pressed }
                                ?: return@awaitEachGesture

                            pointerId = change.id

                            if (!change.pressed) {
                                return@awaitEachGesture
                            }

                            val delta = change.positionChange()
                            totalX += delta.x
                            totalY += delta.y

                            val absX = abs(totalX)
                            val absY = abs(totalY)
                            val touchSlop = viewConfiguration.touchSlop

                            if (absY > touchSlop && absY > absX) {
                                return@awaitEachGesture
                            }

                            if (absX > touchSlop * 2.4f && absX > absY * 1.8f) {
                                horizontalLocked = true
                                change.consume()
                                isDragging = true
                                revealingAction = false
                                updateSwipeOffset(totalX)
                            }
                        }

                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Main)
                            val change = event.changes.firstOrNull { it.id == pointerId }
                                ?: event.changes.firstOrNull { it.pressed }
                                ?: break

                            if (!change.pressed) {
                                break
                            }

                            val deltaX = change.positionChange().x
                            if (deltaX != 0f) {
                                change.consume()
                                updateSwipeOffset(targetOffsetX + deltaX)
                                if (!thresholdHapticSent && abs(targetOffsetX) >= actionThresholdPx) {
                                    thresholdHapticSent = true
                                    hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                                }
                            }
                        }

                        isDragging = false
                        val finalOffset = targetOffsetX
                        when {
                            finalOffset <= -actionThresholdPx -> {
                                revealingAction = true
                                targetOffsetX = -maxRevealPx
                                scope.launch {
                                    val destination = -maxRevealPx
                                    snapshotFlow { !motion.enabled || targetOffsetX != destination || offsetX == destination }.first { it }
                                    if (targetOffsetX == destination) {
                                        val _ = currentOnSwipeLeft()
                                        revealingAction = false
                                        targetOffsetX = 0f
                                    }
                                }
                            }
                            finalOffset >= actionThresholdPx -> {
                                revealingAction = true
                                targetOffsetX = maxRevealPx
                                scope.launch {
                                    val destination = maxRevealPx
                                    snapshotFlow { !motion.enabled || targetOffsetX != destination || offsetX == destination }.first { it }
                                    if (targetOffsetX == destination) {
                                        val _ = currentOnSwipeRight()
                                        revealingAction = false
                                        targetOffsetX = 0f
                                    }
                                }
                            }
                            else -> {
                                revealingAction = false
                                targetOffsetX = 0f
                            }
                        }
                    }
                }
        ) {
            content()
        }
    }
}

@Composable
private fun SwipeActionHint(
    action: AppSwipeAction,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    val isEndAction = action == AppSwipeAction.UmountModules
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = if (isEndAction) Arrangement.End else Arrangement.Start
    ) {
        if (action == AppSwipeAction.UmountModules) {
            SwipeActionHintContent(
                icon = CouiIcons.Filled.SquareEyeClosed,
                label = stringResource(R.string.profile_umount_modules),
                contentColor = contentColor,
            )
        } else {
            SwipeActionHintContent(
                icon = CouiIcons.Filled.ShieldCheck,
                label = stringResource(R.string.category_root_apps),
                contentColor = contentColor,
            )
        }
    }
}

@Composable
private fun SwipeActionHintContent(
    icon: ImageVector,
    label: String,
    contentColor: Color,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        CouiIcon(
            imageVector = icon,
            contentDescription = label,
            tint = contentColor,
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = label,
            color = contentColor,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun AppGroupItem(
    appGroup: SuperUserViewModel.AppGroup,
    showBatchActions: Boolean,
    isSelected: Boolean,
    hidePackageName: Boolean = false,
    hideStatusBadges: Boolean = false,
    enableSwipeActions: Boolean = true,
    onToggleSelection: () -> Unit,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onSwipeGrantRoot: suspend () -> Boolean,
    onSwipeUmount: suspend () -> Boolean,
) {
    val mainApp = appGroup.mainApp
    val dark = CouiTheme.isDark
    val couiColors = CouiTheme.colorScheme
    val extendedColors = LocalYukiExtendedColors.current
    val containerColor = when {
        appGroup.isDynamicManager -> extendedColors.infoContainer
        appGroup.isPresetManager -> extendedColors.successContainer
        else -> couiColors.card
    }
    val hasMultiUserBadge = appGroup.apps.size > 1 && appGroup.userName != null
    val hasVisibleBadges = !hideStatusBadges || hasMultiUserBadge
    val showSupporting = !hidePackageName || hasVisibleBadges

    SwipeActionContainer(
        enabled = enableSwipeActions && !showBatchActions && !mainApp.special,
        onSwipeLeft = onSwipeUmount,
        onSwipeRight = onSwipeGrantRoot,
    ) {
        AppGroupListItemLayout(
            onClick = onClick,
            onLongClick = onLongClick,
            containerColor = containerColor,
            headlineContent = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = mainApp.label,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (appGroup.isDynamicManager || appGroup.isPresetManager) {
                        YukiBadge(
                            text = if (appGroup.isDynamicManager) "DYNAMIC KSU" else "KSU",
                            containerColor = if (appGroup.isDynamicManager) {
                                couiColors.controlAccent
                            } else {
                                extendedColors.success
                            },
                            contentColor = Color.White,
                        )
                    }
                }
            },
            supportingContent = if (showSupporting) {
                {
                    Column {
                        if (!hidePackageName) {
                            val summaryText = if (appGroup.apps.size > 1) {
                                stringResource(R.string.group_contains_apps, appGroup.apps.size)
                            } else {
                                mainApp.displayIdentifier
                            }
                            Text(summaryText)
                        }

                        if (hasVisibleBadges) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(top = if (!hidePackageName) 6.dp else 4.dp),
                            ) {
                                if (!hideStatusBadges) {
                                    if (appGroup.allowSu) {
                                        YukiBadge(text = "ROOT")
                                    } else if (appGroup.shouldUmount) {
                                        YukiBadge(
                                            text = "UMOUNT",
                                            containerColor = extendedColors.warningContainer,
                                            contentColor = extendedColors.onWarningContainer,
                                        )
                                    }
                                    if (appGroup.hasCustomProfile) {
                                        YukiBadge(
                                            text = "CUSTOM",
                                            containerColor = extendedColors.successContainer,
                                            contentColor = extendedColors.onSuccessContainer,
                                        )
                                    } else if (!appGroup.allowSu) {
                                        YukiBadge(
                                            text = "DEFAULT",
                                            containerColor = couiColors.onSurfaceVariant.copy(alpha = if (dark) 0.20f else 0.12f),
                                            contentColor = couiColors.onSurfaceVariant,
                                        )
                                    }
                                }
                                if (appGroup.apps.size > 1) {
                                    appGroup.userName?.let {
                                        YukiBadge(
                                            text = it,
                                            containerColor = extendedColors.infoContainer,
                                            contentColor = extendedColors.onInfoContainer,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                null
            },
            leadingContent = {
                val ctx = LocalContext.current
                val iconRequest = remember(ctx, mainApp.packageInfo.packageName, mainApp.packageInfo.lastUpdateTime) {
                    ImageRequest.Builder(ctx)
                        .data(mainApp.packageInfo)
                        .crossfade(false)
                        .build()
                }
                AsyncImage(
                    model = iconRequest,
                    contentDescription = mainApp.label,
                    modifier = Modifier.padding(2.dp).size(44.dp),
                )
            },
            trailingContent = if (showBatchActions) {
                {
                    val selectDescription = stringResource(
                        if (isSelected) R.string.selected else R.string.select,
                    )
                    YukiCheckbox(
                        checked = isSelected,
                        onCheckedChange = { onToggleSelection() },
                        modifier = Modifier.semantics { contentDescription = selectDescription },
                    )
                }
            } else {
                null
            },
        )
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun AppGroupListItemLayout(
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    containerColor: Color,
    headlineContent: @Composable () -> Unit,
    supportingContent: @Composable (() -> Unit)?,
    leadingContent: @Composable (() -> Unit)?,
    trailingContent: @Composable (() -> Unit)?,
) {
    val dark = CouiTheme.isDark
    val itemShape = YukiShapes.medium()
    val outlineStroke = yukiCardOutlineStroke()
    val density = LocalYukiPersonalization.current.layoutDensity
    val couiCardColor = if (CardConfig.isCustomBackgroundEnabled) {
        containerColor.copy(alpha = (containerColor.alpha * CardConfig.cardAlpha).coerceIn(0.15f, 1f))
    } else {
        containerColor
    }
    val interaction = remember { MutableInteractionSource() }
    val borderMod = if (outlineStroke != null) {
        Modifier.border(outlineStroke, itemShape)
    } else {
        Modifier
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(itemShape)
            .background(couiCardColor)
            .then(borderMod)
            .couiButtonFeedback(dark, interaction, list = true)
            .combinedClickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .padding(
                horizontal = (density.cardHorizontalPadding - 2.dp).coerceAtLeast(12.dp),
                vertical = (density.cardVerticalPadding - 2.dp).coerceAtLeast(8.dp),
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leadingContent != null) {
            leadingContent()
            Spacer(modifier = Modifier.width(10.dp))
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            ProvideTextStyle(
                MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Medium,
                    color = CouiTheme.colorScheme.onSurface,
                ),
            ) {
                headlineContent()
            }
            if (supportingContent != null) {
                ProvideTextStyle(
                    MaterialTheme.typography.bodySmall.copy(
                        color = CouiTheme.colorScheme.onSurfaceVariant,
                    ),
                ) {
                    supportingContent()
                }
            }
        }
        if (trailingContent != null) {
            Spacer(modifier = Modifier.width(8.dp))
            trailingContent()
        }
    }
}
