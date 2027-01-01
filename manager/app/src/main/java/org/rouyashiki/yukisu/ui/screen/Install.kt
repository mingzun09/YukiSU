package org.rouyashiki.yukisu.ui.screen

import org.rouyashiki.yukisu.ui.motion.yukiExpansionSemantics
import org.rouyashiki.yukisu.ui.motion.YukiExpandArrow
import org.rouyashiki.yukisu.ui.motion.YukiExpandableContent
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.itos.coui.effect.couiButtonFeedback
import com.itos.coui.icons.CouiIcons
import com.itos.coui.layout.CouiPageDefaults
import com.itos.coui.layout.Item as CouiItem
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text as CouiText
import com.itos.coui.theme.CouiTheme
import com.ramcosta.composedestinations.annotation.Destination
import org.rouyashiki.yukisu.ui.kit.YukiButton
import org.rouyashiki.yukisu.ui.kit.YukiButtonStyle
import org.rouyashiki.yukisu.ui.kit.YukiCard
import org.rouyashiki.yukisu.ui.kit.YukiCardVariant
import org.rouyashiki.yukisu.ui.kit.YukiCollapsibleTopAppBar
import org.rouyashiki.yukisu.ui.kit.YukiControlGroup
import org.rouyashiki.yukisu.ui.kit.YukiDialog
import org.rouyashiki.yukisu.ui.kit.YukiInputDialog
import org.rouyashiki.yukisu.ui.kit.YukiItemPosition
import org.rouyashiki.yukisu.ui.kit.YukiListItem
import org.rouyashiki.yukisu.ui.kit.YukiPageScaffold
import org.rouyashiki.yukisu.ui.kit.YukiRadioButton
import org.rouyashiki.yukisu.ui.kit.YukiSection
import org.rouyashiki.yukisu.ui.kit.YukiSectionDivider
import org.rouyashiki.yukisu.ui.kit.YukiSingleChoiceDialog
import org.rouyashiki.yukisu.ui.kit.YukiSingleChoiceOption
import org.rouyashiki.yukisu.ui.kit.YukiSwitchItem
import org.rouyashiki.yukisu.ui.kit.YukiTextField
import org.rouyashiki.yukisu.ui.kit.YukiTopBarBackButton
import org.rouyashiki.yukisu.ui.kit.rememberYukiAppBarScrollBehavior
import org.rouyashiki.yukisu.ui.kit.rememberYukiCompensatedPadding
import org.rouyashiki.yukisu.ui.kit.yukiVerticalScroll
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.generated.destinations.FlashScreenDestination
import com.ramcosta.composedestinations.generated.destinations.PartitionManagerScreenDestination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import com.ramcosta.composedestinations.navigation.EmptyDestinationsNavigator
import org.rouyashiki.yukisu.Natives
import org.rouyashiki.yukisu.R
import org.rouyashiki.yukisu.magica.MagicaHelper
import org.rouyashiki.yukisu.superkey.SuperKeyHelper
import org.rouyashiki.yukisu.ui.component.SuperDropdown
import org.rouyashiki.yukisu.ui.component.YukiIcon
import org.rouyashiki.yukisu.ui.component.rememberConfirmDialog
import org.rouyashiki.yukisu.ui.component.rememberLoadingDialog
import org.rouyashiki.yukisu.ui.component.performClickHapticFeedback
import org.rouyashiki.yukisu.ui.theme.LocalYukiExtendedColors
import org.rouyashiki.yukisu.ui.theme.ThemeConfig
import org.rouyashiki.yukisu.ui.theme.ThemeColors
import org.rouyashiki.yukisu.ui.theme.ThemeManager
import org.rouyashiki.yukisu.ui.util.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * @author ShirkNeko
 * @date 2025/5/31.
 */

