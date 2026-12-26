package org.rouyashiki.yukisu.ui.kasumi
import org.rouyashiki.yukisu.ui.kit.YukiLoadingIndicator

import android.annotation.SuppressLint
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.itos.coui.dialog.CouiDialogDefaults
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.rouyashiki.yukisu.R
import org.rouyashiki.yukisu.ui.component.YukiIcon
import org.rouyashiki.yukisu.ui.kasumi.util.KasumiUiAdapter as KasumiManager
import org.rouyashiki.yukisu.ui.kasumi.util.KasumiUiAdapter.KasumiStatus
import org.rouyashiki.yukisu.ui.kit.YukiBadge
import org.rouyashiki.yukisu.ui.kit.YukiButton
import org.rouyashiki.yukisu.ui.kit.YukiButtonStyle
import org.rouyashiki.yukisu.ui.kit.YukiCard
import org.rouyashiki.yukisu.ui.kit.YukiCardVariant
import org.rouyashiki.yukisu.ui.kit.YukiDialog
import org.rouyashiki.yukisu.ui.kit.yukiDialogVerticalScroll
import org.rouyashiki.yukisu.ui.kit.YukiDropdownMenu
import org.rouyashiki.yukisu.ui.kit.YukiItemPosition
import org.rouyashiki.yukisu.ui.kit.YukiLinearProgress
import org.rouyashiki.yukisu.ui.kit.YukiMenuEntry
import org.rouyashiki.yukisu.ui.kit.YukiMultiChoiceDialog
import org.rouyashiki.yukisu.ui.kit.YukiPageScaffold
import org.rouyashiki.yukisu.ui.kit.YukiSingleChoiceOption
import org.rouyashiki.yukisu.ui.kit.YukiSwitchItem
import org.rouyashiki.yukisu.ui.kit.YukiTextField
import org.rouyashiki.yukisu.ui.kit.rememberYukiLazyOverscroll
import org.rouyashiki.yukisu.ui.kit.yukiVerticalScroll
import org.rouyashiki.yukisu.ui.motion.LocalYukiMotion
import org.rouyashiki.yukisu.ui.motion.YukiExpandArrow
import org.rouyashiki.yukisu.ui.motion.yukiAnimateContentSize
import org.rouyashiki.yukisu.ui.theme.LocalYukiExtendedColors
import org.rouyashiki.yukisu.ui.util.SnackbarController
import org.rouyashiki.yukisu.ui.util.refreshSoftRebootStatus
import org.rouyashiki.yukisu.ui.util.rememberSnackbarController

enum class KasumiTab(val displayNameRes: Int) {
    STATUS(R.string.kasumi_tab_status),
    SETTINGS(R.string.kasumi_tab_settings),
    RULES(R.string.kasumi_tab_rules),
    LOGS(R.string.kasumi_tab_logs),
}

