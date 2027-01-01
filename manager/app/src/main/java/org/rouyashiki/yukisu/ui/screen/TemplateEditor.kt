package org.rouyashiki.yukisu.ui.screen

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInteropFilter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.dropUnlessResumed
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.result.ResultBackNavigator
import org.rouyashiki.yukisu.Natives
import org.rouyashiki.yukisu.R
import org.rouyashiki.yukisu.ui.component.profile.RootProfileConfig
import org.rouyashiki.yukisu.ui.kit.YukiCard
import org.rouyashiki.yukisu.ui.kit.YukiCardVariant
import org.rouyashiki.yukisu.ui.kit.YukiCollapsibleTopAppBar
import org.rouyashiki.yukisu.ui.kit.YukiPageScaffold
import org.rouyashiki.yukisu.ui.kit.YukiTextField
import org.rouyashiki.yukisu.ui.kit.YukiTopBarBackButton
import org.rouyashiki.yukisu.ui.kit.YukiTopBarIconButton
import org.rouyashiki.yukisu.ui.kit.rememberYukiAppBarScrollBehavior
import org.rouyashiki.yukisu.ui.kit.rememberYukiCompensatedPadding
import org.rouyashiki.yukisu.ui.kit.yukiVerticalScroll
import org.rouyashiki.yukisu.ui.util.deleteAppProfileTemplate
import org.rouyashiki.yukisu.ui.util.getAppProfileTemplate
import org.rouyashiki.yukisu.ui.util.setAppProfileTemplate
import org.rouyashiki.yukisu.ui.viewmodel.TemplateViewModel
import org.rouyashiki.yukisu.ui.viewmodel.toJSON

