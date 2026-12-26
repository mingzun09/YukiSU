package org.rouyashiki.yukisu.ui.screen

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.DeveloperMode
import androidx.compose.material.icons.filled.ElectricalServices
import androidx.compose.material.icons.filled.Fence
import androidx.compose.material.icons.filled.FolderOff
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Update
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.WebAsset
import androidx.compose.material.icons.rounded.FolderDelete
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.core.content.edit
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import com.itos.coui.theme.CouiTheme
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.generated.destinations.AboutScreenDestination
import com.ramcosta.composedestinations.generated.destinations.AppProfileTemplateScreenDestination
import com.ramcosta.composedestinations.generated.destinations.FeatureControlScreenDestination
import com.ramcosta.composedestinations.generated.destinations.FlashScreenDestination
import com.ramcosta.composedestinations.generated.destinations.LogViewerScreenDestination
import com.ramcosta.composedestinations.generated.destinations.MoreSettingsScreenDestination
import com.ramcosta.composedestinations.generated.destinations.UmountManagerScreenDestination
import com.ramcosta.composedestinations.generated.destinations.UtsViewScreenDestination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.rouyashiki.yukisu.BuildConfig
import org.rouyashiki.yukisu.Natives
import org.rouyashiki.yukisu.R
import org.rouyashiki.yukisu.magica.MagicaHelper
import org.rouyashiki.yukisu.readDefaultUmountModules
import org.rouyashiki.yukisu.ui.activity.util.AppData
import org.rouyashiki.yukisu.ui.component.ConfirmResult
import org.rouyashiki.yukisu.ui.component.DialogHandle
import org.rouyashiki.yukisu.ui.component.SuperKeySettingsDialog
import org.rouyashiki.yukisu.ui.component.YukiIcon
import org.rouyashiki.yukisu.ui.component.rememberConfirmDialog
import org.rouyashiki.yukisu.ui.component.rememberCustomDialog
import org.rouyashiki.yukisu.ui.component.rememberLoadingDialog
import org.rouyashiki.yukisu.ui.kasumi.util.KasumiManager
import org.rouyashiki.yukisu.ui.kit.LocalTabBottomPadding
import org.rouyashiki.yukisu.ui.kit.YukiBottomSheet
import org.rouyashiki.yukisu.ui.kit.YukiCollapsibleTopAppBar
import org.rouyashiki.yukisu.ui.kit.YukiItemPosition
import org.rouyashiki.yukisu.ui.kit.YukiListItem
import org.rouyashiki.yukisu.ui.kit.YukiPageScaffold
import org.rouyashiki.yukisu.ui.kit.YukiSection
import org.rouyashiki.yukisu.ui.kit.YukiSectionDivider
import org.rouyashiki.yukisu.ui.kit.YukiSingleChoiceDialog
import org.rouyashiki.yukisu.ui.kit.YukiSingleChoiceOption
import org.rouyashiki.yukisu.ui.kit.YukiSwitchItem
import org.rouyashiki.yukisu.ui.kit.plus
import org.rouyashiki.yukisu.ui.kit.rememberYukiAppBarScrollBehavior
import org.rouyashiki.yukisu.ui.kit.rememberYukiCompensatedPadding
import org.rouyashiki.yukisu.ui.kit.rememberYukiLazyOverscroll
import org.rouyashiki.yukisu.ui.motion.YukiExpandableContent
import org.rouyashiki.yukisu.ui.screen.feature.FeatureQuery
import org.rouyashiki.yukisu.ui.screen.feature.featureReads
import org.rouyashiki.yukisu.ui.util.getBugreportFile
import org.rouyashiki.yukisu.ui.util.isSoftRebootBlockedByKasumi
import org.rouyashiki.yukisu.ui.util.isSoftRebootEnabled
import org.rouyashiki.yukisu.ui.util.isUtsViewSupported
import org.rouyashiki.yukisu.ui.util.refreshSoftRebootStatus
import org.rouyashiki.yukisu.ui.util.rememberSnackbarController
import org.rouyashiki.yukisu.ui.util.setSoftRebootEnabled
import org.rouyashiki.yukisu.ui.util.softRebootBlockedMessage
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

