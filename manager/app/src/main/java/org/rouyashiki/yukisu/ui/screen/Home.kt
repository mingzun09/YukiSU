package org.rouyashiki.yukisu.ui.screen

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager
import android.system.Os
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.LocalActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.itos.coui.dialog.CouiDialogDefaults
import com.itos.coui.effect.couiButtonFeedback
import com.itos.coui.icon.Icon as CouiIcon
import com.itos.coui.icons.CouiIcons
import com.itos.coui.shape.CouiCapsuleShape
import com.itos.coui.theme.CouiTheme
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.generated.NavGraphs
import com.ramcosta.composedestinations.generated.destinations.InstallScreenDestination
import com.ramcosta.composedestinations.generated.destinations.ModuleScreenDestination
import com.ramcosta.composedestinations.generated.destinations.SuperUserScreenDestination
import com.ramcosta.composedestinations.generated.destinations.YukiZygiskScreenDestination
import com.ramcosta.composedestinations.generated.destinations.KasumiConfigScreenDestination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import androidx.core.content.pm.PackageInfoCompat
import org.rouyashiki.yukisu.KernelVersion
import org.rouyashiki.yukisu.Natives
import org.rouyashiki.yukisu.R
import org.rouyashiki.yukisu.ui.motion.YukiExpandableContent
import org.rouyashiki.yukisu.integrity.KsudIntegrity
import org.rouyashiki.yukisu.integrity.KsudIntegrityStatus
import org.rouyashiki.yukisu.magica.MagicaHelper
import org.rouyashiki.yukisu.superkey.SuperKeyHelper
import org.rouyashiki.yukisu.ui.MainActivity
import org.rouyashiki.yukisu.ui.component.KsuIsValid
import org.rouyashiki.yukisu.ui.component.rememberConfirmDialog
import org.rouyashiki.yukisu.ui.component.rememberLoadingDialog
import org.rouyashiki.yukisu.ui.component.YukiPullToRefreshBox
import org.rouyashiki.yukisu.ui.kit.LocalTabBottomPadding
import org.rouyashiki.yukisu.ui.kit.YukiBadge
import org.rouyashiki.yukisu.ui.kit.YukiButton
import org.rouyashiki.yukisu.ui.kit.YukiButtonStyle
import org.rouyashiki.yukisu.ui.kit.YukiCard
import org.rouyashiki.yukisu.ui.kit.YukiCardVariant
import org.rouyashiki.yukisu.ui.kit.YukiCompactTopAppBar
import org.rouyashiki.yukisu.ui.kit.YukiDialog
import org.rouyashiki.yukisu.ui.kit.YukiDropdownMenu
import org.rouyashiki.yukisu.ui.kit.YukiLoadingIndicator
import org.rouyashiki.yukisu.ui.kit.YukiMenuEntry
import org.rouyashiki.yukisu.ui.kit.YukiMetricCard
import org.rouyashiki.yukisu.ui.kit.YukiNoticeCard
import org.rouyashiki.yukisu.ui.kit.YukiPageScaffold
import org.rouyashiki.yukisu.ui.kit.YukiSectionDivider
import org.rouyashiki.yukisu.ui.kit.YukiTopBarIconButton
import org.rouyashiki.yukisu.ui.kit.yukiVerticalScroll
import org.rouyashiki.yukisu.ui.theme.LocalYukiExtendedColors
import org.rouyashiki.yukisu.ui.util.LocalSnackbarHost
import org.rouyashiki.yukisu.ui.util.SoftRebootStatus
import androidx.lifecycle.compose.LifecycleResumeEffect
import org.rouyashiki.yukisu.ui.util.isSoftRebootBlockedByKasumi
import org.rouyashiki.yukisu.ui.util.refreshSoftRebootStatus
import org.rouyashiki.yukisu.ui.util.softRebootResultMessage
import org.rouyashiki.yukisu.ui.util.softRebootStatus
import org.rouyashiki.yukisu.ui.util.module.LatestVersionInfo
import org.rouyashiki.yukisu.ui.util.reboot
import org.rouyashiki.yukisu.ui.viewmodel.HomeViewModel
import org.rouyashiki.yukisu.ui.component.SuperKeyDialog
import org.rouyashiki.yukisu.ui.component.rememberSuperKeyDialog
import org.rouyashiki.yukisu.ui.component.SuperKeyAuthResult
import org.rouyashiki.yukisu.ui.util.KsuCli
import org.rouyashiki.yukisu.ui.util.ZYGISK_IMPLEMENT_BUILTIN
import org.rouyashiki.yukisu.ui.util.ZYGISK_IMPLEMENT_ENABLED
import org.rouyashiki.yukisu.ui.util.ZYGISK_IMPLEMENT_NONE
import org.rouyashiki.yukisu.ui.activity.util.AppData
import org.rouyashiki.yukisu.update.CiUpdateCard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val SOFT_REBOOT_COMPLETED_NOTICE = "soft_reboot_completed_notice"
private const val SOFT_REBOOT_FAILED_NOTICE = "soft_reboot_failed_notice"

