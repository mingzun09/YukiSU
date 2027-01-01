package org.rouyashiki.yukisu.ui.screen.scriptrun
import org.rouyashiki.yukisu.ui.kit.YukiLoadingIndicator

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import org.rouyashiki.yukisu.R
import org.rouyashiki.yukisu.data.script.ScriptParam
import org.rouyashiki.yukisu.ui.component.YukiIcon
import org.rouyashiki.yukisu.ui.kit.YukiButton
import org.rouyashiki.yukisu.ui.kit.YukiButtonStyle
import org.rouyashiki.yukisu.ui.kit.YukiCard
import org.rouyashiki.yukisu.ui.kit.YukiCardVariant
import org.rouyashiki.yukisu.ui.kit.YukiCollapsibleTopAppBar
import org.rouyashiki.yukisu.ui.kit.YukiItemPosition
import org.rouyashiki.yukisu.ui.kit.YukiMenuEntry
import org.rouyashiki.yukisu.ui.kit.YukiMenuItem
import org.rouyashiki.yukisu.ui.kit.YukiPageScaffold
import org.rouyashiki.yukisu.ui.kit.YukiSwitchItem
import org.rouyashiki.yukisu.ui.kit.YukiTextField
import org.rouyashiki.yukisu.ui.kit.YukiTopBarBackButton
import org.rouyashiki.yukisu.ui.kit.rememberYukiAppBarScrollBehavior
import org.rouyashiki.yukisu.ui.kit.rememberYukiCompensatedPadding
import org.rouyashiki.yukisu.ui.kit.yukiVerticalScroll
import org.rouyashiki.yukisu.ui.motion.YukiExpandArrow
import org.rouyashiki.yukisu.ui.motion.YukiExpandableContent
import org.rouyashiki.yukisu.ui.motion.yukiExpansionSemantics
import org.rouyashiki.yukisu.ui.util.ShellHighlightColors
import org.rouyashiki.yukisu.ui.util.rememberShellHighlight

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ScriptRunContent(state: ScriptRunUiState, actions: ScriptRunActions) {
    val context = LocalContext.current
    val scrollState = rememberScrollState()
    val scrollBehavior = rememberYukiAppBarScrollBehavior(scrollState)
    YukiPageScaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        imeAvoidance = true,
        topBar = {
            YukiCollapsibleTopAppBar(
                title = stringResource(R.string.script_run_title),
                navigationIcon = { YukiTopBarBackButton(onBack = actions.onBack) },
                scrollBehavior = scrollBehavior,
            )
        },
        contentWindowInsets = WindowInsets.safeDrawing,
    ) { padding ->
        val contentPadding = rememberYukiCompensatedPadding(scrollBehavior, padding)
        Column(
            Modifier
                .fillMaxSize()
                .yukiVerticalScroll(scrollState, scrollBehavior = scrollBehavior)
                .padding(contentPadding)
                .consumeWindowInsets(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            val prepared = state.prepared
            when {
                state.phase == ScriptRunPhase.FAILED -> {
                    Text(stringResource(R.string.script_error_title), color = MaterialTheme.colorScheme.error)
                    Text(state.error.orEmpty())
                }
                prepared == null -> {
                    YukiLoadingIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
                    Text(stringResource(R.string.script_preparing))
                }
                else -> {
                    YukiCard(
                        variant = YukiCardVariant.Filled,
                        contentPadding = PaddingValues(16.dp),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            val manifest = prepared.manifest
                            Text(manifest.name, style = MaterialTheme.typography.titleLarge)
                            Text(scriptSubtitle(manifest.id, manifest.version, manifest.versionCode))
                            if (manifest.author.isNotBlank()) Text(manifest.author)
                            if (manifest.description.isNotBlank()) Text(manifest.description)
                            Text(stringResource(R.string.script_notice))
                            Text(lastRunText(context, state.lastRun), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    if (prepared.params.params.isNotEmpty()) {
                        Text(stringResource(R.string.script_params), style = MaterialTheme.typography.titleMedium)
                        prepared.params.params.forEach { param ->
                            val value = state.values[param.key] ?: param.defaultValue
                            val error = state.errors[param.key]
                            when (param) {
                                is ScriptParam.Bool -> YukiCard(variant = YukiCardVariant.Filled) {
                                    YukiSwitchItem(
                                        title = param.label,
                                        summary = param.description,
                                        checked = value == "true",
                                        position = YukiItemPosition.Only,
                                        onCheckedChange = { actions.onValueChange(param.key, it.toString()) },
                                    )
                                }
                                is ScriptParam.Choice -> {
                                    val selectedLabel = param.options.firstOrNull { it.value == value }
                                        ?.let { it.label ?: it.value } ?: value
                                    YukiCard(variant = YukiCardVariant.Filled) {
                                        YukiMenuItem(
                                            title = param.label,
                                            subtitle = param.description,
                                            selectedLabel = selectedLabel,
                                            entries = param.options.map { option ->
                                                YukiMenuEntry(
                                                    value = option.value,
                                                    title = option.label ?: option.value,
                                                    selected = option.value == value,
                                                )
                                            },
                                            position = YukiItemPosition.Only,
                                            onSelect = { actions.onValueChange(param.key, it) },
                                        )
                                    }
                                    error?.let { Text(paramErrorText(param, it), color = MaterialTheme.colorScheme.error) }
                                }
                                is ScriptParam.Text, is ScriptParam.Integer -> Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    YukiTextField(
                                        value = value,
                                        onValueChange = { actions.onValueChange(param.key, it) },
                                        title = param.label,
                                        modifier = Modifier.fillMaxWidth(),
                                        singleLine = true,
                                        isError = error != null,
                                        supportingText = {
                                            if (error != null) Text(paramErrorText(param, error))
                                            else param.description?.let { Text(it) }
                                        },
                                        keyboardOptions = if (param is ScriptParam.Integer) {
                                            KeyboardOptions(keyboardType = integerKeyboardType(param))
                                        } else {
                                            KeyboardOptions.Default
                                        },
                                    )
                                    if (error != null) {
                                        Text(
                                            text = paramErrorText(param, error),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.error,
                                        )
                                    } else {
                                        param.description?.takeIf { it.isNotBlank() }?.let { desc ->
                                            Text(
                                                text = desc,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    var expanded by rememberSaveable { mutableStateOf(false) }
                    YukiCard(
                        variant = YukiCardVariant.Outlined,
                        onClick = { expanded = !expanded },
                        modifier = Modifier.yukiExpansionSemantics(expanded),
                        contentPadding = PaddingValues(16.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(stringResource(R.string.script_source))
                                if (prepared.actionSourceTruncated) Text(stringResource(R.string.script_source_truncated))
                            }
                            YukiExpandArrow(expanded = expanded)
                        }
                    }
                    YukiExpandableContent(visible = expanded, large = true) {
                        val highlighted = rememberShellHighlight(
                            prepared.actionSource,
                            ShellHighlightColors.forBackground(MaterialTheme.colorScheme.surface),
                        )
                        SelectionContainer {
                            Text(
                                highlighted,
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                fontFamily = FontFamily.Monospace,
                                style = MaterialTheme.typography.bodySmall,
                                softWrap = false,
                            )
                        }
                    }
                    YukiButton(
                        onClick = actions.onRun,
                        enabled = state.canRun,
                        modifier = Modifier.fillMaxWidth(),
                        style = YukiButtonStyle.Primary,
                    ) {
                        YukiIcon(Icons.Filled.PlayArrow, null)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.script_run))
                    }
                }
            }
            if (state.offerInstall && state.phase != ScriptRunPhase.PREPARING) {
                Text(stringResource(R.string.script_local_notice))
                YukiButton(
                    onClick = actions.onInstallAsModule,
                    style = YukiButtonStyle.Secondary,
                ) {
                    Text(stringResource(R.string.script_install_anyway))
                }
            }
        }
    }
}