@OptIn(ExperimentalMaterial3Api::class)
@Destination<RootGraph>
@Composable
fun InstallScreen(
    navigator: DestinationsNavigator,
    utsBootRepatch: Boolean = false,
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val coroutineScope = rememberCoroutineScope()
    val loadingDialog = rememberLoadingDialog()
    var installMethod by remember { mutableStateOf<InstallMethod?>(null) }
    var lkmSelection by remember { mutableStateOf<LkmSelection>(LkmSelection.KmiNone) }
    var isResolvingKmi by remember { mutableStateOf(false) }
    var showRebootDialog by remember { mutableStateOf(false) }
    var showDownloadDialog by remember { mutableStateOf(false) }
    var downloadUrl by remember { mutableStateOf("") }
    var remotePartitions by remember { mutableStateOf<List<String>>(emptyList()) }
    var remotePartitionSelectionIndex by remember { mutableIntStateOf(0) }

    val seLinuxStatus by produceState(initialValue = resources.getString(R.string.selinux_status_unknown)) {
        value = withContext(Dispatchers.IO) {
            runCatching { getSELinuxStatus(context) }
                .getOrDefault(resources.getString(R.string.selinux_status_unknown))
        }
    }
    val isManager by produceState(initialValue = false) {
        value = withContext(Dispatchers.IO) {
            runCatching { Natives.isManager }.getOrDefault(false)
        }
    }
    val isRootShellAvailable by produceState(initialValue = false) {
        value = withContext(Dispatchers.IO) {
            runCatching { rootAvailable() }.getOrDefault(false)
        }
    }
    val isSelinuxPermissive = seLinuxStatus == resources.getString(R.string.selinux_status_permissive)
    val canJailbreakInstall = !isManager && isSelinuxPermissive
    val onJailbreakInstall: () -> Unit = {
        loadingDialog.show()
        coroutineScope.launch {
            val launched = if (isRootShellAvailable) {
                withContext(Dispatchers.IO) {
                    execKsud("late-load", true)
                }
            } else {
                MagicaHelper.launch(context, "install-manual")
            }

            if (!launched) {
                loadingDialog.hide()
                Toast.makeText(context, R.string.install_jailbreak_failed, Toast.LENGTH_LONG).show()
                return@launch
            }

            delay(30_000)
            loadingDialog.hide()
            Toast.makeText(context, R.string.jailbreak_timeout, Toast.LENGTH_LONG).show()
        }
    }

    RebootDialog(
        show = showRebootDialog,
        onDismiss = { showRebootDialog = false },
        onConfirm = {
            showRebootDialog = false
            reboot()
        }
    )

    var partitionSelectionIndex by remember { mutableIntStateOf(0) }
    var partitionsState by remember { mutableStateOf<List<String>>(emptyList()) }
    var hasCustomSelected by remember { mutableStateOf(false) }

    // SuperKey for APatch-style authentication.
    // If we've already saved one (previous patch), prefill with a `********`
    // placeholder so the user can re-patch with the same key by just hitting
    // next; any keystroke clears it and falls back to manual input.
    val savedSuperKey = remember {
        SuperKeyHelper.getSavedSuperKey(context)
    }
    var usingSavedKey by remember { mutableStateOf(savedSuperKey != null) }
    var superKey by remember { mutableStateOf("") }
    val effectiveSuperKey = if (usingSavedKey) savedSuperKey.orEmpty() else superKey
    // Signature bypass - when enabled, only SuperKey authentication works
    var signatureBypass by rememberSaveable { mutableStateOf(false) }
    var signatureBypassTouched by rememberSaveable { mutableStateOf(false) }
    var allowShell by rememberSaveable { mutableStateOf(false) }
    var allowShellTouched by rememberSaveable { mutableStateOf(false) }
    var advancedOptionsExpanded by rememberSaveable { mutableStateOf(false) }
    var noInstall by rememberSaveable { mutableStateOf(false) }
    var noPreinit by rememberSaveable { mutableStateOf(false) }
    var noPreinitTouched by rememberSaveable { mutableStateOf(false) }
    var noCustomRc by rememberSaveable { mutableStateOf(false) }
    var noCustomRcTouched by rememberSaveable { mutableStateOf(false) }
    var forcedFeatures by rememberSaveable { mutableStateOf(emptyList<String>()) }
    var forcedFeaturesTouched by rememberSaveable { mutableStateOf(false) }
    var blockModulesEnabled by rememberSaveable { mutableStateOf(false) }
    var blockModules by rememberSaveable { mutableStateOf("") }
    var blockModulesTouched by rememberSaveable { mutableStateOf(false) }
    val normalizedBlockModules = normalizeBlockModules(if (blockModulesEnabled) blockModules else "")
    var enableAdb by rememberSaveable { mutableStateOf(false) }
    var enableAdbTouched by rememberSaveable { mutableStateOf(false) }
    var forceBackup by remember { mutableStateOf(false) }
    var embedLkmInBootByDefault by rememberSaveable {
        mutableStateOf(
            runCatching { Natives.getLoadMode() == Natives.LOAD_MODE_IMAGE_PATCH }
                .getOrDefault(false)
        )
    }
    var embedLkmInBoot by rememberSaveable {
        mutableStateOf(embedLkmInBootByDefault)
    }
    var embedLkmTouched by rememberSaveable { mutableStateOf(false) }
    var runningConfigApplied by rememberSaveable { mutableStateOf(false) }

    // Preload currently running image's modified boot config into Advanced Options.
    // Unmodified options remain disabled / empty and user edits are never overwritten.
    LaunchedEffect(Unit) {
        if (!runningConfigApplied) {
            val runningConfig = runCatching { readRunningBootPatchConfig() }
                .getOrDefault(RunningBootPatchConfig())
            runningConfigApplied = true
            embedLkmInBootByDefault = runningConfig.embedLkmInBoot
            val currentMethod = installMethod
            val canEmbedForCurrentMethod = currentMethod == null ||
                currentMethod is InstallMethod.SelectFile ||
                currentMethod is InstallMethod.DirectInstall ||
                currentMethod is InstallMethod.DirectInstallToInactiveSlot
            if (!embedLkmTouched && runningConfig.embedLkmInBoot && canEmbedForCurrentMethod) {
                embedLkmInBoot = true
            }
            val latestSuperKey = if (usingSavedKey) savedSuperKey.orEmpty() else superKey
            if (!signatureBypassTouched && runningConfig.signatureBypass && latestSuperKey.isNotBlank()) {
                signatureBypass = true
            }
            if (!allowShellTouched && runningConfig.allowShell) {
                allowShell = true
            }
            if (!enableAdbTouched && runningConfig.enableAdb) {
                enableAdb = true
            }
            if (!noPreinitTouched && runningConfig.noPreinit) {
                noPreinit = true
            }
            if (!noCustomRcTouched && runningConfig.noCustomRc) {
                noCustomRc = true
            }
            if (!forcedFeaturesTouched && runningConfig.forcedFeatures.isNotEmpty()) {
                forcedFeatures = runningConfig.forcedFeatures
            }
            if (!blockModulesTouched && runningConfig.hasBlockedModules) {
                blockModulesEnabled = true
                blockModules = runningConfig.blockModules
            }
        }
    }

    var supportedKmis by remember { mutableStateOf<List<String>>(emptyList()) }
    var showSelectKmiDialog by remember { mutableStateOf(false) }
    var selectKmiMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        val preloaded = runCatching { getSupportedKmis() }.getOrDefault(emptyList())
        if (preloaded.isNotEmpty() && supportedKmis.isEmpty()) {
            supportedKmis = preloaded
        }
    }

    val effectiveSignatureBypass = signatureBypass && effectiveSuperKey.isNotBlank()
    val configOnly = noInstall && installMethod is InstallMethod.SelectFile && !embedLkmInBoot
    val bootConfig = BootConfigOptions(configOnly, noPreinit, noCustomRc, forcedFeatures)
    val directKernelMethod = installMethod is InstallMethod.SelectFile ||
        installMethod is InstallMethod.DirectInstall ||
        installMethod is InstallMethod.DirectInstallToInactiveSlot

    LaunchedEffect(utsBootRepatch) {
        if (utsBootRepatch) {
            if (
                installMethod !is InstallMethod.DirectInstall &&
                installMethod !is InstallMethod.DirectInstallToInactiveSlot
            ) {
                installMethod = null
            }
            if (lkmSelection is LkmSelection.LkmUri) {
                lkmSelection = LkmSelection.KmiNone
            }
            hasCustomSelected = false
            partitionSelectionIndex = 0
            forceBackup = false
            embedLkmInBoot = embedLkmInBootByDefault
        }
    }

    LaunchedEffect(installMethod) {
        noInstall = false
        if (!directKernelMethod) {
            embedLkmInBoot = false
        } else if (!embedLkmTouched) {
            embedLkmInBoot = embedLkmInBootByDefault
        }
    }

    val onInstall: (InstallMethod, LkmSelection, String) -> Unit =
        onInstall@ { method, selectedLkm, targetKmi ->
            val modules = normalizedBlockModules ?: return@onInstall
            if (
                utsBootRepatch &&
                method !is InstallMethod.DirectInstall &&
                method !is InstallMethod.DirectInstallToInactiveSlot
            ) {
                return@onInstall
            }
            val isOta = method is InstallMethod.DirectInstallToInactiveSlot
            if (embedLkmInBoot &&
                (method is InstallMethod.SelectFile ||
                    method is InstallMethod.DirectInstall ||
                    method is InstallMethod.DirectInstallToInactiveSlot)
            ) {
                val selectedBoot = (method as? InstallMethod.SelectFile)?.uri
                if (method is InstallMethod.SelectFile && selectedBoot == null) {
                    return@onInstall
                }
                navigator.navigate(
                    FlashScreenDestination(
                        FlashIt.FlashBoot(
                            boot = selectedBoot,
                            lkm = selectedLkm,
                            targetKmi = "",
                            ota = isOta,
                            partition = "boot",
                            allowShell = allowShell,
                            blockModules = modules,
                            bootConfig = bootConfig,
                            enableAdb = enableAdb,
                            backup = false,
                            superKey = effectiveSuperKey.ifBlank { null },
                            signatureBypass = effectiveSignatureBypass,
                            embedLkmInBoot = true,
                        )
                    )
                )
                return@onInstall
            }
            // An untouched dropdown only presents ksud's current partition
            // recommendation. Let ksud choose from the resolved KMI.
            val partitionSelection = if (utsBootRepatch) {
                if (hasCustomSelected) {
                    partitionsState.getOrNull(partitionSelectionIndex)
                } else {
                    null
                }
            } else {
                partitionsState.getOrNull(partitionSelectionIndex)
            }
            val flashIt = if (method is InstallMethod.DownloadFile) {
                val url = method.url ?: return@onInstall
                val partition = method.partition ?: return@onInstall
                FlashIt.DownloadBoot(
                    url = url,
                    partition = partition,
                    targetKmi = targetKmi,
                    lkm = selectedLkm,
                    allowShell = allowShell,
                    blockModules = modules,
                    bootConfig = bootConfig,
                    enableAdb = enableAdb,
                    backup = forceBackup,
                    superKey = effectiveSuperKey.ifBlank { null },
                    signatureBypass = effectiveSignatureBypass,
                )
            } else FlashIt.FlashBoot(
                boot = if (!utsBootRepatch && method is InstallMethod.SelectFile) {
                    method.uri
                } else {
                    null
                },
                lkm = if (utsBootRepatch && selectedLkm is LkmSelection.LkmUri) {
                    LkmSelection.KmiNone
                } else {
                    selectedLkm
                },
                targetKmi = targetKmi,
                ota = isOta,
                partition = partitionSelection,
                allowShell = allowShell,
                blockModules = modules,
                bootConfig = bootConfig,
                enableAdb = enableAdb,
                backup = !utsBootRepatch &&
                    method is InstallMethod.SelectFile &&
                    forceBackup,
                superKey = effectiveSuperKey.ifBlank { null },
                signatureBypass = effectiveSignatureBypass
            )
            navigator.navigate(FlashScreenDestination(flashIt))
        }

    SelectKmiDialog(
        visible = showSelectKmiDialog,
        kmis = supportedKmis,
        message = selectKmiMessage,
        onSelected = { picked ->
            showSelectKmiDialog = false
            val method = installMethod
            if (method != null) {
                onInstall(method, lkmSelection, picked)
            }
        },
        onDismiss = { showSelectKmiDialog = false },
    )

    val onClickNext = onClickNext@{
        val method = installMethod
        if (method != null && !isResolvingKmi) {
            if (configOnly || (embedLkmInBoot && directKernelMethod)) {
                onInstall(method, lkmSelection, "")
                return@onClickNext
            }
            isResolvingKmi = true
            coroutineScope.launch {
                val ota = method is InstallMethod.DirectInstallToInactiveSlot
                val customLkm = lkmSelection is LkmSelection.LkmUri
                val resolution = try {
                    loadingDialog.withLoading {
                        val bootUri = (method as? InstallMethod.SelectFile)?.uri
                        val detectedKmi = if (method is InstallMethod.DownloadFile) {
                            method.remoteKmi.orEmpty()
                        } else {
                            runCatching { getTargetKmi(ota, bootUri) }.getOrDefault("")
                        }
                        val fetchedSupported = runCatching { getSupportedKmis() }
                            .getOrDefault(emptyList())
                            .ifEmpty { supportedKmis }
                        val fallbackCurrentKmi = if (
                            customLkm && fetchedSupported.isEmpty() && detectedKmi.isBlank()
                        ) {
                            runCatching { getTargetKmi(ota = false, bootUri = null) }.getOrDefault("")
                        } else {
                            ""
                        }
                        resolveInstallNextStep(
                            detectedKmi = detectedKmi,
                            supportedKmis = fetchedSupported,
                            customLkm = customLkm,
                            fallbackCurrentKmi = fallbackCurrentKmi,
                        )
                    }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Throwable) {
                    resolveInstallNextStep(
                        detectedKmi = "",
                        supportedKmis = supportedKmis,
                        customLkm = customLkm,
                    )
                } finally {
                    isResolvingKmi = false
                }

                when (resolution) {
                    is NextStepResolution.Proceed -> {
                        onInstall(method, lkmSelection, resolution.targetKmi)
                    }

                    is NextStepResolution.PromptSelectKmi -> {
                        val hadOptions = supportedKmis.isNotEmpty()
                        supportedKmis = resolution.options
                        selectKmiMessage = when {
                            !resolution.detectedKmi.isNullOrBlank() -> resources.getString(
                                R.string.install_select_kmi_detected_unsupported,
                                resolution.detectedKmi,
                            )

                            ota -> resources.getString(R.string.install_select_kmi_ota_fallback)
                            else -> null
                        }
                        if (!hadOptions) {
                            withFrameNanos { }
                        }
                        withFrameNanos { }
                        showSelectKmiDialog = true
                    }

                    is NextStepResolution.NoSupportedKmis -> {
                        Toast.makeText(
                            context,
                            R.string.install_no_supported_kmi,
                            Toast.LENGTH_LONG,
                        ).show()
                    }
                }
            }
        }
    }

    val selectLkmLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        if (it.resultCode == Activity.RESULT_OK) {
            it.data?.data?.let { uri ->
                val isKo = isKoFile(context, uri)
                if (isKo) {
                    lkmSelection = LkmSelection.LkmUri(uri)
                } else {
                    lkmSelection = LkmSelection.KmiNone
                    Toast.makeText(
                        context,
                        resources.getString(R.string.install_only_support_ko_file),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    val onLkmUpload = {
        selectLkmLauncher.launch(Intent(Intent.ACTION_GET_CONTENT).apply {
            type = "application/octet-stream"
        })
    }

    val onDownload: () -> Unit = {
        val url = downloadUrl.trim()
        val parsedUrl = runCatching { url.toUri() }.getOrNull()
        if (parsedUrl?.scheme?.equals("https", ignoreCase = true) != true ||
            parsedUrl.host.isNullOrBlank()
        ) {
            Toast.makeText(context, R.string.download_dialog_msg, Toast.LENGTH_SHORT).show()
        } else {
            showDownloadDialog = false
            loadingDialog.show()
            coroutineScope.launch {
                try {
                    val probe = probeRemoteBootPartitions(url)
                    if (probe.partitions.isEmpty()) {
                        Toast.makeText(
                            context,
                            R.string.download_no_boot_partition,
                            Toast.LENGTH_LONG
                        ).show()
                    } else {
                        remotePartitions = probe.partitions
                        remotePartitionSelectionIndex = 0
                        installMethod = InstallMethod.DownloadFile(
                            url = url,
                            partition = probe.partitions.first(),
                            remoteKmi = probe.kmi,
                        )
                    }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (error: Throwable) {
                    Toast.makeText(
                        context,
                        resources.getString(
                            R.string.download_probe_failed,
                            error.message ?: error.javaClass.simpleName
                        ),
                        Toast.LENGTH_LONG
                    ).show()
                } finally {
                    loadingDialog.hide()
                }
            }
        }
    }

    BackHandler(enabled = utsBootRepatch) {
        navigator.popBackStack()
    }

    YukiInputDialog(
        visible = showDownloadDialog,
        title = stringResource(R.string.download_dialog_title),
        message = stringResource(R.string.download_dialog_msg),
        value = downloadUrl,
        onValueChange = { downloadUrl = it },
        onConfirm = onDownload,
        onDismissRequest = { showDownloadDialog = false },
    )

    val scrollState = rememberScrollState()
    val yukiScrollBehavior = rememberYukiAppBarScrollBehavior(scrollState)
    val extendedColors = LocalYukiExtendedColors.current
    YukiPageScaffold(
        modifier = Modifier.nestedScroll(yukiScrollBehavior.nestedScrollConnection),
        imeAvoidance = true,
        topBar = {
            YukiCollapsibleTopAppBar(
                title = stringResource(R.string.install),
                navigationIcon = { YukiTopBarBackButton(onBack = { navigator.popBackStack() }) },
                scrollBehavior = yukiScrollBehavior,
            )
        },
        contentWindowInsets = WindowInsets.safeDrawing.only(
            WindowInsetsSides.Top + WindowInsetsSides.Horizontal,
        ),
    ) { innerPadding ->
        val contentPadding = rememberYukiCompensatedPadding(yukiScrollBehavior, innerPadding)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .yukiVerticalScroll(scrollState, scrollBehavior = yukiScrollBehavior)
                .padding(contentPadding)
                .consumeWindowInsets(innerPadding)
                .navigationBarsPadding()
                .padding(top = 8.dp, bottom = 24.dp),
        ) {
            SelectInstallMethod(
                onSelected = {
                    installMethod = it
                    hasCustomSelected = false
                },
                onDownload = {
                    downloadUrl = ""
                    showDownloadDialog = true
                },
                selectedMethod = installMethod,
                directInstallOnly = utsBootRepatch,
            )

            // Select the target partition for direct LKM installation.
            YukiExpandableContent(
                visible = !configOnly && !embedLkmInBoot &&
                    (installMethod is InstallMethod.DirectInstall ||
                        installMethod is InstallMethod.DirectInstallToInactiveSlot),
            ) {
                val isOta = installMethod is InstallMethod.DirectInstallToInactiveSlot
                val suffix = produceState(initialValue = "", isOta) {
                    value = getSlotSuffix(isOta)
                }.value
                val partitions = produceState(initialValue = emptyList()) {
                    value = getAvailablePartitions()
                }.value
                val defaultPartition = produceState(
                    initialValue = "",
                    isOta,
                    utsBootRepatch,
                ) {
                    value = if (utsBootRepatch && isOta) {
                        ""
                    } else {
                        getDefaultPartition()
                    }
                }.value
                partitionsState = partitions
                val displayPartitions = partitions.map { name ->
                    if (defaultPartition == name) "$name (default)" else name
                }
                val defaultIndex = partitions.indexOf(defaultPartition).takeIf { it >= 0 } ?: 0
                if (!hasCustomSelected) partitionSelectionIndex = defaultIndex

                Spacer(modifier = Modifier.height(12.dp))
                YukiSection {
                    SuperDropdown(
                        items = displayPartitions,
                        selectedIndex = partitionSelectionIndex,
                        title = "${stringResource(R.string.install_select_partition)} ($suffix)",
                        icon = CouiIcons.Filled.GridSliders,
                        onSelectedIndexChange = { index ->
                            hasCustomSelected = true
                            partitionSelectionIndex = index
                        },
                    )
                }
            }

            YukiExpandableContent(
                visible = installMethod is InstallMethod.DownloadFile,
            ) {
                val method = installMethod as? InstallMethod.DownloadFile
                Spacer(modifier = Modifier.height(12.dp))
                YukiSection {
                    SuperDropdown(
                        items = remotePartitions,
                        selectedIndex = remotePartitionSelectionIndex,
                        title = stringResource(R.string.install_select_partition),
                        summary = method?.url,
                        icon = CouiIcons.Filled.GridSliders,
                        onSelectedIndexChange = { index ->
                            remotePartitionSelectionIndex = index
                            method?.let {
                                installMethod = it.copy(
                                    partition = remotePartitions.getOrNull(index),
                                )
                            }
                        },
                    )
                }
            }

            // Select a local LKM file.
            if (!utsBootRepatch && !configOnly) {
                val lkmSubtitle = (lkmSelection as? LkmSelection.LkmUri)?.let {
                    stringResource(
                        id = R.string.selected_lkm,
                        it.uri.lastPathSegment ?: "(file)",
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                YukiSection {
                    YukiListItem(
                        title = stringResource(id = R.string.install_upload_lkm_file),
                        subtitle = lkmSubtitle,
                        icon = CouiIcons.Filled.CloudData,
                        position = YukiItemPosition.Only,
                        onClick = onLkmUpload,
                    )
                }
            }

            // SuperKey input is shared by ramdisk and ImgPatch flows.
            YukiExpandableContent(
                visible = !configOnly && (installMethod is InstallMethod.DirectInstall ||
                    installMethod is InstallMethod.DirectInstallToInactiveSlot ||
                    installMethod is InstallMethod.SelectFile ||
                    installMethod is InstallMethod.DownloadFile),
            ) {
                Spacer(modifier = Modifier.height(12.dp))
                YukiSection(title = stringResource(id = R.string.superkey_optional_title)) {
                    YukiControlGroup(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                    ) {
                        Text(
                            text = stringResource(id = R.string.superkey_optional_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = CouiTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 12.dp),
                        )
                        YukiTextField(
                            value = if (usingSavedKey) "********" else superKey,
                            onValueChange = { newValue ->
                                if (usingSavedKey) {
                                    usingSavedKey = false
                                    superKey = ""
                                    return@YukiTextField
                                }
                                superKey = newValue
                                if (newValue.equals("transright", ignoreCase = true) && !ThemeConfig.isTransPrideUnlocked) {
                                    ThemeManager.unlockTransPride(context)
                                    ThemeConfig.currentTheme = ThemeColors.TransPride
                                    ThemeManager.saveThemeColors(context, "trans")
                                    Toast.makeText(context, "🏳️‍⚧️ Trans Rights! ✨", Toast.LENGTH_LONG).show()
                                }
                            },
                            title = stringResource(id = R.string.superkey_input_hint),
                            placeholder = stringResource(id = R.string.superkey_input_placeholder),
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                        )
                    }
                    YukiSectionDivider()
                    YukiSwitchItem(
                        title = stringResource(id = R.string.signature_bypass_title),
                        summary = stringResource(id = R.string.signature_bypass_desc),
                        icon = CouiIcons.Filled.ShieldKey,
                        checked = effectiveSignatureBypass,
                        onCheckedChange = {
                            signatureBypassTouched = true
                            signatureBypass = it
                        },
                        enabled = effectiveSuperKey.isNotBlank(),
                        position = YukiItemPosition.Last,
                    )
                }
            }

            YukiExpandableContent(
                visible = directKernelMethod && embedLkmInBoot,
            ) {
                Spacer(modifier = Modifier.height(12.dp))
                YukiCard(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    variant = YukiCardVariant.Elevated,
                    containerColor = extendedColors.dangerContainer,
                    contentColor = extendedColors.onDangerContainer,
                    contentPadding = PaddingValues(16.dp),
                ) {
                    Row(verticalAlignment = Alignment.Top) {
                        YukiIcon(
                            CouiIcons.Filled.Info,
                            contentDescription = null,
                            tint = extendedColors.danger,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = stringResource(R.string.install_direct_lkm_warning_title),
                                style = MaterialTheme.typography.titleSmall,
                                color = extendedColors.onDangerContainer,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = stringResource(R.string.install_direct_lkm_warning_summary),
                                style = MaterialTheme.typography.bodySmall,
                                color = extendedColors.onDangerContainer.copy(alpha = 0.85f),
                            )
                        }
                    }
                }
            }

            val allowForceBackup = installMethod is InstallMethod.SelectFile && !embedLkmInBoot && !configOnly
            val activeAdvancedCount = countActiveAdvancedOptions(
                configOnly = configOnly,
                blockModulesEnabled = blockModulesEnabled,
                blockModules = blockModules,
                noPreinit = noPreinit,
                noCustomRc = noCustomRc,
                forcedFeatures = forcedFeatures,
                embedLkmInBoot = embedLkmInBoot,
                directKernelMethod = directKernelMethod,
                forceBackup = forceBackup,
                allowForceBackup = allowForceBackup,
                allowShell = allowShell,
                enableAdb = enableAdb,
                utsBootRepatch = utsBootRepatch,
            )

            YukiExpandableContent(
                visible = installMethod != null,
                large = true,
            ) {
                Spacer(modifier = Modifier.height(12.dp))
                YukiSection {
                    YukiListItem(
                        title = stringResource(id = R.string.advanced_options),
                        value = if (activeAdvancedCount > 0) {
                            pluralStringResource(
                                R.plurals.install_advanced_options_active_count,
                                activeAdvancedCount,
                                activeAdvancedCount,
                            )
                        } else {
                            null
                        },
                        icon = CouiIcons.Filled.GridSliders,
                        position = if (advancedOptionsExpanded) YukiItemPosition.First else YukiItemPosition.Only,
                        showChevron = false,
                        modifier = Modifier.yukiExpansionSemantics(advancedOptionsExpanded),
                        onClick = { advancedOptionsExpanded = !advancedOptionsExpanded },
                        trailingContent = {
                            YukiExpandArrow(
                                expanded = advancedOptionsExpanded,
                                tint = CouiTheme.colorScheme.onSurfaceVariant,
                            )
                        },
                    )
                    YukiExpandableContent(
                        visible = advancedOptionsExpanded,
                        large = true,
                    ) {
                        Column {
                            YukiSectionDivider()
                            YukiSwitchItem(
                                title = stringResource(R.string.install_block_modules),
                                summary = stringResource(R.string.install_block_modules_warning),
                                checked = blockModulesEnabled,
                                onCheckedChange = {
                                    blockModulesTouched = true
                                    blockModulesEnabled = it
                                },
                                position = YukiItemPosition.Middle,
                            )
                            YukiExpandableContent(visible = blockModulesEnabled) {
                                YukiControlGroup(
                                    contentPadding = PaddingValues(
                                        start = 16.dp,
                                        end = 16.dp,
                                        top = 4.dp,
                                        bottom = 12.dp,
                                    ),
                                ) {
                                    YukiTextField(
                                        value = blockModules,
                                        onValueChange = {
                                            blockModulesTouched = true
                                            blockModules = it
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                        title = stringResource(R.string.install_block_modules_list),
                                        placeholder = stringResource(R.string.install_block_modules_summary),
                                        supportingText = {
                                            Text(
                                                stringResource(
                                                    if (normalizedBlockModules == null) R.string.install_block_modules_invalid
                                                    else R.string.install_block_modules_summary,
                                                ),
                                            )
                                        },
                                        isError = normalizedBlockModules == null,
                                        singleLine = true,
                                    )
                                }
                            }
                            YukiSectionDivider()
                            BootConfigControls(
                                allowConfigOnly = installMethod is InstallMethod.SelectFile,
                                configOnly = configOnly,
                                onConfigOnlyChange = {
                                    noInstall = it
                                    if (it) {
                                        embedLkmTouched = true
                                        embedLkmInBoot = false
                                    }
                                },
                                noPreinit = noPreinit,
                                onNoPreinitChange = {
                                    noPreinitTouched = true
                                    noPreinit = it
                                },
                                noCustomRc = noCustomRc,
                                onNoCustomRcChange = {
                                    noCustomRcTouched = true
                                    noCustomRc = it
                                },
                                forcedFeatures = forcedFeatures,
                                onForcedFeaturesChange = {
                                    forcedFeaturesTouched = true
                                    forcedFeatures = it
                                },
                            )
                            YukiExpandableContent(visible = directKernelMethod) {
                                YukiSectionDivider()
                                YukiSwitchItem(
                                    title = stringResource(R.string.install_direct_lkm_title),
                                    summary = stringResource(R.string.install_direct_lkm_summary),
                                    checked = embedLkmInBoot,
                                    onCheckedChange = {
                                        embedLkmTouched = true
                                        embedLkmInBoot = it
                                        if (it) noInstall = false
                                    },
                                    position = YukiItemPosition.Middle,
                                )
                            }
                            YukiExpandableContent(
                                visible = allowForceBackup,
                            ) {
                                YukiSectionDivider()
                                YukiSwitchItem(
                                    title = stringResource(id = R.string.install_force_backup),
                                    summary = stringResource(id = R.string.install_force_backup_summary),
                                    checked = forceBackup,
                                    onCheckedChange = { forceBackup = it },
                                    position = YukiItemPosition.Middle,
                                )
                            }
                            YukiSectionDivider()
                            YukiSwitchItem(
                                title = stringResource(id = R.string.allow_shell),
                                summary = stringResource(id = R.string.allow_shell_summary),
                                checked = allowShell,
                                onCheckedChange = {
                                    allowShellTouched = true
                                    allowShell = it
                                },
                                position = YukiItemPosition.Middle,
                            )
                            YukiSectionDivider()
                            YukiSwitchItem(
                                title = stringResource(id = R.string.enable_adb),
                                summary = stringResource(id = R.string.enable_adb_summary),
                                checked = enableAdb,
                                onCheckedChange = {
                                    enableAdbTouched = true
                                    enableAdb = it
                                },
                                position = if (utsBootRepatch) YukiItemPosition.Middle else YukiItemPosition.Last,
                            )
                            YukiExpandableContent(visible = utsBootRepatch) {
                                YukiSectionDivider()
                                YukiListItem(
                                    title = stringResource(R.string.uts_boot_repatch_option),
                                    value = stringResource(R.string.uts_boot_repatch_changed),
                                    showChevron = false,
                                    position = YukiItemPosition.Last,
                                )
                            }
                        }
                    }
                }
            }

            YukiExpandableContent(
                visible = !utsBootRepatch && installMethod == null,
            ) {
                Spacer(modifier = Modifier.height(12.dp))
                YukiSection(title = stringResource(R.string.install_advanced_tools)) {
                    YukiListItem(
                        title = stringResource(R.string.partition_manager),
                        subtitle = stringResource(R.string.partition_manager_desc),
                        icon = CouiIcons.Filled.PhoneStack,
                        position = YukiItemPosition.Only,
                        onClick = { navigator.navigate(PartitionManagerScreenDestination) },
                    )
                }
            }

            YukiExpandableContent(
                visible = !utsBootRepatch && !isManager,
            ) {
                Spacer(modifier = Modifier.height(12.dp))
                YukiSection(title = stringResource(R.string.install_jailbreak_title)) {
                    YukiControlGroup(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.install_jailbreak_summary),
                            style = MaterialTheme.typography.bodyMedium,
                            color = CouiTheme.colorScheme.onSurface,
                        )
                        if (!isSelinuxPermissive) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = stringResource(R.string.install_jailbreak_requires_permissive),
                                style = MaterialTheme.typography.bodySmall,
                                color = CouiTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        YukiButton(
                            onClick = onJailbreakInstall,
                            enabled = canJailbreakInstall,
                            modifier = Modifier.fillMaxWidth(),
                            style = YukiButtonStyle.Secondary,
                        ) {
                            Text(stringResource(R.string.install_jailbreak_button))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            ) {
                YukiButton(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 50.dp),
                    enabled = installMethod != null && !isResolvingKmi && normalizedBlockModules != null,
                    onClick = onClickNext,
                    style = YukiButtonStyle.Primary,
                ) {
                    Text(
                        stringResource(id = R.string.install_next),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }
    }
}

@Composable
private fun RebootDialog(
    show: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    YukiDialog(
        visible = show,
        title = stringResource(id = R.string.reboot_complete_title),
        message = stringResource(id = R.string.reboot_complete_msg),
        confirmText = stringResource(id = R.string.yes),
        onConfirm = onConfirm,
        dismissText = stringResource(id = R.string.no),
        onDismissRequest = onDismiss,
    )
}

sealed class InstallMethod {
    data class SelectFile(
        val uri: Uri? = null,
        @param:StringRes override val label: Int = R.string.select_file,
        override val summary: String?
    ) : InstallMethod()

    data class DownloadFile(
        val url: String? = null,
        val partition: String? = null,
        val remoteKmi: String? = null,
        @param:StringRes override val label: Int = R.string.download_file,
        override val summary: String? = null,
    ) : InstallMethod()

    data object DirectInstall : InstallMethod() {
        override val label: Int
            get() = R.string.direct_install
    }

    data object DirectInstallToInactiveSlot : InstallMethod() {
        override val label: Int
            get() = R.string.install_inactive_slot
    }

    abstract val label: Int
    open val summary: String? = null
}

@Composable
private fun SelectInstallMethod(
    onSelected: (InstallMethod) -> Unit = {},
    onDownload: () -> Unit = {},
    selectedMethod: InstallMethod? = null,
    directInstallOnly: Boolean = false,
) {
    val rootAvailable by produceState(initialValue = false) {
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            org.rouyashiki.yukisu.ui.util.rootAvailable()
        }
    }
    val isAbDevice = produceState(initialValue = false) {
        value = isAbDevice()
    }.value
    val defaultPartitionName = produceState(initialValue = "boot") {
        getDefaultPartition().takeIf { it.isNotBlank() }?.let { value = it }
    }.value
    val selectFileTip = stringResource(
        id = R.string.select_file_tip, defaultPartitionName
    )
    val radioOptions = mutableListOf<InstallMethod>()
    if (!directInstallOnly) {
        radioOptions.add(InstallMethod.SelectFile(summary = selectFileTip))
        radioOptions.add(
            InstallMethod.DownloadFile(
                summary = stringResource(R.string.download_file_summary)
            )
        )
    }

    if (rootAvailable) {
        radioOptions.add(InstallMethod.DirectInstall)
        if (isAbDevice) {
            radioOptions.add(InstallMethod.DirectInstallToInactiveSlot)
        }
    }

    var selectedOption by remember { mutableStateOf<InstallMethod?>(null) }
    var currentSelectingMethod by remember { mutableStateOf<InstallMethod?>(null) }

    LaunchedEffect(selectedMethod, directInstallOnly) {
        selectedOption = selectedMethod.takeIf {
            !directInstallOnly ||
                it is InstallMethod.DirectInstall ||
                it is InstallMethod.DirectInstallToInactiveSlot
        }
    }

    val selectImageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        if (it.resultCode == Activity.RESULT_OK) {
            it.data?.data?.let { uri ->
                val option = when (currentSelectingMethod) {
                    is InstallMethod.SelectFile -> InstallMethod.SelectFile(
                        uri,
                        summary = selectFileTip
                    )
                    else -> null
                }
                option?.let { opt ->
                    selectedOption = opt
                    onSelected(opt)
                }
            }
        }
    }

    val confirmDialog = rememberConfirmDialog(
        onConfirm = {
            selectedOption = InstallMethod.DirectInstallToInactiveSlot
            onSelected(InstallMethod.DirectInstallToInactiveSlot)
        },
        onDismiss = null
    )

    val dialogTitle = stringResource(id = android.R.string.dialog_alert_title)
    val dialogContent = stringResource(id = R.string.install_inactive_slot_warning)

    val onClick = { option: InstallMethod ->
        currentSelectingMethod = option
        when (option) {
            is InstallMethod.SelectFile -> {
                selectImageLauncher.launch(Intent(Intent.ACTION_GET_CONTENT).apply {
                    type = "application/*"
                    putExtra(
                        Intent.EXTRA_MIME_TYPES,
                        arrayOf("application/octet-stream", "application/zip")
                    )
                })
            }

            is InstallMethod.DownloadFile -> onDownload()

            is InstallMethod.DirectInstall -> {
                selectedOption = option
                onSelected(option)
            }

            is InstallMethod.DirectInstallToInactiveSlot -> {
                confirmDialog.showConfirm(dialogTitle, dialogContent)
            }
        }
    }

    val dark = CouiTheme.isDark
    val pageColors = CouiPageDefaults.themeColors(dark)

    YukiSection(title = stringResource(R.string.Lkm_install_methods)) {
        radioOptions.forEachIndexed { index, option ->
            if (index > 0) {
                YukiSectionDivider(hasLeadingIcon = true)
            }
            val selected = option.javaClass == selectedOption?.javaClass
            val position = YukiItemPosition.of(index, radioOptions.size)
            val edgeTop = if (position == YukiItemPosition.First) 2.dp else 0.dp
            val edgeBottom = if (position == YukiItemPosition.Last) 2.dp else 0.dp
            val minHeight = if (position == YukiItemPosition.First || position == YukiItemPosition.Last) {
                CouiPageDefaults.rowMinHeight + 2.dp
            } else {
                CouiPageDefaults.rowMinHeight
            }
            val interactionSource = remember { MutableInteractionSource() }
            CouiItem(
                modifier = Modifier
                    .defaultMinSize(minHeight = minHeight)
                    .couiButtonFeedback(dark, interactionSource, list = true)
                    .selectable(
                        selected = selected,
                        onClick = { onClick(option) },
                        role = Role.RadioButton,
                        indication = null,
                        interactionSource = interactionSource,
                    ),
                contentPadding = PaddingValues(
                    start = CouiPageDefaults.rowPadding,
                    top = CouiPageDefaults.contentPadding + edgeTop,
                    end = CouiPageDefaults.rowPadding,
                    bottom = CouiPageDefaults.contentPadding + edgeBottom,
                ),
                icon = {
                    YukiRadioButton(
                        selected = selected,
                        onClick = null,
                    )
                },
                summary = option.summary?.let { summaryText ->
                    {
                        CouiText(
                            text = summaryText,
                            kind = CouiTextKind.ItemSummary,
                            color = pageColors.summary,
                        )
                    }
                },
                title = {
                    CouiText(
                        text = stringResource(id = option.label),
                        kind = CouiTextKind.ItemTitle,
                        color = pageColors.title,
                    )
                },
            )
        }
    }
}

internal sealed interface NextStepResolution {
    data class Proceed(val targetKmi: String) : NextStepResolution
    data class PromptSelectKmi(
        val options: List<String>,
        val detectedKmi: String?,
    ) : NextStepResolution
    data class NoSupportedKmis(val detectedKmi: String?) : NextStepResolution
}

internal fun resolveInstallNextStep(
    detectedKmi: String,
    supportedKmis: List<String>,
    customLkm: Boolean,
    fallbackCurrentKmi: String = "",
): NextStepResolution {
    val resolved = resolveTargetKmi(
        detectedKmi = detectedKmi,
        supportedKmis = supportedKmis,
        customLkm = customLkm,
    )
    if (resolved != null) {
        return NextStepResolution.Proceed(resolved)
    }
    val normalizedDetected = detectedKmi.takeIf { it.isNotBlank() }
    val candidateKmis = when {
        supportedKmis.isNotEmpty() -> supportedKmis
        customLkm && fallbackCurrentKmi.isNotBlank() -> listOf(fallbackCurrentKmi)
        else -> emptyList()
    }
    return if (candidateKmis.isNotEmpty()) {
        NextStepResolution.PromptSelectKmi(
            options = candidateKmis,
            detectedKmi = normalizedDetected,
        )
    } else {
        NextStepResolution.NoSupportedKmis(detectedKmi = normalizedDetected)
    }
}

internal fun countActiveAdvancedOptions(
    configOnly: Boolean,
    blockModulesEnabled: Boolean,
    blockModules: String,
    noPreinit: Boolean,
    noCustomRc: Boolean,
    forcedFeatures: List<String>,
    embedLkmInBoot: Boolean,
    directKernelMethod: Boolean,
    forceBackup: Boolean,
    allowForceBackup: Boolean,
    allowShell: Boolean,
    enableAdb: Boolean,
    utsBootRepatch: Boolean,
): Int {
    var count = 0
    if (configOnly) count++
    if (blockModulesEnabled && blockModules.isNotBlank()) count++
    if (noPreinit) count++
    if (noCustomRc) count++
    if (forcedFeatures.isNotEmpty()) count++
    if (embedLkmInBoot && directKernelMethod) count++
    if (forceBackup && allowForceBackup) count++
    if (allowShell) count++
    if (enableAdb) count++
    if (utsBootRepatch) count++
    return count
}

@Composable
internal fun SelectKmiDialog(
    visible: Boolean,
    kmis: List<String>,
    message: String? = null,
    onSelected: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val feedbackView = LocalView.current
    YukiSingleChoiceDialog(
        visible = visible && kmis.isNotEmpty(),
        title = stringResource(R.string.select_kmi),
        message = message,
        options = kmis.map { kmi ->
            YukiSingleChoiceOption(value = kmi, title = kmi)
        },
        selectedValue = null,
        onSelect = { picked ->
            feedbackView.performClickHapticFeedback()
            onSelected(picked)
        },
        onDismissRequest = onDismiss,
    )
}

private fun isKoFile(context: Context, uri: Uri): Boolean {
    val seg = uri.lastPathSegment ?: ""
    if (seg.endsWith(".ko", ignoreCase = true)) return true

    return try {
        context.contentResolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME),
            null,
            null,
            null
        )?.use { cursor ->
            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx != -1 && cursor.moveToFirst()) {
                val name = cursor.getString(idx)
                name?.endsWith(".ko", ignoreCase = true) == true
            } else {
                false
            }
        } ?: false
    } catch (_: Throwable) {
        false
    }
}

@Preview
@Composable
fun SelectInstallPreview() {
    InstallScreen(EmptyDestinationsNavigator)
}