private val SPACING_MEDIUM = 8.dp
private val SPACING_LARGE = 16.dp

enum class SettingsItemPosition(val index: Int, val count: Int) {
    First(0, 3),
    Middle(1, 3),
    Last(2, 3),
    Only(0, 1);

    fun toYukiPosition(): YukiItemPosition = when (this) {
        First -> YukiItemPosition.First
        Middle -> YukiItemPosition.Middle
        Last -> YukiItemPosition.Last
        Only -> YukiItemPosition.Only
    }
}

internal data class SettingsKernelState(
    val manager: Boolean,
    val suLog: Boolean? = null,
    val lateLoad: Boolean? = null,
    val defaultUmount: Boolean? = null,
)

private val settingsFeatureValues = FeatureQuery(blocksWrites = false) {
    Natives.isSuLogEnabled() to readDefaultUmountModules()
}

internal fun changeDefaultUmount(
    enabled: Boolean,
    write: (Boolean) -> Boolean = { Natives.setDefaultUmountModules(it) },
    read: () -> Boolean? = { readDefaultUmountModules() },
): Pair<Boolean, Boolean?> {
    val saved = write(enabled)
    return saved to if (saved) enabled else read()
}

internal object SettingsKernelCache {
    @Volatile
    var kernelState: SettingsKernelState? = null
    @Volatile
    var builtinMountEnabled: Boolean? = null
    @Volatile
    var utsViewSupported: Boolean? = null

    fun peek(fallbackManager: Boolean = false): SettingsKernelState? =
        kernelState ?: if (fallbackManager) SettingsKernelState(manager = true) else null

    suspend fun preload() {
        try {
            val manager = featureReads.isManager()
            val seed = kernelState?.takeIf { it.manager == manager } ?: SettingsKernelState(manager = manager)
            kernelState = seed
            coroutineScope {
                val lateLoadJob = async(Dispatchers.IO) {
                    runCatching { Natives.isLateLoadMode }.getOrNull()
                }
                val featuresJob = if (manager) {
                    async(Dispatchers.IO) {
                        runCatching { featureReads.read(settingsFeatureValues) }.getOrNull()
                    }
                } else null
                val builtinJob = if (manager) {
                    async(Dispatchers.IO) {
                        runCatching { KasumiManager.isBuiltinMountEnabled() }.getOrNull()
                    }
                } else null
                val utsJob = if (manager) {
                    async(Dispatchers.IO) {
                        runCatching { isUtsViewSupported() }.getOrNull()
                    }
                } else null

                val lateLoad = lateLoadJob.await()
                val features = featuresJob?.await()
                val builtin = builtinJob?.await()
                val uts = utsJob?.await()

                if (builtin != null) builtinMountEnabled = builtin
                if (uts != null) utsViewSupported = uts
                kernelState = (kernelState ?: seed).copy(
                    manager = manager,
                    lateLoad = lateLoad ?: kernelState?.lateLoad,
                    suLog = features?.first ?: kernelState?.suLog,
                    defaultUmount = features?.second ?: kernelState?.defaultUmount,
                )
            }
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            android.util.Log.w("Settings", "Failed to preload kernel settings", error)
        }
    }
}

internal class SettingsViewModel : ViewModel() {
    var kernelState by mutableStateOf<SettingsKernelState?>(SettingsKernelCache.kernelState)
    var builtinMountEnabled by mutableStateOf<Boolean?>(SettingsKernelCache.builtinMountEnabled)
    var utsViewSupported by mutableStateOf<Boolean?>(SettingsKernelCache.utsViewSupported)
}