@SuppressLint("SdCardPath")
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Destination<RootGraph>
@Composable
fun KasumiConfigScreen(
    navigator: DestinationsNavigator,
) {
    val resources = LocalResources.current
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = rememberSnackbarController()

    var selectedTab by remember { mutableStateOf(KasumiTab.STATUS) }
    var hideDraftPath by rememberSaveable { mutableStateOf("") }
    var hideDraftBypass by rememberSaveable { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(true) }
    var configSaving by remember { mutableStateOf(false) }
    var dataReady by remember { mutableStateOf(false) }
    var runtimeApplyPending by remember { mutableStateOf(false) }

    var kasumiStatus by remember { mutableStateOf(KasumiStatus.NOT_PRESENT) }
    var version by remember { mutableStateOf("Unknown") }
    var config by remember { mutableStateOf(KasumiManager.KagamiConfig()) }
    var modules by remember { mutableStateOf(emptyList<KasumiManager.ModuleInfo>()) }
    var activeRules by remember { mutableStateOf(emptyList<KasumiManager.ActiveRule>()) }
    var systemInfo by remember { mutableStateOf(KasumiManager.SystemInfo("", "", emptyList(), emptyList(), false, null)) }
    var storageInfo by remember { mutableStateOf(KasumiManager.StorageInfo("-", "-", "-", "0%", "unknown")) }
    var features by remember { mutableStateOf<KasumiManager.FeaturesResult?>(null) }
    var recovery by remember { mutableStateOf(KasumiManager.RecoveryStatus()) }
    var recoveryResetting by remember { mutableStateOf(false) }
    var logContent by remember { mutableStateOf("") }
    var showKernelLog by remember { mutableStateOf(false) }

    fun publish(loaded: KasumiManager.UiState) {
        version = loaded.version
        kasumiStatus = loaded.status
        config = loaded.config
        modules = loaded.modules
        systemInfo = loaded.system
        storageInfo = loaded.storage
        activeRules = loaded.rules
        features = loaded.features
        recovery = loaded.recovery
        dataReady = true
    }

    fun loadData() {
        coroutineScope.launchUi(snackbarHostState) {
            isLoading = true
            try {
                val loaded = KasumiManager.load()
                publish(loaded)
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                val msg = resources.getString(
                    R.string.kasumi_toast_load_error,
                    e.message ?: "unknown",
                )
                snackbarHostState.showSnackbar(msg)
            }
            isLoading = false
        }
    }

    LaunchedEffect(Unit) {
        loadData()
    }

    YukiPageScaffold(
        topBar = {
            KasumiTopBar(
                onBack = { navigator.popBackStack() },
                onRefresh = { loadData() },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState.hostState) },
        imeAvoidance = true,
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            KasumiTabs(selectedTab) { selectedTab = it }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clipToBounds(),
            ) {
                if (isLoading) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        YukiLoadingIndicator()
                    }
                } else {
                    when (selectedTab) {
                    KasumiTab.STATUS -> StatusTab(
                        kasumiStatus = kasumiStatus,
                        kasumiBuiltin = true,
                        version = version,
                        systemInfo = systemInfo,
                        storageInfo = storageInfo,
                        modules = modules,
                        recovery = recovery,
                        recoveryResetting = recoveryResetting,
                        onResetRecovery = {
                            if (!recoveryResetting) {
                                recoveryResetting = true
                                coroutineScope.launchUi(snackbarHostState) {
                                    val ok = try {
                                        val resetOk = KasumiManager.resetRecovery()
                                        if (resetOk) {
                                            refreshSoftRebootStatus(force = true)
                                            runCatching { KasumiManager.load() }
                                                .onSuccess(::publish)
                                                .onFailure { if (it is CancellationException) throw it }
                                        }
                                        resetOk
                                    } finally {
                                        recoveryResetting = false
                                    }
                                    snackbarHostState.showSnackbar(
                                        resources.getString(
                                            if (ok) R.string.kasumi_recovery_reset_success
                                            else R.string.kasumi_recovery_reset_failed,
                                        ),
                                    )
                                }
                            }
                        },
                        onRefresh = { loadData() },
                    )

                    KasumiTab.SETTINGS -> SettingsTab(
                        config = config,
                        kasumiStatus = kasumiStatus,
                        features = features,
                        snackbarHostState = snackbarHostState,
                        controlsEnabled = dataReady && !configSaving,
                        runtimeApplyPending = runtimeApplyPending,
                        hideDraftPath = hideDraftPath,
                        hideDraftBypass = hideDraftBypass,
                        onHideDraftPathChange = { hideDraftPath = it },
                        onHideDraftBypassChange = { hideDraftBypass = it },
                        onRetryApply = {
                            if (!configSaving) {
                                configSaving = true
                                coroutineScope.launchUi(snackbarHostState) {
                                    try {
                                        runtimeApplyPending = !KasumiManager.retryApply()
                                        publish(KasumiManager.load())
                                    } finally {
                                        configSaving = false
                                    }
                                    if (runtimeApplyPending) {
                                        snackbarHostState.showSnackbar(resources.getString(R.string.kasumi_apply_failed))
                                    }
                                }
                            }
                        },
                        onConfigChanged = onChange@{ newConfig ->
                            if (configSaving) return@onChange
                            configSaving = true
                            coroutineScope.launchUi(snackbarHostState) {
                                val message = try {
                                    val result = KasumiManager.saveConfig(newConfig)
                                    if (result.noChanges) return@launchUi
                                    if (result.persisted) {
                                        runtimeApplyPending = result.error != null && newConfig.kernelAvailable
                                    }
                                    publish(KasumiManager.load())
                                    when {
                                        result.error != null && result.persisted ->
                                            resources.getString(R.string.kasumi_saved_apply_failed, result.error)
                                        result.error != null -> result.error
                                        result.applied -> resources.getString(R.string.kasumi_saved_applied)
                                        else -> resources.getString(R.string.kasumi_saved_reboot)
                                    }
                                } finally {
                                    configSaving = false
                                }
                                snackbarHostState.showSnackbar(message)
                            }
                        },
                    )

                    KasumiTab.RULES -> RulesTab(
                        activeRules = activeRules,
                        kasumiStatus = kasumiStatus,
                        onRefresh = {
                            coroutineScope.launchUi(snackbarHostState) {
                                activeRules = KasumiManager.getActiveRules()
                            }
                        },
                        onClearAll = {
                            coroutineScope.launchUi(snackbarHostState) {
                                if (KasumiManager.clearAllRules()) {
                                    publish(KasumiManager.load())
                                    runtimeApplyPending = config.kasumiEnabled && systemInfo.viewsEnabled == false
                                    snackbarHostState.showSnackbar("All rules cleared")
                                } else {
                                    snackbarHostState.showSnackbar("Failed to clear rules")
                                }
                            }
                        },
                    )

                    KasumiTab.LOGS -> LogsTab(
                        showKernelLog = showKernelLog,
                        onToggleLogType = { showKernelLog = !showKernelLog },
                        logContent = logContent,
                        onClearLog = {
                            coroutineScope.launchUi(snackbarHostState) {
                                if (KasumiManager.clearLog()) {
                                    logContent = KasumiManager.readLog()
                                } else {
                                    snackbarHostState.showSnackbar(resources.getString(R.string.operation_failed))
                                }
                            }
                        },
                        onRefreshLog = {
                            coroutineScope.launchUi(snackbarHostState) {
                                logContent = if (showKernelLog) {
                                    KasumiManager.readKernelLog()
                                } else {
                                    KasumiManager.readLog()
                                }
                            }
                        },
                    )
                }
                }
            }
        }
    }
}

