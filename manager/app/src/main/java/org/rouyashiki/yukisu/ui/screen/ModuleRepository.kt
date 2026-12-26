package org.rouyashiki.yukisu.ui.screen

import android.text.format.Formatter
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.itos.coui.dialog.CouiDialogDefaults
import com.itos.coui.effect.couiButtonFeedback
import com.itos.coui.icon.Icon as CouiIcon
import com.itos.coui.icons.CouiIcons
import com.itos.coui.shape.CouiCapsuleShape
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text as CouiText
import com.itos.coui.theme.CouiTheme
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.generated.destinations.FlashScreenDestination
import com.ramcosta.composedestinations.generated.destinations.ModuleRepositoryDetailScreenDestination
import com.ramcosta.composedestinations.generated.destinations.RepositorySourcesScreenDestination
import com.ramcosta.composedestinations.generated.destinations.ScriptRunScreenDestination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.rouyashiki.yukisu.Natives
import org.rouyashiki.yukisu.R
import org.rouyashiki.yukisu.data.registry.RegistryUrls
import org.rouyashiki.yukisu.data.repository.CompatibilityStatus
import org.rouyashiki.yukisu.data.repository.InstalledModuleBinding
import org.rouyashiki.yukisu.data.repository.InstalledModuleState
import org.rouyashiki.yukisu.data.repository.MmrlRepositoryDirectoryEntry
import org.rouyashiki.yukisu.data.repository.MmrlRepositoryDirectoryState
import org.rouyashiki.yukisu.data.repository.RepositoryFormat
import org.rouyashiki.yukisu.data.repository.RepositoryModule
import org.rouyashiki.yukisu.data.repository.RepositoryModuleVersion
import org.rouyashiki.yukisu.data.repository.RepositorySource
import org.rouyashiki.yukisu.data.repository.displayName
import org.rouyashiki.yukisu.ui.component.DownloadProgressDialog
import org.rouyashiki.yukisu.ui.component.YukiSwitch
import org.rouyashiki.yukisu.ui.kit.YukiAppBarScrollBehavior
import org.rouyashiki.yukisu.ui.kit.YukiBadge
import org.rouyashiki.yukisu.ui.kit.YukiButton
import org.rouyashiki.yukisu.ui.kit.YukiButtonStyle
import org.rouyashiki.yukisu.ui.kit.YukiCard
import org.rouyashiki.yukisu.ui.kit.YukiCardVariant
import org.rouyashiki.yukisu.ui.kit.YukiChipTabOption
import org.rouyashiki.yukisu.ui.kit.YukiChipTabRow
import org.rouyashiki.yukisu.ui.kit.YukiCollapsibleTopAppBar
import org.rouyashiki.yukisu.ui.kit.YukiDialog
import org.rouyashiki.yukisu.ui.kit.YukiFab
import org.rouyashiki.yukisu.ui.kit.YukiIndeterminateProgress
import org.rouyashiki.yukisu.ui.kit.YukiLoadingIndicator
import org.rouyashiki.yukisu.ui.kit.YukiPageScaffold
import org.rouyashiki.yukisu.ui.kit.YukiSearchTopAppBar
import org.rouyashiki.yukisu.ui.kit.YukiSectionDivider
import org.rouyashiki.yukisu.ui.kit.YukiShapes
import org.rouyashiki.yukisu.ui.kit.YukiTextField
import org.rouyashiki.yukisu.ui.kit.YukiTopBarBackButton
import org.rouyashiki.yukisu.ui.kit.YukiTopBarIconButton
import org.rouyashiki.yukisu.ui.kit.rememberYukiAppBarScrollBehavior
import org.rouyashiki.yukisu.ui.kit.rememberYukiCompensatedPadding
import org.rouyashiki.yukisu.ui.kit.rememberYukiLazyOverscroll
import org.rouyashiki.yukisu.ui.screen.scriptrun.ScriptRunArg
import org.rouyashiki.yukisu.ui.theme.LocalYukiExtendedColors
import org.rouyashiki.yukisu.ui.util.DownloadHandle
import org.rouyashiki.yukisu.ui.util.DownloadProgress
import org.rouyashiki.yukisu.ui.util.download
import org.rouyashiki.yukisu.ui.util.hasMagisk
import org.rouyashiki.yukisu.ui.viewmodel.ModuleRepositoryViewModel
import java.text.DateFormat
import java.util.Date

@Composable
private fun RepositoryCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    containerColor: Color? = null,
    contentColor: Color? = null,
    shape: Shape? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    YukiCard(
        modifier = modifier,
        variant = YukiCardVariant.Filled,
        containerColor = containerColor ?: Color.Unspecified,
        contentColor = contentColor ?: Color.Unspecified,
        shape = shape ?: YukiShapes.card(),
        onClick = onClick,
        content = content,
    )
}

@Composable
private fun RepositoryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentPadding: PaddingValues? = null,
    content: @Composable RowScope.() -> Unit,
) {
    YukiButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        style = YukiButtonStyle.Primary,
        contentPadding = contentPadding,
        content = content,
    )
}

@Composable
private fun RepositoryOutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentPadding: PaddingValues? = null,
    content: @Composable RowScope.() -> Unit,
) {
    YukiButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        style = YukiButtonStyle.Secondary,
        contentPadding = contentPadding,
        content = content,
    )
}

@Composable
private fun RepositoryTextButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    YukiButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        style = YukiButtonStyle.Text,
        content = content,
    )
}

@Composable
private fun RepositoryIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    val dark = CouiTheme.isDark
    val interaction = remember { MutableInteractionSource() }
    val bg = if (dark) Color(0x1EFFFFFF) else Color(0x0D000000)
    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CouiCapsuleShape)
                .background(if (enabled) bg else bg.copy(alpha = 0.4f))
                .couiButtonFeedback(dark, interaction, enabled),
            contentAlignment = Alignment.Center,
        ) {
            content()
        }
    }
}