@OptIn(ExperimentalComposeUiApi::class, ExperimentalMaterial3Api::class)
@Destination<RootGraph>
@Composable
fun TemplateEditorScreen(
    navigator: ResultBackNavigator<Boolean>,
    initialTemplate: TemplateViewModel.TemplateInfo,
    readOnly: Boolean = true,
) {
    val isCreation = initialTemplate.id.isBlank()
    val autoSave = !isCreation
    var template by rememberSaveable { mutableStateOf(initialTemplate) }
    val scrollState = rememberScrollState()
    val scrollBehavior = rememberYukiAppBarScrollBehavior(scrollState)
    val context = LocalContext.current

    BackHandler {
        navigator.navigateBack(result = !readOnly)
    }

    val author = if (initialTemplate.author.isNotEmpty()) "@${initialTemplate.author}" else ""
    val readOnlyHint = if (readOnly) {
        " - ${stringResource(id = R.string.app_profile_template_readonly)}"
    } else {
        ""
    }
    val titleSummary = "${initialTemplate.id}$author$readOnlyHint"
    val saveTemplateFailed = stringResource(id = R.string.app_profile_template_save_failed)
    val titleText = when {
        isCreation -> stringResource(R.string.app_profile_template_create)
        readOnly -> stringResource(R.string.app_profile_template_view)
        else -> stringResource(R.string.app_profile_template_edit)
    }

    YukiPageScaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        imeAvoidance = true,
        topBar = {
            YukiCollapsibleTopAppBar(
                title = titleText,
                navigationIcon = {
                    YukiTopBarBackButton(onBack = dropUnlessResumed { navigator.navigateBack(result = !readOnly) })
                },
                actions = {
                    if (!readOnly) {
                        YukiTopBarIconButton(
                            onClick = {
                                if (deleteAppProfileTemplate(template.id)) {
                                    navigator.navigateBack(result = true)
                                }
                            },
                            icon = Icons.Filled.DeleteForever,
                            contentDescription = stringResource(id = R.string.app_profile_template_delete),
                        )
                        YukiTopBarIconButton(
                            onClick = {
                                if (saveTemplate(template, isCreation)) {
                                    navigator.navigateBack(result = true)
                                } else {
                                    Toast.makeText(context, saveTemplateFailed, Toast.LENGTH_SHORT).show()
                                }
                            },
                            icon = Icons.Filled.Save,
                            contentDescription = stringResource(id = R.string.app_profile_template_save),
                        )
                    }
                },
                scrollBehavior = scrollBehavior,
            )
        },
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
    ) { innerPadding ->
        val contentPadding = rememberYukiCompensatedPadding(scrollBehavior, innerPadding)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .yukiVerticalScroll(scrollState, scrollBehavior = scrollBehavior)
                .padding(contentPadding)
                .consumeWindowInsets(innerPadding)
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .pointerInteropFilter { readOnly },
        ) {
            if (titleSummary.isNotBlank()) {
                Text(
                    text = titleSummary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
            YukiCard(
                variant = YukiCardVariant.Filled,
                contentPadding = PaddingValues(vertical = 8.dp),
            ) {
                if (isCreation) {
                    var errorHint by remember { mutableStateOf("") }
                    val idConflictError = stringResource(id = R.string.app_profile_template_id_exist)
                    val idInvalidError = stringResource(id = R.string.app_profile_template_id_invalid)
                    TextEdit(
                        label = stringResource(id = R.string.app_profile_template_id),
                        text = template.id,
                        errorHint = errorHint,
                        isError = errorHint.isNotEmpty(),
                    ) { value ->
                        errorHint = when {
                            isTemplateExist(value) -> idConflictError
                            !isValidTemplateId(value) -> idInvalidError
                            else -> ""
                        }
                        template = template.copy(id = value)
                    }
                }

                TextEdit(
                    label = stringResource(id = R.string.app_profile_template_name),
                    text = template.name,
                ) { value ->
                    template.copy(name = value).run {
                        if (autoSave && !saveTemplate(this)) return@run
                        template = this
                    }
                }

                TextEdit(
                    label = stringResource(id = R.string.app_profile_template_description),
                    text = template.description,
                ) { value ->
                    template.copy(description = value).run {
                        if (autoSave && !saveTemplate(this)) return@run
                        template = this
                    }
                }

                RootProfileConfig(
                    fixedName = true,
                    profile = toNativeProfile(template),
                    onProfileChange = {
                        if (readOnly) return@RootProfileConfig
                        template.copy(
                            uid = it.uid,
                            gid = it.gid,
                            groups = it.groups,
                            capabilities = it.capabilities,
                            context = it.context,
                            namespace = it.namespace,
                            flags = it.flags,
                            rules = it.rules.split("\n"),
                        ).run {
                            if (autoSave && !saveTemplate(this)) return@run
                            template = this
                        }
                    },
                )
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

fun toNativeProfile(templateInfo: TemplateViewModel.TemplateInfo): Natives.Profile {
    return Natives.Profile().copy(
        rootTemplate = templateInfo.id,
        rootUseDefault = false,
        uid = templateInfo.uid,
        gid = templateInfo.gid,
        groups = templateInfo.groups,
        capabilities = templateInfo.capabilities,
        context = templateInfo.context,
        namespace = templateInfo.namespace,
        flags = templateInfo.flags,
        rules = templateInfo.rules.joinToString("\n").ifBlank { "" },
    )
}

fun isTemplateValid(template: TemplateViewModel.TemplateInfo): Boolean {
    if (template.id.isBlank()) return false
    return isValidTemplateId(template.id)
}

fun saveTemplate(template: TemplateViewModel.TemplateInfo, isCreation: Boolean = false): Boolean {
    if (!isTemplateValid(template)) return false
    if (isCreation && isTemplateExist(template.id)) return false
    val json = template.toJSON()
    json.put("local", true)
    return setAppProfileTemplate(template.id, json.toString())
}

@Composable
private fun TextEdit(
    label: String,
    text: String,
    errorHint: String = "",
    isError: Boolean = false,
    onValueChange: (String) -> Unit = {},
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
    ) {
        YukiTextField(
            value = text,
            title = label,
            modifier = Modifier.fillMaxWidth(),
            isError = isError,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Ascii,
                imeAction = ImeAction.Next,
            ),
            onValueChange = onValueChange,
        )
        if (isError && errorHint.isNotBlank()) {
            Text(
                text = errorHint,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(top = 4.dp, start = 4.dp),
            )
        }
    }
}

private fun isValidTemplateId(id: String): Boolean {
    return Regex("""^([A-Za-z][A-Za-z\d_]*\.)*[A-Za-z][A-Za-z\d_]*$""").matches(id)
}

private fun isTemplateExist(id: String): Boolean {
    return getAppProfileTemplate(id).isNotBlank()
}
