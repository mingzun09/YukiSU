package org.rouyashiki.yukisu.ui.screen

import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.itos.coui.dialog.CouiDialogDefaults
import com.itos.coui.icon.Icon as CouiIcon
import com.itos.coui.icons.CouiIcons
import com.itos.coui.theme.CouiTheme
import org.rouyashiki.yukisu.R
import org.rouyashiki.yukisu.data.repository.PluginRepositorySource
import org.rouyashiki.yukisu.data.repository.RepositoryPlugin
import org.rouyashiki.yukisu.ui.component.DownloadProgressDialog
import org.rouyashiki.yukisu.ui.component.YukiSwitch
import org.rouyashiki.yukisu.ui.kit.YukiBadge
import org.rouyashiki.yukisu.ui.kit.YukiButton
import org.rouyashiki.yukisu.ui.kit.YukiButtonStyle
import org.rouyashiki.yukisu.ui.kit.YukiCard
import org.rouyashiki.yukisu.ui.kit.YukiCardVariant
import org.rouyashiki.yukisu.ui.kit.YukiChipTabOption
import org.rouyashiki.yukisu.ui.kit.YukiChipTabRow
import org.rouyashiki.yukisu.ui.kit.YukiCompactTopAppBar
import org.rouyashiki.yukisu.ui.kit.YukiDialog
import org.rouyashiki.yukisu.ui.kit.YukiFab
import org.rouyashiki.yukisu.ui.kit.YukiIndeterminateProgress
import org.rouyashiki.yukisu.ui.kit.YukiLoadingIndicator
import org.rouyashiki.yukisu.ui.kit.YukiPageScaffold
import org.rouyashiki.yukisu.ui.kit.YukiSearchTopAppBar
import org.rouyashiki.yukisu.ui.kit.YukiTextField
import org.rouyashiki.yukisu.ui.kit.YukiTopBarBackButton
import org.rouyashiki.yukisu.ui.kit.YukiTopBarIconButton
import org.rouyashiki.yukisu.ui.kit.rememberYukiAppBarScrollBehavior
import org.rouyashiki.yukisu.ui.theme.LocalYukiExtendedColors
import org.rouyashiki.yukisu.ui.util.rememberSnackbarController
import org.rouyashiki.yukisu.ui.util.DownloadHandle
import org.rouyashiki.yukisu.ui.util.DownloadProgress
import org.rouyashiki.yukisu.ui.util.MAX_PLUGIN_PACKAGE_BYTES
import org.rouyashiki.yukisu.ui.util.copyPluginPackageTo
import org.rouyashiki.yukisu.ui.util.download
import org.rouyashiki.yukisu.ui.util.safeDownloadFileName
import org.rouyashiki.yukisu.ui.viewmodel.PluginInfo
import org.rouyashiki.yukisu.ui.viewmodel.PluginRepositoryViewModel
import org.rouyashiki.yukisu.ui.viewmodel.PluginViewModel
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.generated.destinations.PluginRepositorySourcesScreenDestination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.DateFormat
import java.util.Date

