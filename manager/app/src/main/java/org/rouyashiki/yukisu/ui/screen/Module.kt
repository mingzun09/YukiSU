package org.rouyashiki.yukisu.ui.screen

import com.ramcosta.composedestinations.generated.destinations.ScriptRunScreenDestination
import org.rouyashiki.yukisu.ui.screen.scriptrun.ScriptRunArg
import org.rouyashiki.yukisu.data.script.ScriptRepository
import android.annotation.SuppressLint
import android.app.Activity.*
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.PersistableBundle
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import androidx.core.net.toUri
import androidx.core.text.HtmlCompat
import org.rouyashiki.yukisu.data.registry.UpdateVerification
import org.rouyashiki.yukisu.ui.viewmodel.ModuleUpdateInfo
import org.rouyashiki.yukisu.ui.webui.ModuleConfig.Companion.asModuleConfig
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.generated.destinations.ExecuteModuleActionScreenDestination
import com.ramcosta.composedestinations.generated.destinations.FlashScreenDestination
import com.ramcosta.composedestinations.generated.destinations.ModuleRepositoryScreenDestination
import org.rouyashiki.yukisu.ui.kasumi.KasumiMountConfigDialog
import org.rouyashiki.yukisu.ui.kasumi.KASUMI_MODE_COLORS
import org.rouyashiki.yukisu.ui.kasumi.ConfigChoice
import org.rouyashiki.yukisu.ui.kasumi.util.KasumiManager
import kotlinx.coroutines.CancellationException
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import com.ramcosta.composedestinations.navigation.EmptyDestinationsNavigator
import org.rouyashiki.yukisu.BuildConfig
import org.rouyashiki.yukisu.Natives
import org.rouyashiki.yukisu.R
import com.itos.coui.dialog.CouiDialogDefaults
import com.itos.coui.effect.couiButtonFeedback
import com.itos.coui.icon.Icon as CouiIcon
import com.itos.coui.icons.CouiIcons
import com.itos.coui.theme.CouiTheme
import org.rouyashiki.yukisu.ui.motion.LocalYukiMotion
import org.rouyashiki.yukisu.ui.component.*
import org.rouyashiki.yukisu.ui.kit.LocalTabBottomPadding
import org.rouyashiki.yukisu.ui.kit.YukiBadge
import org.rouyashiki.yukisu.ui.kit.YukiBottomSheet
import org.rouyashiki.yukisu.ui.kit.YukiButton
import org.rouyashiki.yukisu.ui.kit.YukiButtonStyle
import org.rouyashiki.yukisu.ui.kit.YukiCard
import org.rouyashiki.yukisu.ui.kit.YukiCardVariant
import org.rouyashiki.yukisu.ui.kit.YukiChipTabOption
import org.rouyashiki.yukisu.ui.kit.YukiChipTabRow
import org.rouyashiki.yukisu.ui.kit.YukiDialog
import org.rouyashiki.yukisu.ui.kit.yukiDialogVerticalScroll
import org.rouyashiki.yukisu.ui.kit.YukiFab
import org.rouyashiki.yukisu.ui.kit.YukiItemPosition
import org.rouyashiki.yukisu.ui.kit.YukiPageScaffold
import org.rouyashiki.yukisu.ui.kit.YukiSearchTopAppBar
import org.rouyashiki.yukisu.ui.kit.YukiSection
import org.rouyashiki.yukisu.ui.kit.YukiSectionDivider
import org.rouyashiki.yukisu.ui.kit.YukiSwitchItem
import org.rouyashiki.yukisu.ui.kit.YukiTextField
import org.rouyashiki.yukisu.ui.kit.YukiTopBarIconButton
import org.rouyashiki.yukisu.ui.kit.plus
import org.rouyashiki.yukisu.ui.kit.rememberYukiLazyOverscroll
import org.rouyashiki.yukisu.ui.theme.LocalYukiExtendedColors
import org.rouyashiki.yukisu.ui.theme.LocalYukiPersonalization
import org.rouyashiki.yukisu.ui.util.*
import org.rouyashiki.yukisu.ui.util.module.ModuleUtils
import org.rouyashiki.yukisu.ui.util.module.Shortcut
import org.rouyashiki.yukisu.ui.util.module.ModuleLink
import org.rouyashiki.yukisu.ui.util.module.ModuleRuntimeKind
import org.rouyashiki.yukisu.ui.viewmodel.ModuleViewModel
import org.rouyashiki.yukisu.ui.viewmodel.rememberModuleViewModel
import org.rouyashiki.yukisu.ui.webui.WebUIActivity
import org.rouyashiki.yukisu.ui.webui.WebUIXActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

private data class ModuleDownloadUiState(
    val moduleName: String,
    val fileName: String,
    val progress: DownloadProgress = DownloadProgress(),
)

/**
 * @author ShirkNeko
 * @date 2025/9/29.
 */