@Composable
internal fun rememberSettingsKernelState(
    readManager: suspend () -> Boolean = featureReads::isManager,
    readLateLoad: suspend () -> Boolean = { withContext(Dispatchers.IO) { Natives.isLateLoadMode } },
    initial: SettingsKernelState? = null,
    onUpdated: (SettingsKernelState?) -> Unit = {},
    readFeatures: suspend () -> Pair<Boolean, Boolean?> = { featureReads.read(settingsFeatureValues) },
): MutableState<SettingsKernelState?> {
    val scope = rememberCoroutineScope()
    val kernel = remember { mutableStateOf(initial) }
    fun updateKernel(next: SettingsKernelState?) {
        kernel.value = next
        onUpdated(next)
    }
    LifecycleResumeEffect(Unit) {
        val refresh = scope.launch {
            try {
                val manager = readManager()
                if (kernel.value?.manager != manager) updateKernel(SettingsKernelState(manager))
                launch {
                    val lateLoad = try {
                        readLateLoad()
                    } catch (error: CancellationException) {
                        throw error
                    } catch (error: Exception) {
                        android.util.Log.w("Settings", "Failed to read late-load mode", error)
                        null
                    }
                    updateKernel(kernel.value?.copy(lateLoad = lateLoad))
                }
                if (manager) {
                    val (suLog, defaultUmount) = readFeatures()
                    updateKernel(kernel.value?.copy(suLog = suLog, defaultUmount = defaultUmount))
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                android.util.Log.w("Settings", "Failed to read kernel settings", error)
            }
        }
        onPauseOrDispose { refresh.cancel() }
    }
    return kernel
}

private class SettingsScrollPosition(offset: Int) {
    val provisional = ScrollState(offset)
    private val restored = if (offset > 0) ScrollState(offset) else provisional
    val settled: ScrollState
        get() = if (provisional.lastScrolledForward || provisional.lastScrolledBackward) provisional else restored

    companion object {
        val Saver = Saver<SettingsScrollPosition, Int>(
            save = { it.settled.value },
            restore = ::SettingsScrollPosition,
        )
    }
}

@Composable
internal fun rememberSettingsScrollState(kernel: SettingsKernelState?): ScrollState {
    val position = rememberSaveable(saver = SettingsScrollPosition.Saver) { SettingsScrollPosition(0) }
    val loadingRows = kernel == null || (kernel.manager && kernel.suLog == null)
    return if (loadingRows) position.provisional else position.settled
}

@OptIn(ExperimentalMaterial3Api::class)
@Destination<RootGraph>
@Composable
fun SettingScreen(navigator: DestinationsNavigator) {
    val snackBarHost = rememberSnackbarController()
    val context = LocalContext.current
    val resources = LocalResources.current
    val prefs = remember(context) { context.getSharedPreferences("settings", Context.MODE_PRIVATE) }
    val scope = rememberCoroutineScope()
    val settingsViewModel = viewModel<SettingsViewModel>()
    val initialKernelState = remember {
        settingsViewModel.kernelState ?: SettingsKernelCache.peek(
            fallbackManager = AppData.DataRefreshManager.isFullFeatured.value,
        )
    }
    var kernel by rememberSettingsKernelState(
        initial = initialKernelState,
        onUpdated = {
            settingsViewModel.kernelState = it
            if (it != null) SettingsKernelCache.kernelState = it
        },
    )
    val isKsuManager = kernel?.manager == true
    val listState = rememberLazyListState()
    val scrollBehavior = rememberYukiAppBarScrollBehavior(listState)
    val overscroll = rememberYukiLazyOverscroll(scrollBehavior)
    val tabBottomPadding = LocalTabBottomPadding.current
    val showLogSheet = remember { mutableStateOf(false) }

    var selectedEngine by rememberSaveable {
        mutableStateOf(prefs.getString("webui_engine", "default") ?: "default")
    }
    var autoJailbreak by rememberSaveable {
        mutableStateOf(MagicaHelper.isAutoJailbreakEnabled(context))
    }
    var useSoftReboot by rememberSaveable {
        mutableStateOf(isSoftRebootEnabled(context))
    }
    val softRebootBlocked = isSoftRebootBlockedByKasumi()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        refreshSoftRebootStatus()
    }
    val isLateLoadMode = kernel?.lateLoad == true
    val loadingDialog = rememberLoadingDialog()
    val superKeyDialog = rememberCustomDialog { dismiss ->
        SuperKeySettingsDialog(
            onDismiss = dismiss,
            onKeyCleared = {
                scope.launch {
                    snackBarHost.showSnackbar(
                        resources.getString(R.string.clear_super_key) + " ✓",
                    )
                }
            },
        )
    }

    val exportBugreportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/gzip"),
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val saved = loadingDialog.withLoading {
                runCatching {
                    withContext(Dispatchers.IO) {
                        val output = checkNotNull(context.contentResolver.openOutputStream(uri))
                        output.use { outputStream ->
                            getBugreportFile(context).inputStream().use { input ->
                                input.copyTo(outputStream)
                            }
                        }
                    }
                }.onFailure {
                    if (it is CancellationException) throw it
                }.isSuccess
            }
            val message = if (saved) R.string.log_saved else R.string.operation_failed
            snackBarHost.showSnackbar(resources.getString(message))
        }
    }

    YukiPageScaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            YukiCollapsibleTopAppBar(
                title = stringResource(R.string.settings),
                scrollBehavior = scrollBehavior,
            )
        },
        snackbarHost = { SnackbarHost(snackBarHost.hostState) },
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
    ) { paddingValues ->
        val contentPadding = rememberYukiCompensatedPadding(scrollBehavior, paddingValues)
        val listContentPadding = contentPadding.plus(bottom = tabBottomPadding + SPACING_LARGE)
        LazyColumn(
            state = listState,
            overscrollEffect = overscroll,
            modifier = Modifier
                .fillMaxSize()
                .consumeWindowInsets(paddingValues),
            contentPadding = listContentPadding,
        ) {
            if (isKsuManager) {
                item(key = "configuration") {
                    SettingsGroupCard(
                        title = stringResource(R.string.configuration),
                    ) {
                        SettingItem(
                            icon = Icons.Filled.Fence,
                            title = stringResource(R.string.settings_profile_template),
                            summary = stringResource(R.string.settings_profile_template_summary),
                            groupPosition = SettingsItemPosition.First,
                            onClick = { navigator.navigate(AppProfileTemplateScreenDestination) },
                        )

                        FeatureControlSetting { navigator.navigate(FeatureControlScreenDestination) }

                        var builtinMountEnabled by remember {
                            mutableStateOf(settingsViewModel.builtinMountEnabled ?: SettingsKernelCache.builtinMountEnabled)
                        }
                        var builtinLoading by remember { mutableStateOf(builtinMountEnabled == null) }
                        var builtinSaving by remember { mutableStateOf(false) }
                        LaunchedEffect(Unit) {
                            try {
                                val enabled = KasumiManager.isBuiltinMountEnabled()
                                builtinMountEnabled = enabled
                                settingsViewModel.builtinMountEnabled = enabled
                                SettingsKernelCache.builtinMountEnabled = enabled
                            } catch (error: Exception) {
                                if (error is CancellationException) throw error
                            } finally {
                                builtinLoading = false
                            }
                        }
                        SwitchItem(
                            icon = Icons.Filled.Storage,
                            title = stringResource(R.string.kasumi_builtin_mount),
                            summary = stringResource(
                                if (builtinMountEnabled == null && !builtinLoading) {
                                    R.string.operation_failed
                                } else {
                                    R.string.kasumi_builtin_mount_desc
                                },
                            ),
                            checked = builtinMountEnabled,
                            enabled = !builtinLoading && !builtinSaving,
                            loading = builtinLoading || builtinSaving,
                            onCheckedChange = { enable ->
                                if (!builtinSaving) {
                                    builtinSaving = true
                                    scope.launch {
                                        try {
                                            KasumiManager.setBuiltinMountEnabled(enable)
                                            builtinMountEnabled = enable
                                            settingsViewModel.builtinMountEnabled = enable
                                            SettingsKernelCache.builtinMountEnabled = enable
                                            snackBarHost.showSnackbar(
                                                resources.getString(
                                                    if (enable) R.string.kasumi_toast_builtin_enabled
                                                    else R.string.kasumi_toast_builtin_disabled,
                                                ),
                                            )
                                        } catch (error: Exception) {
                                            if (error is CancellationException) throw error
                                            snackBarHost.showSnackbar(resources.getString(R.string.kasumi_toast_builtin_failed))
                                        } finally {
                                            builtinSaving = false
                                        }
                                    }
                                }
                            },
                        )

                        SettingItem(
                            icon = Icons.Filled.Key,
                            title = stringResource(R.string.settings_superkey_management),
                            summary = stringResource(R.string.settings_superkey_management_summary),
                            onClick = { superKeyDialog.show() },
                        )

                        var umountSaving by remember { mutableStateOf(false) }
                        SwitchItem(
                            icon = Icons.Rounded.FolderDelete,
                            title = stringResource(id = R.string.settings_umount_modules_default),
                            summary = stringResource(
                                if (kernel?.defaultUmount == null) R.string.feature_state_unavailable
                                else R.string.settings_umount_modules_default_summary,
                            ),
                            checked = kernel?.defaultUmount,
                            enabled = !umountSaving,
                            loading = umountSaving,
                            onCheckedChange = { enabled ->
                                if (!umountSaving) {
                                    umountSaving = true
                                    scope.launch {
                                        val saved = try {
                                            val (success, value) = featureReads.change { changeDefaultUmount(enabled) }
                                            val updated = kernel?.copy(defaultUmount = value)
                                            kernel = updated
                                            settingsViewModel.kernelState = updated
                                            if (updated != null) SettingsKernelCache.kernelState = updated
                                            success
                                        } finally {
                                            umountSaving = false
                                        }
                                        if (!saved) snackBarHost.showSnackbar(resources.getString(R.string.setting_change_failed))
                                    }
                                }
                            },
                        )

                        val utsViewSupported by produceState<Boolean?>(
                            initialValue = settingsViewModel.utsViewSupported ?: SettingsKernelCache.utsViewSupported,
                        ) {
                            val supported = isUtsViewSupported()
                            settingsViewModel.utsViewSupported = supported
                            SettingsKernelCache.utsViewSupported = supported
                            value = supported
                        }
                        SettingItem(
                            icon = Icons.Filled.Language,
                            title = stringResource(R.string.settings_uts_view),
                            groupPosition = SettingsItemPosition.Last,
                            summary = if (utsViewSupported == false) {
                                stringResource(R.string.feature_status_unsupported_summary)
                            } else {
                                stringResource(R.string.settings_uts_view_summary)
                            },
                            enabled = utsViewSupported == true,
                            onClick = {
                                if (utsViewSupported == true) {
                                    navigator.navigate(UtsViewScreenDestination)
                                }
                            },
                        )
                    }
                }
            }

            item(key = "app_settings") {
                SettingsGroupCard(title = stringResource(R.string.app_settings)) {
                    var checkUpdate by rememberSaveable {
                        mutableStateOf(prefs.getBoolean("check_update", true))
                    }
                    SwitchItem(
                        icon = Icons.Filled.Update,
                        title = stringResource(R.string.settings_check_update),
                        summary = stringResource(R.string.settings_check_update_summary),
                        checked = checkUpdate,
                        groupPosition = SettingsItemPosition.First,
                        onCheckedChange = { enabled ->
                            prefs.edit { putBoolean("check_update", enabled) }
                            checkUpdate = enabled
                        },
                    )

                    var checkCiUpdate by rememberSaveable {
                        mutableStateOf(prefs.getBoolean("check_ci_update", false))
                    }
                    YukiExpandableContent(visible = checkUpdate) {
                        SwitchItem(
                            icon = Icons.Filled.DeveloperMode,
                            title = stringResource(R.string.settings_check_ci_update),
                            summary = stringResource(R.string.settings_check_ci_update_summary),
                            checked = checkCiUpdate,
                            onCheckedChange = { enabled ->
                                prefs.edit { putBoolean("check_ci_update", enabled) }
                                checkCiUpdate = enabled
                            },
                        )
                    }

                    var autoUpdateKsud by rememberSaveable {
                        mutableStateOf(prefs.getBoolean("auto_update_ksud", true))
                    }
                    SwitchItem(
                        icon = Icons.Filled.Sync,
                        title = stringResource(R.string.settings_auto_update_ksud),
                        summary = stringResource(R.string.settings_auto_update_ksud_summary),
                        checked = autoUpdateKsud,
                        onCheckedChange = { enabled ->
                            prefs.edit { putBoolean("auto_update_ksud", enabled) }
                            autoUpdateKsud = enabled
                        },
                    )

                    YukiExpandableContent(visible = isKsuManager) {
                        WebUIEngineSelector(
                            selectedEngine = selectedEngine,
                            onEngineSelected = { engine ->
                                selectedEngine = engine
                                prefs.edit { putString("webui_engine", engine) }
                            },
                        )
                    }

                    SwitchItem(
                        icon = Icons.Filled.ElectricalServices,
                        title = stringResource(R.string.settings_auto_jailbreak),
                        summary = stringResource(R.string.settings_auto_jailbreak_summary),
                        enabled = isLateLoadMode,
                        checked = autoJailbreak,
                        onCheckedChange = { enabled ->
                            MagicaHelper.setAutoJailbreakEnabled(context, enabled)
                            autoJailbreak = enabled
                        },
                    )

                    SwitchItem(
                        icon = Icons.Filled.RestartAlt,
                        title = stringResource(R.string.settings_soft_reboot),
                        summary = if (softRebootBlocked) softRebootBlockedMessage(context)
                        else stringResource(R.string.settings_soft_reboot_summary),
                        enabled = kernel?.lateLoad == false && !softRebootBlocked,
                        checked = !softRebootBlocked && (isLateLoadMode || useSoftReboot),
                        onCheckedChange = { enabled ->
                            setSoftRebootEnabled(context, enabled)
                            useSoftReboot = enabled
                        },
                    )

                    SettingItem(
                        icon = Icons.Filled.Settings,
                        title = stringResource(R.string.more_settings),
                        summary = stringResource(R.string.appearance_settings),
                        groupPosition = SettingsItemPosition.Last,
                        onClick = { navigator.navigate(MoreSettingsScreenDestination) },
                    )
                }
            }

            item(key = "tools") {
                SettingsGroupCard(title = stringResource(R.string.tools)) {
                    SettingItem(
                        icon = Icons.Filled.BugReport,
                        title = stringResource(R.string.send_log),
                        groupPosition = if (isKsuManager) {
                            SettingsItemPosition.First
                        } else {
                            SettingsItemPosition.Only
                        },
                        onClick = { showLogSheet.value = true },
                    )

                    YukiExpandableContent(visible = isKsuManager && kernel?.suLog == true) {
                        SettingItem(
                            icon = Icons.Filled.Visibility,
                            title = stringResource(R.string.log_viewer_view_logs),
                            summary = stringResource(R.string.log_viewer_view_logs_summary),
                            onClick = { navigator.navigate(LogViewerScreenDestination) },
                        )
                    }
                    YukiExpandableContent(visible = isKsuManager) {
                        SettingItem(
                            icon = Icons.Filled.FolderOff,
                            title = stringResource(R.string.umount_path_manager),
                            summary = stringResource(R.string.umount_path_manager_summary),
                            onClick = { navigator.navigate(UmountManagerScreenDestination) },
                        )
                        UninstallItem(
                            navigator = navigator,
                            groupPosition = SettingsItemPosition.Last,
                        ) {
                            loadingDialog.withLoading(it)
                        }
                    }
                }
            }

            item(key = "about") {
                SettingsGroupCard(title = stringResource(R.string.about)) {
                    SettingItem(
                        icon = Icons.Filled.Info,
                        title = stringResource(R.string.about),
                        groupPosition = SettingsItemPosition.Only,
                        onClick = { navigator.navigate(AboutScreenDestination) },
                    )
                }
            }
        }
    }

    // Persistent BottomSheet for genuine COUI exit animation & window blur
    LogBottomSheet(
        visible = showLogSheet,
        onSaveLog = {
            val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH_mm")
            val current = LocalDateTime.now().format(formatter)
            exportBugreportLauncher.launch("YukiSU_bugreport_${current}.tar.gz")
            showLogSheet.value = false
        },
        onShareLog = {
            scope.launch {
                val bugreport = loadingDialog.withLoading {
                    runCatching {
                        withContext(Dispatchers.IO) { getBugreportFile(context) }
                    }.onFailure {
                        if (it is CancellationException) throw it
                    }
                }.getOrElse {
                    snackBarHost.showSnackbar(resources.getString(R.string.operation_failed))
                    return@launch
                }
                val shared = runCatching {
                    val uri = FileProvider.getUriForFile(
                        context,
                        "${BuildConfig.APPLICATION_ID}.fileprovider",
                        bugreport,
                    )
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        putExtra(Intent.EXTRA_STREAM, uri)
                        setDataAndType(uri, "application/gzip")
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(
                        Intent.createChooser(shareIntent, resources.getString(R.string.send_log)),
                    )
                }.isSuccess
                if (shared) {
                    showLogSheet.value = false
                } else {
                    snackBarHost.showSnackbar(resources.getString(R.string.operation_failed))
                }
            }
        },
    )
}