@Composable
internal fun StatusTab(
    kasumiStatus: KasumiStatus,
    kasumiBuiltin: Boolean,
    version: String,
    systemInfo: KasumiManager.SystemInfo,
    storageInfo: KasumiManager.StorageInfo,
    modules: List<KasumiManager.ModuleInfo>,
    recovery: KasumiManager.RecoveryStatus = KasumiManager.RecoveryStatus(),
    recoveryResetting: Boolean = false,
    onResetRecovery: () -> Unit = {},
    onRefresh: () -> Unit,
) {
    val mountBaseText = systemInfo.mountBase.ifBlank { stringResource(R.string.kasumi_mount_base_none) }
    val scrollState = rememberScrollState()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .yukiVerticalScroll(scrollState)
            .padding(vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            YukiCard(
                modifier = Modifier.fillMaxWidth(),
                shape = kasumiCardShape(),
                variant = YukiCardVariant.Tonal,
                containerColor = when (kasumiStatus) {
                    KasumiStatus.AVAILABLE -> MaterialTheme.colorScheme.primaryContainer
                    KasumiStatus.NOT_PRESENT -> MaterialTheme.colorScheme.surfaceContainerHigh
                    else -> MaterialTheme.colorScheme.errorContainer
                },
                contentColor = when (kasumiStatus) {
                    KasumiStatus.AVAILABLE -> MaterialTheme.colorScheme.onPrimaryContainer
                    KasumiStatus.NOT_PRESENT -> MaterialTheme.colorScheme.onSurface
                    else -> MaterialTheme.colorScheme.onErrorContainer
                },
                contentPadding = PaddingValues(16.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    YukiIcon(
                        imageVector = when (kasumiStatus) {
                            KasumiStatus.AVAILABLE -> Icons.Filled.CheckCircle
                            KasumiStatus.NOT_PRESENT -> Icons.Filled.Info
                            else -> Icons.Filled.Warning
                        },
                        contentDescription = null,
                        tint = LocalContentColor.current,
                        modifier = Modifier.size(40.dp),
                    )
                    Column {
                        Text(
                            text = stringResource(R.string.kasumi_kernel_title),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Normal,
                        )
                        Text(
                            text = stringResource(
                                when {
                                    kasumiStatus == KasumiStatus.AVAILABLE && kasumiBuiltin ->
                                        R.string.kasumi_status_builtin
                                    kasumiStatus == KasumiStatus.AVAILABLE ->
                                        R.string.kasumi_status_available
                                    kasumiStatus == KasumiStatus.NOT_PRESENT ->
                                        R.string.kasumi_status_not_present
                                    kasumiStatus == KasumiStatus.KERNEL_TOO_OLD ->
                                        R.string.kasumi_status_kernel_too_old
                                    else -> R.string.kasumi_status_module_too_old
                                },
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = LocalContentColor.current.copy(alpha = 0.8f),
                        )
                    }
                }

                if (kasumiStatus == KasumiStatus.AVAILABLE) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.kasumi_version_label, version),
                        style = MaterialTheme.typography.bodySmall,
                        color = LocalContentColor.current.copy(alpha = 0.8f),
                    )
                }
            }

            if (recovery.mountingDisabled) {
                YukiCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = kasumiCardShape(),
                    variant = YukiCardVariant.Tonal,
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    contentPadding = PaddingValues(16.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            YukiIcon(
                                Icons.Filled.Warning,
                                contentDescription = null,
                                tint = LocalContentColor.current,
                            )
                            Text(
                                text = stringResource(R.string.kasumi_recovery_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = LocalContentColor.current,
                            )
                        }
                        Text(
                            text = stringResource(R.string.kasumi_recovery_desc),
                            style = MaterialTheme.typography.bodyMedium,
                            color = LocalContentColor.current,
                        )
                        YukiButton(
                            onClick = onResetRecovery,
                            enabled = !recoveryResetting,
                            style = YukiButtonStyle.Destructive,
                        ) {
                            Text(stringResource(R.string.kasumi_recovery_reset))
                        }
                    }
                }
            }

            YukiCard(
                modifier = Modifier.fillMaxWidth(),
                shape = kasumiCardShape(),
                variant = YukiCardVariant.Filled,
                contentPadding = PaddingValues(16.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.kasumi_storage),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    if (storageInfo.type != "unknown") {
                        YukiBadge(
                            text = storageInfo.type.uppercase(),
                            containerColor = if (storageInfo.type == "tmpfs" || storageInfo.type == "kasumi") {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.secondaryContainer
                            },
                            contentColor = if (storageInfo.type == "tmpfs" || storageInfo.type == "kasumi") {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            },
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                YukiLinearProgress(
                    progress = storageInfo.percent.removeSuffix("%").toFloatOrNull()?.div(100) ?: 0f,
                    thickness = 8.dp,
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = mountBaseText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "${storageInfo.used} / ${storageInfo.size}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                StatCard(
                    modifier = Modifier.weight(1f),
                    value = modules.size.toString(),
                    label = stringResource(R.string.kasumi_modules_count),
                )
                StatCard(
                    modifier = Modifier.weight(1f),
                    value = if (kasumiStatus == KasumiStatus.AVAILABLE) {
                        systemInfo.kasumiModuleIds.size.toString()
                    } else {
                        "❌"
                    },
                    label = stringResource(R.string.kasumi_stats_kasumi),
                )
            }
        }

        Column(modifier = Modifier.padding(horizontal = 0.dp)) {
            ConfigSection(stringResource(R.string.kasumi_system_info)) {
                InfoRow(label = stringResource(R.string.kasumi_info_kernel), value = systemInfo.kernel)
                InfoRow(label = stringResource(R.string.kasumi_info_mount_base), value = mountBaseText)
                InfoRow(
                    label = stringResource(R.string.kasumi_runtime_views),
                    value = when (systemInfo.viewsEnabled) {
                        true -> stringResource(R.string.kasumi_views_on)
                        false -> stringResource(R.string.kasumi_views_off)
                        null -> "—"
                    },
                )

                if (systemInfo.activeMounts.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.kasumi_info_active_mounts),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    systemInfo.activeMounts.take(5).forEach { mount ->
                        Text(
                            text = "  • $mount",
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                        )
                    }
                    if (systemInfo.activeMounts.size > 5) {
                        Text(
                            text = pluralStringResource(
                                R.plurals.kasumi_info_more_mounts,
                                systemInfo.activeMounts.size - 5,
                                systemInfo.activeMounts.size - 5,
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            KernelHooksCard(systemInfo.hooks)
            systemInfo.mountStats?.let { ms ->
                YukiCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = kasumiCardShape(),
                    variant = YukiCardVariant.Filled,
                    contentPadding = PaddingValues(16.dp),
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        StatCard(Modifier.weight(1f), ms.totalMounts.toString(), stringResource(R.string.kasumi_mount_total))
                        StatCard(Modifier.weight(1f), ms.overlayfsMounts.toString(), "OverlayFS")
                    }
                }
            }

            if (systemInfo.kasumiMismatch) {
                YukiCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = kasumiCardShape(),
                    variant = YukiCardVariant.Tonal,
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    contentPadding = PaddingValues(16.dp),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        YukiIcon(
                            Icons.Filled.Warning,
                            contentDescription = null,
                            tint = LocalContentColor.current,
                        )
                        Text(
                            text = systemInfo.mismatchMessage ?: stringResource(R.string.kasumi_mismatch_default),
                            style = MaterialTheme.typography.bodyMedium,
                            color = LocalContentColor.current,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatCard(
    modifier: Modifier = Modifier,
    value: String,
    label: String,
) {
    YukiCard(
        modifier = modifier,
        shape = kasumiCardShape(),
        variant = YukiCardVariant.Filled,
        contentPadding = PaddingValues(16.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Normal,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontFamily = FontFamily.Monospace)
    }
}

@Composable
internal fun SettingSwitch(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true,
    icon: ImageVector = Icons.Filled.Settings,
    position: YukiItemPosition = YukiItemPosition.Middle,
) {
    YukiSwitchItem(
        icon = icon,
        title = title,
        summary = subtitle,
        checked = checked,
        enabled = enabled,
        position = position,
        onCheckedChange = onCheckedChange,
    )
}

@Composable
internal fun SettingTextField(
    title: String,
    subtitle: String,
    value: String,
    onValueChange: (String) -> Unit,
    onConfirm: () -> Unit,
    enabled: Boolean = true,
    placeholder: String = "",
    position: YukiItemPosition = YukiItemPosition.Middle,
) {
    var isEditing by remember { mutableStateOf(false) }
    val motion = LocalYukiMotion.current
    KasumiControlGroup(position) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (enabled) Color.Unspecified else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (enabled) 1f else 0.5f),
                    )
                }
                IconButton(
                    onClick = { isEditing = !isEditing },
                    enabled = enabled,
                ) {
                    YukiIcon(
                        imageVector = if (isEditing) Icons.Filled.Check else Icons.Filled.Edit,
                        contentDescription = null,
                    )
                }
            }

            AnimatedContent(
                targetState = isEditing,
                modifier = Modifier.yukiAnimateContentSize(),
                transitionSpec = {
                    (fadeIn(motion.effects()) togetherWith fadeOut(motion.effects()))
                        .using(null)
                },
                label = "kasumiPathEditor",
            ) { editing ->
                Box(Modifier.then(if (editing != isEditing) Modifier.clearAndSetSemantics {} else Modifier)) {
                    if (editing) {
                        YukiTextField(
                            value = value,
                            onValueChange = onValueChange,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp),
                            placeholder = placeholder.ifEmpty { null },
                            singleLine = true,
                            enabled = enabled && isEditing,
                            trailingIcon = {
                                IconButton(
                                    enabled = enabled && isEditing,
                                    onClick = {
                                        onConfirm()
                                        isEditing = false
                                    },
                                ) {
                                    YukiIcon(Icons.Filled.Done, contentDescription = null)
                                }
                            },
                        )
                    } else if (value.isNotEmpty()) {
                        Text(
                            text = value,
                            modifier = Modifier.padding(top = 4.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun MapsSpoofCard(
    snackbarHostState: SnackbarController,
) {
    val resources = LocalResources.current
    val coroutineScope = rememberCoroutineScope()
    var showClearConfirm by remember { mutableStateOf(false) }
    var showAddDialog by remember { mutableStateOf(false) }
    var tIno by remember { mutableStateOf("") }
    var tDev by remember { mutableStateOf("0") }
    var sIno by remember { mutableStateOf("") }
    var sDev by remember { mutableStateOf("0") }
    var path by remember { mutableStateOf("") }

    YukiDialog(
        visible = showClearConfirm,
        title = stringResource(R.string.kasumi_maps_clear),
        message = stringResource(R.string.kasumi_maps_clear_confirm),
        onDismissRequest = { showClearConfirm = false },
        confirmText = stringResource(R.string.kasumi_rules_clear),
        destructive = true,
        onConfirm = {
            showClearConfirm = false
            coroutineScope.launchUi(snackbarHostState) {
                if (KasumiManager.clearMapsRules()) {
                    snackbarHostState.showSnackbar(resources.getString(R.string.kasumi_maps_cleared))
                } else {
                    snackbarHostState.showSnackbar(resources.getString(R.string.kasumi_maps_clear_failed))
                }
            }
        },
        dismissText = stringResource(R.string.kasumi_rules_cancel),
    )

    YukiDialog(
        visible = showAddDialog,
        title = stringResource(R.string.kasumi_maps_add_rule),
        onDismissRequest = { showAddDialog = false },
        confirmText = stringResource(R.string.kasumi_maps_add_action),
        confirmEnabled = tIno.trim().toLongOrNull() != null &&
            sIno.trim().toLongOrNull() != null &&
            path.trim().isNotEmpty(),
        onConfirm = {
            val ti = tIno.trim().toLongOrNull()
            val td = tDev.trim().toLongOrNull() ?: 0L
            val si = sIno.trim().toLongOrNull()
            val sd = sDev.trim().toLongOrNull() ?: 0L
            val p = path.trim()
            if (ti != null && si != null && p.isNotEmpty()) {
                showAddDialog = false
                coroutineScope.launchUi(snackbarHostState) {
                    if (KasumiManager.addMapsRule(ti, td, si, sd, p)) {
                        snackbarHostState.showSnackbar(resources.getString(R.string.kasumi_maps_add_success))
                    } else {
                        snackbarHostState.showSnackbar(resources.getString(R.string.kasumi_maps_add_failed))
                    }
                }
            }
        },
        dismissText = stringResource(R.string.kasumi_rules_cancel),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = CouiDialogDefaults.contentPadding)
                .yukiDialogVerticalScroll(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            YukiTextField(
                value = tIno,
                onValueChange = { tIno = it },
                title = stringResource(R.string.kasumi_maps_target_ino),
                label = { Text(stringResource(R.string.kasumi_maps_target_ino)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
            YukiTextField(
                value = tDev,
                onValueChange = { tDev = it },
                title = stringResource(R.string.kasumi_maps_target_dev),
                label = { Text(stringResource(R.string.kasumi_maps_target_dev)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
            YukiTextField(
                value = sIno,
                onValueChange = { sIno = it },
                title = stringResource(R.string.kasumi_maps_spoof_ino),
                label = { Text(stringResource(R.string.kasumi_maps_spoof_ino)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
            YukiTextField(
                value = sDev,
                onValueChange = { sDev = it },
                title = stringResource(R.string.kasumi_maps_spoof_dev),
                label = { Text(stringResource(R.string.kasumi_maps_spoof_dev)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
            YukiTextField(
                value = path,
                onValueChange = { path = it },
                title = stringResource(R.string.kasumi_maps_spoof_path),
                label = { Text(stringResource(R.string.kasumi_maps_spoof_path)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
        }
    }

    YukiCard(
        modifier = Modifier.fillMaxWidth(),
        shape = kasumiCardShape(),
        variant = YukiCardVariant.Filled,
        contentPadding = PaddingValues(16.dp),
    ) {
        Text(
            text = stringResource(R.string.kasumi_maps_title),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(bottom = 4.dp),
        )
        Text(
            text = stringResource(R.string.kasumi_maps_desc),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 12.dp),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            YukiButton(
                onClick = { showClearConfirm = true },
                style = YukiButtonStyle.Destructive,
                modifier = Modifier.weight(1f),
            ) {
                YukiIcon(Icons.Filled.Delete, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.kasumi_maps_clear_action))
            }
            YukiButton(
                onClick = {
                    tIno = ""
                    tDev = "0"
                    sIno = ""
                    sDev = "0"
                    path = ""
                    showAddDialog = true
                },
                style = YukiButtonStyle.Tonal,
                modifier = Modifier.weight(1f),
            ) {
                YukiIcon(Icons.Filled.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.kasumi_maps_add_action))
            }
        }
    }
}

@Composable
internal fun RulesTab(
    activeRules: List<KasumiManager.ActiveRule>,
    kasumiStatus: KasumiStatus,
    onRefresh: () -> Unit,
    onClearAll: () -> Unit,
) {
    var showClearDialog by remember { mutableStateOf(false) }
    val overscroll = rememberYukiLazyOverscroll()

    YukiDialog(
        visible = showClearDialog,
        title = stringResource(R.string.kasumi_rules_clear_all),
        message = stringResource(R.string.kasumi_rules_clear_confirm),
        onDismissRequest = { showClearDialog = false },
        confirmText = stringResource(R.string.kasumi_rules_clear),
        destructive = true,
        onConfirm = {
            showClearDialog = false
            onClearAll()
        },
        dismissText = stringResource(R.string.kasumi_rules_cancel),
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
    ) {
        if (kasumiStatus != KasumiStatus.AVAILABLE) {
            YukiCard(
                modifier = Modifier.fillMaxWidth(),
                shape = kasumiCardShape(),
                variant = YukiCardVariant.Filled,
                contentPadding = PaddingValues(16.dp),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    YukiIcon(Icons.Filled.Info, contentDescription = null)
                    Text(stringResource(R.string.kasumi_rules_not_available))
                }
            }
            return
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            YukiButton(
                onClick = onRefresh,
                style = YukiButtonStyle.Secondary,
                modifier = Modifier.weight(1f),
            ) {
                YukiIcon(Icons.Filled.Refresh, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.kasumi_rules_refresh))
            }

            YukiButton(
                onClick = { showClearDialog = true },
                style = YukiButtonStyle.Destructive,
                modifier = Modifier.weight(1f),
            ) {
                YukiIcon(Icons.Filled.Delete, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.kasumi_rules_clear_all))
            }
        }

        Text(
            text = pluralStringResource(R.plurals.kasumi_rules_count, activeRules.size, activeRules.size),
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.padding(bottom = 8.dp),
        )

        LazyColumn(
            overscrollEffect = overscroll,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            itemsIndexed(activeRules) { _, rule ->
                RuleItem(rule)
            }

            if (activeRules.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(R.string.kasumi_rules_empty),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RuleItem(rule: KasumiManager.ActiveRule) {
    YukiCard(
        modifier = Modifier.fillMaxWidth(),
        variant = YukiCardVariant.Filled,
        contentPadding = PaddingValues(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            YukiBadge(
                text = when (rule.type) {
                    "mount_hide" -> "MOUNT_HIDE"
                    "maps_spoof" -> "MAPS_SPOOF"
                    "statfs_spoof" -> "STATFS_SPOOF"
                    "selinux_fix" -> "SELINUX_GUARD"
                    "stealth" -> "STEALTH"
                    else -> rule.type.uppercase()
                },
                containerColor = when (rule.type) {
                    "hide", "mount_hide", "stealth" -> MaterialTheme.colorScheme.tertiaryContainer
                    "add", "inject", "merge" -> MaterialTheme.colorScheme.primaryContainer
                    else -> MaterialTheme.colorScheme.secondaryContainer
                },
                contentColor = when (rule.type) {
                    "hide", "mount_hide", "stealth" -> MaterialTheme.colorScheme.onTertiaryContainer
                    "add", "inject", "merge" -> MaterialTheme.colorScheme.onPrimaryContainer
                    else -> MaterialTheme.colorScheme.onSecondaryContainer
                },
            )

            Column(modifier = Modifier.weight(1f)) {
                val displayText = when (rule.type) {
                    "mount_hide" -> stringResource(R.string.kasumi_rule_mount_hide)
                    "maps_spoof" -> stringResource(R.string.kasumi_rule_maps_spoof)
                    "statfs_spoof" -> stringResource(R.string.kasumi_rule_statfs_spoof)
                    "selinux_fix" -> stringResource(R.string.kasumi_selinux_guard_desc)
                    "stealth" -> stringResource(R.string.kasumi_rule_stealth)
                    else -> rule.src
                }
                ScrollableRuleText(
                    text = displayText,
                    fontFamily = if (rule.type in listOf("mount_hide", "maps_spoof", "statfs_spoof", "selinux_fix", "stealth")) {
                        FontFamily.Default
                    } else {
                        FontFamily.Monospace
                    },
                )
                if (rule.hideState != null) {
                    Text(
                        userHideStatus(rule),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (rule.hideState == 3) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
                if (rule.target != null) {
                    ScrollableRuleText(
                        text = "→ ${rule.target}",
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    itemVerticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(if (rule.isUserDefined) R.string.kasumi_rule_user else R.string.kasumi_rule_module),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (rule.bypass) {
                        YukiBadge(
                            text = stringResource(R.string.kasumi_hide_scope_global),
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ScrollableRuleText(
    text: String,
    fontFamily: FontFamily,
    color: Color = LocalContentColor.current,
) {
    val scrollState = rememberScrollState()
    LaunchedEffect(text) { scrollState.scrollTo(0) }
    Text(
        text = text,
        modifier = Modifier.fillMaxWidth().horizontalScroll(scrollState),
        style = MaterialTheme.typography.bodySmall,
        fontFamily = fontFamily,
        color = color,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Clip,
    )
}

enum class LogLevel(val displayNameRes: Int, val color: Color, val tag: String) {
    VERBOSE(R.string.kasumi_logs_filter_verbose, Color(0xFF9C27B0), "VERBOSE"),
    DEBUG(R.string.kasumi_logs_filter_debug, Color(0xFF4CAF50), "DEBUG"),
    INFO(R.string.kasumi_logs_filter_info, Color(0xFF2196F3), "INFO"),
    WARN(R.string.kasumi_logs_filter_warn, Color(0xFFFF9800), "WARN"),
    ERROR(R.string.kasumi_logs_filter_error, Color(0xFFF44336), "ERROR"),
}

private enum class KasumiLogAction { Copy, Clear, Filter }

private val taggedLogLevel = Regex("\\[(VERBOSE|DEBUG|INFO|WARN(?:ING)?|ERROR)]", RegexOption.IGNORE_CASE)

private fun logLevelOf(line: String): LogLevel? {
    val tag = taggedLogLevel.find(line)?.groupValues?.get(1)?.uppercase()
    if (tag != null) return LogLevel.entries.firstOrNull { it.tag == if (tag == "WARNING") "WARN" else tag }
    return LogLevel.entries.asReversed().firstOrNull { line.contains(it.tag, ignoreCase = true) }
}

@Composable
internal fun LogsTab(
    showKernelLog: Boolean,
    onToggleLogType: () -> Unit,
    logContent: String,
    onRefreshLog: () -> Unit,
    onClearLog: () -> Unit,
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val extendedColors = LocalYukiExtendedColors.current
    val snackbarHostState = rememberSnackbarController()
    val coroutineScope = rememberCoroutineScope()

    var selectedLogLevels by remember { mutableStateOf(emptySet<LogLevel>()) }
    var actionsExpanded by remember { mutableStateOf(false) }
    var showFilterDialog by remember { mutableStateOf(false) }
    var sourceExpanded by remember { mutableStateOf(false) }
    var searchExpanded by remember { mutableStateOf(false) }
    var search by remember { mutableStateOf("") }
    var clearConfirm by remember { mutableStateOf(false) }
    val searchFocus = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current

    fun closeSearch() {
        search = ""
        searchExpanded = false
        focusManager.clearFocus()
        keyboard?.hide()
    }

    BackHandler(enabled = searchExpanded) { closeSearch() }

    LaunchedEffect(showKernelLog) {
        onRefreshLog()
    }

    val filteredLogContent = remember(logContent, selectedLogLevels, search) {
        logContent.lineSequence().filter { line ->
            (search.isEmpty() || line.contains(search, ignoreCase = true)) &&
                (selectedLogLevels.isEmpty() || logLevelOf(line) in selectedLogLevels)
        }.joinToString("\n")
    }

    YukiDialog(
        visible = clearConfirm,
        title = stringResource(R.string.kasumi_logs_clear),
        message = stringResource(R.string.kasumi_logs_clear_confirm),
        onDismissRequest = { clearConfirm = false },
        confirmText = stringResource(android.R.string.ok),
        destructive = true,
        onConfirm = {
            clearConfirm = false
            onClearLog()
        },
        dismissText = stringResource(android.R.string.cancel),
    )

    val filterOptions = LogLevel.entries.map { level ->
        YukiSingleChoiceOption(
            value = level,
            title = stringResource(level.displayNameRes),
        )
    }
    YukiMultiChoiceDialog(
        visible = showFilterDialog,
        title = stringResource(R.string.kasumi_logs_filter),
        options = filterOptions,
        initialSelection = selectedLogLevels,
        onConfirm = { selectedLogLevels = it },
        onDismissRequest = { showFilterDialog = false },
        neutralText = stringResource(R.string.kasumi_logs_filter_all),
        onNeutralAction = {
            selectedLogLevels = emptySet()
            showFilterDialog = false
        },
    )

    val annotatedLogContent = remember(filteredLogContent, extendedColors) {
        buildAnnotatedString {
            filteredLogContent.lines().forEach { line ->
                val color = when (logLevelOf(line)) {
                    LogLevel.VERBOSE -> extendedColors.logVerbose
                    LogLevel.DEBUG -> extendedColors.logDebug
                    LogLevel.INFO -> extendedColors.logInfo
                    LogLevel.WARN -> extendedColors.logWarn
                    LogLevel.ERROR -> extendedColors.logError
                    null -> Color.White
                }
                withStyle(style = SpanStyle(color = color)) {
                    append(line)
                }
                append("\n")
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
    ) {
        KasumiLogActions {
            val motion = LocalYukiMotion.current
            AnimatedContent(
                targetState = searchExpanded,
                modifier = Modifier.weight(1f).yukiAnimateContentSize(),
                transitionSpec = {
                    (fadeIn(motion.effects()) togetherWith fadeOut(motion.effects()))
                        .using(null)
                },
                label = "kasumiLogSearch",
            ) { searching ->
                Row(
                    modifier = Modifier.fillMaxWidth().then(
                        if (searching != searchExpanded) Modifier.clearAndSetSemantics {} else Modifier,
                    ),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (searching) {
                        LaunchedEffect(searchExpanded) {
                            if (searchExpanded) searchFocus.requestFocus()
                        }
                        YukiTextField(
                            value = search,
                            onValueChange = { search = it },
                            enabled = searchExpanded,
                            modifier = Modifier.weight(1f).focusRequester(searchFocus),
                            singleLine = true,
                            placeholder = stringResource(R.string.kasumi_logs_search),
                            trailingIcon = {
                                IconButton(enabled = searchExpanded, onClick = { closeSearch() }) {
                                    YukiIcon(Icons.Filled.Close, stringResource(R.string.close))
                                }
                            },
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            onKeyboardAction = {
                                focusManager.clearFocus()
                                keyboard?.hide()
                            },
                        )
                    } else {
                        Box(Modifier.weight(1f)) {
                            YukiButton(
                                enabled = !searchExpanded,
                                onClick = { sourceExpanded = true },
                                style = YukiButtonStyle.Tonal,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    stringResource(if (showKernelLog) R.string.kasumi_logs_kernel else R.string.kasumi_logs_daemon),
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                YukiExpandArrow(sourceExpanded && !searchExpanded, Modifier.size(18.dp))
                            }
                            YukiDropdownMenu(
                                expanded = sourceExpanded && !searchExpanded,
                                onDismissRequest = { sourceExpanded = false },
                                showSelectionCheckmark = true,
                                items = listOf(
                                    YukiMenuEntry(
                                        value = false,
                                        title = stringResource(R.string.kasumi_logs_daemon),
                                        selected = !showKernelLog,
                                    ),
                                    YukiMenuEntry(
                                        value = true,
                                        title = stringResource(R.string.kasumi_logs_kernel),
                                        selected = showKernelLog,
                                    ),
                                ),
                                onItemClick = { clicked ->
                                    sourceExpanded = false
                                    if (showKernelLog != clicked.value) onToggleLogType()
                                },
                            )
                        }
                        IconButton(enabled = !searchExpanded, onClick = { searchExpanded = true }) {
                            YukiIcon(Icons.Filled.Search, stringResource(R.string.kasumi_logs_search))
                        }
                    }
                }
            }
            IconButton(onClick = onRefreshLog) {
                YukiIcon(Icons.Filled.Refresh, stringResource(R.string.kasumi_rules_refresh))
            }

            Box {
                IconButton(onClick = { actionsExpanded = true }) {
                    YukiIcon(
                        Icons.Filled.MoreVert,
                        contentDescription = stringResource(R.string.kasumi_logs_actions),
                        tint = if (selectedLogLevels.isEmpty()) LocalContentColor.current else MaterialTheme.colorScheme.primary,
                    )
                }
                YukiDropdownMenu(
                    expanded = actionsExpanded,
                    onDismissRequest = { actionsExpanded = false },
                    items = listOf(
                        YukiMenuEntry(
                            value = KasumiLogAction.Filter,
                            title = stringResource(R.string.kasumi_logs_filter),
                            icon = Icons.Filled.FilterList,
                        ),
                        YukiMenuEntry(
                            value = KasumiLogAction.Copy,
                            title = stringResource(R.string.kasumi_logs_copy),
                            icon = Icons.Filled.ContentCopy,
                            dividerBefore = true,
                        ),
                        YukiMenuEntry(
                            value = KasumiLogAction.Clear,
                            title = stringResource(R.string.kasumi_logs_clear),
                            icon = Icons.Filled.Delete,
                            enabled = !showKernelLog,
                        ),
                    ),
                    onItemClick = { clicked ->
                        actionsExpanded = false
                        when (clicked.value) {
                            KasumiLogAction.Filter -> showFilterDialog = true
                            KasumiLogAction.Copy -> {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                                val clip = android.content.ClipData.newPlainText("Kasumi Log", filteredLogContent)
                                clipboard.setPrimaryClip(clip)
                                coroutineScope.launchUi(snackbarHostState) {
                                    snackbarHostState.showSnackbar(resources.getString(R.string.kasumi_logs_copy_success))
                                }
                            }
                            KasumiLogAction.Clear -> clearConfirm = true
                        }
                    },
                )
            }
        }

        YukiCard(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            shape = kasumiCardShape(),
            variant = YukiCardVariant.Filled,
            containerColor = Color(0xFF1E1E1E),
            contentColor = Color.White,
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                val scrollState = rememberScrollState()

                Text(
                    text = annotatedLogContent,
                    modifier = Modifier
                        .fillMaxSize()
                        .yukiVerticalScroll(scrollState)
                        .padding(12.dp),
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                )

                SnackbarHost(
                    hostState = snackbarHostState.hostState,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(16.dp),
                )
            }
        }
    }
}

private fun CoroutineScope.launchUi(snackbar: SnackbarController, action: suspend () -> Unit) = launch {
    try {
        action()
    } catch (error: Exception) {
        if (error is CancellationException) throw error
        snackbar.showSnackbar(error.message ?: "Operation failed")
    }
}
