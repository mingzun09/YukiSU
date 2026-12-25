package org.rouyashiki.yukisu.ui.screen

import android.content.ClipData
import android.content.ClipboardManager
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.getSystemService
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.generated.destinations.TemplateEditorScreenDestination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import com.ramcosta.composedestinations.result.ResultRecipient
import com.ramcosta.composedestinations.result.getOr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.rouyashiki.yukisu.Natives
import org.rouyashiki.yukisu.R
import org.rouyashiki.yukisu.ui.component.YukiIcon
import org.rouyashiki.yukisu.ui.component.YukiPullToRefreshBox
import org.rouyashiki.yukisu.ui.kit.YukiBadge
import org.rouyashiki.yukisu.ui.kit.YukiCard
import org.rouyashiki.yukisu.ui.kit.YukiCardVariant
import org.rouyashiki.yukisu.ui.kit.YukiCollapsibleTopAppBar
import org.rouyashiki.yukisu.ui.kit.YukiDropdownMenu
import org.rouyashiki.yukisu.ui.kit.YukiFab
import org.rouyashiki.yukisu.ui.kit.YukiMenuEntry
import org.rouyashiki.yukisu.ui.kit.YukiPageScaffold
import org.rouyashiki.yukisu.ui.kit.YukiTopBarBackButton
import org.rouyashiki.yukisu.ui.kit.YukiTopBarIconButton
import org.rouyashiki.yukisu.ui.kit.rememberYukiAppBarScrollBehavior
import org.rouyashiki.yukisu.ui.kit.rememberYukiCompensatedPadding
import org.rouyashiki.yukisu.ui.kit.rememberYukiLazyOverscroll
import org.rouyashiki.yukisu.ui.viewmodel.TemplateViewModel

private enum class TemplateOverflowAction { Import, Export }

@OptIn(ExperimentalMaterial3Api::class)
@Destination<RootGraph>
@Composable
fun AppProfileTemplateScreen(
    navigator: DestinationsNavigator,
    resultRecipient: ResultRecipient<TemplateEditorScreenDestination, Boolean>,
) {
    val viewModel = viewModel<TemplateViewModel>()
    val scope = rememberCoroutineScope()
    val resources = LocalResources.current
    val context = LocalContext.current
    val listState = rememberLazyListState()
    val scrollBehavior = rememberYukiAppBarScrollBehavior(listState)
    val overscroll = rememberYukiLazyOverscroll()

    LaunchedEffect(Unit) {
        if (viewModel.templateList.isEmpty()) {
            viewModel.fetchTemplates()
        }
    }

    resultRecipient.onNavResult { result ->
        if (result.getOr { false }) {
            scope.launch { viewModel.fetchTemplates() }
        }
    }

    val clipboardManager = context.getSystemService<ClipboardManager>()
    val showToast: (String) -> Unit = { msg ->
        scope.launch(Dispatchers.Main) {
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        }
    }

    YukiPageScaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            var showDropdown by remember { mutableStateOf(false) }
            YukiCollapsibleTopAppBar(
                title = stringResource(R.string.settings_profile_template),
                navigationIcon = {
                    YukiTopBarBackButton(onBack = dropUnlessResumed { navigator.popBackStack() })
                },
                actions = {
                    YukiTopBarIconButton(
                        onClick = { scope.launch { viewModel.fetchTemplates(true) } },
                        icon = Icons.Filled.Sync,
                        contentDescription = stringResource(id = R.string.app_profile_template_sync),
                    )
                    Box {
                        YukiTopBarIconButton(
                            onClick = { showDropdown = true },
                            icon = Icons.Filled.Archive,
                            contentDescription = stringResource(id = R.string.app_profile_import_export),
                        )
                        YukiDropdownMenu(
                            expanded = showDropdown,
                            onDismissRequest = { showDropdown = false },
                            items = listOf(
                                YukiMenuEntry(
                                    TemplateOverflowAction.Import,
                                    stringResource(id = R.string.app_profile_import_from_clipboard),
                                ),
                                YukiMenuEntry(
                                    TemplateOverflowAction.Export,
                                    stringResource(id = R.string.app_profile_export_to_clipboard),
                                ),
                            ),
                            onItemClick = { clicked ->
                                showDropdown = false
                                when (clicked.value) {
                                    TemplateOverflowAction.Import -> scope.launch {
                                        val clipboardText = clipboardManager?.primaryClip?.getItemAt(0)?.text?.toString()
                                        if (clipboardText.isNullOrEmpty()) {
                                            showToast(resources.getString(R.string.app_profile_template_import_empty))
                                            return@launch
                                        }
                                        viewModel.importTemplates(
                                            clipboardText,
                                            {
                                                showToast(resources.getString(R.string.app_profile_template_import_success))
                                                viewModel.fetchTemplates(false)
                                            },
                                            showToast,
                                        )
                                    }
                                    TemplateOverflowAction.Export -> scope.launch {
                                        viewModel.exportTemplates(
                                            { showToast(resources.getString(R.string.app_profile_template_export_empty)) },
                                        ) { text ->
                                            clipboardManager?.setPrimaryClip(ClipData.newPlainText("", text))
                                        }
                                    }
                                }
                            },
                        )
                    }
                },
                scrollBehavior = scrollBehavior,
            )
        },
        floatingActionButton = {
            YukiFab(
                onClick = {
                    navigator.navigate(
                        TemplateEditorScreenDestination(
                            TemplateViewModel.TemplateInfo(
                                flags = if (Natives.isDefaultNoNewPrivsEnabled()) Natives.FLAG_KSU_NO_NEW_PRIVS else 0L,
                            ),
                            false,
                        ),
                    )
                },
            ) {
                YukiIcon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = stringResource(id = R.string.app_profile_template_create),
                    tint = Color.White,
                )
            }
        },
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
    ) { innerPadding ->
        val contentPadding = rememberYukiCompensatedPadding(scrollBehavior, innerPadding)
        YukiPullToRefreshBox(
            modifier = Modifier.fillMaxSize(),
            isRefreshing = viewModel.isRefreshing,
            onRefresh = { scope.launch { viewModel.fetchTemplates(sync = true) } },
        ) {
            LazyColumn(
                state = listState,
                overscrollEffect = overscroll,
                modifier = Modifier
                    .fillMaxSize()
                    .consumeWindowInsets(innerPadding),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = contentPadding.calculateTopPadding() + 12.dp,
                    bottom = contentPadding.calculateBottomPadding() + 96.dp,
                ),
            ) {
                items(
                    items = viewModel.templateList,
                    key = { template -> template.id },
                ) { template ->
                    TemplateItem(
                        navigator = navigator,
                        template = template,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TemplateItem(
    navigator: DestinationsNavigator,
    template: TemplateViewModel.TemplateInfo,
) {
    YukiCard(
        variant = YukiCardVariant.Filled,
        onClick = { navigator.navigate(TemplateEditorScreenDestination(template, !template.local)) },
        contentPadding = PaddingValues(16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = template.name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = "${template.id}${if (template.author.isEmpty()) "" else "@${template.author}"}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (template.description.isNotBlank()) {
                Text(
                    text = template.description,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            Spacer(Modifier.height(4.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                LabelText(label = "UID: ${template.uid}")
                LabelText(label = "GID: ${template.gid}")
                LabelText(label = template.context)
                LabelText(label = if (template.local) "local" else "remote")
            }
        }
    }
}

@Composable
fun LabelText(label: String) {
    YukiBadge(text = label)
}