@Composable
private fun RepositoryFilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    enabled: Boolean = true,
    label: @Composable () -> Unit,
) {
    val dark = CouiTheme.isDark
    val colors = CouiTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .clip(CouiCapsuleShape)
            .background(if (selected) colors.controlAccent else colors.card)
            .couiButtonFeedback(dark, interaction, enabled)
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.Tab,
                onClick = onClick,
            )
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        androidx.compose.runtime.CompositionLocalProvider(
            androidx.compose.material3.LocalContentColor provides if (selected) Color.White else colors.onSurface,
        ) {
            label()
        }
    }
}

@Composable
private fun RepositoryLinearProgress(modifier: Modifier = Modifier) {
    YukiIndeterminateProgress(
        modifier = modifier.padding(horizontal = 16.dp, vertical = 6.dp),
        thickness = 4.dp,
    )
}

@Composable
private fun RepositoryLoadingIndicator(
    modifier: Modifier = Modifier,
    size: androidx.compose.ui.unit.Dp = 32.dp,
    color: Color = Color.Unspecified,
) {
    YukiLoadingIndicator(modifier = modifier, size = size, color = color)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RepositoryTopAppBar(
    title: String,
    onBack: () -> Unit,
    scrollBehavior: YukiAppBarScrollBehavior,
    actions: @Composable RowScope.() -> Unit = {},
) {
    YukiCollapsibleTopAppBar(
        title = title,
        navigationIcon = { YukiTopBarBackButton(onBack = onBack) },
        actions = actions,
        scrollBehavior = scrollBehavior,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Destination<RootGraph>
@Composable
fun ModuleRepositoryScreen(navigator: DestinationsNavigator) {
    val viewModel = viewModel<ModuleRepositoryViewModel>()
    val sources by viewModel.sources.collectAsState()
    val catalog by viewModel.catalog.collectAsState()
    val bindings by viewModel.bindings.collectAsState()
    val modules = remember(catalog, viewModel.search, viewModel.selectedSourceId, viewModel.installedModules) {
        viewModel.visibleModules(catalog)
    }
    val scrollBehavior = rememberYukiAppBarScrollBehavior()

    LaunchedEffect(Unit) {
        viewModel.refreshInstalledModules()
        if (catalog.isEmpty()) viewModel.refreshAll()
    }

    YukiPageScaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            YukiSearchTopAppBar(
                title = stringResource(R.string.module_repositories),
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
                        onClick = { navigator.navigate(RepositorySourcesScreenDestination) },
                        icon = CouiIcons.Filled.CloudData,
                        contentDescription = stringResource(R.string.repository_sources),
                    )
                },
                scrollBehavior = scrollBehavior,
            )
        },
        contentWindowInsets = WindowInsets.safeDrawing.only(
            WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom,
        ),
    ) { innerPadding ->
        val listOverscroll = rememberYukiLazyOverscroll()
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            if (viewModel.isRefreshing) {
                RepositoryLinearProgress(Modifier.fillMaxWidth())
            }
            SourceFilterRow(
                sources = sources.filter(RepositorySource::enabled),
                selectedSourceId = viewModel.selectedSourceId,
                onSelect = { viewModel.selectedSourceId = it },
            )
            if (modules.isEmpty() && viewModel.isRefreshing) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    RepositoryLoadingIndicator()
                }
            } else if (modules.isEmpty()) {
                EmptyRepositoryState(onManageSources = {
                    navigator.navigate(RepositorySourcesScreenDestination)
                })
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    overscrollEffect = listOverscroll,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(modules, key = { "${it.sourceId}:${it.moduleId}" }) { module ->
                        RepositoryModuleCard(
                            module = module,
                            source = sources.firstOrNull { it.id == module.sourceId },
                            duplicateCount = viewModel.duplicateCount(module.moduleId, catalog),
                            installed = viewModel.installedModules[module.moduleId].takeUnless { module.isScript },
                            binding = bindings[module.moduleId].takeUnless { module.isScript },
                            compatibilityStatus = viewModel.compatibility(module).status,
                            onClick = {
                                navigator.navigate(
                                    ModuleRepositoryDetailScreenDestination(
                                        sourceId = module.sourceId,
                                        moduleId = module.moduleId,
                                    ),
                                )
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SourceFilterRow(
    sources: List<RepositorySource>,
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
        modifier = Modifier.padding(vertical = 2.dp),
    )
}

@Composable
private fun RepositoryModuleCard(
    module: RepositoryModule,
    source: RepositorySource?,
    duplicateCount: Int,
    installed: InstalledModuleState?,
    binding: InstalledModuleBinding?,
    compatibilityStatus: CompatibilityStatus,
    onClick: () -> Unit,
) {
    val couiColors = CouiTheme.colorScheme
    val extendedColors = LocalYukiExtendedColors.current
    val updateAvailable = installed != null &&
        binding?.sourceId == module.sourceId &&
        binding.pinnedVersionCode == null &&
        (if (source?.format == RepositoryFormat.KERNEL_SU_V1) module.declaredVersionCode
        else module.declaredArtifact()?.versionCode ?: 0L) > installed.versionCode
    RepositoryCard(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = module.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = couiColors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = module.moduleId,
                    style = MaterialTheme.typography.labelSmall,
                    color = couiColors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (module.description.isNotBlank()) {
                Text(
                    text = module.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = couiColors.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = module.declaredVersion.ifBlank { module.declaredVersionCode.toString() },
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Medium,
                    color = couiColors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                YukiBadge(
                    text = source?.name ?: stringResource(R.string.repository_removed_source),
                )
                if (module.isScript) RepositoryTag(stringResource(R.string.module_repo_script_badge))
                if (installed != null) {
                    YukiBadge(
                        text = stringResource(R.string.repository_installed_version, installed.version),
                        containerColor = extendedColors.successContainer,
                        contentColor = extendedColors.onSuccessContainer,
                    )
                }
                if (duplicateCount > 1) {
                    RepositoryTag(stringResource(R.string.repository_source_count, duplicateCount))
                }
                module.stars?.let { stars ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        CouiIcon(
                            imageVector = CouiIcons.Filled.Favorite,
                            contentDescription = null,
                            tint = couiColors.onSurfaceVariant,
                            modifier = Modifier.size(13.dp),
                        )
                        Text(
                            text = stars.toString(),
                            style = MaterialTheme.typography.labelSmall,
                            color = couiColors.onSurfaceVariant,
                        )
                    }
                }
                if (updateAvailable) {
                    YukiBadge(
                        text = stringResource(R.string.repository_update_available),
                        containerColor = extendedColors.warningContainer,
                        contentColor = extendedColors.onWarningContainer,
                    )
                } else if (binding?.pinnedVersionCode != null && binding.sourceId == module.sourceId) {
                    RepositoryTag(stringResource(R.string.repository_pinned))
                }
                if (binding?.sourceId == module.sourceId) {
                    CouiIcon(
                        imageVector = CouiIcons.Filled.CloudLink,
                        contentDescription = stringResource(R.string.repository_bound_source),
                        tint = couiColors.accentOnSurface,
                        modifier = Modifier.size(16.dp),
                    )
                }
                if (compatibilityStatus == CompatibilityStatus.INCOMPATIBLE) {
                    CouiIcon(
                        imageVector = CouiIcons.Filled.Info,
                        contentDescription = stringResource(R.string.repository_incompatible),
                        tint = extendedColors.danger,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun RepositoryTag(text: String) {
    val dark = CouiTheme.isDark
    val colors = CouiTheme.colorScheme
    YukiBadge(
        text = text,
        containerColor = colors.onSurfaceVariant.copy(alpha = if (dark) 0.20f else 0.10f),
        contentColor = colors.onSurfaceVariant,
    )
}

@Composable
private fun EmptyRepositoryState(onManageSources: () -> Unit) {
    Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CouiIcon(
                imageVector = CouiIcons.Filled.CloudData,
                contentDescription = null,
                tint = CouiTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                modifier = Modifier.size(56.dp),
            )
            Spacer(Modifier.height(14.dp))
            Text(
                text = stringResource(R.string.repository_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = CouiTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(14.dp))
            RepositoryButton(onClick = onManageSources) {
                Text(stringResource(R.string.repository_manage_sources))
            }
        }
    }
}

private enum class RepositorySourcesSection {
    SOURCES,
    MMRL,
}

@OptIn(ExperimentalMaterial3Api::class)
@Destination<RootGraph>
@Composable
fun RepositorySourcesScreen(navigator: DestinationsNavigator) {
    val viewModel = viewModel<ModuleRepositoryViewModel>()
    val sources by viewModel.sources.collectAsState()
    val mmrlDirectory by viewModel.mmrlDirectory.collectAsState()
    var section by remember { mutableStateOf(RepositorySourcesSection.SOURCES) }
    var mmrlSearch by remember { mutableStateOf("") }
    var mmrlAddError by remember { mutableStateOf<String?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var deleteSource by remember { mutableStateOf<RepositorySource?>(null) }
    val scrollBehavior = rememberYukiAppBarScrollBehavior()

    LaunchedEffect(section, mmrlDirectory.entries.isEmpty()) {
        if (section == RepositorySourcesSection.MMRL && mmrlDirectory.entries.isEmpty()) {
            viewModel.refreshMmrlDirectory()
        }
    }

    YukiPageScaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            RepositoryTopAppBar(
                title = stringResource(R.string.repository_sources),
                onBack = navigator::popBackStack,
                scrollBehavior = scrollBehavior,
                actions = {
                    YukiTopBarIconButton(
                        onClick = if (section == RepositorySourcesSection.SOURCES) {
                            viewModel::refreshAll
                        } else {
                            viewModel::refreshMmrlDirectory
                        },
                        icon = CouiIcons.Filled.Transfer,
                        contentDescription = stringResource(R.string.refresh),
                    )
                },
            )
        },
        floatingActionButton = {
            if (section == RepositorySourcesSection.SOURCES) {
                YukiFab(onClick = { showAddDialog = true }) {
                    CouiIcon(
                        imageVector = CouiIcons.Filled.Add,
                        contentDescription = stringResource(R.string.repository_add_source),
                        modifier = Modifier.size(24.dp),
                        tint = Color.White,
                    )
                }
            }
        },
        contentWindowInsets = WindowInsets.safeDrawing.only(
            WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom,
        ),
    ) { innerPadding ->
        val contentPadding = rememberYukiCompensatedPadding(scrollBehavior, innerPadding)
        Column(
            Modifier
                .fillMaxSize()
                .padding(contentPadding),
        ) {
            val sectionRefreshing = if (section == RepositorySourcesSection.SOURCES) {
                viewModel.isRefreshing
            } else {
                viewModel.isRefreshingMmrlDirectory
            }
            if (sectionRefreshing) RepositoryLinearProgress(Modifier.fillMaxWidth())
            RepositorySourcesSectionRow(
                section = section,
                onSectionChange = {
                    section = it
                    mmrlAddError = null
                },
            )
            if (section == RepositorySourcesSection.SOURCES) {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(sources, key = RepositorySource::id) { source ->
                        RepositorySourceCard(
                            source = source,
                            moduleCount = viewModel.moduleCount(source.id),
                            onEnabledChange = { viewModel.setSourceEnabled(source.id, it) },
                            onRefresh = { viewModel.refreshSource(source.id) },
                            onMoveUp = { viewModel.moveSource(source.id, -1) },
                            onMoveDown = { viewModel.moveSource(source.id, 1) },
                            onDelete = { deleteSource = source },
                        )
                    }
                }
            } else {
                MmrlDirectorySection(
                    state = mmrlDirectory,
                    search = mmrlSearch,
                    onSearchChange = { mmrlSearch = it },
                    isRefreshing = viewModel.isRefreshingMmrlDirectory,
                    isAddingSource = viewModel.isAddingSource,
                    addingUrl = viewModel.addingMmrlRepositoryUrl,
                    addError = mmrlAddError,
                    sourceForUrl = viewModel::sourceForUrl,
                    onAdd = { entry ->
                        mmrlAddError = null
                        viewModel.addMmrlRepository(entry) { result ->
                            mmrlAddError = result.exceptionOrNull()?.message
                        }
                    },
                    onRetry = viewModel::refreshMmrlDirectory,
                )
            }
        }
    }

    if (showAddDialog) {
        AddRepositorySourceDialog(
            isAdding = viewModel.isAddingSource,
            onDismiss = { if (!viewModel.isAddingSource) showAddDialog = false },
            onAdd = { name, url, format, result ->
                viewModel.addSource(name, url, format) { addResult ->
                    result(addResult.exceptionOrNull()?.message)
                    if (addResult.isSuccess) showAddDialog = false
                }
            },
        )
    }

    var lastDeleteSource by remember { mutableStateOf<RepositorySource?>(null) }
    deleteSource?.let { lastDeleteSource = it }
    lastDeleteSource?.let { source ->
        YukiDialog(
            visible = deleteSource != null,
            title = stringResource(R.string.repository_remove_source),
            message = stringResource(R.string.repository_remove_source_confirm, source.name),
            confirmText = stringResource(R.string.delete),
            destructive = true,
            onConfirm = {
                viewModel.removeSource(source.id)
                deleteSource = null
            },
            dismissText = stringResource(android.R.string.cancel),
            onDismissRequest = { deleteSource = null },
        )
    }
}

@Composable
private fun RepositorySourcesSectionRow(
    section: RepositorySourcesSection,
    onSectionChange: (RepositorySourcesSection) -> Unit,
) {
    YukiChipTabRow(
        items = listOf(
            YukiChipTabOption(RepositorySourcesSection.SOURCES, stringResource(R.string.repository_my_sources)),
            YukiChipTabOption(RepositorySourcesSection.MMRL, stringResource(R.string.repository_mmrl_directory)),
        ),
        selectedKey = section,
        onSelect = onSectionChange,
        modifier = Modifier.padding(vertical = 2.dp),
    )
}

@Composable
private fun MmrlDirectorySection(
    state: MmrlRepositoryDirectoryState,
    search: String,
    onSearchChange: (String) -> Unit,
    isRefreshing: Boolean,
    isAddingSource: Boolean,
    addingUrl: String?,
    addError: String?,
    sourceForUrl: (String) -> RepositorySource?,
    onAdd: (MmrlRepositoryDirectoryEntry) -> Unit,
    onRetry: () -> Unit,
) {
    val uriHandler = LocalUriHandler.current
    val extendedColors = LocalYukiExtendedColors.current
    val query = search.trim()
    val visibleEntries = remember(state.entries, query) {
        state.entries.filter { entry ->
            query.isEmpty() ||
                entry.name.contains(query, ignoreCase = true) ||
                entry.url.contains(query, ignoreCase = true) ||
                entry.description?.contains(query, ignoreCase = true) == true
        }
    }

    Column(Modifier.fillMaxSize()) {
        YukiTextField(
            value = search,
            onValueChange = onSearchChange,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            placeholder = stringResource(R.string.repository_mmrl_search),
            leadingIcon = { CouiIcon(modifier = Modifier.size(18.dp), imageVector = CouiIcons.Outlined.Search, contentDescription = null) },
            singleLine = true,
        )

        if (state.entries.isEmpty() && isRefreshing) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                RepositoryLoadingIndicator()
            }
            return@Column
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                RepositoryNotice(
                    title = stringResource(R.string.repository_mmrl_directory),
                    message = pluralStringResource(
                        R.plurals.repository_mmrl_directory_description,
                        state.entries.size,
                        state.entries.size,
                    ),
                    error = false,
                )
            }
            state.lastSyncAt?.let { syncTime ->
                item {
                    Text(
                        stringResource(
                            R.string.repository_last_sync,
                            DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
                                .format(Date(syncTime)),
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = CouiTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            val error = addError ?: state.lastError
            if (error != null) {
                item {
                    RepositoryCard(
                        modifier = Modifier.fillMaxWidth(),
                        containerColor = extendedColors.dangerContainer,
                        contentColor = extendedColors.onDangerContainer,
                    ) {
                        Column(
                            Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(error, style = MaterialTheme.typography.bodySmall)
                            if (state.entries.isEmpty()) {
                                RepositoryTextButton(onClick = onRetry) {
                                    Text(stringResource(R.string.repository_retry))
                                }
                            }
                        }
                    }
                }
            }
            if (visibleEntries.isEmpty() && state.entries.isNotEmpty()) {
                item {
                    Text(
                        stringResource(R.string.repository_mmrl_no_results),
                        modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = CouiTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            items(visibleEntries, key = MmrlRepositoryDirectoryEntry::url) { entry ->
                MmrlDirectoryRepositoryCard(
                    entry = entry,
                    addedSource = sourceForUrl(entry.url),
                    isAdding = addingUrl == entry.url,
                    addEnabled = !isAddingSource,
                    onAdd = { onAdd(entry) },
                    onOpen = { uriHandler.openUri(entry.url) },
                )
            }
        }
    }
}

@Composable
private fun MmrlDirectoryRepositoryCard(
    entry: MmrlRepositoryDirectoryEntry,
    addedSource: RepositorySource?,
    isAdding: Boolean,
    addEnabled: Boolean,
    onAdd: () -> Unit,
    onOpen: () -> Unit,
) {
    val colors = CouiTheme.colorScheme
    RepositoryCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    Text(
                        entry.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurface,
                    )
                    entry.modulesCount?.let { count ->
                        Text(
                            stringResource(R.string.repository_mmrl_module_count, count),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.accentOnSurface,
                        )
                    }
                }
                RepositoryIconButton(onClick = onOpen) {
                    CouiIcon(
                        imageVector = CouiIcons.Filled.CloudLink,
                        contentDescription = stringResource(R.string.repository_homepage),
                        modifier = Modifier.size(18.dp),
                        tint = colors.onSurfaceVariant,
                    )
                }
            }
            entry.description?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                entry.url,
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurfaceVariant,
            )
            entry.updatedAt?.let { updatedAt ->
                Text(
                    stringResource(
                        R.string.repository_mmrl_updated,
                        DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
                            .format(Date(updatedAt)),
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant,
                )
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                if (addedSource != null) {
                    RepositoryOutlinedButton(
                        onClick = {},
                        enabled = false,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    ) {
                        CouiIcon(modifier = Modifier.size(16.dp), imageVector = CouiIcons.Filled.ShieldCheck, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (addedSource.enabled) {
                                stringResource(R.string.repository_mmrl_added)
                            } else {
                                stringResource(R.string.repository_mmrl_added_disabled)
                            },
                        )
                    }
                } else {
                    RepositoryButton(
                        onClick = onAdd,
                        enabled = addEnabled && !isAdding,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    ) {
                        if (isAdding) {
                            RepositoryLoadingIndicator(size = 16.dp, color = Color.White)
                            Spacer(Modifier.width(6.dp))
                        } else {
                            CouiIcon(modifier = Modifier.size(16.dp), imageVector = CouiIcons.Filled.Add, contentDescription = null, tint = Color.White)
                            Spacer(Modifier.width(6.dp))
                        }
                        Text(stringResource(R.string.repository_add))
                    }
                }
            }
        }
    }
}

@Composable
private fun RepositorySourceCard(
    source: RepositorySource,
    moduleCount: Int,
    onEnabledChange: (Boolean) -> Unit,
    onRefresh: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDelete: () -> Unit,
) {
    val colors = CouiTheme.colorScheme
    val extendedColors = LocalYukiExtendedColors.current
    RepositoryCard(
        modifier = Modifier.fillMaxWidth(),
    ) {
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
                        color = colors.onSurface,
                    )
                    Text(
                        "${source.format.displayName()} · $moduleCount ${stringResource(R.string.module)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.accentOnSurface,
                    )
                }
                YukiSwitch(checked = source.enabled, onCheckedChange = onEnabledChange)
            }
            Text(
                source.url,
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurfaceVariant,
            )
            source.lastSyncAt?.let {
                Text(
                    stringResource(
                        R.string.repository_last_sync,
                        DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(it)),
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant,
                )
            }
            source.lastError?.let {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CouiIcon(
                        imageVector = CouiIcons.Filled.Info,
                        contentDescription = null,
                        tint = extendedColors.danger,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        it,
                        style = MaterialTheme.typography.bodySmall,
                        color = extendedColors.danger,
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
            ) {
                RepositoryIconButton(onClick = onMoveUp) {
                    CouiIcon(modifier = Modifier.size(18.dp), imageVector = Icons.Outlined.ArrowUpward, contentDescription = null, tint = colors.onSurfaceVariant)
                }
                RepositoryIconButton(onClick = onMoveDown) {
                    CouiIcon(modifier = Modifier.size(18.dp), imageVector = Icons.Outlined.ArrowDownward, contentDescription = null, tint = colors.onSurfaceVariant)
                }
                RepositoryIconButton(onClick = onRefresh) {
                    CouiIcon(modifier = Modifier.size(18.dp), imageVector = CouiIcons.Filled.Transfer, contentDescription = null, tint = colors.onSurfaceVariant)
                }
                if (!source.builtIn) {
                    RepositoryIconButton(onClick = onDelete) {
                        CouiIcon(modifier = Modifier.size(18.dp), imageVector = CouiIcons.Filled.Delete, contentDescription = stringResource(R.string.delete), tint = extendedColors.danger)
                    }
                }
            }
        }
    }
}

@Composable
private fun AddRepositorySourceDialog(
    isAdding: Boolean,
    onDismiss: () -> Unit,
    onAdd: (String, String, RepositoryFormat, (String?) -> Unit) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    var format by remember { mutableStateOf(RepositoryFormat.AUTO) }
    var error by remember { mutableStateOf<String?>(null) }

    YukiDialog(
        visible = true,
        title = stringResource(R.string.repository_add_source),
        onDismissRequest = onDismiss,
        confirmText = stringResource(R.string.repository_add),
        confirmEnabled = url.isNotBlank() && !isAdding,
        onConfirm = { onAdd(name, url, format) { error = it } },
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
                stringResource(R.string.repository_unverified_warning),
                color = LocalYukiExtendedColors.current.danger,
                style = MaterialTheme.typography.bodySmall,
            )
            YukiTextField(
                value = name,
                onValueChange = { name = it },
                title = stringResource(R.string.repository_source_name_optional),
                underlinedInCoui = true,
                singleLine = true,
                enabled = !isAdding,
                modifier = Modifier.fillMaxWidth(),
            )
            YukiTextField(
                value = url,
                onValueChange = { url = it; error = null },
                title = stringResource(R.string.repository_source_url),
                underlinedInCoui = true,
                singleLine = true,
                enabled = !isAdding,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                RepositoryFormat.entries.forEach { option ->
                    RepositoryFilterChip(
                        selected = format == option,
                        onClick = { format = option },
                        label = { Text(option.displayName(), style = MaterialTheme.typography.labelMedium) },
                        enabled = !isAdding,
                    )
                }
            }
            error?.let { Text(it, color = LocalYukiExtendedColors.current.danger, style = MaterialTheme.typography.bodySmall) }
            if (isAdding) YukiIndeterminateProgress(Modifier.fillMaxWidth())
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Destination<RootGraph>
@Composable
fun ModuleRepositoryDetailScreen(
    navigator: DestinationsNavigator,
    sourceId: String,
    moduleId: String,
) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val downloadErrorText = stringResource(R.string.module_download_error)
    val viewModel = viewModel<ModuleRepositoryViewModel>()
    val sources by viewModel.sources.collectAsState()
    val catalog by viewModel.catalog.collectAsState()
    val bindings by viewModel.bindings.collectAsState()
    val module = catalog.firstOrNull { it.sourceId == sourceId && it.moduleId == moduleId }
        ?: viewModel.module(sourceId, moduleId)
    val source = sources.firstOrNull { it.id == sourceId }
    val installed = viewModel.installedModules[moduleId].takeUnless { module?.isScript == true }
    val binding = bindings[moduleId].takeUnless { module?.isScript == true }
    val compatibility = module?.let(viewModel::compatibility)
    val missingDependencies = module?.dependencies?.filterNot {
        viewModel.installedModules.containsKey(it)
    }.orEmpty()
    val moduleInstallAllowed by produceState(initialValue = false) {
        value = withContext(Dispatchers.IO) { !Natives.isSafeMode && !hasMagisk() }
    }
    val actionAvailable = module?.isScript == true || moduleInstallAllowed
    var selectedVersion by remember { mutableStateOf<RepositoryModuleVersion?>(null) }
    var downloadingVersion by remember { mutableStateOf<RepositoryModuleVersion?>(null) }
    var downloadProgress by remember { mutableStateOf(DownloadProgress()) }
    var downloadHandle by remember { mutableStateOf<DownloadHandle?>(null) }
    val scrollBehavior = rememberYukiAppBarScrollBehavior()
    val couiColors = CouiTheme.colorScheme
    val extendedColors = LocalYukiExtendedColors.current

    LaunchedEffect(sourceId, moduleId) {
        viewModel.refreshInstalledModules()
        viewModel.loadModuleDetails(sourceId, moduleId)
    }

    YukiPageScaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            RepositoryTopAppBar(
                title = module?.name ?: moduleId,
                onBack = navigator::popBackStack,
                scrollBehavior = scrollBehavior,
            )
        },
        contentWindowInsets = WindowInsets.safeDrawing.only(
            WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom,
        ),
    ) { innerPadding ->
        val contentPadding = rememberYukiCompensatedPadding(scrollBehavior, innerPadding)
        if (module == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(contentPadding)
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(stringResource(R.string.repository_module_missing))
                Spacer(Modifier.height(10.dp))
                RepositoryTextButton(onClick = { viewModel.refreshSource(sourceId) }) {
                    Text(stringResource(R.string.repository_retry))
                }
            }
            return@YukiPageScaffold
        }
        val moduleCompatibility = checkNotNull(compatibility)
        val alternatives = catalog.filter { it.moduleId == moduleId && it.sourceId != sourceId }
        val currentArtifact = module.declaredArtifact()
        val orderedVersions = buildList {
            if (currentArtifact != null) add(currentArtifact)
            addAll(
                module.versions.withIndex()
                    .filterNot { it.value == currentArtifact }
                    .sortedWith(
                        compareByDescending<IndexedValue<RepositoryModuleVersion>> {
                            it.value.timestamp ?: Long.MIN_VALUE
                        }.thenBy(IndexedValue<RepositoryModuleVersion>::index),
                    )
                    .map(IndexedValue<RepositoryModuleVersion>::value),
            )
        }

        val detailOverscroll = rememberYukiLazyOverscroll()
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(contentPadding),
            overscrollEffect = detailOverscroll,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                RepositoryCard(
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = module.name,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = couiColors.onSurface,
                        )
                        Text(
                            text = "ID: ${module.moduleId}",
                            style = MaterialTheme.typography.bodySmall,
                            color = couiColors.onSurfaceVariant,
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (module.author.isNotBlank()) {
                                Text(
                                    text = module.author,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = couiColors.onSurface,
                                )
                            }
                            module.stars?.let { stars ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                ) {
                                    CouiIcon(
                                        imageVector = CouiIcons.Filled.Favorite,
                                        contentDescription = null,
                                        tint = couiColors.onSurfaceVariant,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Text(
                                        text = stars.toString(),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = couiColors.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                        if (module.description.isNotBlank()) {
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = module.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = couiColors.onSurfaceVariant,
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        YukiSectionDivider(startIndent = 0.dp, endIndent = 0.dp)
                        Spacer(Modifier.height(4.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            itemVerticalAlignment = Alignment.CenterVertically,
                        ) {
                            YukiBadge(
                                text = source?.name ?: stringResource(R.string.repository_removed_source),
                            )
                            installed?.let {
                                YukiBadge(
                                    text = stringResource(R.string.repository_installed_version, it.version),
                                    containerColor = extendedColors.successContainer,
                                    contentColor = extendedColors.onSuccessContainer,
                                )
                            }
                        }
                        if (binding != null) {
                            val boundName = sources.firstOrNull { it.id == binding.sourceId }?.name
                                ?: stringResource(R.string.repository_removed_source)
                            Text(
                                text = stringResource(R.string.repository_bound_to, boundName),
                                style = MaterialTheme.typography.bodySmall,
                                color = couiColors.onSurfaceVariant,
                            )
                            if (binding.sourceId == sourceId) {
                                RepositoryOutlinedButton(
                                    onClick = {
                                        viewModel.setPinned(
                                            moduleId,
                                            if (binding.pinnedVersionCode == null) installed?.versionCode else null,
                                        )
                                    },
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                ) {
                                    CouiIcon(
                                        imageVector = if (binding.pinnedVersionCode == null) CouiIcons.Filled.Lock else CouiIcons.Filled.ShieldKey,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        if (binding.pinnedVersionCode == null) {
                                            stringResource(R.string.repository_pin_version)
                                        } else {
                                            stringResource(R.string.repository_unpin_version)
                                        },
                                    )
                                }
                            }
                        }
                        val boundSourceExists = binding?.let { bound ->
                            sources.any { it.id == bound.sourceId }
                        } ?: false
                        val canAdoptSource = installed != null &&
                            binding?.sourceId != sourceId &&
                            !boundSourceExists &&
                            module.versions.any { it.versionCode == installed.versionCode }
                        if (canAdoptSource) {
                            RepositoryOutlinedButton(
                                onClick = { viewModel.bindInstalledModule(sourceId, installed) },
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            ) {
                                CouiIcon(modifier = Modifier.size(16.dp), imageVector = CouiIcons.Filled.CloudLink, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.repository_bind_existing))
                            }
                        }
                    }
                }
            }

            if (moduleCompatibility.status == CompatibilityStatus.INCOMPATIBLE) {
                item {
                    RepositoryNotice(
                        title = stringResource(R.string.repository_incompatible),
                        message = moduleCompatibility.reasons.joinToString("\n"),
                        error = true,
                    )
                }
            }
            if (viewModel.isLoadingDetails) {
                item {
                    YukiIndeterminateProgress(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        thickness = 4.dp,
                    )
                }
            }
            viewModel.detailError?.let { error ->
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(error, color = extendedColors.danger, style = MaterialTheme.typography.bodySmall)
                        RepositoryTextButton(onClick = { viewModel.loadModuleDetails(sourceId, moduleId) }) {
                            Text(stringResource(R.string.repository_retry))
                        }
                    }
                }
            }
            if (!module.hasConsistentLatestArtifact &&
                (source?.format != RepositoryFormat.KERNEL_SU_V1 || module.detailsLoaded)
            ) {
                item {
                    RepositoryNotice(
                        title = stringResource(R.string.repository_inconsistent_index),
                        message = stringResource(
                            R.string.repository_inconsistent_index_description,
                            module.declaredVersion,
                            module.declaredVersionCode,
                        ),
                        error = true,
                    )
                }
            }
            if (missingDependencies.isNotEmpty()) {
                item {
                    RepositoryNotice(
                        title = stringResource(R.string.repository_missing_dependencies),
                        message = missingDependencies.joinToString(", "),
                        error = true,
                    )
                }
            }
            if (module.dependencies.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = stringResource(R.string.repository_dependencies),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = couiColors.onSurfaceVariant,
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            module.dependencies.forEach { RepositoryTag(it) }
                        }
                    }
                }
            }
            if (alternatives.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = stringResource(R.string.repository_other_sources),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = couiColors.onSurfaceVariant,
                        )
                        alternatives.forEach { alternative ->
                            RepositoryOutlinedButton(
                                onClick = {
                                    navigator.navigate(
                                        ModuleRepositoryDetailScreenDestination(
                                            alternative.sourceId,
                                            alternative.moduleId,
                                        ),
                                    )
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    sources.firstOrNull { it.id == alternative.sourceId }?.name
                                        ?: stringResource(R.string.repository_removed_source),
                                    modifier = Modifier.weight(1f),
                                )
                                Text(alternative.declaredVersion)
                            }
                        }
                    }
                }
            }
            if (listOf(module.homepage, module.support, module.sourceUrl, module.readme).any { !it.isNullOrBlank() }) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        module.homepage?.let {
                            RepositoryLinkButton(stringResource(R.string.repository_homepage), CouiIcons.Filled.CloudLink, it, uriHandler::openUri)
                        }
                        module.sourceUrl?.let {
                            RepositoryLinkButton(stringResource(R.string.repository_source_code), CouiIcons.Filled.GridSliders, it, uriHandler::openUri)
                        }
                        module.support?.let {
                            RepositoryLinkButton(stringResource(R.string.repository_support), CouiIcons.Filled.Info, it, uriHandler::openUri)
                        }
                        module.readme?.let {
                            RepositoryLinkButton("README", CouiIcons.Filled.BookOpen, it, uriHandler::openUri)
                        }
                    }
                }
            }
            item {
                Text(
                    text = stringResource(R.string.repository_versions),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = couiColors.onSurfaceVariant,
                    modifier = Modifier.padding(top = 6.dp, start = 4.dp),
                )
            }
            items(orderedVersions, key = { "${it.versionCode}:${it.downloadUrl}" }) { version ->
                VersionCard(
                    version = version,
                    isDeclared = version.versionCode == module.declaredVersionCode &&
                        version.version == module.declaredVersion,
                    isInstalled = installed?.versionCode == version.versionCode,
                    isScript = module.isScript,
                    actionAvailable = actionAvailable,
                    onInstall = { selectedVersion = version },
                )
            }
        }
    }

    selectedVersion?.takeIf { actionAvailable }?.let { version ->
        val switchingSource = binding != null && binding.sourceId != sourceId
        YukiDialog(
            visible = true,
            title = stringResource(if (module?.isScript == true) R.string.script_run_title else R.string.module_install),
            onDismissRequest = { selectedVersion = null },
            confirmText = stringResource(if (module?.isScript == true) R.string.script_run else R.string.install),
            onConfirm = {
                val safeName = "${moduleId}_${version.versionCode}.zip"
                    .replace(Regex("[^A-Za-z0-9._-]"), "_")
                selectedVersion = null
                downloadingVersion = version
                downloadProgress = DownloadProgress()
                downloadHandle = download(
                    context = context,
                    url = version.downloadUrl,
                    fileName = safeName,
                    description = module?.name ?: moduleId,
                    expected = version.expectedFile(),
                    onDownloaded = { uri ->
                        downloadingVersion = null
                        downloadHandle = null
                        if (module?.isScript == true) {
                            navigator.navigate(
                                ScriptRunScreenDestination(
                                    ScriptRunArg(
                                        uri, registryId = moduleId, displayName = module.name,
                                    ),
                                ),
                            )
                        } else navigator.navigate(
                            FlashScreenDestination(
                                FlashIt.FlashModule(
                                    uri = uri,
                                    repositorySourceId = sourceId,
                                    repositoryModuleId = moduleId,
                                    repositoryVersionCode = version.versionCode,
                                    repositoryVersionName = version.version,
                                ),
                            ),
                        )
                    },
                    onProgress = { progress -> downloadProgress = progress },
                    onError = { error ->
                        downloadingVersion = null
                        downloadHandle = null
                        Toast.makeText(context, "$downloadErrorText: $error", Toast.LENGTH_LONG).show()
                    },
                )
            },
            dismissText = stringResource(android.R.string.cancel),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = CouiDialogDefaults.contentPadding),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    if (module?.isScript == true) "${module.name} · ${version.version}"
                    else stringResource(R.string.repository_install_version_confirm, version.version, version.versionCode),
                )
                if (source?.builtIn != true) {
                    Text(
                        stringResource(R.string.repository_unverified_warning),
                        color = extendedColors.danger,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                if (switchingSource) {
                    Text(
                        stringResource(R.string.repository_switch_source_warning),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                if (missingDependencies.isNotEmpty()) {
                    Text(
                        "${stringResource(R.string.repository_missing_dependencies)}: ${missingDependencies.joinToString()}",
                        color = extendedColors.danger,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                if (compatibility?.status == CompatibilityStatus.INCOMPATIBLE) {
                    Text(
                        compatibility.reasons.joinToString("\n"),
                        color = extendedColors.danger,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }
    }

    downloadingVersion?.let { version ->
        DownloadProgressDialog(
            title = stringResource(R.string.module_downloading, module?.name ?: moduleId),
            message = stringResource(
                R.string.repository_install_version_confirm,
                version.version,
                version.versionCode,
            ),
            progress = downloadProgress,
            onCancel = {
                downloadHandle?.cancel()
                downloadHandle = null
                downloadingVersion = null
            },
        )
    }
}

@Composable
private fun RepositoryNotice(title: String, message: String, error: Boolean) {
    val extendedColors = LocalYukiExtendedColors.current
    RepositoryCard(
        containerColor = if (error) extendedColors.dangerContainer else extendedColors.infoContainer,
        contentColor = if (error) extendedColors.onDangerContainer else extendedColors.onInfoContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
            CouiIcon(
                imageVector = if (error) CouiIcons.Filled.Info else CouiIcons.Filled.ShieldCheck,
                contentDescription = null,
                tint = if (error) extendedColors.danger else extendedColors.info,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(message, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun RepositoryLinkButton(
    label: String,
    icon: ImageVector,
    url: String,
    open: (String) -> Unit,
) {
    RepositoryOutlinedButton(
        onClick = { open(url) },
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
    ) {
        CouiIcon(modifier = Modifier.size(16.dp), imageVector = icon, contentDescription = null)
        Spacer(Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun VersionCard(
    version: RepositoryModuleVersion,
    isDeclared: Boolean,
    isInstalled: Boolean,
    isScript: Boolean,
    actionAvailable: Boolean,
    onInstall: () -> Unit,
) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val couiColors = CouiTheme.colorScheme
    val extendedColors = LocalYukiExtendedColors.current
    RepositoryCard(
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    itemVerticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = version.version.ifBlank { version.versionCode.toString() },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = couiColors.onSurface,
                    )
                    if (isDeclared) {
                        YukiBadge(text = stringResource(R.string.repository_current_release))
                    }
                    if (isInstalled) {
                        YukiBadge(
                            text = stringResource(R.string.repository_installed),
                            containerColor = extendedColors.successContainer,
                            contentColor = extendedColors.onSuccessContainer,
                        )
                    }
                }
                Text(
                    text = "versionCode ${version.versionCode}",
                    style = MaterialTheme.typography.labelSmall,
                    color = couiColors.onSurfaceVariant,
                )
                version.assetName?.takeIf { it.isNotBlank() }?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.labelSmall,
                        color = couiColors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                version.size?.let {
                    Text(
                        text = Formatter.formatFileSize(context, it),
                        style = MaterialTheme.typography.labelSmall,
                        color = couiColors.onSurfaceVariant,
                    )
                }
                version.changelogUrl?.takeIf(RegistryUrls::isWebUrl)?.let { url ->
                    Spacer(Modifier.height(2.dp))
                    RepositoryOutlinedButton(
                        onClick = { uriHandler.openUri(url) },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.module_changelog),
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                }
            }
            if (actionAvailable) {
                Spacer(Modifier.width(10.dp))
                RepositoryButton(
                    onClick = onInstall,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                ) {
                    Text(
                        text = if (isScript) stringResource(R.string.script_run)
                        else if (isInstalled) stringResource(R.string.repository_reinstall)
                        else stringResource(R.string.install),
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            }
        }
    }
}
