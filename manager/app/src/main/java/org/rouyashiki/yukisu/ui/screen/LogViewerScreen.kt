package org.rouyashiki.yukisu.ui.screen

import android.content.Context
import android.os.Process.myUid
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.rouyashiki.yukisu.R
import org.rouyashiki.yukisu.ui.component.ConfirmResult
import org.rouyashiki.yukisu.ui.component.YukiIcon
import org.rouyashiki.yukisu.ui.component.rememberConfirmDialog
import org.rouyashiki.yukisu.ui.component.rememberLoadingDialog
import org.rouyashiki.yukisu.ui.kit.YukiBadge
import org.rouyashiki.yukisu.ui.kit.YukiBottomSheet
import org.rouyashiki.yukisu.ui.kit.YukiButton
import org.rouyashiki.yukisu.ui.kit.YukiButtonStyle
import org.rouyashiki.yukisu.ui.kit.YukiCard
import org.rouyashiki.yukisu.ui.kit.YukiCardVariant
import org.rouyashiki.yukisu.ui.kit.YukiChipTabOption
import org.rouyashiki.yukisu.ui.kit.YukiChipTabRow
import org.rouyashiki.yukisu.ui.kit.YukiCompactTopAppBar
import org.rouyashiki.yukisu.ui.kit.YukiItemPosition
import org.rouyashiki.yukisu.ui.kit.YukiMenuEntry
import org.rouyashiki.yukisu.ui.kit.YukiMenuItem
import org.rouyashiki.yukisu.ui.kit.YukiLoadingIndicator
import org.rouyashiki.yukisu.ui.kit.YukiPageScaffold
import org.rouyashiki.yukisu.ui.kit.YukiSection
import org.rouyashiki.yukisu.ui.kit.YukiSectionDivider
import org.rouyashiki.yukisu.ui.kit.YukiSwitchItem
import org.rouyashiki.yukisu.ui.kit.YukiTextField
import org.rouyashiki.yukisu.ui.kit.YukiTopBarBackButton
import org.rouyashiki.yukisu.ui.kit.YukiTopBarIconButton
import org.rouyashiki.yukisu.ui.kit.rememberYukiLazyOverscroll
import org.rouyashiki.yukisu.ui.motion.YukiExpandArrow
import org.rouyashiki.yukisu.ui.motion.YukiExpandableContent
import org.rouyashiki.yukisu.ui.motion.yukiAnimateContentSize
import org.rouyashiki.yukisu.ui.motion.yukiExpansionSemantics
import org.rouyashiki.yukisu.ui.util.LocalSnackbarHost
import org.rouyashiki.yukisu.ui.util.getRootShell
import org.rouyashiki.yukisu.ui.util.runCmd
import org.rouyashiki.yukisu.ui.util.shellArg

private val SPACING_SMALL = 4.dp
private val SPACING_MEDIUM = 8.dp
private val SPACING_LARGE = 16.dp

private const val PAGE_SIZE = 10000
private const val MAX_TOTAL_LOGS = 100000

private const val DEFAULT_LOG_PATH = ""

data class LogEntry(
    val timestamp: String,
    val type: LogType,
    val uid: String,
    val comm: String,
    val details: String,
    val pid: String,
    val rawLine: String,
    val isViewerSelfNoise: Boolean = false,
    val isCurrentManagerCommand: Boolean = false,
)

data class LogPageInfo(
    val currentPage: Int = 0,
    val totalPages: Int = 0,
    val totalLogs: Int = 0,
    val hasMore: Boolean = false,
    val currentFileName: String = "",
)

enum class LogType(val displayName: String, val color: Color) {
    ROOT_EXECVE("ROOT_EXECVE", Color(0xFF3F51B5)),
    SUCOMPAT("SUCOMPAT", Color(0xFF009688)),
    IOCTL_GRANT_ROOT("IOCTL_GRANT_ROOT", Color(0xFF8BC34A)),
    DAEMON_EVENT("DAEMON_EVENT", Color(0xFF795548)),
    DROPPED("DROPPED", Color(0xFFE53935)),
    UNKNOWN("UNKNOWN", Color(0xFF757575)),
}

