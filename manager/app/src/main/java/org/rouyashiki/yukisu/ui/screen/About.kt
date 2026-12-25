package org.rouyashiki.yukisu.ui.screen

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.itos.coui.theme.CouiTheme
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.generated.destinations.OpenSourceLicenseScreenDestination
import com.ramcosta.composedestinations.generated.destinations.OpenSourceLicensesScreenDestination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.rouyashiki.yukisu.BuildConfig
import org.rouyashiki.yukisu.R
import org.rouyashiki.yukisu.ui.kit.YukiButton
import org.rouyashiki.yukisu.ui.kit.YukiButtonStyle
import org.rouyashiki.yukisu.ui.kit.YukiCard
import org.rouyashiki.yukisu.ui.kit.YukiCardVariant
import org.rouyashiki.yukisu.ui.kit.YukiCollapsibleTopAppBar
import org.rouyashiki.yukisu.ui.kit.YukiItemPosition
import org.rouyashiki.yukisu.ui.kit.YukiListItem
import org.rouyashiki.yukisu.ui.kit.YukiLoadingIndicator
import org.rouyashiki.yukisu.ui.kit.YukiPageScaffold
import org.rouyashiki.yukisu.ui.kit.YukiSection
import org.rouyashiki.yukisu.ui.kit.YukiSectionDivider
import org.rouyashiki.yukisu.ui.kit.YukiTextField
import org.rouyashiki.yukisu.ui.kit.YukiTopBarBackButton
import org.rouyashiki.yukisu.ui.kit.rememberYukiAppBarScrollBehavior
import org.rouyashiki.yukisu.ui.kit.rememberYukiCompensatedPadding
import org.rouyashiki.yukisu.ui.kit.rememberYukiLazyOverscroll
import org.rouyashiki.yukisu.ui.motion.YukiExpandArrow
import org.rouyashiki.yukisu.ui.motion.YukiExpandableContent
import org.rouyashiki.yukisu.ui.motion.yukiExpansionSemantics

