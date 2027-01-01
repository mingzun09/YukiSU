package org.rouyashiki.yukisu.ui.screen
import org.rouyashiki.yukisu.ui.kit.YukiLoadingIndicator

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.itos.coui.dialog.CouiDialogDefaults
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.rouyashiki.yukisu.R
import org.rouyashiki.yukisu.ui.component.ConfirmResult
import org.rouyashiki.yukisu.ui.component.YukiIcon
import org.rouyashiki.yukisu.ui.component.rememberConfirmDialog
import org.rouyashiki.yukisu.ui.kit.YukiButton
import org.rouyashiki.yukisu.ui.kit.YukiButtonStyle
import org.rouyashiki.yukisu.ui.kit.YukiCard
import org.rouyashiki.yukisu.ui.kit.YukiCardVariant
import org.rouyashiki.yukisu.ui.kit.YukiCollapsibleTopAppBar
import org.rouyashiki.yukisu.ui.kit.YukiDialog
import org.rouyashiki.yukisu.ui.kit.YukiFab
import org.rouyashiki.yukisu.ui.kit.YukiPageScaffold
import org.rouyashiki.yukisu.ui.kit.YukiTextField
import org.rouyashiki.yukisu.ui.kit.YukiTopBarBackButton
import org.rouyashiki.yukisu.ui.kit.YukiTopBarIconButton
import org.rouyashiki.yukisu.ui.kit.plus
import org.rouyashiki.yukisu.ui.kit.rememberYukiAppBarScrollBehavior
import org.rouyashiki.yukisu.ui.kit.rememberYukiCompensatedPadding
import org.rouyashiki.yukisu.ui.kit.rememberYukiLazyOverscroll
import org.rouyashiki.yukisu.ui.util.LocalSnackbarHost
import org.rouyashiki.yukisu.ui.util.addUmountPath
import org.rouyashiki.yukisu.ui.util.applyUmountConfigToKernel
import org.rouyashiki.yukisu.ui.util.clearCustomUmountPaths
import org.rouyashiki.yukisu.ui.util.listUmountPaths
import org.rouyashiki.yukisu.ui.util.removeUmountPath
import org.rouyashiki.yukisu.ui.util.saveUmountConfig

private val SPACING_SMALL = 3.dp
private val SPACING_MEDIUM = 8.dp
private val SPACING_LARGE = 16.dp

data class UmountPathEntry(
    val path: String,
    val flags: Int,
)