enum class LogExclType(val displayName: String, val color: Color) {
    CURRENT_APP("Current app", Color(0xFF9E9E9E)),
    LOG_VIEWER_SELF_REFRESH("Log viewer self-refresh", Color(0xFF607D8B)),
}

private fun saveExcludedSubTypes(context: Context, types: Set<LogExclType>) {
    val prefs = context.getSharedPreferences("sulog", Context.MODE_PRIVATE)
    val nameSet = types.map { it.name }.toSet()
    prefs.edit {
        putStringSet("excluded_subtypes", nameSet)
        putInt("excluded_subtypes_version", 1)
    }
}

private fun loadExcludedSubTypes(context: Context): Set<LogExclType> {
    val prefs = context.getSharedPreferences("sulog", Context.MODE_PRIVATE)
    val nameSet = prefs.getStringSet("excluded_subtypes", emptySet()) ?: emptySet()
    val loaded = nameSet.mapNotNull { name ->
        LogExclType.entries.firstOrNull { it.name == name }
    }.toSet()
    val prefsVersion = prefs.getInt("excluded_subtypes_version", 0)
    return if (prefsVersion < 1) {
        loaded + LogExclType.LOG_VIEWER_SELF_REFRESH
    } else {
        loaded
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Destination<RootGraph>
@Composable
fun LogViewerScreen(navigator: DestinationsNavigator) {
    val snackBarHost = LocalSnackbarHost.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var logEntries by remember { mutableStateOf<List<LogEntry>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    var filterType by rememberSaveable { mutableStateOf<LogType?>(null) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var showSearchBar by rememberSaveable { mutableStateOf(false) }
    var pageInfo by remember { mutableStateOf(LogPageInfo()) }
    var lastLogFileHash by remember { mutableStateOf("") }
    var currentLogPath by remember { mutableStateOf(DEFAULT_LOG_PATH) }
    var activeLogPath by remember { mutableStateOf(DEFAULT_LOG_PATH) }
    var logSources by remember { mutableStateOf<List<SulogLogSource>>(emptyList()) }
    val currentUid = remember { myUid().toString() }

    val initialExcluded = remember {
        loadExcludedSubTypes(context)
    }

    var excludedSubTypes by rememberSaveable { mutableStateOf(initialExcluded) }

    LaunchedEffect(excludedSubTypes) {
        saveExcludedSubTypes(context, excludedSubTypes)
    }

    val filteredEntries = remember(
        logEntries, filterType, searchQuery, excludedSubTypes,
    ) {
        logEntries.filter { entry ->
            val matchesSearch = searchQuery.isEmpty() ||
                entry.comm.contains(searchQuery, ignoreCase = true) ||
                entry.details.contains(searchQuery, ignoreCase = true) ||
                entry.uid.contains(searchQuery, ignoreCase = true) ||
                entry.rawLine.contains(searchQuery, ignoreCase = true)

            if (
                LogExclType.CURRENT_APP in excludedSubTypes &&
                (entry.uid == currentUid || entry.isCurrentManagerCommand)
            ) {
                return@filter false
            }

            if (LogExclType.LOG_VIEWER_SELF_REFRESH in excludedSubTypes && entry.isViewerSelfNoise) {
                return@filter false
            }

            val matchesFilter = filterType == null || entry.type == filterType
            matchesFilter && matchesSearch
        }
    }
    val currentCleanAction = remember(currentLogPath, activeLogPath) {
        if (currentLogPath.isBlank()) {
            SulogLogSourceCleanAction.Clear
        } else {
            resolveSulogSourceCleanAction(currentLogPath, activeLogPath)
        }
    }
    val currentManageTitle = stringResource(
        if (currentCleanAction == SulogLogSourceCleanAction.Clear) {
            R.string.log_viewer_clear_logs
        } else {
            R.string.log_viewer_delete_log
        },
    )
    val currentManageConfirmMessage = stringResource(
        if (currentCleanAction == SulogLogSourceCleanAction.Clear) {
            R.string.log_viewer_clear_logs_confirm
        } else {
            R.string.log_viewer_delete_log_confirm
        },
    )
    val currentManageSuccessMessage = stringResource(
        if (currentCleanAction == SulogLogSourceCleanAction.Clear) {
            R.string.log_viewer_logs_cleared
        } else {
            R.string.log_viewer_log_deleted
        },
    )

    val loadingDialog = rememberLoadingDialog()
    val confirmDialog = rememberConfirmDialog()

    val loadPage: (Int, Boolean) -> Unit = { page, forceRefresh ->
        scope.launch {
            if (isLoading) return@launch

            isLoading = true
            try {
                loadLogsWithPagination(
                    page,
                    forceRefresh,
                    lastLogFileHash,
                    currentLogPath,
                    activeLogPath,
                ) { entries, newPageInfo, newHash, newPath, newSources, newActivePath ->
                    logEntries = if (page == 0 || forceRefresh) {
                        entries
                    } else {
                        logEntries + entries
                    }
                    pageInfo = newPageInfo
                    lastLogFileHash = newHash
                    currentLogPath = newPath
                    logSources = newSources
                    activeLogPath = newActivePath
                }
            } finally {
                isLoading = false
            }
        }
    }

    val onManualRefresh: () -> Unit = {
        loadPage(0, true)
    }

    val loadNextPage: () -> Unit = {
        if (pageInfo.hasMore && !isLoading) {
            loadPage(pageInfo.currentPage + 1, false)
        }
    }

    LaunchedEffect(Unit) {
        while (true) {
            delay(5_000)
            if (!isLoading) {
                scope.launch {
                    val hasNewLogs = checkForNewLogs(lastLogFileHash, currentLogPath, activeLogPath)
                    if (hasNewLogs) {
                        loadPage(0, true)
                    }
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        loadPage(0, true)
    }

    YukiPageScaffold(
        topBar = {
            LogViewerTopBar(
                onBackClick = { navigator.navigateUp() },
                showSearchBar = showSearchBar,
                searchQuery = searchQuery,
                onSearchQueryChange = { searchQuery = it },
                onSearchToggle = { showSearchBar = !showSearchBar },
                onRefresh = onManualRefresh,
                canManageLogs = currentLogPath.isNotBlank(),
                manageLogsTitle = currentManageTitle,
                onClearLogs = {
                    scope.launch {
                        if (currentLogPath.isBlank()) return@launch
                        val result = confirmDialog.awaitConfirm(
                            title = currentManageTitle,
                            content = currentManageConfirmMessage,
                        )
                        if (result == ConfirmResult.Confirmed) {
                            loadingDialog.withLoading {
                                when (currentCleanAction) {
                                    SulogLogSourceCleanAction.Clear -> clearLogs(currentLogPath)
                                    SulogLogSourceCleanAction.Delete -> deleteLogs(currentLogPath)
                                }
                                loadPage(0, true)
                            }
                            snackBarHost.showSnackbar(currentManageSuccessMessage)
                        }
                    }
                },
            )
        },
        imeAvoidance = true,
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .consumeWindowInsets(paddingValues),
        ) {
            LogControlPanel(
                filterType = filterType,
                onFilterTypeSelected = { filterType = it },
                logCount = filteredEntries.size,
                totalCount = logEntries.size,
                pageInfo = pageInfo,
                logSources = logSources,
                currentLogPath = currentLogPath,
                onLogSourceSelected = { path ->
                    currentLogPath = path
                    loadPage(0, true)
                },
                excludedSubTypes = excludedSubTypes,
                onExcludeToggle = { excl ->
                    excludedSubTypes = if (excl in excludedSubTypes) {
                        excludedSubTypes - excl
                    } else {
                        excludedSubTypes + excl
                    }
                },
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) {
                if (isLoading && logEntries.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        YukiLoadingIndicator()
                    }
                } else if (filteredEntries.isEmpty()) {
                    EmptyLogState(
                        hasLogs = logEntries.isNotEmpty(),
                        onRefresh = onManualRefresh,
                    )
                } else {
                    LogList(
                        entries = filteredEntries,
                        pageInfo = pageInfo,
                        isLoading = isLoading,
                        onLoadMore = loadNextPage,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LogControlPanel(
    filterType: LogType?,
    onFilterTypeSelected: (LogType?) -> Unit,
    logCount: Int,
    totalCount: Int,
    pageInfo: LogPageInfo,
    logSources: List<SulogLogSource>,
    currentLogPath: String,
    onLogSourceSelected: (String) -> Unit,
    excludedSubTypes: Set<LogExclType>,
    onExcludeToggle: (LogExclType) -> Unit,
) {
    val showFilterSheet = rememberSaveable { mutableStateOf(false) }
    var controlsExpanded by rememberSaveable { mutableStateOf(false) }
    val selectedSource = remember(logSources, currentLogPath) {
        resolveSelectedSulogSource(logSources, currentLogPath, currentLogPath)
    }
    val activeFilterCount = (if (filterType != null) 1 else 0) + excludedSubTypes.size
    val excludedLabels = excludedSubTypes.map { excl ->
        when (excl) {
            LogExclType.CURRENT_APP -> stringResource(R.string.log_viewer_exclude_current_app)
            LogExclType.LOG_VIEWER_SELF_REFRESH -> stringResource(R.string.log_viewer_exclude_viewer_refresh)
        }
    }
    val selectedSourceLabel = selectedSource.displayName.ifBlank {
        stringResource(R.string.log_viewer_no_logs)
    }
    val summaryParts = buildList {
        add(stringResource(R.string.log_viewer_showing_entries, logCount, totalCount))
        if (pageInfo.totalPages > 0) {
            add(
                stringResource(
                    R.string.log_viewer_page_info_compact,
                    pageInfo.currentPage + 1,
                    pageInfo.totalPages,
                ),
            )
        }
        if (logSources.isNotEmpty()) {
            add(stringResource(R.string.log_viewer_file_count, logSources.size))
        }
        if (activeFilterCount > 0) {
            add(stringResource(R.string.log_viewer_filters_with_count, activeFilterCount))
        }
    }

    YukiCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = SPACING_LARGE, vertical = SPACING_MEDIUM),
        variant = YukiCardVariant.Filled,
        contentPadding = PaddingValues(SPACING_LARGE),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(SPACING_MEDIUM)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(SPACING_MEDIUM),
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .yukiExpansionSemantics(controlsExpanded)
                        .clickable { controlsExpanded = !controlsExpanded },
                    verticalArrangement = Arrangement.spacedBy(SPACING_SMALL),
                ) {
                    Text(
                        text = selectedSourceLabel,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = summaryParts.joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(SPACING_SMALL),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    FilledTonalIconButton(onClick = { showFilterSheet.value = true }) {
                        BadgedBox(
                            badge = {
                                if (activeFilterCount > 0) {
                                    Badge {
                                        Text(if (activeFilterCount > 9) "9+" else activeFilterCount.toString())
                                    }
                                }
                            },
                        ) {
                            YukiIcon(
                                imageVector = Icons.Filled.Tune,
                                contentDescription = stringResource(R.string.log_viewer_filters),
                            )
                        }
                    }

                    FilledTonalIconButton(
                        onClick = { controlsExpanded = !controlsExpanded },
                        modifier = Modifier.yukiExpansionSemantics(controlsExpanded),
                    ) {
                        YukiExpandArrow(
                            expanded = controlsExpanded,
                            contentDescription = stringResource(
                                if (controlsExpanded) {
                                    R.string.collapse_menu
                                } else {
                                    R.string.expand_menu
                                },
                            ),
                        )
                    }
                }
            }

            YukiExpandableContent(
                visible = controlsExpanded,
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(SPACING_MEDIUM),
                ) {
                    if (logSources.isNotEmpty()) {
                        val latestSuffix = stringResource(R.string.log_viewer_latest_file)
                        val entries = logSources.mapIndexed { index, source ->
                            YukiMenuEntry(
                                value = source.path,
                                title = if (index == 0) {
                                    "${source.displayName} ($latestSuffix)"
                                } else {
                                    source.displayName
                                },
                                selected = source.path == currentLogPath,
                            )
                        }
                        YukiMenuItem(
                            title = stringResource(R.string.log_viewer_select_file),
                            entries = entries,
                            selectedLabel = selectedSourceLabel,
                            enabled = logSources.isNotEmpty(),
                            position = YukiItemPosition.Only,
                            onSelect = onLogSourceSelected,
                        )
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(SPACING_MEDIUM),
                        verticalArrangement = Arrangement.spacedBy(SPACING_SMALL),
                    ) {
                        YukiBadge(
                            text = stringResource(
                                R.string.log_viewer_filter_summary,
                                filterType?.displayName ?: stringResource(R.string.log_viewer_all_types),
                            ),
                        )

                        if (excludedLabels.isNotEmpty()) {
                            YukiBadge(
                                text = stringResource(
                                    R.string.log_viewer_exclude_summary,
                                    excludedLabels.joinToString(),
                                ),
                            )
                        }

                        YukiBadge(
                            text = stringResource(R.string.log_viewer_showing_entries, logCount, totalCount),
                        )

                        if (pageInfo.totalPages > 0) {
                            YukiBadge(
                                text = stringResource(
                                    R.string.log_viewer_page_info_compact,
                                    pageInfo.currentPage + 1,
                                    pageInfo.totalPages,
                                ),
                            )
                        }

                        if (logSources.isNotEmpty()) {
                            YukiBadge(
                                text = stringResource(R.string.log_viewer_file_count, logSources.size),
                            )
                        }
                    }
                }
            }

            if (pageInfo.totalLogs >= MAX_TOTAL_LOGS) {
                Text(
                    text = stringResource(R.string.log_viewer_too_many_logs, MAX_TOTAL_LOGS),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }

    LogFilterBottomSheet(
        visible = showFilterSheet,
        filterType = filterType,
        onFilterTypeSelected = onFilterTypeSelected,
        excludedSubTypes = excludedSubTypes,
        onExcludeToggle = onExcludeToggle,
    )
}

private const val LOG_FILTER_ALL_KEY = "__ALL__"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LogFilterBottomSheet(
    visible: MutableState<Boolean>,
    filterType: LogType?,
    onFilterTypeSelected: (LogType?) -> Unit,
    excludedSubTypes: Set<LogExclType>,
    onExcludeToggle: (LogExclType) -> Unit,
) {
    val allLabel = stringResource(R.string.log_viewer_all_types)
    val typeOptions = buildList {
        add(YukiChipTabOption(key = LOG_FILTER_ALL_KEY, label = allLabel))
        LogType.entries.forEach { type ->
            add(
                YukiChipTabOption(
                    key = type.name,
                    label = type.displayName,
                    icon = {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(type.color, RoundedCornerShape(4.dp)),
                        )
                    },
                ),
            )
        }
    }

    YukiBottomSheet(
        visible = visible,
        title = stringResource(R.string.log_viewer_filter_options),
        scrollableContent = true,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(SPACING_MEDIUM),
        ) {
            Text(
                text = stringResource(R.string.log_viewer_filter_type),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = SPACING_LARGE),
            )
            YukiChipTabRow(
                items = typeOptions,
                selectedKey = filterType?.name ?: LOG_FILTER_ALL_KEY,
                onSelect = { key ->
                    if (key == LOG_FILTER_ALL_KEY) {
                        onFilterTypeSelected(null)
                    } else {
                        val chosen = LogType.entries.firstOrNull { it.name == key }
                        onFilterTypeSelected(if (filterType == chosen) null else chosen)
                    }
                },
            )

            YukiSection(title = stringResource(R.string.log_viewer_exclude_subtypes)) {
                LogExclType.entries.forEachIndexed { index, excl ->
                    if (index > 0) YukiSectionDivider()
                    val label = when (excl) {
                        LogExclType.CURRENT_APP -> stringResource(R.string.log_viewer_exclude_current_app)
                        LogExclType.LOG_VIEWER_SELF_REFRESH -> stringResource(R.string.log_viewer_exclude_viewer_refresh)
                    }
                    YukiSwitchItem(
                        title = label,
                        checked = excl in excludedSubTypes,
                        position = YukiItemPosition.of(index, LogExclType.entries.size),
                        onCheckedChange = { onExcludeToggle(excl) },
                    )
                }
            }
        }
    }
}

@Composable
private fun LogList(
    entries: List<LogEntry>,
    pageInfo: LogPageInfo,
    isLoading: Boolean,
    onLoadMore: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    val overscroll = rememberYukiLazyOverscroll()

    LazyColumn(
        state = listState,
        overscrollEffect = overscroll,
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = SPACING_LARGE, vertical = SPACING_MEDIUM),
        verticalArrangement = Arrangement.spacedBy(SPACING_SMALL),
    ) {
        itemsIndexed(
            items = entries,
            key = { index, entry -> "${index}_${entry.hashCode()}" },
        ) { _, entry ->
            LogEntryCard(entry = entry)
        }

        if (pageInfo.hasMore) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(SPACING_LARGE),
                    contentAlignment = Alignment.Center,
                ) {
                    if (isLoading) {
                        YukiLoadingIndicator(size = 24.dp)
                    } else {
                        YukiButton(
                            onClick = onLoadMore,
                            style = YukiButtonStyle.Tonal,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            YukiIcon(
                                imageVector = Icons.Filled.ExpandMore,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(SPACING_MEDIUM))
                            Text(stringResource(R.string.log_viewer_load_more))
                        }
                    }
                }
            }
        } else if (entries.isNotEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(SPACING_LARGE),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.log_viewer_all_logs_loaded),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun LogEntryCard(entry: LogEntry) {
    var expanded by remember { mutableStateOf(false) }

    YukiCard(
        modifier = Modifier
            .fillMaxWidth()
            .yukiAnimateContentSize()
            .yukiExpansionSemantics(expanded),
        variant = YukiCardVariant.Filled,
        onClick = { expanded = !expanded },
        contentPadding = PaddingValues(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(SPACING_MEDIUM),
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .background(entry.type.color, RoundedCornerShape(5.dp)),
                )
                Text(
                    text = entry.type.displayName,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
            Text(
                text = entry.timestamp,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Spacer(modifier = Modifier.height(SPACING_SMALL))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "UID: ${entry.uid}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "PID: ${entry.pid}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Text(
            text = entry.comm,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            maxLines = if (expanded) Int.MAX_VALUE else 1,
            overflow = TextOverflow.Ellipsis,
        )

        if (entry.details.isNotEmpty()) {
            Spacer(modifier = Modifier.height(SPACING_SMALL))
            Text(
                text = entry.details,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = if (expanded) Int.MAX_VALUE else 2,
                overflow = TextOverflow.Ellipsis,
            )
        }

        if (expanded) {
            Column {
                Spacer(modifier = Modifier.height(SPACING_MEDIUM))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(modifier = Modifier.height(SPACING_MEDIUM))
                Text(
                    text = stringResource(R.string.log_viewer_raw_log),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(modifier = Modifier.height(SPACING_SMALL))
                Text(
                    text = entry.rawLine,
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun EmptyLogState(
    hasLogs: Boolean,
    onRefresh: () -> Unit,
) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(SPACING_LARGE),
        ) {
            YukiIcon(
                imageVector = if (hasLogs) Icons.Filled.FilterList else Icons.Filled.Description,
                contentDescription = null,
                modifier = Modifier.size(64.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = stringResource(
                    if (hasLogs) R.string.log_viewer_no_matching_logs
                    else R.string.log_viewer_no_logs,
                ),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            YukiButton(onClick = onRefresh, style = YukiButtonStyle.Primary) {
                YukiIcon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(SPACING_MEDIUM))
                Text(stringResource(R.string.log_viewer_refresh))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LogViewerTopBar(
    onBackClick: () -> Unit,
    showSearchBar: Boolean,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onSearchToggle: () -> Unit,
    onRefresh: () -> Unit,
    canManageLogs: Boolean,
    manageLogsTitle: String,
    onClearLogs: () -> Unit,
) {
    Column {
        YukiCompactTopAppBar(
            title = {
                Text(
                    text = stringResource(R.string.log_viewer_title),
                    style = MaterialTheme.typography.titleLarge,
                )
            },
            navigationIcon = {
                YukiTopBarBackButton(
                    onBack = onBackClick,
                    contentDescription = stringResource(R.string.log_viewer_back),
                )
            },
            actions = {
                YukiTopBarIconButton(
                    onClick = onSearchToggle,
                    icon = if (showSearchBar) Icons.Filled.SearchOff else Icons.Filled.Search,
                    contentDescription = stringResource(R.string.log_viewer_search),
                )
                YukiTopBarIconButton(
                    onClick = onRefresh,
                    icon = Icons.Filled.Refresh,
                    contentDescription = stringResource(R.string.log_viewer_refresh),
                )
                YukiTopBarIconButton(
                    onClick = onClearLogs,
                    enabled = canManageLogs,
                    icon = Icons.Filled.DeleteSweep,
                    contentDescription = manageLogsTitle,
                )
            },
            windowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
        )

        YukiExpandableContent(
            visible = showSearchBar,
        ) {
            YukiTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = SPACING_LARGE, vertical = SPACING_MEDIUM),
                placeholder = stringResource(R.string.log_viewer_search_placeholder),
                leadingIcon = {
                    YukiIcon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = null,
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchQueryChange("") }) {
                            YukiIcon(
                                imageVector = Icons.Filled.Clear,
                                contentDescription = stringResource(R.string.log_viewer_clear_search),
                            )
                        }
                    }
                },
                singleLine = true,
            )
        }
    }
}

private suspend fun checkForNewLogs(
    lastHash: String,
    preferredPath: String,
    previousActivePath: String,
): Boolean {
    return withContext(Dispatchers.IO) {
        try {
            val shell = getRootShell()
            val sources = listSulogSources(shell)
            val activePath = readActiveSulogPath(shell)
            val source = resolveSelectedSulogSource(sources, preferredPath, activePath, previousActivePath)
            val currentHash = buildVisibleSulogSourceSignature(shell, sources, source, activePath)

            currentHash != lastHash
        } catch (_: Exception) {
            false
        }
    }
}

private suspend fun loadLogsWithPagination(
    page: Int,
    forceRefresh: Boolean,
    lastHash: String,
    preferredPath: String,
    previousActivePath: String,
    onLoaded: (List<LogEntry>, LogPageInfo, String, String, List<SulogLogSource>, String) -> Unit,
) {
    withContext(Dispatchers.IO) {
        try {
            val shell = getRootShell()
            val sources = listSulogSources(shell)
            val activePath = readActiveSulogPath(shell)
            val source = resolveSelectedSulogSource(sources, preferredPath, activePath, previousActivePath)
            val currentHash = buildVisibleSulogSourceSignature(shell, sources, source, activePath)
            val statPart = readSulogSourceStat(shell, source.path)

            if (source.path.isBlank() || statPart == "0 0") {
                withContext(Dispatchers.Main) {
                    onLoaded(emptyList(), LogPageInfo(), currentHash, DEFAULT_LOG_PATH, sources, activePath)
                }
                return@withContext
            }

            val quotedPath = shellArg(source.path)

            if (page == 0 && !forceRefresh && currentHash == lastHash && statPart != "0 0") {
                withContext(Dispatchers.Main) {
                    onLoaded(
                        emptyList(),
                        LogPageInfo(currentFileName = source.name),
                        currentHash,
                        source.path,
                        sources,
                        activePath,
                    )
                }
                return@withContext
            }

            val totalLinesResult = runCmd(shell, "wc -l < $quotedPath 2>/dev/null || echo '0'")
            val totalLines = totalLinesResult.trim().toIntOrNull() ?: 0

            if (totalLines == 0) {
                withContext(Dispatchers.Main) {
                    onLoaded(
                        emptyList(),
                        LogPageInfo(currentFileName = source.name),
                        currentHash,
                        source.path,
                        sources,
                        activePath,
                    )
                }
                return@withContext
            }

            val effectiveTotal = minOf(totalLines, MAX_TOTAL_LOGS)
            val totalPages = (effectiveTotal + PAGE_SIZE - 1) / PAGE_SIZE
            val retainedStartLine = totalLines - effectiveTotal + 1

            val endOffsetExclusive = effectiveTotal - page * PAGE_SIZE
            val startOffsetInclusive = maxOf(0, endOffsetExclusive - PAGE_SIZE)
            val startLine = retainedStartLine + startOffsetInclusive
            val endLine = retainedStartLine + endOffsetExclusive - 1

            if (startLine > endLine || startLine > totalLines) {
                withContext(Dispatchers.Main) {
                    onLoaded(
                        emptyList(),
                        LogPageInfo(
                            currentPage = page,
                            totalPages = totalPages,
                            totalLogs = effectiveTotal,
                            hasMore = false,
                            currentFileName = source.name,
                        ),
                        currentHash,
                        source.path,
                        sources,
                        activePath,
                    )
                }
                return@withContext
            }

            val result = runCmd(shell, "sed -n '${startLine},${endLine}p' $quotedPath 2>/dev/null || echo ''")
            val entries = parseLogEntries(
                logContent = result,
                useCurrentClockFallback = source.path == activePath,
            )

            val hasMore = page < totalPages - 1
            val pageInfo = LogPageInfo(
                currentPage = page,
                totalPages = totalPages,
                totalLogs = effectiveTotal,
                hasMore = hasMore,
                currentFileName = source.name,
            )

            withContext(Dispatchers.Main) {
                onLoaded(entries, pageInfo, currentHash, source.path, sources, activePath)
            }
        } catch (_: Exception) {
            withContext(Dispatchers.Main) {
                onLoaded(emptyList(), LogPageInfo(), lastHash, DEFAULT_LOG_PATH, emptyList(), DEFAULT_LOG_PATH)
            }
        }
    }
}

private suspend fun clearLogs(path: String) {
    withContext(Dispatchers.IO) {
        try {
            if (path.isBlank()) return@withContext
            val shell = getRootShell()
            runCmd(shell, ": > ${shellArg(path)}")
        } catch (_: Exception) {
        }
    }
}

private suspend fun deleteLogs(path: String) {
    withContext(Dispatchers.IO) {
        try {
            if (path.isBlank()) return@withContext
            val shell = getRootShell()
            runCmd(shell, "rm -f ${shellArg(path)}")
        } catch (_: Exception) {
        }
    }
}

private fun parseLogEntries(logContent: String, useCurrentClockFallback: Boolean): List<LogEntry> {
    return parseSulogEntries(logContent, useCurrentClockFallback).reversed()
}