/**
 * @author ShirkNeko
 * @date 2025/9/29.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Destination<RootGraph>(start = true)
@Composable
fun HomeScreen(navigator: DestinationsNavigator) {
    val context = LocalContext.current
    val activity = LocalActivity.current as? MainActivity
    val viewModel = viewModel<HomeViewModel>()
    val coroutineScope = rememberCoroutineScope()
    val loadingDialog = rememberLoadingDialog()
    val ksudIntegrityStatus by KsudIntegrity.status.collectAsState()
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            coroutineScope.launch {
                KsudIntegrity.refresh(context, notifyOnMismatch = false)
            }
        }
    }

    LaunchedEffect(key1 = navigator) {
        viewModel.loadUserSettings(context)
        coroutineScope.launch {
            viewModel.loadCoreData()
            delay(100)
            viewModel.loadExtendedData(context)
        }

        // 启动数据变化监听（降低频率减少卡顿）
        coroutineScope.launch {
            while (true) {
                delay(15000) // 每15秒检查一次
                viewModel.autoRefreshIfNeeded(context)
            }
        }
    }

    LaunchedEffect(viewModel.dataRefreshTrigger) {
        viewModel.dataRefreshTrigger.collect { _ ->
            // 数据刷新时的额外处理可以在这里添加
        }
    }

    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior(rememberTopAppBarState())
    val scrollState = rememberScrollState()
    val floatingBottomPadding = LocalTabBottomPadding.current

    YukiPageScaffold(
        topBar = {
            TopBar(
                scrollBehavior = scrollBehavior,
                navigator = navigator,
                isDataLoaded = viewModel.isCoreDataLoaded
            )
        },
        contentWindowInsets = WindowInsets.safeDrawing.only(
            WindowInsetsSides.Top + WindowInsetsSides.Horizontal
        )
    ) { innerPadding ->
        YukiPullToRefreshBox(
            isRefreshing = viewModel.isRefreshing,
            onRefresh = { viewModel.onPullRefresh(context) },
            modifier = Modifier
                .fillMaxSize()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .yukiVerticalScroll(scrollState)
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding)
                    .padding(top = 12.dp, start = 16.dp, end = 16.dp, bottom = floatingBottomPadding),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // SuperKey 对话框
                val superKeyDialog = rememberSuperKeyDialog()
                var superKeyAuthSuccess by remember { mutableStateOf(false) }
                val snackbarHostState = LocalSnackbarHost.current

                LaunchedEffect(viewModel.isCoreDataLoaded, superKeyAuthSuccess) {
                    if (viewModel.isCoreDataLoaded) {
                        KsudIntegrity.refresh(context, notifyOnMismatch = false)
                    }
                }

                LaunchedEffect(viewModel.isCoreDataLoaded, viewModel.systemStatus.ksuVersion) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        viewModel.isCoreDataLoaded &&
                        viewModel.systemStatus.ksuVersion != null &&
                        context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) !=
                        PackageManager.PERMISSION_GRANTED
                    ) {
                        val preferences = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
                        if (!preferences.getBoolean(
                                KsudIntegrity.NOTIFICATION_PERMISSION_REQUESTED,
                                false,
                            )
                        ) {
                            preferences.edit {
                                putBoolean(KsudIntegrity.NOTIFICATION_PERMISSION_REQUESTED, true)
                            }
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    }
                }

                // 检查内核是否配置了 SuperKey / 签名（异步，避免阻塞主线程；认证状态变化后自动重查）
                val isSuperKeyConfigured by produceState(
                    initialValue = false,
                    key1 = superKeyAuthSuccess,
                    key2 = viewModel.systemStatus.isManager,
                ) {
                    value = withContext(Dispatchers.IO) { Natives.isSuperKeyConfigured() }
                }
                val isSignatureOk by produceState(
                    initialValue = false,
                    key1 = superKeyAuthSuccess,
                    key2 = viewModel.systemStatus.isManager,
                ) {
                    value = withContext(Dispatchers.IO) { Natives.isSignatureOk() }
                }
                SuperKeyDialog(
                    state = superKeyDialog,
                    onAuthenticate = { superKey ->
                        // 在 IO 线程执行 Native 调用，避免阻塞主线程
                        try {
                            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                val success = Natives.authenticateSuperKey(superKey)
                                if (success) {
                                    SuperKeyHelper.saveSuperKey(context, superKey)
                                }
                                success
                            }
                        } catch (e: Exception) {
                            android.util.Log.e("SuperKey", "Authentication error", e)
                            false
                        }
                    },
                    onResult = { result ->
                        when (result) {
                            is SuperKeyAuthResult.Success -> {
                                superKeyAuthSuccess = true
                                // 强制刷新状态 - 认证成功后需要重新创建 Shell
                                coroutineScope.launch {
                                    // 等待内核状态更新
                                    delay(100)
                                    // 重新创建 Shell（之前的 Shell 没有 root 权限）
                                    withContext(Dispatchers.IO) {
                                        KsuCli.refreshShells()
                                    }
                                    activity?.onManagerAccessChanged()
                                    // 强制刷新数据
                                    viewModel.refreshData(context, forceRefresh = true)
                                    withContext(Dispatchers.IO) {
                                        AppData.DataRefreshManager.refreshData()
                                    }
                                }
                            }
                            is SuperKeyAuthResult.Error -> {
                                coroutineScope.launch {
                                    snackbarHostState.showSnackbar(result.message)
                                }
                            }
                            SuperKeyAuthResult.Canceled -> {}
                        }
                    }
                )

                // 自动尝试用保存的 SuperKey 认证
                LaunchedEffect(viewModel.isCoreDataLoaded) {
                    if (viewModel.isCoreDataLoaded && !viewModel.systemStatus.isManager) {
                        val savedKey = SuperKeyHelper.getSavedSuperKey(context)
                        if (!savedKey.isNullOrBlank()) {
                            try {
                                // 在 IO 线程执行 Native 调用和 Shell 刷新
                                val success = withContext(Dispatchers.IO) {
                                    val authSuccess = Natives.authenticateSuperKey(savedKey)
                                    if (authSuccess) {
                                        // 重新创建 Shell（之前的 Shell 没有 root 权限）
                                        KsuCli.refreshShells()
                                    }
                                    authSuccess
                                }
                                if (success) {
                                    superKeyAuthSuccess = true
                                    activity?.onManagerAccessChanged()
                                    // 强制刷新数据
                                    viewModel.refreshData(context, forceRefresh = true)
                                    withContext(Dispatchers.IO) {
                                        AppData.DataRefreshManager.refreshData()
                                    }
                                }
                            } catch (e: Exception) {
                                android.util.Log.e("SuperKey", "Auto-auth error", e)
                            }
                        }
                    }
                }

                // 状态卡片
                if (viewModel.isCoreDataLoaded) {
                    val isNotManager = !viewModel.systemStatus.isManager
                    val needsSuperKeyAuth = isNotManager && !superKeyAuthSuccess && viewModel.systemStatus.ksuVersion == null

                    StatusCard(
                        systemStatus = viewModel.systemStatus,
                        // SuperKey 模式用于表示「主要依赖 SuperKey」，
                        // 显示规则交给 StatusCard 内部根据 isSuperKeyMode + isSignatureOk 决定徽章组合。
                        isSuperKeyMode = isSuperKeyConfigured || superKeyAuthSuccess,
                        needsSuperKeyAuth = needsSuperKeyAuth,
                        onClickInstall = {
                            navigator.navigate(InstallScreenDestination())
                        },
                        onSuperKeyAuth = {
                            superKeyDialog.show()
                        },
                        isSignatureOk = isSignatureOk,
                        canJailbreak = viewModel.systemStatus.ksuVersion == null &&
                            viewModel.systemInfo.seLinuxStatus == stringResource(R.string.selinux_status_permissive),
                        onJailbreak = {
                            loadingDialog.show()
                            if (!MagicaHelper.launch(context)) {
                                loadingDialog.hide()
                                Toast.makeText(context, R.string.home_jailbreak_failed, Toast.LENGTH_LONG).show()
                            } else {
                                coroutineScope.launch {
                                    delay(30_000)
                                    loadingDialog.hide()
                                    Toast.makeText(context, R.string.jailbreak_timeout, Toast.LENGTH_LONG).show()
                                }
                            }
                        }
                    )

                    CiUpdateCard()
                    SoftRebootStatusCard()

                    if (ksudIntegrityStatus == KsudIntegrityStatus.MISMATCH) {
                        WarningCard(stringResource(R.string.ksud_integrity_warning))
                    }

                    if (viewModel.systemStatus.requireNewKernel) {
                        WarningCard(
                            message = stringResource(
                                if (viewModel.systemStatus.canInstallKernelUpdate) {
                                    R.string.require_kernel_version
                                } else {
                                    R.string.require_kernel_version_gki
                                }
                            ),
                            onClick = if (viewModel.systemStatus.canInstallKernelUpdate) {
                                { navigator.navigate(InstallScreenDestination()) }
                            } else null,
                        )
                    }
                    if (viewModel.systemStatus.requireNewManager) {
                        WarningCard(stringResource(R.string.require_manager_version))
                    }
                    if (viewModel.systemStatus.showLkmUpdate) {
                        WarningCard(
                            message = stringResource(R.string.home_lkm_update_available),
                            color = MaterialTheme.colorScheme.primary,
                            onClick = { navigator.navigate(InstallScreenDestination()) },
                        )
                    }

                    if (viewModel.systemStatus.ksuVersion != null && !viewModel.systemStatus.isRootAvailable) {
                        WarningCard(
                            stringResource(id = R.string.grant_root_failed)
                        )
                    }

                }

                if (viewModel.isExtendedDataLoaded) {
                    val checkUpdate = remember(context) {
                        context.getSharedPreferences("settings", Context.MODE_PRIVATE)
                            .getBoolean("check_update", true)
                    }
                    if (checkUpdate) {
                        LifecycleResumeEffect(viewModel) {
                            viewModel.checkReleaseUpdate()
                            onPauseOrDispose {}
                        }
                        UpdateCard(viewModel.latestVersionInfo)
                    }

                    // ColorOS 17 2-column quick metrics row (SuperUser + Modules)
                    if (viewModel.systemStatus.isManager && !viewModel.isSimpleMode && !viewModel.isHideOtherInfo) {
                        val suCount by AppData.DataRefreshManager.superuserCount.collectAsState()
                        val modCount by AppData.DataRefreshManager.moduleCount.collectAsState()
                        val extColors = LocalYukiExtendedColors.current
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            YukiMetricCard(
                                label = stringResource(R.string.superuser),
                                value = suCount.toString(),
                                icon = CouiIcons.Filled.ShieldUser,
                                accentColor = extColors.info,
                                onClick = {
                                    navigator.navigate(SuperUserScreenDestination) {
                                        popUpTo(NavGraphs.root) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                modifier = Modifier.weight(1f),
                            )
                            YukiMetricCard(
                                label = stringResource(R.string.module),
                                value = modCount.toString(),
                                icon = CouiIcons.Filled.Grid,
                                accentColor = extColors.success,
                                onClick = {
                                    navigator.navigate(ModuleScreenDestination) {
                                        popUpTo(NavGraphs.root) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    // 信息卡片
                    InfoCard(
                        systemInfo = viewModel.systemInfo,
                        isSimpleMode = viewModel.isSimpleMode,
                        canReadHookType = viewModel.systemStatus.isManager &&
                            viewModel.systemStatus.ksuVersion != null,
                        isHideZygiskImplement = viewModel.isHideZygiskImplement,
                        isHideMetaModuleImplement = viewModel.isHideMetaModuleImplement,
                        isHideSeccompStatus = viewModel.isHideSeccompStatus,
                        ksudIntegrityStatus = ksudIntegrityStatus,
                        onYukiZygiskClick = { navigator.navigate(YukiZygiskScreenDestination) },
                    )

                    // 链接卡片
                    if (!viewModel.isSimpleMode && !viewModel.isHideLinkCard) {
                        ContributionCard()
                        DonateCard()
                    }
                }

                if (!viewModel.isExtendedDataLoaded) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        YukiLoadingIndicator()
                    }
                }

                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun UpdateCard(newVersion: LatestVersionInfo) {
    val context = LocalContext.current

    val currentVersionCode = getManagerVersion(context).second
    val newVersionCode = newVersion.versionCode
    val newVersionUrl = newVersion.downloadUrl
    val changelog = newVersion.changelog

    val uriHandler = LocalUriHandler.current
    val title = stringResource(id = R.string.module_changelog)
    val updateText = stringResource(id = R.string.module_update)

    YukiExpandableContent(visible = newVersionCode > currentVersionCode) {
        val updateDialog = rememberConfirmDialog(onConfirm = { uriHandler.openUri(newVersionUrl) })
        WarningCard(
            message = stringResource(id = R.string.new_version_available).format(newVersionCode),
            color = MaterialTheme.colorScheme.outlineVariant,
            onClick = {
                if (changelog.isEmpty()) {
                    uriHandler.openUri(newVersionUrl)
                } else {
                    updateDialog.showConfirm(
                        title = title,
                        content = changelog,
                        markdown = true,
                        confirm = updateText
                    )
                }
            }
        )
    }
}

private data class RebootMenuOption(
    @param:StringRes val label: Int,
    val reason: String = "",
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TopBar(
    scrollBehavior: TopAppBarScrollBehavior? = null,
    navigator: DestinationsNavigator,
    isDataLoaded: Boolean = false
) {
    val rebootTitle = stringResource(R.string.reboot)
    val rebootWarning = stringResource(R.string.jailbreak_reboot_warning)
    val rebootDialog = rememberConfirmDialog(onConfirm = { reboot() })
    val onReboot: (String) -> Unit = { reason ->
        if (Natives.isLateLoadMode && reason.isEmpty()) {
            rebootDialog.showConfirm(title = rebootTitle, content = rebootWarning)
        } else {
            reboot(reason)
        }
    }
    val snowflakeRotation = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        snowflakeRotation.animateTo(
            targetValue = 360f,
            animationSpec = tween(
                durationMillis = 1200,
                easing = FastOutSlowInEasing,
            ),
        )
    }

    val topBarContext = LocalContext.current
    val pm = remember(topBarContext) {
        topBarContext.getSystemService(Context.POWER_SERVICE) as PowerManager?
    }
    var showDropdown by remember { mutableStateOf(false) }
    val softRebootBlocked = isSoftRebootBlockedByKasumi()
    val rebootOptions = buildList {
        add(RebootMenuOption(R.string.reboot))
        if (!softRebootBlocked) add(RebootMenuOption(R.string.reboot_soft, "soft_reboot"))
        @Suppress("DEPRECATION")
        if (pm?.isRebootingUserspaceSupported == true) {
            add(RebootMenuOption(R.string.reboot_userspace, "userspace"))
        }
        add(RebootMenuOption(R.string.reboot_recovery, "recovery"))
        add(RebootMenuOption(R.string.reboot_bootloader, "bootloader"))
        add(RebootMenuOption(R.string.reboot_fastbootd, "fastboot"))
        add(RebootMenuOption(R.string.reboot_download, "download"))
        add(RebootMenuOption(R.string.reboot_edl, "edl"))
    }

    YukiCompactTopAppBar(
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_launcher_monochrome),
                    contentDescription = stringResource(R.string.app_name),
                    tint = CouiTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .size(34.dp)
                        .graphicsLayer { rotationZ = snowflakeRotation.value },
                )
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = CouiTheme.colorScheme.onSurface,
                    maxLines = 1,
                )
            }
        },
        actions = {
            if (isDataLoaded) {
                YukiTopBarIconButton(
                    onClick = { navigator.navigate(KasumiConfigScreenDestination) },
                    icon = CouiIcons.Filled.GridSliders,
                    contentDescription = stringResource(R.string.kasumi_title),
                )
                KsuIsValid {
                    Box {
                        YukiTopBarIconButton(
                            onClick = {
                                refreshSoftRebootStatus()
                                showDropdown = true
                            },
                            icon = Icons.Filled.PowerSettingsNew,
                            contentDescription = stringResource(id = R.string.reboot),
                        )
                        val menuEntries = rebootOptions.map { option ->
                            YukiMenuEntry(
                                value = option.reason,
                                title = stringResource(option.label),
                            )
                        }
                        YukiDropdownMenu(
                            expanded = showDropdown,
                            onDismissRequest = { showDropdown = false },
                            items = menuEntries,
                            onItemClick = { clicked ->
                                showDropdown = false
                                onReboot(clicked.value)
                            },
                        )
                    }
                }
            }
        },
        windowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
        scrollBehavior = scrollBehavior,
    )
}

@Composable
private fun StatusCard(
    systemStatus: HomeViewModel.SystemStatus,
    isSuperKeyMode: Boolean = false,
    needsSuperKeyAuth: Boolean = false,
    isSignatureOk: Boolean = false,
    canJailbreak: Boolean = false,
    onClickInstall: () -> Unit = {},
    onSuperKeyAuth: () -> Unit = {},
    onJailbreak: () -> Unit = {}
) {
    val dark = CouiTheme.isDark
    val extendedColors = LocalYukiExtendedColors.current
    val heroContainer = when {
        systemStatus.ksuVersion != null -> extendedColors.infoContainer
        needsSuperKeyAuth -> extendedColors.warningContainer
        else -> extendedColors.dangerContainer
    }
    val heroContent = when {
        systemStatus.ksuVersion != null -> extendedColors.onInfoContainer
        needsSuperKeyAuth -> extendedColors.onWarningContainer
        else -> extendedColors.onDangerContainer
    }
    YukiCard(
        variant = YukiCardVariant.Elevated,
        containerColor = heroContainer,
        contentColor = heroContent,
        onClick = if (systemStatus.ksuVersion == null || systemStatus.canInstallKernelUpdate) {
            onClickInstall
        } else {
            null
        },
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            when {
                systemStatus.ksuVersion != null -> {
                    val workingModeText = when {
                        Natives.isSafeMode -> stringResource(id = R.string.safe_mode)
                        else -> stringResource(id = R.string.home_working)
                    }

                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CouiCapsuleShape)
                            .background(extendedColors.info.copy(alpha = if (dark) 0.22f else 0.14f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        CouiIcon(
                            imageVector = CouiIcons.Filled.ShieldCheck,
                            contentDescription = stringResource(R.string.home_working),
                            tint = extendedColors.info,
                            modifier = Modifier.size(22.dp),
                        )
                    }

                    Column(Modifier.padding(start = 16.dp).weight(1f)) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            itemVerticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = workingModeText,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = extendedColors.onInfoContainer,
                            )

                            when {
                                isSignatureOk && isSuperKeyMode -> {
                                    YukiBadge(
                                        text = stringResource(id = R.string.home_auth_signature_tag),
                                        containerColor = extendedColors.info.copy(alpha = if (dark) 0.26f else 0.14f),
                                        contentColor = extendedColors.info,
                                    )
                                    YukiBadge(
                                        text = stringResource(id = R.string.home_auth_superkey_tag),
                                        containerColor = extendedColors.success.copy(alpha = if (dark) 0.26f else 0.14f),
                                        contentColor = extendedColors.success,
                                    )
                                }
                                isSignatureOk && !isSuperKeyMode -> {
                                    YukiBadge(
                                        text = stringResource(id = R.string.home_auth_signature_tag),
                                        containerColor = extendedColors.info.copy(alpha = if (dark) 0.26f else 0.14f),
                                        contentColor = extendedColors.info,
                                    )
                                }
                                !isSignatureOk && isSuperKeyMode -> {
                                    YukiBadge(
                                        text = stringResource(id = R.string.home_auth_superkey_tag),
                                        containerColor = extendedColors.success.copy(alpha = if (dark) 0.26f else 0.14f),
                                        contentColor = extendedColors.success,
                                    )
                                }
                            }

                            val machine = remember { Os.uname().machine }
                            if (machine != "aarch64") {
                                YukiBadge(
                                    text = machine,
                                    containerColor = extendedColors.info.copy(alpha = if (dark) 0.26f else 0.14f),
                                    contentColor = extendedColors.info,
                                )
                            }
                        }

                        val ctx = LocalContext.current
                        val isHideVersion by produceState(initialValue = false) {
                            value = withContext(Dispatchers.IO) {
                                ctx.getSharedPreferences("settings", Context.MODE_PRIVATE)
                                    .getBoolean("is_hide_version", false)
                            }
                        }

                        if (!isHideVersion) {
                            Spacer(Modifier.height(4.dp))
                            systemStatus.ksuFullVersion?.let {
                                val ksuver = systemStatus.ksuVersion
                                val versionText = when {
                                    systemStatus.kernelUapiVersion > 0 ->
                                        "$it ($ksuver/${systemStatus.kernelUapiVersion})"
                                    else -> "$it ($ksuver)"
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = stringResource(R.string.home_working_version, versionText),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = extendedColors.onInfoContainer.copy(alpha = 0.78f),
                                    )
                                    if (systemStatus.showCustomLkmBadge) {
                                        YukiBadge(
                                            text = stringResource(R.string.home_lkm_custom),
                                            containerColor = extendedColors.warning.copy(alpha = if (dark) 0.26f else 0.14f),
                                            contentColor = extendedColors.warning,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 需要 SuperKey 认证（未安装或未认证）
                needsSuperKeyAuth -> {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CouiCapsuleShape)
                            .background(extendedColors.warning.copy(alpha = if (dark) 0.22f else 0.14f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        CouiIcon(
                            imageVector = CouiIcons.Filled.Info,
                            contentDescription = stringResource(R.string.home_not_installed),
                            tint = extendedColors.warning,
                            modifier = Modifier.size(22.dp),
                        )
                    }

                    Column(Modifier.padding(start = 16.dp).weight(1f)) {
                        Text(
                            text = stringResource(R.string.home_not_installed),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = extendedColors.onWarningContainer,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.home_click_to_install),
                            style = MaterialTheme.typography.bodySmall,
                            color = extendedColors.onWarningContainer.copy(alpha = 0.80f),
                        )
                    }

                    val keyInteraction = remember { MutableInteractionSource() }
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clickable(
                                interactionSource = keyInteraction,
                                indication = null,
                                role = Role.Button,
                                onClick = onSuperKeyAuth,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CouiCapsuleShape)
                                .background(extendedColors.warning.copy(alpha = if (dark) 0.24f else 0.16f))
                                .couiButtonFeedback(dark, keyInteraction),
                            contentAlignment = Alignment.Center,
                        ) {
                            CouiIcon(
                                imageVector = CouiIcons.Filled.ShieldKey,
                                contentDescription = stringResource(R.string.superkey_auth_title),
                                tint = extendedColors.warning,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }

                else -> {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CouiCapsuleShape)
                            .background(extendedColors.danger.copy(alpha = if (dark) 0.22f else 0.14f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        CouiIcon(
                            imageVector = CouiIcons.Filled.Info,
                            contentDescription = stringResource(R.string.home_not_installed),
                            tint = extendedColors.danger,
                            modifier = Modifier.size(22.dp),
                        )
                    }

                    Column(
                        Modifier
                            .padding(start = 16.dp)
                            .weight(1f),
                    ) {
                        Text(
                            text = stringResource(R.string.home_not_installed),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = extendedColors.onDangerContainer,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.home_click_to_install),
                            style = MaterialTheme.typography.bodySmall,
                            color = extendedColors.onDangerContainer.copy(alpha = 0.80f),
                        )
                    }

                    if (canJailbreak) {
                        YukiButton(
                            onClick = onJailbreak,
                            style = YukiButtonStyle.Destructive,
                        ) {
                            Text(stringResource(R.string.home_jailbreak))
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun SoftRebootStatusCard(status: SoftRebootStatus = softRebootStatus) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val preferences = remember(context) {
        context.getSharedPreferences("settings", Context.MODE_PRIVATE)
    }
    val noticePreference = if (status.result == "failed") {
        SOFT_REBOOT_FAILED_NOTICE
    } else {
        SOFT_REBOOT_COMPLETED_NOTICE
    }
    var dismissedId by remember(preferences, noticePreference) {
        mutableStateOf(preferences.getString(noticePreference, null))
    }
    val message = softRebootResultMessage(context, status)
    val resultId = status.rebootId.takeIf {
        !status.running && (status.result == "completed" || status.result == "failed")
    }
    val visible = message != null && (resultId == null || resultId != dismissedId)
    val onDismiss = resultId?.let { id ->
        {
            preferences.edit { putString(noticePreference, id) }
            dismissedId = id
        }
    }
    val defaultTimeout = if (status.result == "failed") 10_000L else 5_000L
    val timeout = LocalAccessibilityManager.current?.calculateRecommendedTimeoutMillis(
        originalTimeoutMillis = defaultTimeout,
        containsText = true,
        containsControls = true,
    ) ?: defaultTimeout

    LaunchedEffect(resultId, noticePreference, visible, timeout, lifecycleOwner) {
        if (onDismiss != null && visible) {
            lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                delay(timeout)
                onDismiss()
            }
        }
    }
    LaunchedEffect(status.running, status.result, lifecycleOwner) {
        if (status.running || status.result == "completed_pending") {
            lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                while (isActive) {
                    delay(2_000L)
                    refreshSoftRebootStatus()
                }
            }
        }
    }

    YukiExpandableContent(visible = visible) {
        message?.let {
            WarningCard(
                message = it,
                color = MaterialTheme.colorScheme.secondaryContainer,
                onDismiss = onDismiss,
            )
        }
    }
}

@Composable
fun WarningCard(
    message: String,
    color: Color = MaterialTheme.colorScheme.error,
    onClick: (() -> Unit)? = null,
    onDismiss: (() -> Unit)? = null,
) {
    YukiNoticeCard(
        message = message,
        containerColor = color,
        onClick = onClick,
        onDismiss = onDismiss,
    )
}

@Composable
private fun HomeLinkCard(
    title: String,
    content: String,
    onClick: () -> Unit,
) {
    YukiCard(
        variant = YukiCardVariant.Filled,
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = CouiTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = content,
            style = MaterialTheme.typography.bodySmall,
            color = CouiTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
fun ContributionCard() {
    val uriHandler = LocalUriHandler.current
    val link = "https://github.com/Rouyashiki/YukiSU"
    val title = stringResource(R.string.home_ContributionCard_kernelsu)
    val content = stringResource(R.string.home_click_to_ContributionCard_kernelsu)
    val onClick = { uriHandler.openUri(link) }

    HomeLinkCard(
        title = title,
        content = content,
        onClick = onClick,
    )
}

@Composable
fun DonateCard() {
    val uriHandler = LocalUriHandler.current
    val title = stringResource(R.string.home_support_title)
    val content = stringResource(R.string.home_support_content)
    val onClick = { uriHandler.openUri("https://patreon.com/weishu") }

    HomeLinkCard(
        title = title,
        content = content,
        onClick = onClick,
    )
}

@Composable
private fun CouiRowActionIcon(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
) {
    val dark = CouiTheme.isDark
    val interaction = remember { MutableInteractionSource() }
    val bg = if (dark) Color(0x1EFFFFFF) else Color(0x0D000000)
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(CouiCapsuleShape)
            .background(bg)
            .couiButtonFeedback(dark, interaction)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        CouiIcon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = CouiTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
        )
    }
}

private data class HomeInfoEntry(
    val label: String,
    val content: String,
    val icon: ImageVector? = null,
    val contentColor: Color = Color.Unspecified,
    val trailing: (@Composable () -> Unit)? = null,
    val contentScrollable: Boolean = false,
)

@Composable
private fun InfoCard(
    systemInfo: HomeViewModel.SystemInfo,
    isSimpleMode: Boolean,
    canReadHookType: Boolean,
    isHideZygiskImplement: Boolean,
    isHideMetaModuleImplement: Boolean,
    isHideSeccompStatus: Boolean = false,
    ksudIntegrityStatus: KsudIntegrityStatus = KsudIntegrityStatus.UNKNOWN,
    onYukiZygiskClick: () -> Unit = {},
) {
    var showKsudDialog by remember { mutableStateOf(false) }
    var ksudApkVersion by remember { mutableStateOf<String?>(null) }
    var ksudInstalledVersion by remember { mutableStateOf<String?>(null) }
    var showOriginalKernelRelease by remember(systemInfo.originalKernelRelease) {
        mutableStateOf(false)
    }

    LaunchedEffect(ksudIntegrityStatus) {
        val (apk, installed) = withContext(Dispatchers.IO) {
            KsuCli.getKsudVersionsForUi()
        }
        ksudApkVersion = apk
        ksudInstalledVersion = installed
    }

    val ksudUnknown = stringResource(id = R.string.home_ksud_daemon_unknown)
    val apkVer = ksudApkVersion
    val installedVer = ksudInstalledVersion
    val hasMismatch = ksudIntegrityStatus == KsudIntegrityStatus.MISMATCH ||
        (apkVer != null && installedVer != null && apkVer != installedVer)
    val ksudContent = when {
        apkVer == null && installedVer == null -> ksudUnknown
        installedVer == null -> apkVer ?: ksudUnknown
        apkVer == null -> installedVer
        apkVer == installedVer -> apkVer
        else -> "$installedVer / APK: $apkVer"
    }
    val seccompText = when (systemInfo.seccompStatus) {
        -1 -> stringResource(R.string.seccomp_status_not_supported)
        0 -> stringResource(R.string.seccomp_status_disabled)
        1 -> stringResource(R.string.seccomp_status_strict)
        2 -> stringResource(R.string.seccomp_status_filter)
        else -> stringResource(R.string.seccomp_status_unknown)
    }
    val hookType = remember(canReadHookType) {
        if (canReadHookType) {
            runCatching(Natives::getHookType).getOrNull()?.takeIf(String::isNotBlank)
        } else {
            null
        }
    }
    val patchType = remember(canReadHookType) {
        if (canReadHookType) {
            when (runCatching(Natives::getLoadMode).getOrDefault(Natives.LOAD_MODE_UNKNOWN)) {
                Natives.LOAD_MODE_RAMDISK -> "Ramdisk"
                Natives.LOAD_MODE_IMAGE_PATCH -> "ImgPatch"
                Natives.LOAD_MODE_LATE -> "Lateload"
                else -> null
            }
        } else {
            null
        }
    }
    val workingMode = hookType?.let { hook ->
        patchType?.let { patch -> "$hook | $patch" } ?: hook
    }
    val originalKernelRelease = systemInfo.originalKernelRelease
    val displayedKernelRelease = if (showOriginalKernelRelease && originalKernelRelease != null) {
        originalKernelRelease
    } else {
        systemInfo.kernelRelease
    }
    val entries = buildList {
        add(HomeInfoEntry(
            label = stringResource(R.string.home_kernel),
            content = displayedKernelRelease,
            icon = CouiIcons.Filled.ShieldFlash,
            contentScrollable = true,
            trailing = originalKernelRelease?.let {
                {
                    CouiRowActionIcon(
                        icon = if (showOriginalKernelRelease) {
                            CouiIcons.Outlined.WandSpark
                        } else {
                            CouiIcons.Filled.WandSpark
                        },
                        contentDescription = stringResource(
                            if (showOriginalKernelRelease) {
                                R.string.home_kernel_show_effective
                            } else {
                                R.string.home_kernel_show_original
                            },
                        ),
                        onClick = { showOriginalKernelRelease = !showOriginalKernelRelease },
                    )
                }
            },
        ))
        if (!isSimpleMode) {
            add(HomeInfoEntry(
                label = stringResource(R.string.home_android_version),
                content = systemInfo.androidVersion,
                icon = CouiIcons.Filled.PhoneStack,
            ))
        }
        add(HomeInfoEntry(
            label = stringResource(R.string.home_device_model),
            content = systemInfo.deviceModel,
            icon = CouiIcons.Filled.Phone,
        ))
        add(HomeInfoEntry(
            label = stringResource(R.string.home_manager_version),
            content = "${systemInfo.managerVersion.first} (${systemInfo.managerVersion.second.toInt()}/${Natives.getManagerUapiVersion()})",
            icon = CouiIcons.Filled.SettingDetail,
        ))
        add(HomeInfoEntry(
            label = stringResource(id = R.string.home_ksud_daemon_title),
            content = ksudContent,
            icon = CouiIcons.Filled.GridSliders,
            contentColor = if (hasMismatch) LocalYukiExtendedColors.current.danger else Color.Unspecified,
            trailing = {
                CouiRowActionIcon(
                    icon = CouiIcons.Filled.Transfer,
                    contentDescription = stringResource(R.string.home_ksud_daemon_sync),
                    onClick = { showKsudDialog = true },
                )
            },
        ))
        if (!isSimpleMode && workingMode != null) {
            add(HomeInfoEntry(
                label = stringResource(R.string.home_working_mode),
                content = workingMode,
                icon = CouiIcons.Filled.CloudLink,
            ))
        }
        add(HomeInfoEntry(
            label = stringResource(R.string.home_selinux_status),
            content = systemInfo.seLinuxStatus,
            icon = CouiIcons.Filled.ShieldCheck,
        ))
        if (!isHideSeccompStatus) {
            add(HomeInfoEntry(
                label = stringResource(R.string.home_seccomp_status),
                content = seccompText,
                icon = CouiIcons.Filled.PrivacyLock,
            ))
        }
        if (!isHideZygiskImplement && !isSimpleMode &&
            systemInfo.zygiskImplement.isNotEmpty() &&
            systemInfo.zygiskImplement != ZYGISK_IMPLEMENT_NONE
        ) {
            val isYukiZygisk = systemInfo.zygiskImplement == ZYGISK_IMPLEMENT_BUILTIN
            val zygiskContent = if (systemInfo.zygiskImplement == ZYGISK_IMPLEMENT_ENABLED) {
                stringResource(R.string.home_zygisk_implement_enabled)
            } else {
                systemInfo.zygiskImplement
            }
            add(HomeInfoEntry(
                label = stringResource(R.string.home_zygisk_implement),
                content = zygiskContent,
                icon = CouiIcons.Filled.Lab,
                trailing = if (isYukiZygisk) {
                    {
                        CouiRowActionIcon(
                            icon = CouiIcons.Filled.Setting,
                            contentDescription = stringResource(R.string.settings_yukizygisk),
                            onClick = onYukiZygiskClick,
                        )
                    }
                } else null,
            ))
        }
        if (!isHideMetaModuleImplement && !isSimpleMode && systemInfo.metaModuleImplement != "None") {
            add(HomeInfoEntry(
                label = stringResource(R.string.home_meta_module_implement),
                content = systemInfo.metaModuleImplement,
                icon = CouiIcons.Filled.Grid,
            ))
        }
    }

    YukiCard(
        variant = YukiCardVariant.Filled,
        contentPadding = PaddingValues(vertical = 4.dp),
    ) {
        entries.forEachIndexed { index, entry ->
            if (index > 0) {
                YukiSectionDivider(startIndent = 56.dp, endIndent = 16.dp)
            }
            CouiHomeInfoRow(entry = entry)
        }
    }

    // Persistent COUI Dialog (never wrapped in `if (showKsudDialog)`)
    KsudVersionDialog(
        visible = showKsudDialog,
        onDismiss = { showKsudDialog = false },
        onVersionsUpdated = { apk, installed ->
            ksudApkVersion = apk
            ksudInstalledVersion = installed
        },
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CouiHomeInfoRow(entry: HomeInfoEntry) {
    val marqueeModifier = Modifier.basicMarquee(
        iterations = Int.MAX_VALUE,
        repeatDelayMillis = 2_000,
        velocity = 18.dp,
    )
    val contentScrollState = rememberScrollState()
    LaunchedEffect(entry.content, entry.contentScrollable) {
        if (entry.contentScrollable) {
            contentScrollState.scrollTo(0)
        }
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 56.dp)
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        if (entry.icon != null) {
            Box(
                modifier = Modifier.size(28.dp),
                contentAlignment = Alignment.Center,
            ) {
                CouiIcon(
                    imageVector = entry.icon,
                    contentDescription = entry.label,
                    tint = CouiTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = entry.label,
                modifier = marqueeModifier,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = CouiTheme.colorScheme.onSurface,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Clip,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = entry.content,
                modifier = if (entry.contentScrollable) {
                    Modifier.horizontalScroll(contentScrollState)
                } else {
                    marqueeModifier
                },
                style = MaterialTheme.typography.bodySmall,
                color = if (entry.contentColor == Color.Unspecified) {
                    CouiTheme.colorScheme.onSurfaceVariant
                } else {
                    entry.contentColor
                },
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Clip,
            )
        }
        if (entry.trailing != null) {
            Spacer(modifier = Modifier.width(8.dp))
            entry.trailing.invoke()
        }
    }
}

@Composable
private fun KsudVersionDialog(
    visible: Boolean,
    onDismiss: () -> Unit,
    onVersionsUpdated: (apk: String?, installed: String?) -> Unit = { _, _ -> },
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val resources = LocalResources.current

    var apkVersion by remember { mutableStateOf<String?>(null) }
    var installedVersion by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(true) }
    var syncing by remember { mutableStateOf(false) }

    LaunchedEffect(visible) {
        if (!visible) return@LaunchedEffect
        loading = true
        val (apk, installed) = KsuCli.getKsudVersionsForUi()
        apkVersion = apk
        installedVersion = installed
        loading = false
    }

    YukiDialog(
        visible = visible,
        title = stringResource(id = R.string.home_ksud_daemon_title),
        onDismissRequest = { if (!syncing) onDismiss() },
        confirmText = stringResource(id = R.string.close),
        confirmEnabled = !syncing,
        onConfirm = { if (!syncing) onDismiss() },
        dismissText = if (syncing) {
            stringResource(id = R.string.home_ksud_daemon_syncing)
        } else {
            stringResource(id = R.string.home_ksud_daemon_sync)
        },
        onDismissAction = {
            if (loading || syncing) return@YukiDialog
            syncing = true
            scope.launch {
                KsuCli.updateKsudDaemonForUi()
                KsudIntegrity.refresh(context, notifyOnMismatch = false)
                val (apk, installed) = KsuCli.getKsudVersionsForUi()
                apkVersion = apk
                installedVersion = installed
                onVersionsUpdated(apk, installed)
                syncing = false
            }
        },
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = CouiDialogDefaults.contentPadding),
        ) {
            if (loading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    YukiLoadingIndicator()
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(
                            id = R.string.home_ksud_daemon_apk_version,
                            apkVersion ?: resources.getString(R.string.home_ksud_daemon_unknown),
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        text = stringResource(
                            id = R.string.home_ksud_daemon_installed_version,
                            installedVersion ?: resources.getString(R.string.home_ksud_daemon_unknown),
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }
    }
}

fun getManagerVersion(context: Context): Pair<String, Long> {
    val packageInfo = context.packageManager.getPackageInfo(context.packageName, 0)!!
    val versionCode = PackageInfoCompat.getLongVersionCode(packageInfo)
    return Pair(packageInfo.versionName!!, versionCode)
}

@Preview
@Composable
private fun StatusCardPreview() {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        StatusCard(
            HomeViewModel.SystemStatus(
                isManager = true,
                ksuVersion = 1,
                kernelVersion = KernelVersion(5, 10, 101),
                isRootAvailable = true
            )
        )

        StatusCard(
            HomeViewModel.SystemStatus(
                isManager = true,
                ksuVersion = 10000,
                kernelVersion = KernelVersion(5, 10, 101),
                isRootAvailable = true
            )
        )

        StatusCard(
            HomeViewModel.SystemStatus(
                isManager = false,
                ksuVersion = null,
                kernelVersion = KernelVersion(5, 10, 101),
                isRootAvailable = false
            )
        )

        StatusCard(
            HomeViewModel.SystemStatus(
                isManager = false,
                ksuVersion = null,
                kernelVersion = KernelVersion(4, 10, 101),
                isRootAvailable = false
            )
        )
    }
}

@Preview
@Composable
private fun WarningCardPreview() {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        WarningCard(message = "Warning message")
        WarningCard(
            message = "Warning message ",
            MaterialTheme.colorScheme.outlineVariant,
            onClick = {})
    }
}