@Destination<RootGraph>
@Composable
fun AboutScreen(navigator: DestinationsNavigator) {
    val uriHandler = LocalUriHandler.current
    val listState = rememberLazyListState()
    val overscroll = rememberYukiLazyOverscroll()
    AboutScaffold(stringResource(R.string.about), navigator, listState) { padding, contentPadding ->
        LazyColumn(
            state = listState,
            overscrollEffect = overscroll,
            modifier = Modifier
                .fillMaxSize()
                .consumeWindowInsets(padding),
            contentPadding = PaddingValues(
                top = contentPadding.calculateTopPadding() + 16.dp,
                bottom = contentPadding.calculateBottomPadding() + 24.dp,
                start = 0.dp,
                end = 0.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val accent = CouiTheme.colorScheme.accent
                    Image(
                        painter = painterResource(R.drawable.ic_about_yukisu),
                        contentDescription = null,
                        modifier = Modifier.size(144.dp),
                        colorFilter = ColorFilter.tint(accent),
                    )
                    Text(
                        stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineMedium,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        BuildConfig.VERSION_NAME,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }
            item {
                AboutListGroup {
                    AboutListItem(
                        title = stringResource(R.string.open_source_project),
                        summary = "GitHub",
                        icon = Icons.Outlined.Code,
                        index = 0,
                        count = 3,
                        external = true,
                        onClick = { uriHandler.openUri("https://github.com/Rouyashiki/YukiSU") },
                    )
                    AboutListItem(
                        title = stringResource(R.string.about_telegram_group),
                        summary = "Telegram",
                        icon = Icons.Outlined.Forum,
                        index = 1,
                        count = 3,
                        external = true,
                        onClick = { uriHandler.openUri("https://t.me/manosaba") },
                    )
                    AboutListItem(
                        title = stringResource(R.string.open_source_licenses),
                        summary = stringResource(R.string.open_source_licenses_summary),
                        icon = Icons.Outlined.Description,
                        index = 2,
                        count = 3,
                        onClick = { navigator.navigate(OpenSourceLicensesScreenDestination) },
                    )
                }
            }
        }
    }
}

@Composable
private fun AboutListGroup(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    YukiSection(modifier = modifier, content = content)
}

@Composable
private fun AboutListItem(
    title: String,
    summary: String,
    index: Int,
    count: Int,
    icon: ImageVector? = null,
    external: Boolean = false,
    onClick: () -> Unit,
) {
    if (index > 0) {
        YukiSectionDivider(hasLeadingIcon = icon != null)
    }
    YukiListItem(
        title = title,
        subtitle = summary,
        icon = icon,
        position = YukiItemPosition.of(index, count),
        showChevron = !external,
        onClick = onClick,
        trailingContent = if (external) {
            {
                Icon(
                    Icons.AutoMirrored.Outlined.OpenInNew,
                    null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            null
        },
    )
}

private data class LicenseText(val title: String, val path: String)

private data class LoadedLicenseText(val title: String, val paragraphs: List<String>)

private data class OpenSourceComponent(
    val id: String,
    val name: String,
    val license: String,
    val version: String,
    val source: String,
    val artifacts: List<String>,
    val texts: List<LicenseText>,
)

private fun parseComponents(json: String): List<OpenSourceComponent> {
    val array = JSONArray(json)
    return List(array.length()) { index ->
        val entry = array.getJSONObject(index)
        val artifacts = entry.getJSONArray("artifacts")
        val texts = entry.getJSONArray("texts")
        OpenSourceComponent(
            id = entry.getString("id"),
            name = entry.getString("name"),
            license = entry.getString("license"),
            version = entry.getString("version"),
            source = entry.getString("source"),
            artifacts = List(artifacts.length()) { artifacts.getString(it) },
            texts = List(texts.length()) {
                val text = texts.getJSONObject(it)
                LicenseText(text.getString("title"), text.getString("path"))
            },
        )
    }
}

@Composable
private fun <T> LicenseAsset(
    key: String = "catalog",
    load: suspend (android.content.res.AssetManager) -> T,
    content: @Composable (T) -> Unit,
) {
    val assets = LocalContext.current.assets
    var attempt by remember { mutableIntStateOf(0) }
    val result by produceState<Result<T>?>(null, assets, attempt, key) {
        value = null
        value = try {
            Result.success(withContext(Dispatchers.IO) { load(assets) })
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            Result.failure(IllegalStateException("Cannot read bundled licenses"))
        }
    }
    val current = result
    when {
        current == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            YukiLoadingIndicator()
        }
        current.isFailure -> Column(Modifier.padding(16.dp)) {
            Text(stringResource(R.string.open_source_load_error))
            TextButton(onClick = { attempt++ }) { Text(stringResource(R.string.open_source_retry)) }
        }
        else -> content(current.getOrThrow())
    }
}

@Destination<RootGraph>
@Composable
fun OpenSourceLicensesScreen(navigator: DestinationsNavigator) {
    var query by rememberSaveable { mutableStateOf("") }
    val listState = rememberLazyListState()
    val overscroll = rememberYukiLazyOverscroll()
    AboutScaffold(stringResource(R.string.open_source_licenses), navigator, listState) { padding, contentPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(contentPadding)
                .consumeWindowInsets(padding),
        ) {
            YukiTextField(
                value = query,
                onValueChange = { query = it },
                singleLine = true,
                placeholder = stringResource(R.string.open_source_search),
                leadingIcon = { Icon(Icons.Default.Search, null) },
                shape = MaterialTheme.shapes.extraLarge,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            )
            LicenseAsset(
                load = { assets ->
                    assets.open("open_source/components.json").bufferedReader().use { parseComponents(it.readText()) }
                },
            ) { components ->
                val filtered = remember(components, query) {
                    val term = query.trim()
                    components.filter { component ->
                        listOf(component.name, component.license, component.version).plus(component.artifacts)
                            .any { it.contains(term, ignoreCase = true) }
                    }
                }
                if (filtered.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            stringResource(R.string.open_source_no_results),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    AboutListGroup(
                        modifier = Modifier.padding(vertical = 4.dp),
                    ) {
                        LazyColumn(
                            state = listState,
                            overscrollEffect = overscroll,
                        ) {
                            itemsIndexed(filtered, key = { _, component -> component.id }) { index, component ->
                                AboutListItem(
                                    title = component.name,
                                    summary = listOf(component.version, component.license)
                                        .filter { it.isNotEmpty() }.joinToString(" · "),
                                    index = index,
                                    count = filtered.size,
                                    onClick = {
                                        navigator.navigate(OpenSourceLicenseScreenDestination(component.id))
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Destination<RootGraph>
@Composable
fun OpenSourceLicenseScreen(componentId: String, navigator: DestinationsNavigator) {
    val uriHandler = LocalUriHandler.current
    var showArtifacts by rememberSaveable(componentId) { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val overscroll = rememberYukiLazyOverscroll()
    AboutScaffold(stringResource(R.string.open_source_licenses), navigator, listState) { padding, contentPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .consumeWindowInsets(padding),
        ) {
            LicenseAsset(
                key = componentId,
                load = { assets ->
                    val component = assets.open("open_source/components.json").bufferedReader().use {
                        parseComponents(it.readText()).first { component -> component.id == componentId }
                    }
                    component to component.texts.map { text ->
                        LoadedLicenseText(
                            text.title,
                            assets.open(text.path).bufferedReader().use { it.readText() }
                                .split(Regex("""\n\s*\n""")),
                        )
                    }
                },
            ) { (component, texts) ->
                SelectionContainer {
                    LazyColumn(
                        state = listState,
                        overscrollEffect = overscroll,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = contentPadding.calculateTopPadding() + 16.dp,
                            bottom = contentPadding.calculateBottomPadding() + 24.dp,
                        ),
                    ) {
                        item {
                            YukiCard(
                                variant = YukiCardVariant.Filled,
                                contentPadding = PaddingValues(20.dp),
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Text(component.name, style = MaterialTheme.typography.headlineSmall)
                                    if (component.version.isNotEmpty()) {
                                        Text(
                                            component.version,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Text(component.license, style = MaterialTheme.typography.bodyMedium)
                                    YukiButton(
                                        onClick = { uriHandler.openUri(component.source) },
                                        style = YukiButtonStyle.Tonal,
                                    ) {
                                        Icon(Icons.AutoMirrored.Outlined.OpenInNew, null, Modifier.size(ButtonDefaults.IconSize))
                                        Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                                        Text(stringResource(R.string.open_source_project))
                                    }
                                    if (component.artifacts.isNotEmpty()) {
                                        TextButton(
                                            onClick = { showArtifacts = !showArtifacts },
                                            modifier = Modifier.yukiExpansionSemantics(showArtifacts),
                                        ) {
                                            Text(stringResource(R.string.open_source_artifacts, component.artifacts.size))
                                            Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                                            YukiExpandArrow(expanded = showArtifacts)
                                        }
                                        YukiExpandableContent(visible = showArtifacts, large = true) {
                                            Text(
                                                component.artifacts.joinToString("\n"),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        texts.forEach { (title, paragraphs) ->
                            item { Spacer(Modifier.height(20.dp)) }
                            itemsIndexed(paragraphs) { index, paragraph ->
                                val cardBg = CouiTheme.colorScheme.card
                                val shape = MaterialTheme.shapes.large.copy(
                                    topStart = if (index == 0) MaterialTheme.shapes.large.topStart else CornerSize(0.dp),
                                    topEnd = if (index == 0) MaterialTheme.shapes.large.topEnd else CornerSize(0.dp),
                                    bottomStart = if (index == paragraphs.lastIndex) MaterialTheme.shapes.large.bottomStart else CornerSize(0.dp),
                                    bottomEnd = if (index == paragraphs.lastIndex) MaterialTheme.shapes.large.bottomEnd else CornerSize(0.dp),
                                )
                                Column(
                                    Modifier
                                        .fillMaxWidth()
                                        .clip(shape)
                                        .background(cardBg)
                                        .padding(
                                            start = 20.dp,
                                            end = 20.dp,
                                            top = if (index == 0) 20.dp else 0.dp,
                                            bottom = if (index == paragraphs.lastIndex) 20.dp else 12.dp,
                                        ),
                                ) {
                                    if (index == 0) {
                                        Text(
                                            title,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = CouiTheme.colorScheme.accentOnSurface,
                                        )
                                        Spacer(Modifier.height(16.dp))
                                    }
                                    Text(paragraph, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AboutScaffold(
    title: String,
    navigator: DestinationsNavigator,
    scrollableState: androidx.compose.foundation.gestures.ScrollableState? = null,
    content: @Composable (PaddingValues, PaddingValues) -> Unit,
) {
    val scrollBehavior = rememberYukiAppBarScrollBehavior(scrollableState)
    YukiPageScaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            YukiCollapsibleTopAppBar(
                title = title,
                navigationIcon = { YukiTopBarBackButton(onBack = { navigator.popBackStack() }) },
                scrollBehavior = scrollBehavior,
            )
        },
    ) { padding ->
        val contentPadding = rememberYukiCompensatedPadding(scrollBehavior, padding)
        content(padding, contentPadding)
    }
}