@OptIn(ExperimentalMaterial3Api::class)
@Destination<RootGraph>
@Composable
fun UmountManagerScreen(navigator: DestinationsNavigator) {
    val listState = rememberLazyListState()
    val scrollBehavior = rememberYukiAppBarScrollBehavior(listState)
    val overscroll = rememberYukiLazyOverscroll()
    val snackBarHost = LocalSnackbarHost.current
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    val confirmDialog = rememberConfirmDialog()

    var pathList by remember { mutableStateOf<List<UmountPathEntry>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    var showAddDialog by remember { mutableStateOf(false) }

    fun loadPaths() {
        scope.launch(Dispatchers.IO) {
            isLoading = true
            val result = listUmountPaths()
            val entries = parseUmountPaths(result)
            withContext(Dispatchers.Main) {
                pathList = entries
                isLoading = false
            }
        }
    }

    LaunchedEffect(Unit) {
        loadPaths()
    }

    AddUmountPathDialog(
        visible = showAddDialog,
        onDismiss = { showAddDialog = false },
        onConfirm = { path, flags ->
            showAddDialog = false

            scope.launch(Dispatchers.IO) {
                val success = addUmountPath(path, flags)
                withContext(Dispatchers.Main) {
                    if (success) {
                        saveUmountConfig()
                        snackBarHost.showSnackbar(
                            resources.getString(R.string.umount_path_added)
                        )
                        loadPaths()
                    } else {
                        snackBarHost.showSnackbar(
                            resources.getString(R.string.operation_failed)
                        )
                    }
                }
            }
        }
    )

    YukiPageScaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            YukiCollapsibleTopAppBar(
                title = stringResource(R.string.umount_path_manager),
                navigationIcon = { YukiTopBarBackButton(onBack = { navigator.navigateUp() }) },
                actions = {
                    YukiTopBarIconButton(
                        onClick = { loadPaths() },
                        icon = Icons.Filled.Refresh,
                        contentDescription = stringResource(R.string.refresh),
                    )
                },
                scrollBehavior = scrollBehavior,
            )
        },
        floatingActionButton = {
            YukiFab(onClick = { showAddDialog = true }) {
                YukiIcon(
                    Icons.Filled.Add,
                    contentDescription = stringResource(R.string.add_umount_path),
                    tint = Color.White,
                )
            }
        },
        contentWindowInsets = WindowInsets.safeDrawing.only(
            WindowInsetsSides.Top + WindowInsetsSides.Horizontal
        ),
    ) { paddingValues ->
        val contentPadding = rememberYukiCompensatedPadding(scrollBehavior, paddingValues)
        if (isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(contentPadding)
                    .consumeWindowInsets(paddingValues),
                contentAlignment = Alignment.Center,
            ) {
                YukiLoadingIndicator()
            }
        } else {
            LazyColumn(
                state = listState,
                overscrollEffect = overscroll,
                modifier = Modifier
                    .fillMaxSize()
                    .consumeWindowInsets(paddingValues),
                contentPadding = contentPadding.plus(
                    start = SPACING_LARGE,
                    end = SPACING_LARGE,
                    top = SPACING_MEDIUM,
                    bottom = 96.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(SPACING_MEDIUM),
            ) {
                item(key = "restart_notice") {
                    YukiCard(
                        modifier = Modifier.fillMaxWidth(),
                        variant = YukiCardVariant.Tonal,
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        contentPadding = PaddingValues(SPACING_LARGE),
                    ) {
                        YukiIcon(
                            imageVector = Icons.Filled.Info,
                            contentDescription = null,
                            tint = LocalContentColor.current,
                        )
                        Spacer(modifier = Modifier.height(SPACING_MEDIUM))
                        Text(
                            text = stringResource(R.string.umount_path_restart_notice),
                            style = MaterialTheme.typography.bodyMedium,
                            color = LocalContentColor.current,
                        )
                    }
                }

                items(pathList, key = { it.path }) { entry ->
                        UmountPathCard(
                            entry = entry,
                            onDelete = {
                                scope.launch(Dispatchers.IO) {
                                    val success = removeUmountPath(entry.path)
                                    withContext(Dispatchers.Main) {
                                        if (success) {
                                            snackBarHost.showSnackbar(
                                                resources.getString(R.string.umount_path_removed)
                                            )
                                            loadPaths()
                                        } else {
                                            snackBarHost.showSnackbar(
                                                resources.getString(R.string.operation_failed)
                                            )
                                        }
                                    }
                                }
                            }
                        )
                    }

                    item {
                        Spacer(modifier = Modifier.height(SPACING_MEDIUM))
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(SPACING_MEDIUM)
                        ) {
                            YukiButton(
                                style = YukiButtonStyle.Destructive,
                                onClick = {
                                    scope.launch {
                                        if (confirmDialog.awaitConfirm(
                                                title = resources.getString(R.string.confirm_action),
                                                content = resources.getString(R.string.confirm_clear_custom_paths)
                                            ) == ConfirmResult.Confirmed) {
                                            withContext(Dispatchers.IO) {
                                                val success = clearCustomUmountPaths()
                                                withContext(Dispatchers.Main) {
                                                    if (success) {
                                                        snackBarHost.showSnackbar(
                                                            resources.getString(R.string.custom_paths_cleared)
                                                        )
                                                        loadPaths()
                                                    } else {
                                                        snackBarHost.showSnackbar(
                                                            resources.getString(R.string.operation_failed)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                YukiIcon(Icons.Filled.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(SPACING_MEDIUM))
                                Text(stringResource(R.string.clear_custom_paths))
                            }

                            YukiButton(
                                style = YukiButtonStyle.Primary,
                                onClick = {
                                    scope.launch(Dispatchers.IO) {
                                        val success = applyUmountConfigToKernel()
                                        withContext(Dispatchers.Main) {
                                            if (success) {
                                                snackBarHost.showSnackbar(
                                                    resources.getString(R.string.config_applied)
                                                )
                                            } else {
                                                snackBarHost.showSnackbar(
                                                    resources.getString(R.string.operation_failed)
                                                )
                                            }
                                        }
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                YukiIcon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(SPACING_MEDIUM))
                                Text(stringResource(R.string.apply_config))
                            }
                        }
                    }
            }
        }
    }
}

@Composable
fun UmountPathCard(
    entry: UmountPathEntry,
    onDelete: () -> Unit
) {
    val confirmDialog = rememberConfirmDialog()
    val scope = rememberCoroutineScope()
    val resources = LocalResources.current

    YukiCard(
        modifier = Modifier.fillMaxWidth(),
        variant = YukiCardVariant.Filled,
        contentPadding = PaddingValues(SPACING_LARGE),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            YukiIcon(
                imageVector = Icons.Filled.Folder,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp)
            )

            Spacer(modifier = Modifier.width(SPACING_LARGE))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.path,
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(modifier = Modifier.height(SPACING_SMALL))
                Text(
                    text = buildString {
                        append(resources.getString(R.string.flags))
                        append(": ")
                        append(entry.flags.toUmountFlagName(resources))
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(
                onClick = {
                    scope.launch {
                        if (confirmDialog.awaitConfirm(
                                title = resources.getString(R.string.confirm_delete),
                                content = resources.getString(R.string.confirm_delete_umount_path, entry.path)
                            ) == ConfirmResult.Confirmed) {
                            onDelete()
                        }
                    }
                }
            ) {
                YukiIcon(
                    imageVector = Icons.Filled.Delete,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
fun AddUmountPathDialog(
    visible: Boolean = true,
    onDismiss: () -> Unit,
    onConfirm: (String, Int) -> Unit
) {
    var path by rememberSaveable { mutableStateOf("") }
    var flags by rememberSaveable { mutableStateOf("0") }

    YukiDialog(
        visible = visible,
        title = stringResource(R.string.add_umount_path),
        onDismissRequest = onDismiss,
        confirmText = stringResource(android.R.string.ok),
        confirmEnabled = path.isNotBlank(),
        onConfirm = {
            val flagsInt = flags.toIntOrNull() ?: 0
            onConfirm(path, flagsInt)
        },
        dismissText = stringResource(android.R.string.cancel),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = CouiDialogDefaults.contentPadding),
        ) {
            YukiTextField(
                value = path,
                onValueChange = { path = it },
                title = stringResource(R.string.mount_path),
                label = { Text(stringResource(R.string.mount_path)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )

            Spacer(modifier = Modifier.height(SPACING_MEDIUM))

            YukiTextField(
                value = flags,
                onValueChange = { flags = it },
                title = stringResource(R.string.umount_flags),
                label = { Text(stringResource(R.string.umount_flags)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                supportingText = { Text(stringResource(R.string.umount_flags_hint)) },
            )
        }
    }
}

private fun parseUmountPaths(output: String): List<UmountPathEntry> {
    return output.lineSequence()
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .mapNotNull { line ->
            val parts = line.split(Regex("\\s+"))
            if (parts.size < 2) return@mapNotNull null
            val path = parts[0]
            val flags = parts[1].toIntOrNull() ?: return@mapNotNull null
            if (!path.startsWith("/")) return@mapNotNull null
            UmountPathEntry(path = path, flags = flags)
        }
        .toList()
}

private fun Int.toUmountFlagName(resources: android.content.res.Resources): String {
    return when (this) {
        2 -> resources.getString(R.string.mnt_detach)
        else -> this.toString()
    }
}