@Composable
internal fun FeatureControlSetting(onClick: () -> Unit) {
    SettingItem(
        icon = Icons.Filled.Memory,
        title = stringResource(R.string.feature_control),
        summary = stringResource(R.string.feature_control_summary),
        onClick = onClick,
    )
}

@Composable
private fun SettingsGroupCard(
    title: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    YukiSection(title = title, content = content)
}

@Composable
private fun WebUIEngineSelector(
    selectedEngine: String,
    onEngineSelected: (String) -> Unit,
) {
    var showDialog by remember { mutableStateOf(false) }
    val engineOptions = listOf(
        "default" to stringResource(R.string.engine_auto_select),
        "wx" to stringResource(R.string.engine_force_webuix),
        "ksu" to stringResource(R.string.engine_force_ksu),
    )

    SettingItem(
        icon = Icons.Filled.WebAsset,
        title = stringResource(R.string.use_webuix),
        summary = engineOptions.find { it.first == selectedEngine }?.second
            ?: stringResource(R.string.engine_auto_select),
        onClick = { showDialog = true },
    )

    YukiSingleChoiceDialog(
        visible = showDialog,
        title = stringResource(R.string.use_webuix),
        options = engineOptions.map { (value, label) ->
            YukiSingleChoiceOption(value = value, title = label)
        },
        selectedValue = selectedEngine,
        onSelect = onEngineSelected,
        onDismissRequest = { showDialog = false },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LogBottomSheet(
    visible: MutableState<Boolean>,
    onSaveLog: () -> Unit,
    onShareLog: () -> Unit,
) {
    YukiBottomSheet(
        visible = visible,
        title = stringResource(R.string.send_log),
        leadingActionLabel = stringResource(R.string.cancel),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(SPACING_LARGE),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            LogActionButton(
                icon = Icons.Filled.Save,
                text = stringResource(R.string.save_log),
                onClick = onSaveLog,
            )
            LogActionButton(
                icon = Icons.Filled.Share,
                text = stringResource(R.string.send_log),
                onClick = onShareLog,
            )
        }
        Spacer(modifier = Modifier.height(SPACING_LARGE))
    }
}

@Composable
fun LogActionButton(
    icon: ImageVector,
    text: String,
    onClick: () -> Unit,
) {
    val circleBg = CouiTheme.colorScheme.accent.copy(alpha = if (CouiTheme.isDark) 0.22f else 0.12f)
    val iconTint = CouiTheme.colorScheme.accentOnSurface
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clickable(onClick = onClick)
            .padding(SPACING_MEDIUM),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(circleBg),
        ) {
            YukiIcon(
                imageVector = icon,
                contentDescription = text,
                tint = iconTint,
                modifier = Modifier.size(24.dp),
            )
        }
        Spacer(modifier = Modifier.height(SPACING_MEDIUM))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
fun SettingItem(
    icon: ImageVector,
    title: String,
    summary: String? = null,
    groupPosition: SettingsItemPosition = SettingsItemPosition.Middle,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    if (groupPosition != SettingsItemPosition.First && groupPosition != SettingsItemPosition.Only) {
        YukiSectionDivider(hasLeadingIcon = true)
    }
    YukiListItem(
        title = title,
        subtitle = summary,
        icon = icon,
        enabled = enabled,
        position = groupPosition.toYukiPosition(),
        onClick = onClick,
    )
}

@Composable
fun SwitchItem(
    icon: ImageVector,
    title: String,
    summary: String? = null,
    checked: Boolean?,
    enabled: Boolean = true,
    groupPosition: SettingsItemPosition = SettingsItemPosition.Middle,
    loading: Boolean = false,
    onCheckedChange: (Boolean) -> Unit,
) {
    if (groupPosition != SettingsItemPosition.First && groupPosition != SettingsItemPosition.Only) {
        YukiSectionDivider(hasLeadingIcon = true)
    }
    YukiSwitchItem(
        title = title,
        checked = checked,
        onCheckedChange = onCheckedChange,
        summary = summary,
        icon = icon,
        enabled = enabled,
        loading = loading,
        position = groupPosition.toYukiPosition(),
    )
}

@Composable
fun UninstallItem(
    navigator: DestinationsNavigator,
    groupPosition: SettingsItemPosition = SettingsItemPosition.Middle,
    withLoading: suspend (suspend () -> Unit) -> Unit,
) {
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    val uninstallConfirmDialog = rememberConfirmDialog()
    var showUninstallDialog by remember { mutableStateOf(false) }

    SettingItem(
        icon = Icons.Filled.Delete,
        title = stringResource(id = R.string.settings_uninstall),
        groupPosition = groupPosition,
        onClick = { showUninstallDialog = true },
    )

    YukiSingleChoiceDialog(
        visible = showUninstallDialog,
        title = stringResource(R.string.settings_uninstall),
        options = listOf(UninstallType.PERMANENT, UninstallType.RESTORE_STOCK_IMAGE).map { option ->
            YukiSingleChoiceOption(
                value = option,
                title = stringResource(option.title),
                subtitle = if (option.message != 0) stringResource(option.message) else null,
                icon = option.icon,
            )
        },
        selectedValue = null,
        onSelect = { uninstallType ->
            showUninstallDialog = false
            scope.launch {
                val result = uninstallConfirmDialog.awaitConfirm(
                    title = resources.getString(uninstallType.title),
                    content = resources.getString(uninstallType.message),
                )
                if (result == ConfirmResult.Confirmed) {
                    withLoading {
                        when (uninstallType) {
                            UninstallType.PERMANENT -> navigator.navigate(
                                FlashScreenDestination(FlashIt.FlashUninstall),
                            )
                            UninstallType.RESTORE_STOCK_IMAGE -> navigator.navigate(
                                FlashScreenDestination(FlashIt.FlashRestore),
                            )
                            UninstallType.NONE -> Unit
                        }
                    }
                }
            }
        },
        onDismissRequest = { showUninstallDialog = false },
    )
}

enum class UninstallType(val title: Int, val message: Int, val icon: ImageVector) {
    PERMANENT(
        R.string.settings_uninstall_permanent,
        R.string.settings_uninstall_permanent_message,
        Icons.Filled.DeleteForever,
    ),
    RESTORE_STOCK_IMAGE(
        R.string.settings_restore_stock_image,
        R.string.settings_restore_stock_image_message,
        Icons.AutoMirrored.Filled.Undo,
    ),
    NONE(0, 0, Icons.Filled.Delete),
}

@Composable
fun rememberUninstallDialog(onSelected: (UninstallType) -> Unit): DialogHandle {
    return rememberCustomDialog { dismiss ->
        val options = listOf(
            UninstallType.PERMANENT,
            UninstallType.RESTORE_STOCK_IMAGE,
        )
        YukiSingleChoiceDialog(
            visible = true,
            title = stringResource(R.string.settings_uninstall),
            options = options.map { option ->
                YukiSingleChoiceOption(
                    value = option,
                    title = stringResource(option.title),
                    subtitle = if (option.message != 0) stringResource(option.message) else null,
                    icon = option.icon,
                )
            },
            selectedValue = null,
            onSelect = onSelected,
            onDismissRequest = dismiss,
        )
    }
}