@OptIn(ExperimentalMaterial3Api::class)
@Destination<RootGraph>
@Composable
fun PluginRepositoryScreen(navigator: DestinationsNavigator) {
    val viewModel = viewModel<PluginRepositoryViewModel>()
    val pluginViewModel = viewModel<PluginViewModel>()
    val sources by viewModel.sources.collectAsState()
    val catalog by viewModel.catalog.collectAsState()
    val context = LocalContext.current
    val resources = LocalResources.current
    val locale = LocalConfiguration.current.locales[0]
    val scope = rememberCoroutineScope()
    val snackbarHost = rememberSnackbarController()
    val scrollBehavior = rememberYukiAppBarScrollBehavior()

    var installTarget by remember { mutableStateOf<RepositoryPlugin?>(null) }
    var downloadingPlugin by remember { mutableStateOf<RepositoryPlugin?>(null) }
    var downloadProgress by remember { mutableStateOf(DownloadProgress()) }
    var downloadHandle by remember { mutableStateOf<DownloadHandle?>(null) }
    var installingId by remember { mutableStateOf<String?>(null) }

    val installed = remember(pluginViewModel.plugins) {
        pluginViewModel.plugins.associateBy(PluginInfo::id)
    }
    val plugins = remember(catalog, viewModel.search, viewModel.selectedSourceId) {
        viewModel.visiblePlugins(catalog)
    }

    fun postSnackbar(message: String) {
        scope.launch { snackbarHost.showSnackbar(message) }
    }

    fun installDownloaded(plugin: RepositoryPlugin, uri: Uri) {
        downloadingPlugin = null
        downloadHandle = null
        installingId = plugin.stableId
        scope.launch {
            var cacheFile: File? = null
            try {
                val result = withContext(NonCancellable) {
                    cacheFile = withContext(Dispatchers.IO) {
                        File.createTempFile("plugin_repository_", ".zip", context.cacheDir).also { file ->
                            context.contentResolver.openInputStream(uri)?.use { input ->
                                file.outputStream().use { output -> input.copyPluginPackageTo(output) }
                            } ?: error("Unable to open downloaded plugin")
                        }
                    }
                    pluginViewModel.installPlugin(checkNotNull(cacheFile).absolutePath)
                }
                val message = if (result.isSuccess) {
                    resources.getString(R.string.plugin_install_success)
                } else {
                    result.output.takeIf(String::isNotBlank)?.let { reason ->
                        resources.getString(R.string.plugin_install_failed_reason, reason)
                    } ?: resources.getString(R.string.plugin_install_failed)
                }
                postSnackbar(message)
            } catch (error: Exception) {
                postSnackbar(
                    resources.getString(
                        R.string.plugin_repository_download_failed_reason,
                        error.message ?: error.javaClass.simpleName,
                    )
                )
            } finally {
                cacheFile?.delete()
                installingId = null
            }
        }
    }

    fun startDownload(plugin: RepositoryPlugin) {
        val fileName = safeDownloadFileName(
            "${plugin.pluginId ?: plugin.name}-${plugin.version.ifBlank { "latest" }}.zip"
        )
        downloadingPlugin = plugin
        downloadProgress = DownloadProgress()
        downloadHandle = download(
            context = context,
            url = plugin.downloadUrl,
            fileName = fileName,
            description = plugin.name,
            maxBytes = MAX_PLUGIN_PACKAGE_BYTES,
            requireSecureTransport = true,
            onDownloaded = { uri -> installDownloaded(plugin, uri) },
            onProgress = { progress -> downloadProgress = progress },
            onError = { error ->
                downloadingPlugin = null
                downloadHandle = null
                postSnackbar(
                    resources.getString(R.string.plugin_repository_download_failed_reason, error)
                )
            },
        )
    }

    LaunchedEffect(Unit) {
        pluginViewModel.fetchPlugins()
        if (catalog.isEmpty()) viewModel.refreshAll()
    }

    YukiPageScaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            YukiSearchTopAppBar(
                title = stringResource(R.string.plugin_repositories),
                searchText = viewModel.search,
                onSearchTextChange = { viewModel.search = it },
                onClearClick = { viewModel.search = "" },
                onBackClick = navigator::popBackStack,
                actions = {
                    YukiTopBarIconButton(
                        onClick = viewModel::refreshAll,
                        icon = CouiIcons.Filled.Transfer,
                        contentDescription = stringResource(R.string.refresh),
                    )
                    YukiTopBarIconButton(
                        onClick = { navigator.navigate(PluginRepositorySourcesScreenDestination) },
                        icon = CouiIcons.Filled.CloudData,
                        contentDescription = stringResource(R.string.repository_sources),
                    )
                },
                scrollBehavior = scrollBehavior,
            )
        },
        snackbarHost = { SnackbarHost(snackbarHost.hostState) },
        contentWindowInsets = WindowInsets.safeDrawing.only(
            WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom,
        ),
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .nestedScroll(scrollBehavior.nestedScrollConnection),
        ) {
            if (viewModel.isRefreshing) {
                YukiIndeterminateProgress(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                )
            }
            PluginRepositorySourceFilter(
                sources = sources.filter(PluginRepositorySource::enabled),
                selectedSourceId = viewModel.selectedSourceId,
                onSelect = { viewModel.selectedSourceId = it },
            )
            when {
                plugins.isEmpty() && viewModel.isRefreshing -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        YukiLoadingIndicator()
                    }
                }

                plugins.isEmpty() -> {
                    PluginRepositoryEmptyState(
                        sources = sources,
                        onManageSources = {
                            navigator.navigate(PluginRepositorySourcesScreenDestination)
                        },
                    )
                }

                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(plugins, key = { "${it.sourceId}:${it.stableId}" }) { plugin ->
                        PluginRepositoryItem(
                            plugin = plugin,
                            source = sources.firstOrNull { it.id == plugin.sourceId },
                            installed = plugin.pluginId?.let(installed::get),
                            locale = locale,
                            installing = installingId == plugin.stableId,
                            onInstall = { installTarget = plugin },
                        )
                    }
                }
            }
        }
    }

    var lastInstallTarget by remember { mutableStateOf<RepositoryPlugin?>(null) }
    installTarget?.let { lastInstallTarget = it }
    lastInstallTarget?.let { plugin ->
        YukiDialog(
            visible = installTarget != null,
            title = stringResource(R.string.plugin_repository_install_title),
            onDismissRequest = { installTarget = null },
            confirmText = stringResource(R.string.install),
            onConfirm = {
                installTarget = null
                startDownload(plugin)
            },
            dismissText = stringResource(android.R.string.cancel),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = CouiDialogDefaults.contentPadding),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(stringResource(R.string.plugin_repository_install_confirm, plugin.name, plugin.version))
                Text(
                    stringResource(R.string.plugin_repository_unverified_warning),
                    color = LocalYukiExtendedColors.current.danger,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }

    downloadingPlugin?.let { plugin ->
        DownloadProgressDialog(
            title = stringResource(R.string.plugin_repository_downloading, plugin.name),
            message = stringResource(R.string.plugin_repository_download_message, plugin.version),
            progress = downloadProgress,
            onCancel = {
                downloadHandle?.cancel()
                downloadHandle = null
                downloadingPlugin = null
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Destination<RootGraph>
@Composable
fun PluginRepositorySourcesScreen(navigator: DestinationsNavigator) {
    val viewModel = viewModel<PluginRepositoryViewModel>()
    val sources by viewModel.sources.collectAsState()
    val context = LocalContext.current
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    val snackbarHost = rememberSnackbarController()
    var showAddDialog by remember { mutableStateOf(false) }
    var deleteSource by remember { mutableStateOf<PluginRepositorySource?>(null) }

    YukiPageScaffold(
        topBar = {
            YukiCompactTopAppBar(
                title = { Text(stringResource(R.string.repository_sources)) },
                navigationIcon = { YukiTopBarBackButton(onBack = navigator::popBackStack) },
                actions = {
                    YukiTopBarIconButton(
                        onClick = viewModel::refreshAll,
                        icon = CouiIcons.Filled.Transfer,
                        contentDescription = stringResource(R.string.refresh),
                    )
                },
                windowInsets = WindowInsets.safeDrawing.only(
                    WindowInsetsSides.Top + WindowInsetsSides.Horizontal,
                ),
            )
        },
        floatingActionButton = {
            YukiFab(onClick = { showAddDialog = true }) {
                CouiIcon(
                    imageVector = CouiIcons.Filled.Add,
                    contentDescription = stringResource(R.string.repository_add_source),
                    modifier = Modifier.size(24.dp),
                    tint = Color.White,
                )
            }
        },
        snackbarHost = { SnackbarHost(snackbarHost.hostState) },
        contentWindowInsets = WindowInsets.safeDrawing.only(
            WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom,
        ),
    ) { innerPadding ->
        Column(Modifier.fillMaxSize().padding(innerPadding)) {
            if (viewModel.isRefreshing) {
                YukiIndeterminateProgress(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                )
            }
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(sources, key = PluginRepositorySource::id) { source ->
                    val index = sources.indexOf(source)
                    PluginRepositorySourceItem(
                        source = source,
                        pluginCount = viewModel.pluginCount(source.id),
                        canMoveUp = index > 0,
                        canMoveDown = index < sources.lastIndex,
                        onToggle = { viewModel.setSourceEnabled(source.id, it) },
                        onMoveUp = { viewModel.moveSource(source.id, -1) },
                        onMoveDown = { viewModel.moveSource(source.id, 1) },
                        onRefresh = { viewModel.refreshSource(source.id) },
                        onDelete = { deleteSource = source },
                    )
                }
            }
        }
    }

    if (showAddDialog) {
        AddPluginRepositorySourceDialog(
            isAdding = viewModel.isAddingSource,
            onDismiss = { if (!viewModel.isAddingSource) showAddDialog = false },
            onAdd = { name, url ->
                viewModel.addSource(name, url) { result ->
                    result.onSuccess {
                        showAddDialog = false
                        scope.launch {
                            snackbarHost.showSnackbar(resources.getString(R.string.repository_source_added))
                        }
                    }.onFailure { error ->
                        scope.launch {
                            snackbarHost.showSnackbar(
                                error.message ?: resources.getString(R.string.repository_source_add_failed)
                            )
                        }
                    }
                }
            },
        )
    }

    var lastDeleteSource by remember { mutableStateOf<PluginRepositorySource?>(null) }
    deleteSource?.let { lastDeleteSource = it }
    lastDeleteSource?.let { source ->
        YukiDialog(
            visible = deleteSource != null,
            title = stringResource(R.string.repository_remove_source),
            message = stringResource(R.string.repository_remove_source_confirm, source.name),
            confirmText = stringResource(R.string.delete),
            destructive = true,
            onConfirm = {
                viewModel.removeSource(source.id) { result ->
                    result.onFailure { error ->
                        Toast.makeText(
                            context,
                            error.message ?: resources.getString(R.string.repository_remove_source_failed),
                            Toast.LENGTH_LONG,
                        ).show()
                    }
                }
                deleteSource = null
            },
            dismissText = stringResource(android.R.string.cancel),
            onDismissRequest = { deleteSource = null },
        )
    }
}

@Composable
private fun PluginRepositorySourceFilter(
    sources: List<PluginRepositorySource>,
    selectedSourceId: String?,
    onSelect: (String?) -> Unit,
) {
    val allKey = "__all__"
    val options = buildList {
        add(YukiChipTabOption(allKey, stringResource(R.string.repository_all_sources)))
        sources.forEach { source -> add(YukiChipTabOption(source.id, source.name)) }
    }
    YukiChipTabRow(
        items = options,
        selectedKey = selectedSourceId ?: allKey,
        onSelect = { key -> onSelect(if (key == allKey) null else key) },
        modifier = Modifier.padding(vertical = 4.dp),
    )
}

@Composable
private fun PluginRepositoryItem(
    plugin: RepositoryPlugin,
    source: PluginRepositorySource?,
    installed: PluginInfo?,
    locale: java.util.Locale,
    installing: Boolean,
    onInstall: () -> Unit,
) {
    val description = localizedText(plugin.descriptions, locale, plugin.description)
    val uriHandler = LocalUriHandler.current
    val couiColors = CouiTheme.colorScheme
    val extendedColors = LocalYukiExtendedColors.current
    PluginRepositoryCard {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    plugin.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = couiColors.onSurface,
                )
                plugin.pluginId?.let { id ->
                    Text(
                        id,
                        style = MaterialTheme.typography.labelSmall,
                        color = couiColors.onSurfaceVariant,
                    )
                }
            }
            if (description.isNotBlank()) {
                Text(
                    description,
                    style = MaterialTheme.typography.bodySmall,
                    color = couiColors.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                itemVerticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                source?.let { PluginRepositoryTag(it.name) }
                if (plugin.version.isNotBlank()) PluginRepositoryTag(plugin.version)
                plugin.author.takeIf(String::isNotBlank)?.let { PluginRepositoryTag(it) }
                installed?.let {
                    YukiBadge(
                        text = stringResource(R.string.repository_installed_version, it.version),
                        containerColor = extendedColors.successContainer,
                        contentColor = extendedColors.onSuccessContainer,
                    )
                }
                Row(
                    modifier = Modifier.weight(1f).width(IntrinsicSize.Max),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End),
                ) {
                    plugin.homepage?.let { url ->
                        IconButton(onClick = { uriHandler.openUri(url) }) {
                            CouiIcon(
                                imageVector = CouiIcons.Filled.CloudLink,
                                contentDescription = stringResource(R.string.repository_homepage),
                                modifier = Modifier.size(18.dp),
                                tint = couiColors.onSurfaceVariant,
                            )
                        }
                    }
                    YukiButton(
                        onClick = onInstall,
                        enabled = !installing,
                        style = YukiButtonStyle.Primary,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    ) {
                        if (installing) {
                            YukiLoadingIndicator(
                                size = 16.dp,
                                color = Color.White,
                            )
                            Spacer(Modifier.width(6.dp))
                        }
                        Text(
                            text = when {
                                installed == null -> stringResource(R.string.install)
                                installed.version != plugin.version && plugin.version.isNotBlank() ->
                                    stringResource(R.string.plugin_repository_update)
                                else -> stringResource(R.string.repository_reinstall)
                            },
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PluginRepositoryEmptyState(
    sources: List<PluginRepositorySource>,
    onManageSources: () -> Unit,
) {
    val error = sources.firstNotNullOfOrNull(PluginRepositorySource::lastError)
    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            CouiIcon(
                imageVector = CouiIcons.Filled.CloudData,
                contentDescription = null,
                tint = CouiTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                modifier = Modifier.size(56.dp),
            )
            Text(
                stringResource(R.string.plugin_repository_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = CouiTheme.colorScheme.onSurfaceVariant,
            )
            if (!error.isNullOrBlank()) {
                Text(
                    error,
                    style = MaterialTheme.typography.bodySmall,
                    color = LocalYukiExtendedColors.current.danger,
                )
            }
            YukiButton(
                onClick = onManageSources,
                style = YukiButtonStyle.Secondary,
            ) {
                Text(stringResource(R.string.repository_manage_sources))
            }
        }
    }
}

@Composable
private fun PluginRepositorySourceItem(
    source: PluginRepositorySource,
    pluginCount: Int,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onToggle: (Boolean) -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onRefresh: () -> Unit,
    onDelete: () -> Unit,
) {
    val couiColors = CouiTheme.colorScheme
    val extendedColors = LocalYukiExtendedColors.current
    PluginRepositoryCard {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        source.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = couiColors.onSurface,
                    )
                    Text(
                        source.url,
                        style = MaterialTheme.typography.labelSmall,
                        color = couiColors.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                YukiSwitch(checked = source.enabled, onCheckedChange = onToggle)
            }
            Text(
                stringResource(R.string.plugin_repository_plugin_count, pluginCount),
                style = MaterialTheme.typography.labelSmall,
                color = couiColors.accentOnSurface,
            )
            source.lastSyncAt?.let { timestamp ->
                Text(
                    stringResource(
                        R.string.repository_last_sync,
                        DateFormat.getDateTimeInstance().format(Date(timestamp)),
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = couiColors.onSurfaceVariant,
                )
            }
            source.lastError?.let { error ->
                Text(
                    error,
                    style = MaterialTheme.typography.bodySmall,
                    color = extendedColors.danger,
                )
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                IconButton(onClick = onMoveUp, enabled = canMoveUp) {
                    CouiIcon(modifier = Modifier.size(18.dp), imageVector = Icons.Outlined.ArrowUpward, contentDescription = null)
                }
                IconButton(onClick = onMoveDown, enabled = canMoveDown) {
                    CouiIcon(modifier = Modifier.size(18.dp), imageVector = Icons.Outlined.ArrowDownward, contentDescription = null)
                }
                IconButton(onClick = onRefresh) {
                    CouiIcon(modifier = Modifier.size(18.dp), imageVector = CouiIcons.Filled.Transfer, contentDescription = stringResource(R.string.refresh))
                }
                if (!source.builtIn) {
                    IconButton(onClick = onDelete) {
                        CouiIcon(
                            modifier = Modifier.size(18.dp),
                            imageVector = CouiIcons.Filled.Delete,
                            contentDescription = stringResource(R.string.repository_remove_source),
                            tint = extendedColors.danger,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AddPluginRepositorySourceDialog(
    isAdding: Boolean,
    onDismiss: () -> Unit,
    onAdd: (String, String) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    YukiDialog(
        visible = true,
        title = stringResource(R.string.repository_add_source),
        onDismissRequest = onDismiss,
        confirmText = stringResource(R.string.repository_add),
        confirmEnabled = url.isNotBlank() && !isAdding,
        onConfirm = { onAdd(name, url) },
        dismissText = stringResource(android.R.string.cancel),
        onDismissAction = { if (!isAdding) onDismiss() },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = CouiDialogDefaults.contentPadding),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                stringResource(R.string.plugin_repository_unverified_warning),
                color = LocalYukiExtendedColors.current.danger,
                style = MaterialTheme.typography.bodySmall,
            )
            YukiTextField(
                value = name,
                onValueChange = { name = it },
                modifier = Modifier.fillMaxWidth(),
                title = stringResource(R.string.repository_source_name_optional),
                underlinedInCoui = true,
                singleLine = true,
            )
            YukiTextField(
                value = url,
                onValueChange = { url = it },
                modifier = Modifier.fillMaxWidth(),
                title = stringResource(R.string.repository_source_url),
                underlinedInCoui = true,
                singleLine = true,
            )
            if (isAdding) YukiIndeterminateProgress(Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun PluginRepositoryCard(content: @Composable ColumnScope.() -> Unit) {
    YukiCard(
        variant = YukiCardVariant.Filled,
        content = content,
    )
}

@Composable
private fun PluginRepositoryTag(text: String) {
    YukiBadge(text = text)
}