@SuppressLint("ResourceType", "AutoboxingStateCreation")
@OptIn(ExperimentalMaterial3Api::class)
@Destination<RootGraph>
@Composable
fun ModuleScreen(navigator: DestinationsNavigator) {
    val viewModel = rememberModuleViewModel()
    val context = LocalContext.current
    val resources = LocalResources.current
    val prefs = context.getSharedPreferences("settings", MODE_PRIVATE)
    val snackBarHost = rememberSnackbarController()
    val scope = rememberCoroutineScope()
    val confirmDialog = rememberConfirmDialog()
    var lastClickTime by remember { mutableStateOf(0L) }

    LaunchedEffect(Unit) {
        viewModel.initializeCache(context)
    }

    val showBottomSheet = remember { mutableStateOf(false) }
    var showModuleCompat by rememberSaveable { mutableStateOf(false) }
    var showPreinit by rememberSaveable { mutableStateOf(false) }

    if (showPreinit) {
        ModulePreinitDialog(
            onDismiss = { showPreinit = false },
            onReset = {
                viewModel.markNeedRefresh()
                scope.launch { viewModel.fetchModuleList() }
            },
        )
    }

    if (showModuleCompat) {
        ModuleCompatDialog(onDismiss = { showModuleCompat = false })
    }
    val listState = rememberLazyListState()
    val fabVisibleState = rememberFabVisibilityState(listState)

    var shortcutModuleId by rememberSaveable { mutableStateOf<String?>(null) }
    var shortcutName by rememberSaveable { mutableStateOf("") }
    var shortcutIconUri by rememberSaveable { mutableStateOf<String?>(null) }
    var defaultShortcutIconUri by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedShortcutType by rememberSaveable { mutableStateOf<ModuleLink.Type?>(null) }
    var showShortcutDialog by remember { mutableStateOf(false) }
    var mountState by remember { mutableStateOf<KasumiManager.MountState?>(null) }
    var mountDialog by remember { mutableStateOf<Pair<String, String>?>(null) }
    var mountRefresh by remember { mutableIntStateOf(0) }
    var mountFilter by rememberSaveable { mutableStateOf("all") }
    var mountConflicts by remember { mutableStateOf<List<KasumiManager.MountConflict>?>(null) }
    var checkingConflicts by remember { mutableStateOf(false) }
    val mountRevision by KasumiManager.revision.collectAsState()
    LaunchedEffect(mountRefresh, mountRevision, viewModel.moduleList) {
        try { mountState = KasumiManager.getMountState() }
        catch (e: Exception) {
            if (e is CancellationException) throw e
            mountState = null
            Log.w("ModuleScreen", "Kagami mount controls unavailable", e)
        }
    }
    mountDialog?.let { (id, name) ->
        val state = mountState
        if (state != null) KasumiMountConfigDialog(
            moduleId = id,
            moduleName = name,
            initialInfo = state.modules[id],
            kasumiAvailable = state.available,
            globalMode = state.globalMode,
            bypassSupported = state.bypassSupported,
            onDismiss = { mountDialog = null },
            onSaved = { applied ->
                mountDialog = null
                mountRefresh++
                scope.launch {
                    snackBarHost.showSnackbar(resources.getString(
                        if (applied) R.string.kasumi_module_saved_applied else R.string.kasumi_saved_reboot,
                    ))
                }
            },
        )
    }
    var lastMountConflicts by remember { mutableStateOf<List<KasumiManager.MountConflict>>(emptyList()) }
    mountConflicts?.let { lastMountConflicts = it }
    YukiDialog(
        visible = mountConflicts != null,
        title = stringResource(R.string.kasumi_check_conflicts),
        onDismissRequest = { mountConflicts = null },
        confirmText = stringResource(android.R.string.ok),
        onConfirm = { mountConflicts = null },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = CouiDialogDefaults.contentPadding)
                .yukiDialogVerticalScroll(),
        ) {
            if (lastMountConflicts.isEmpty()) Text(stringResource(R.string.kasumi_no_conflicts))
            lastMountConflicts.forEach { conflict ->
                Text(conflict.path, style = MaterialTheme.typography.bodyMedium)
                Text(
                    conflict.modules.joinToString(", "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))
            }
        }
    }
    suspend fun openScript(uri: Uri): Boolean {
        val manifest = ScriptRepository.peekOneshot(uri) ?: return false
        navigator.navigate(
            ScriptRunScreenDestination(
                ScriptRunArg(uri, offerInstall = true, displayName = manifest.name)
            )
        )
        return true
    }

    val selectZipLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        if (it.resultCode != RESULT_OK) {
            return@rememberLauncherForActivityResult
        }
        val data = it.data ?: return@rememberLauncherForActivityResult

        scope.launch {
            val clipData = data.clipData
            if (clipData != null) {
                val selectedModules = mutableListOf<Uri>()
                val selectedModuleNames = mutableMapOf<Uri, String>()

                fun processUri(uri: Uri) {
                    try {
                        if (!ModuleUtils.isUriAccessible(context, uri)) {
                            return
                        }
                        ModuleUtils.takePersistableUriPermission(context, uri)
                        val moduleName = ModuleUtils.extractModuleName(context, uri)
                        selectedModules.add(uri)
                        selectedModuleNames[uri] = moduleName
                    } catch (e: Exception) {
                        Log.e("ModuleScreen", "Error while processing URI: $uri, Error: ${e.message}")
                    }
                }

                for (i in 0 until clipData.itemCount) {
                    val uri = clipData.getItemAt(i).uri
                    processUri(uri)
                }

                if (selectedModules.isEmpty()) {
                    snackBarHost.showSnackbar("Unable to access selected module files")
                    return@launch
                }

                if (selectedModules.size == 1 && openScript(selectedModules.single())) return@launch

                val modulesList = selectedModuleNames.values.joinToString("\n• ", "• ")
                val confirmResult = confirmDialog.awaitConfirm(
                    title = resources.getString(R.string.module_install),
                    content = resources.getString(R.string.module_install_multiple_confirm_with_names, selectedModules.size, modulesList),
                    confirm = resources.getString(R.string.install),
                    dismiss = resources.getString(R.string.cancel)
                )

                if (confirmResult == ConfirmResult.Confirmed) {
                    // 直接安装所有模块
                    try {
                        navigator.navigate(FlashScreenDestination(FlashIt.FlashModules(selectedModules)))
                        viewModel.markNeedRefresh()
                    } catch (e: Exception) {
                        Log.e("ModuleScreen", "Error navigating to FlashScreen: ${e.message}")
                        snackBarHost.showSnackbar("Error while installing module: ${e.message}")
                    }
                }
            } else {
                val uri = data.data ?: return@launch
                // 单个安装模块
                try {
                    if (!ModuleUtils.isUriAccessible(context, uri)) {
                        snackBarHost.showSnackbar("Unable to access selected module files")
                        return@launch
                    }

                    ModuleUtils.takePersistableUriPermission(context, uri)

                    if (openScript(uri)) return@launch
                    val moduleName = ModuleUtils.extractModuleName(context, uri)

                    val confirmResult = confirmDialog.awaitConfirm(
                        title = resources.getString(R.string.module_install),
                        content = resources.getString(R.string.module_install_confirm, moduleName),
                        confirm = resources.getString(R.string.install),
                        dismiss = resources.getString(R.string.cancel)
                    )

                    if (confirmResult == ConfirmResult.Confirmed) {
                        navigator.navigate(FlashScreenDestination(FlashIt.FlashModule(uri)))
                        viewModel.markNeedRefresh()
                    }
                } catch (e: Exception) {
                    Log.e("ModuleScreen", "Error processing a single URI: $uri, Error: ${e.message}")
                    snackBarHost.showSnackbar("Error processing module file: ${e.message}")
                }
            }
        }
    }

    // 快捷方式图片选择器
    val pickShortcutIconLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        shortcutIconUri = uri?.toString()
    }

    val shortcutPreviewIcon = remember { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(shortcutIconUri) {
        val uriStr = shortcutIconUri
        if (uriStr.isNullOrBlank()) {
            shortcutPreviewIcon.value = null
            return@LaunchedEffect
        }
        val bitmap = withContext(Dispatchers.IO) {
            Shortcut.loadShortcutBitmap(context, uriStr)
        }
        shortcutPreviewIcon.value = bitmap?.asImageBitmap()
    }

    var hasExistingShortcut by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(shortcutModuleId, selectedShortcutType, showShortcutDialog) {
        val moduleId = shortcutModuleId
        val type = selectedShortcutType
        if (!showShortcutDialog || moduleId.isNullOrBlank() || type == null) {
            hasExistingShortcut = false
            return@LaunchedEffect
        }
        val exists = withContext(Dispatchers.IO) {
            when (type) {
                ModuleLink.Type.Action -> Shortcut.hasModuleActionShortcut(context, moduleId)
                ModuleLink.Type.WebUI -> Shortcut.hasModuleWebUiShortcut(context, moduleId)
            }
        }
        hasExistingShortcut = exists
    }

    fun onModuleAddShortcut(module: ModuleViewModel.ModuleInfo, type: ModuleLink.Type) {
        shortcutModuleId = module.dirId
        shortcutName = module.name
        selectedShortcutType = type
        val actionIcon = module.actionIconPath
            ?.takeIf { it.isNotBlank() }
            ?.let { Shortcut.moduleFileUri(module.dirId, it) }
        val webUiIcon = module.webUiIconPath
            ?.takeIf { it.isNotBlank() }
            ?.let { Shortcut.moduleFileUri(module.dirId, it) }
        val defaultIcon = when (type) {
            ModuleLink.Type.Action -> actionIcon ?: webUiIcon
            ModuleLink.Type.WebUI -> webUiIcon ?: actionIcon
        }
        defaultShortcutIconUri = defaultIcon
        shortcutIconUri = defaultIcon
        showShortcutDialog = true
    }

    LaunchedEffect(Unit) {
        viewModel.sortEnabledFirst = prefs.getBoolean("module_sort_enabled_first", false)
        viewModel.sortActionFirst = prefs.getBoolean("module_sort_action_first", false)
        viewModel.ensureModuleListLoaded()
    }

    // Both checks were re-running on every recomposition; cache them.
    // hasMagisk() shells out, so push it to IO via produceState.
    val isSafeMode = remember { Natives.isSafeMode }
    val hasMagisk by produceState(initialValue = false) {
        value = withContext(Dispatchers.IO) { hasMagisk() }
    }
    val hideInstallButton = isSafeMode || hasMagisk

    val webUILauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { viewModel.fetchModuleList() }

    val tabBottomPadding = LocalTabBottomPadding.current
    val installModuleDesc = stringResource(R.string.module_install)
    val launchZipPicker = {
        selectZipLauncher.launch(
            Intent(Intent.ACTION_GET_CONTENT).apply {
                type = "application/zip"
                putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
            },
        )
    }

    YukiPageScaffold(
        topBar = {
            YukiSearchTopAppBar(
                title = stringResource(R.string.module),
                searchText = viewModel.search,
                onSearchTextChange = { viewModel.search = it },
                onClearClick = { viewModel.search = "" },
                actions = {
                    YukiTopBarIconButton(
                        onClick = { navigator.navigate(ModuleRepositoryScreenDestination) },
                        icon = CouiIcons.Filled.CloudData,
                        contentDescription = stringResource(R.string.module_repositories),
                    )
                    YukiTopBarIconButton(
                        onClick = { showBottomSheet.value = true },
                        icon = CouiIcons.Filled.More,
                        contentDescription = stringResource(id = R.string.settings),
                    )
                },
            )
        },
        floatingActionButton = {
            val fabVisible by fabVisibleState
            Box(modifier = Modifier.padding(bottom = tabBottomPadding)) {
                AnimatedFab(visible = !hideInstallButton && fabVisible) {
                    YukiFab(
                        onClick = launchZipPicker,
                        content = {
                            CouiIcon(
                                imageVector = CouiIcons.Filled.Add,
                                contentDescription = installModuleDesc,
                                modifier = Modifier.size(24.dp),
                                tint = Color.White,
                            )
                        },
                    )
                }
            }
        },
        contentWindowInsets = WindowInsets.safeDrawing.only(
            WindowInsetsSides.Top + WindowInsetsSides.Horizontal,
        ),
        snackbarHost = { SnackbarHost(hostState = snackBarHost.hostState) },
    ) { innerPadding ->
        when {
            hasMagisk -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        CouiIcon(
                            imageVector = CouiIcons.Filled.Info,
                            contentDescription = null,
                            tint = LocalYukiExtendedColors.current.warning,
                            modifier = Modifier
                                .size(56.dp)
                                .padding(bottom = 14.dp),
                        )
                        Text(
                            stringResource(R.string.module_magisk_conflict),
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                }
            }
            else -> {
                ModuleList(
                    navigator = navigator,
                    viewModel = viewModel,
                    listState = listState,
                    mountState = mountState,
                    mountFilter = mountFilter,
                    onMountFilter = { mountFilter = it },
                    onMountConfig = { id, name -> mountDialog = id to name },
                    onRefreshMounts = { mountRefresh++ },
                    innerPadding = innerPadding,
                    onInstallModule = {
                        navigator.navigate(FlashScreenDestination(FlashIt.FlashModule(it)))
                    },
                    onUpdateModule = {
                        navigator.navigate(FlashScreenDestination(FlashIt.FlashModuleUpdate(it)))
                    },
                    onClickModule = { id, name, hasWebUi ->
                        val currentTime = System.currentTimeMillis()
                        if (currentTime - lastClickTime < 300) {
                            Log.d("ModuleScreen", "Click too fast, ignoring")
                            return@ModuleList
                        }
                        lastClickTime = currentTime

                        if (hasWebUi) {
                            scope.launch {
                                try {
                                    val wxEngine = Intent(context, WebUIXActivity::class.java)
                                        .setData("kernelsu://webuix/$id".toUri())
                                        .putExtra("id", id)
                                        .putExtra("name", name)

                                    val ksuEngine = Intent(context, WebUIActivity::class.java)
                                        .setData("kernelsu://webui/$id".toUri())
                                        .putExtra("id", id)
                                        .putExtra("name", name)

                                    val config = try {
                                        withContext(Dispatchers.IO) { id.asModuleConfig }
                                    } catch (e: CancellationException) {
                                        throw e
                                    } catch (e: Exception) {
                                        Log.e("ModuleScreen", "Failed to get config from id: $id", e)
                                        null
                                    }

                                    val globalEngine = prefs.getString("webui_engine", "default") ?: "default"
                                    val moduleEngine = config?.getWebuiEngine(context)
                                    val selectedEngine = when (globalEngine) {
                                        "wx" -> wxEngine
                                        "ksu" -> ksuEngine
                                        // Automatic mode requires an explicit WebUI X preference.
                                        "default" -> if (moduleEngine == "wx") wxEngine else ksuEngine
                                        else -> ksuEngine
                                    }
                                    webUILauncher.launch(selectedEngine)
                                } catch (e: CancellationException) {
                                    throw e
                                } catch (e: Exception) {
                                    Log.e("ModuleScreen", "Error launching WebUI: ${e.message}", e)
                                    scope.launch {
                                        snackBarHost.showSnackbar("Error launching WebUI: ${e.message}")
                                    }
                                }
                            }
                            return@ModuleList
                        }
                    },
                    onAddShortcut = ::onModuleAddShortcut,
                    context = context,
                    snackBarHost = snackBarHost
                )
            }
        }

    }

    // Persistent BottomSheet (never wrapped in `if (showBottomSheet)`)
    YukiBottomSheet(
        visible = showBottomSheet,
        title = stringResource(R.string.sort_options),
        trailingActionLabel = stringResource(R.string.close),
    ) {
        ModuleBottomSheetContent(
            viewModel = viewModel,
            prefs = prefs,
            scope = scope,
            mountState = mountState,
            mountFilter = mountFilter,
            onMountFilter = { mountFilter = it },
            checkingConflicts = checkingConflicts,
            onModuleCompat = {
                showBottomSheet.value = false
                showModuleCompat = true
            },
            onPreinit = {
                showBottomSheet.value = false
                showPreinit = true
            },
            onCheckConflicts = {
                if (!checkingConflicts) {
                    checkingConflicts = true
                    scope.launch {
                        try {
                            showBottomSheet.value = false
                            mountConflicts = KasumiManager.checkConflicts()
                        } catch (error: Exception) {
                            if (error is CancellationException) throw error
                            snackBarHost.showSnackbar(error.message ?: resources.getString(R.string.operation_failed))
                        } finally {
                            checkingConflicts = false
                        }
                    }
                }
            },
            onDismiss = { showBottomSheet.value = false },
        )
    }

    // Persistent Shortcut Dialog
    YukiDialog(
        visible = showShortcutDialog,
        title = stringResource(R.string.module_shortcut_title),
        onDismissRequest = { showShortcutDialog = false },
        confirmText = if (hasExistingShortcut) {
            stringResource(id = R.string.module_update)
        } else {
            stringResource(id = android.R.string.ok)
        },
        onConfirm = {
            val moduleId = shortcutModuleId
            val type = selectedShortcutType
            if (!moduleId.isNullOrBlank() && shortcutName.isNotBlank() && type != null) {
                when (type) {
                    ModuleLink.Type.Action -> {
                        Shortcut.createModuleActionShortcut(
                            context = context,
                            moduleId = moduleId,
                            name = shortcutName,
                            iconUri = shortcutIconUri,
                        )
                    }
                    ModuleLink.Type.WebUI -> {
                        Shortcut.createModuleWebUiShortcut(
                            context = context,
                            moduleId = moduleId,
                            name = shortcutName,
                            iconUri = shortcutIconUri,
                        )
                    }
                }
            }
            showShortcutDialog = false
        },
        dismissText = stringResource(id = android.R.string.cancel),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = CouiDialogDefaults.contentPadding),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .padding(vertical = 12.dp)
                    .size(96.dp)
                    .clip(RoundedCornerShape(24.dp)),
            ) {
                val preview = shortcutPreviewIcon.value
                if (preview != null) {
                    Image(
                        bitmap = preview,
                        modifier = Modifier.size(96.dp),
                        contentDescription = null,
                    )
                } else {
                    Box(modifier = Modifier.size(96.dp).background(Color.White))
                    Icon(
                        painter = painterResource(id = R.drawable.ic_launcher_foreground),
                        contentDescription = null,
                        modifier = Modifier.size(144.dp),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                YukiButton(
                    modifier = Modifier.weight(1f),
                    onClick = { pickShortcutIconLauncher.launch("image/*") },
                    style = YukiButtonStyle.Tonal,
                ) {
                    Text(stringResource(id = R.string.module_shortcut_icon_pick))
                }
                val motion = LocalYukiMotion.current
                AnimatedVisibility(
                    visible = shortcutIconUri != defaultShortcutIconUri,
                    enter = expandHorizontally(motion.spatial()) + fadeIn(motion.effects()),
                    exit = shrinkHorizontally(motion.effects()) + fadeOut(motion.effects()),
                ) {
                    IconButton(onClick = { shortcutIconUri = defaultShortcutIconUri }) {
                        CouiIcon(
                            imageVector = CouiIcons.Filled.Transfer,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            YukiTextField(
                value = shortcutName,
                onValueChange = { shortcutName = it },
                title = stringResource(id = R.string.module_shortcut_name_label),
                underlinedInCoui = true,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )

            YukiButton(
                onClick = {
                    val moduleId = shortcutModuleId ?: return@YukiButton
                    val type = selectedShortcutType ?: return@YukiButton
                    val uri = Shortcut.buildShortcutUri(context, moduleId, type)
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    val clip = ClipData.newPlainText("", uri.toString()).apply {
                        description.extras = PersistableBundle().apply {
                            putBoolean("android.content.extra.IS_SENSITIVE", true)
                        }
                    }
                    clipboard.setPrimaryClip(clip)
                    Toast.makeText(context, R.string.module_shortcut_scheme_copied, Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier.fillMaxWidth(),
                style = YukiButtonStyle.Secondary,
            ) {
                Text(stringResource(R.string.module_shortcut_copy_scheme))
            }

            if (hasExistingShortcut) {
                YukiButton(
                    onClick = {
                        val moduleId = shortcutModuleId
                        val type = selectedShortcutType
                        if (!moduleId.isNullOrBlank() && type != null) {
                            when (type) {
                                ModuleLink.Type.Action -> Shortcut.deleteModuleActionShortcut(context, moduleId)
                                ModuleLink.Type.WebUI -> Shortcut.deleteModuleWebUiShortcut(context, moduleId)
                            }
                        }
                        showShortcutDialog = false
                    },
                    modifier = Modifier.fillMaxWidth(),
                    style = YukiButtonStyle.Destructive,
                ) {
                    Text(stringResource(id = R.string.module_shortcut_delete))
                }
            }
        }
    }
}

@Composable
private fun ModuleBottomSheetContent(
    viewModel: ModuleViewModel,
    prefs: android.content.SharedPreferences,
    scope: kotlinx.coroutines.CoroutineScope,
    mountState: KasumiManager.MountState?,
    mountFilter: String,
    onMountFilter: (String) -> Unit,
    checkingConflicts: Boolean,
    onModuleCompat: () -> Unit,
    onPreinit: () -> Unit,
    onCheckConflicts: () -> Unit,
    onDismiss: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 24.dp),
    ) {
        YukiSection {
            YukiSwitchItem(
                title = stringResource(R.string.module_sort_action_first),
                checked = viewModel.sortActionFirst,
                position = YukiItemPosition.First,
                onCheckedChange = { checked ->
                    viewModel.sortActionFirst = checked
                    prefs.edit { putBoolean("module_sort_action_first", checked) }
                    scope.launch {
                        viewModel.fetchModuleList()
                        onDismiss()
                    }
                },
            )
            YukiSectionDivider()
            YukiSwitchItem(
                title = stringResource(R.string.module_sort_enabled_first),
                checked = viewModel.sortEnabledFirst,
                position = YukiItemPosition.Last,
                onCheckedChange = { checked ->
                    viewModel.sortEnabledFirst = checked
                    prefs.edit { putBoolean("module_sort_enabled_first", checked) }
                    scope.launch {
                        viewModel.fetchModuleList()
                        onDismiss()
                    }
                },
            )
        }
        Column(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            YukiButton(
                onClick = onModuleCompat,
                modifier = Modifier.fillMaxWidth(),
                style = YukiButtonStyle.Tonal,
            ) { Text(stringResource(R.string.module_compat_title)) }
            YukiButton(
                onClick = onPreinit,
                modifier = Modifier.fillMaxWidth(),
                style = YukiButtonStyle.Secondary,
            ) { Text(stringResource(R.string.module_preinit_title)) }
            ConfigChoice(
                stringResource(R.string.kasumi_mount_filter),
                mountFilter,
                listOf("all", "auto", "kasumi", "overlay", "magic", "none", "kasumi-active"),
                mountState != null,
            ) { value ->
                onMountFilter(value)
                onDismiss()
            }
            YukiButton(
                onClick = onCheckConflicts,
                enabled = mountState != null && !checkingConflicts,
                modifier = Modifier.fillMaxWidth(),
                style = YukiButtonStyle.Secondary,
            ) { Text(stringResource(R.string.kasumi_check_conflicts)) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ModuleList(
    navigator: DestinationsNavigator,
    viewModel: ModuleViewModel,
    listState: LazyListState,
    mountState: KasumiManager.MountState?,
    mountFilter: String,
    onMountFilter: (String) -> Unit,
    onMountConfig: (String, String) -> Unit,
    onRefreshMounts: () -> Unit,
    modifier: Modifier = Modifier,
    innerPadding: PaddingValues = PaddingValues(0.dp),
    onInstallModule: (Uri) -> Unit,
    onUpdateModule: (Uri) -> Unit,
    onClickModule: (id: String, name: String, hasWebUi: Boolean) -> Unit,
    onAddShortcut: (ModuleViewModel.ModuleInfo, ModuleLink.Type) -> Unit,
    context: Context,
    snackBarHost: SnackbarController,
) {
    val failedEnable = stringResource(R.string.module_failed_to_enable)
    val failedDisable = stringResource(R.string.module_failed_to_disable)
    val failedUninstall = stringResource(R.string.module_uninstall_failed)
    val successUninstall = stringResource(R.string.module_uninstall_success)
    val softReboot = isSoftRebootPreferred(context)
    val reboot = stringResource(if (softReboot) R.string.reboot_soft else R.string.reboot)
    val rebootToApply = stringResource(R.string.reboot_to_apply)
    val moduleStr = stringResource(R.string.module)
    val uninstall = stringResource(R.string.uninstall)
    val cancel = stringResource(android.R.string.cancel)
    val moduleUninstallConfirm = stringResource(R.string.module_uninstall_confirm)
    val metaModuleUninstallConfirm = stringResource(R.string.metamodule_uninstall_confirm)
    val updateText = stringResource(R.string.module_update)
    val changelogText = stringResource(R.string.module_changelog)
    val downloadingText = stringResource(R.string.module_downloading)
    val startDownloadingText = stringResource(R.string.module_start_downloading)
    val fetchChangeLogFailed = stringResource(R.string.module_changelog_failed)
    val downloadErrorText = stringResource(R.string.module_download_error)

    val loadingDialog = rememberLoadingDialog()
    val confirmDialog = rememberConfirmDialog()
    val personalization = LocalYukiPersonalization.current
    val moduleDescriptionMaxLines = personalization.moduleDescriptionMaxLines
    val isHideTagRow = personalization.isHideTagRow
    val showMoreModuleInfo = personalization.showMoreModuleInfo
    val showModuleSize = personalization.showModuleSize
    val showModuleId = personalization.showModuleId
    val showModuleAuthorAndVersion = personalization.showModuleAuthorAndVersion
    val showModuleRuntimeAndMountTags = personalization.showModuleRuntimeAndMountTags
    val layoutDensity = personalization.layoutDensity
    val clipboardManager = remember(context) { context.getSystemService(CLIPBOARD_SERVICE) as ClipboardManager }
    val listScope = rememberCoroutineScope()
    var activeDownload by remember { mutableStateOf<ModuleDownloadUiState?>(null) }
    var downloadHandle by remember { mutableStateOf<DownloadHandle?>(null) }

    suspend fun onModuleUpdate(
        module: ModuleViewModel.ModuleInfo,
        update: ModuleUpdateInfo,
        fileName: String
    ) {
        val verification = update.verification
        if (verification is UpdateVerification.Rejected) {
            Toast.makeText(context, "$downloadErrorText: ${verification.reason}", Toast.LENGTH_LONG).show()
            return
        }
        val client = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .build()

        val changelogResult = when {
            verification is UpdateVerification.Registry -> {
                Result.success(
                    HtmlCompat.fromHtml(verification.release.changelogHtml.orEmpty(), HtmlCompat.FROM_HTML_MODE_LEGACY)
                        .toString().ifBlank { "${module.name} ${update.version}" }
                )
            }
            update.changelog.isBlank() -> {
                Result.success("${module.name} ${update.version}")
            }
            else -> loadingDialog.withLoading {
                withContext(Dispatchers.IO) {
                    runCatching {
                        val request = okhttp3.Request.Builder()
                            .url(update.changelog)
                            .header("User-Agent", "YukiSU/${BuildConfig.VERSION_NAME}")
                            .build()
                        client.newCall(request).execute().use { response ->
                            if (!response.isSuccessful) {
                                error("HTTP ${response.code}")
                            }
                            response.body.string()
                        }
                    }
                }
            }
        }

        val showToast: suspend (String) -> Unit = { msg ->
            withContext(Dispatchers.Main) {
                Toast.makeText(
                    context,
                    msg,
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

        val changelog = changelogResult.getOrElse {
            showToast(fetchChangeLogFailed.format(it.message))
            return
        }.ifBlank {
            showToast(fetchChangeLogFailed.format(module.name))
            return
        }

        val confirmResult = confirmDialog.awaitConfirm(
            changelogText,
            content = changelog,
            markdown = verification !is UpdateVerification.Registry && update.changelog.isNotBlank(),
            confirm = updateText,
        )

        if (confirmResult != ConfirmResult.Confirmed) {
            return
        }

        val downloading = downloadingText.format(module.name)
        activeDownload = ModuleDownloadUiState(module.name, fileName)
        downloadHandle = download(
            context,
            update.zipUrl,
            fileName,
            downloading,
            expected = (verification as? UpdateVerification.Registry)?.expected,
            onDownloaded = { uri ->
                activeDownload = null
                downloadHandle = null
                onUpdateModule(uri)
            },
            onProgress = { progress ->
                activeDownload = activeDownload?.copy(progress = progress)
            },
            onError = { errorMsg ->
                activeDownload = null
                downloadHandle = null
                Toast.makeText(context, "$downloadErrorText: $errorMsg", Toast.LENGTH_LONG).show()
            },
        )
    }

    suspend fun onModuleUninstallClicked(module: ModuleViewModel.ModuleInfo) {
        val isUninstall = !module.remove
        if (isUninstall) {
            val formatter = if (module.metamodule) metaModuleUninstallConfirm else moduleUninstallConfirm
            val confirmResult = confirmDialog.awaitConfirm(
                moduleStr,
                content = formatter.format(module.name),
                confirm = uninstall,
                dismiss = cancel
            )
            if (confirmResult != ConfirmResult.Confirmed) {
                return
            }
        }

        val success = loadingDialog.withLoading {
            withContext(Dispatchers.IO) {
                if (isUninstall) {
                    uninstallModule(module.dirId)
                } else {
                    undoUninstallModule(module.dirId)
                }
            }
        }

        if (success) {
            viewModel.markNeedRefresh()
            viewModel.fetchModuleList()
        }
        if (!isUninstall) return
        val message = if (success) {
            successUninstall.format(module.name)
        } else {
            failedUninstall.format(module.name)
        }
        val actionLabel = if (success) {
            reboot
        } else {
            null
        }
        snackBarHost.showSnackbar(
            message = message,
            actionLabel = actionLabel,
            duration = SnackbarDuration.Long,
            onAction = { reboot(if (softReboot) "soft_reboot" else "") },
        )
    }

    val tabBottomPadding = LocalTabBottomPadding.current
    val listContentPadding = innerPadding.plus(
        start = 16.dp,
        top = 12.dp,
        end = 16.dp,
        bottom = tabBottomPadding + 104.dp,
    )
    val allAppsLabel = stringResource(R.string.category_all_apps)
    val kasumiLabel = stringResource(R.string.kasumi_mount_mode_kasumi)
    val overlayLabel = stringResource(R.string.kasumi_mount_mode_overlay)
    val magicLabel = stringResource(R.string.kasumi_strategy_magic_mount)
    val filterOptions = remember(allAppsLabel, kasumiLabel, overlayLabel, magicLabel) {
        listOf(
            YukiChipTabOption("all", allAppsLabel),
            YukiChipTabOption("kasumi-active", kasumiLabel),
            YukiChipTabOption("overlay", overlayLabel),
            YukiChipTabOption("magic", magicLabel),
        )
    }

    YukiPullToRefreshBox(
        modifier = Modifier.fillMaxSize(),
        indicatorPadding = innerPadding,
        onRefresh = {
            viewModel.fetchModuleList(forceUpdateCheck = true)
            onRefreshMounts()
        },
        isRefreshing = viewModel.isRefreshing,
    ) {
        val overscroll = rememberYukiLazyOverscroll()
        val visibleModules = remember(viewModel.moduleList, mountFilter, mountState) {
            viewModel.moduleList.filter { module ->
                when (mountFilter) {
                    "all" -> true
                    "kasumi-active" -> mountState?.activeKasumiIds?.contains(module.dirId) == true
                    else -> mountState?.modules?.get(module.dirId)?.mode == mountFilter
                }
            }
        }
        LazyColumn(
            state = listState,
            overscrollEffect = overscroll,
            modifier = modifier
                .fillMaxSize()
                .consumeWindowInsets(innerPadding),
            verticalArrangement = Arrangement.spacedBy(layoutDensity.moduleItemSpacing),
            contentPadding = listContentPadding,
        ) {
            if (mountState != null) {
                item(key = "mount_filter_chips", contentType = "mount_filter_chips") {
                    YukiChipTabRow(
                        items = filterOptions,
                        selectedKey = if (filterOptions.any { it.key == mountFilter }) mountFilter else "all",
                        onSelect = onMountFilter,
                    )
                }
            }
            when {
                visibleModules.isEmpty() -> {
                    item {
                        Box(
                            modifier = Modifier.fillParentMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                            ) {
                                CouiIcon(
                                    imageVector = CouiIcons.Filled.Grid,
                                    contentDescription = null,
                                    tint = CouiTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                                    modifier = Modifier.size(64.dp),
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                Text(
                                    text = stringResource(R.string.module_empty),
                                    textAlign = TextAlign.Center,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = CouiTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }

                else -> {
                    items(
                        items = visibleModules,
                        key = { it.dirId },
                        contentType = { "module" },
                    ) { module ->
                        val updatedModule = viewModel.updateInfo[module.dirId] ?: ModuleUpdateInfo()

                        ModuleItem(
                            navigator = navigator,
                            module = module,
                            updateUrl = updatedModule.zipUrl,
                            sizeStr = viewModel.getModuleSize(module.dirId),
                            onMarkNeedRefresh = viewModel::markNeedRefresh,
                            mountInfo = mountState?.modules?.get(module.dirId),
                            mountConfigEnabled = mountState?.externalOwner?.isEmpty() == true && mountState.builtinEnabled,
                            moduleDescriptionMaxLines = moduleDescriptionMaxLines,
                            isHideTagRow = isHideTagRow,
                            showMoreModuleInfo = showMoreModuleInfo,
                            showModuleSize = showModuleSize,
                            showModuleId = showModuleId,
                            showModuleAuthorAndVersion = showModuleAuthorAndVersion,
                            showModuleRuntimeAndMountTags = showModuleRuntimeAndMountTags,
                            clipboardManager = clipboardManager,
                            onMountConfig = { onMountConfig(module.dirId, module.name) },
                            onUninstallClicked = {
                                listScope.launch { onModuleUninstallClicked(module) }
                            },
                            onCheckChanged = { newChecked ->
                                val success = withContext(Dispatchers.IO) {
                                    toggleModule(module.dirId, newChecked)
                                }
                                if (success) {
                                    viewModel.fetchModuleList()
                                    snackBarHost.showSnackbar(
                                        message = rebootToApply,
                                        actionLabel = reboot,
                                        duration = SnackbarDuration.Long,
                                        onAction = { reboot(if (softReboot) "soft_reboot" else "") },
                                    )
                                } else {
                                    val message = if (newChecked) failedEnable else failedDisable
                                    snackBarHost.showSnackbar(message.format(module.name))
                                }
                                success
                            },
                            onUpdate = {
                                listScope.launch {
                                    onModuleUpdate(
                                        module,
                                        updatedModule,
                                        "${module.name}-${updatedModule.version}.zip"
                                    )
                                }
                            },
                            onClick = { clickedModule: ModuleViewModel.ModuleInfo ->
                                onClickModule(clickedModule.dirId, clickedModule.name, clickedModule.hasWebUi)
                            },
                            onAddShortcut = { type ->
                                onAddShortcut(module, type)
                            }
                        )
                    }
                }
            }
        }
        }

        activeDownload?.let { state ->
            DownloadProgressDialog(
                title = downloadingText.format(state.moduleName),
                message = startDownloadingText.format(state.fileName),
                progress = state.progress,
                onCancel = {
                    downloadHandle?.cancel()
                    downloadHandle = null
                    activeDownload = null
                },
            )
        }
    }

@Composable
fun ModuleItem(
    navigator: DestinationsNavigator,
    module: ModuleViewModel.ModuleInfo,
    updateUrl: String,
    sizeStr: String? = null,
    onMarkNeedRefresh: (() -> Unit)? = null,
    mountInfo: KasumiManager.ModuleInfo? = null,
    mountConfigEnabled: Boolean = false,
    moduleDescriptionMaxLines: Int = 4,
    isHideTagRow: Boolean = false,
    showMoreModuleInfo: Boolean = false,
    showModuleSize: Boolean = true,
    showModuleId: Boolean = true,
    showModuleAuthorAndVersion: Boolean = true,
    showModuleRuntimeAndMountTags: Boolean = true,
    clipboardManager: ClipboardManager? = null,
    onMountConfig: () -> Unit = {},
    onUninstallClicked: (ModuleViewModel.ModuleInfo) -> Unit,
    onCheckChanged: suspend (Boolean) -> Boolean,
    onUpdate: (ModuleViewModel.ModuleInfo) -> Unit,
    onClick: (ModuleViewModel.ModuleInfo) -> Unit,
    onAddShortcut: (ModuleLink.Type) -> Unit = {}
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val resolvedClipboard = clipboardManager ?: remember(context) {
        context.getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
    }
    val hapticFeedback = LocalHapticFeedback.current

    YukiCard(
        variant = YukiCardVariant.Elevated,
    ) {
        val textDecoration = if (!module.remove) null else TextDecoration.LineThrough
        val fallbackViewModel = if (sizeStr == null || onMarkNeedRefresh == null) rememberModuleViewModel() else null

        var localEnabled by remember(module.enabled) { mutableStateOf(module.enabled) }
        val scope = rememberCoroutineScope()

        val conflictDisabled = module.zygiskConflict

        val resolvedSizeStr = sizeStr ?: fallbackViewModel?.getModuleSize(module.dirId).orEmpty()

        val couiColors = CouiTheme.colorScheme
        val extendedColors = LocalYukiExtendedColors.current
        val dark = CouiTheme.isDark
        val layoutDensity = LocalYukiPersonalization.current.layoutDensity

        Column(
            modifier = Modifier.padding(
                horizontal = layoutDensity.cardHorizontalPadding,
                vertical = layoutDensity.cardVerticalPadding,
            ),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val moduleVersion = stringResource(id = R.string.module_version)
                val moduleAuthor = stringResource(id = R.string.module_author)

                Column(
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        text = module.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = couiColors.onSurface,
                        textDecoration = textDecoration,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (showModuleAuthorAndVersion) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "$moduleVersion: ${module.version}",
                            style = MaterialTheme.typography.bodySmall,
                            color = couiColors.onSurfaceVariant,
                            textDecoration = textDecoration,
                        )
                        Text(
                            text = "$moduleAuthor: ${module.author}",
                            style = MaterialTheme.typography.bodySmall,
                            color = couiColors.onSurfaceVariant,
                            textDecoration = textDecoration,
                        )
                    }

                    // 显示更多模块信息时添加updateJson
                    if (showMoreModuleInfo && module.updateJson.isNotEmpty()) {
                        val updateJsonLabel = stringResource(R.string.module_update_json)
                        Text(
                            text = "$updateJsonLabel: ${module.updateJson}",
                            style = MaterialTheme.typography.bodySmall,
                            textDecoration = textDecoration,
                            color = couiColors.accentOnSurface,
                            maxLines = 5,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .fillMaxWidth()
                                .combinedClickable(
                                    onClick = { },
                                    onLongClick = {
                                        val clipData = ClipData.newPlainText(
                                            "Update JSON URL",
                                            module.updateJson,
                                        )
                                        resolvedClipboard.setPrimaryClip(clipData)
                                        hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)

                                        Toast.makeText(
                                            context,
                                            resources.getString(R.string.module_update_json_copied),
                                            Toast.LENGTH_SHORT,
                                        ).show()
                                    },
                                ),
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                YukiSwitch(
                    enabled = !module.update && !conflictDisabled,
                    checked = localEnabled,
                    onCheckedChange = { newChecked ->
                        localEnabled = newChecked
                        scope.launch {
                            val success = onCheckChanged(newChecked)
                            if (!success) {
                                localEnabled = !newChecked
                            }
                        }
                    },
                )
            }

            if (module.description.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = module.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = couiColors.onSurfaceVariant,
                    overflow = TextOverflow.Ellipsis,
                    maxLines = moduleDescriptionMaxLines,
                    textDecoration = textDecoration,
                )
            }

            if (conflictDisabled) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(
                        if (module.dirId == "yukizygisk") {
                            R.string.module_disabled_standalone_yukizygisk
                        } else {
                            R.string.module_disabled_by_yukizygisk
                        },
                    ),
                    color = extendedColors.danger,
                    style = MaterialTheme.typography.bodySmall,
                )
            }

            val preinitWarning = when (module.preinit) {
                "no_space" -> R.string.module_preinit_no_space
                "error" -> R.string.module_preinit_error
                "bootloop" -> R.string.module_preinit_bootloop
                "unsupported" -> R.string.module_preinit_unsupported
                else -> null
            }
            preinitWarning?.let { message ->
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(message),
                    style = MaterialTheme.typography.labelSmall,
                    color = extendedColors.danger,
                )
            }

            val hasRuntimeTag = showModuleRuntimeAndMountTags && module.runtimeKinds.isNotEmpty()
            val hasMountTag = showModuleRuntimeAndMountTags && mountInfo != null && mountConfigEnabled && !module.metamodule
            val hasSizeTag = showModuleSize && resolvedSizeStr.isNotEmpty()
            val hasAnyTag = module.metamodule || showModuleId || hasSizeTag || hasRuntimeTag || hasMountTag
            if (!isHideTagRow && hasAnyTag) {
                Spacer(modifier = Modifier.height(10.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    itemVerticalAlignment = Alignment.CenterVertically,
                ) {
                    if (module.metamodule) {
                        YukiBadge(
                            text = "META",
                            containerColor = couiColors.controlAccent,
                            contentColor = Color.White,
                        )
                    }
                    if (showModuleId) {
                        YukiBadge(text = module.dirId)
                    }
                    if (hasSizeTag) {
                        YukiBadge(
                            text = resolvedSizeStr,
                            containerColor = couiColors.onSurfaceVariant.copy(alpha = if (dark) 0.18f else 0.10f),
                            contentColor = couiColors.onSurfaceVariant,
                        )
                    }
                    if (hasRuntimeTag) {
                        val runtimeKinds = ModuleRuntimeKind.entries.filter { it in module.runtimeKinds }
                        val runtimeLabel = runtimeKinds.map { kind ->
                            stringResource(
                                when (kind) {
                                    ModuleRuntimeKind.Native -> R.string.module_zn_module
                                    ModuleRuntimeKind.Zygisk -> R.string.module_zygisk_module
                                },
                            )
                        }.joinToString(" + ")
                        YukiBadge(
                            text = runtimeKinds.joinToString(" + ") { it.badgeLabel },
                            modifier = Modifier.clearAndSetSemantics { contentDescription = runtimeLabel },
                            containerColor = extendedColors.successContainer,
                            contentColor = extendedColors.onSuccessContainer,
                        )
                    }
                    if (hasMountTag) {
                        val strategy = if (mountInfo.mode == "none") "none" else mountInfo.strategy
                        val strategyLabel = stringResource(
                            when (strategy) {
                                "kasumi" -> R.string.kasumi_mount_mode_kasumi
                                "overlay" -> R.string.kasumi_mount_mode_overlay
                                "magic" -> R.string.kasumi_strategy_magic_mount
                                else -> R.string.kasumi_strategy_not_mounted
                            },
                        )
                        YukiBadge(
                            text = strategyLabel,
                            containerColor = KASUMI_MODE_COLORS[strategy] ?: couiColors.controlAccent,
                            contentColor = Color.White,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            YukiSectionDivider(startIndent = 0.dp, endIndent = 0.dp)
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (mountInfo != null && mountConfigEnabled && !module.metamodule) {
                    ModuleActionButton(
                        enabled = !module.remove && (localEnabled || (module.update && !conflictDisabled)),
                        onClick = onMountConfig,
                        imageVector = CouiIcons.Filled.CloudData,
                        contentDescription = stringResource(R.string.kasumi_mount_config),
                    )
                }
                if (module.hasActionScript) {
                    ModuleActionButton(
                        enabled = !module.remove && !module.update && localEnabled,
                        onClick = {
                            navigator.navigate(ExecuteModuleActionScreenDestination(module.dirId))
                            (onMarkNeedRefresh ?: fallbackViewModel?.let { it::markNeedRefresh })?.invoke()
                        },
                        onLongClick = if (module.remove) null else ({ onAddShortcut(ModuleLink.Type.Action) }),
                        imageVector = Icons.Outlined.PlayArrow,
                        contentDescription = "Action",
                    )
                }

                if (module.hasWebUi) {
                    ModuleActionButton(
                        enabled = !module.remove && !module.update && localEnabled,
                        onClick = { onClick(module) },
                        onLongClick = if (module.remove) null else ({ onAddShortcut(ModuleLink.Type.WebUI) }),
                        imageVector = CouiIcons.Filled.BookOpen,
                        contentDescription = "WebUI",
                    )
                }

                Spacer(modifier = Modifier.weight(1f, true))

                if (updateUrl.isNotEmpty()) {
                    ModuleActionButton(
                        enabled = !module.remove,
                        onClick = { onUpdate(module) },
                        imageVector = YukiCouiIcons.Update,
                        contentDescription = null,
                        prominent = true,
                    )
                }

                ModuleActionButton(
                    onClick = { onUninstallClicked(module) },
                    imageVector = if (!module.remove) CouiIcons.Filled.Delete else CouiIcons.Filled.Transfer,
                    contentDescription = null,
                )
            }
        }
    }
}

@Composable
private fun ModuleActionButton(
    imageVector: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    prominent: Boolean = false,
    interactionSource: MutableInteractionSource? = null
) {
    val hapticFeedback = LocalHapticFeedback.current
    val longClickLabel = stringResource(R.string.module_shortcut_add)
    val dark = CouiTheme.isDark
    val colors = CouiTheme.colorSchemeFor(dark)
    val src = interactionSource ?: remember { MutableInteractionSource() }
    val bg = when {
        prominent -> colors.controlAccent
        dark -> Color(0x26FFFFFF)
        else -> Color(0x12000000)
    }
    val fg = when {
        prominent -> Color.White
        else -> colors.onSurface
    }
    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 44.dp, minHeight = 44.dp)
            .combinedClickable(
                interactionSource = src,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClickLabel = contentDescription,
                onLongClickLabel = if (onLongClick != null) longClickLabel else null,
                onClick = onClick,
                onLongClick = onLongClick?.let { callback ->
                    {
                        hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                        callback()
                    }
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(if (enabled) bg else bg.copy(alpha = 0.4f))
                .couiButtonFeedback(dark, src, enabled),
            contentAlignment = Alignment.Center,
        ) {
            YukiIcon(
                modifier = Modifier.size(19.dp),
                imageVector = imageVector,
                contentDescription = contentDescription,
                tint = if (enabled) fg else fg.copy(alpha = 0.38f),
            )
        }
    }
}

@Preview
@Composable
fun ModuleItemPreview() {
    val module = ModuleViewModel.ModuleInfo(
        id = "id",
        name = "name",
        version = "version",
        versionCode = 1,
        author = "author",
        description = "I am a test module and i do nothing but show a very long description",
        enabled = true,
        update = true,
        remove = false,
        updateJson = "",
        hasWebUi = true,
        hasActionScript = true,
        metamodule = true,
        dirId = "dirId",
    )
    ModuleItem(
        navigator = EmptyDestinationsNavigator,
        module = module,
        updateUrl = "",
        onUninstallClicked = {},
        onCheckChanged = { true },
        onUpdate = {},
        onClick = {}
    )
}
