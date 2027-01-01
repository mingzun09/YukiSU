package org.rouyashiki.yukisu.ui.screen

import android.annotation.SuppressLint
import android.os.Environment
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.rouyashiki.yukisu.R
import org.rouyashiki.yukisu.ui.component.KeyEventBlocker
import org.rouyashiki.yukisu.ui.component.YukiIcon
import org.rouyashiki.yukisu.ui.kit.YukiCollapsibleTopAppBar
import org.rouyashiki.yukisu.ui.kit.YukiFab
import org.rouyashiki.yukisu.ui.kit.YukiPageScaffold
import org.rouyashiki.yukisu.ui.kit.YukiTopBarIconButton
import org.rouyashiki.yukisu.ui.kit.rememberYukiAppBarScrollBehavior
import org.rouyashiki.yukisu.ui.kit.rememberYukiCompensatedPadding
import org.rouyashiki.yukisu.ui.kit.yukiVerticalScroll
import org.rouyashiki.yukisu.ui.motion.LocalYukiMotion
import org.rouyashiki.yukisu.ui.util.FluidCloudManager
import org.rouyashiki.yukisu.ui.util.FluidCloudStatus
import org.rouyashiki.yukisu.ui.util.LocalSnackbarHost
import org.rouyashiki.yukisu.ui.util.listModules
import org.rouyashiki.yukisu.ui.util.module.moduleActionAvailability
import org.rouyashiki.yukisu.ui.util.runModuleAction
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@SuppressLint("LocalContextGetResourceValueCall")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
@Destination<RootGraph>
fun ExecuteModuleActionScreen(navigator: DestinationsNavigator, moduleId: String, fromShortcut: Boolean = false) {
    var text by rememberSaveable { mutableStateOf("") }
    var tempText: String
    val logContent = remember { StringBuilder() }
    val activity = LocalActivity.current
    val context = LocalContext.current
    var isActionRunning by rememberSaveable { mutableStateOf(true) }
    val exitAction: () -> Unit = {
        if (fromShortcut && activity != null) activity.finish() else navigator.popBackStack()
    }

    BackHandler(enabled = isActionRunning) {}

    LaunchedEffect(isActionRunning, moduleId) {
        if (isActionRunning) {
            FluidCloudManager.updateModuleAction(context, moduleId, FluidCloudStatus.Ongoing)
        } else {
            FluidCloudManager.cancelModuleAction(context)
        }
    }
    DisposableEffect(Unit) {
        onDispose {
            FluidCloudManager.cancelModuleAction(context)
        }
    }

    LaunchedEffect(Unit) {
        if (text.isNotEmpty()) return@LaunchedEffect
        val availability = try {
            withContext(Dispatchers.IO) { moduleActionAvailability(listModules(), moduleId) }
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            Log.e("ModuleAction", "Cannot read module state", error)
            Toast.makeText(context, R.string.operation_failed, Toast.LENGTH_SHORT).show()
            isActionRunning = false
            exitAction()
            return@LaunchedEffect
        }
        if (availability?.available != true) {
            val message = if (availability == null) {
                context.getString(R.string.no_such_module, moduleId)
            } else {
                context.getString(R.string.module_unavailable, availability.name)
            }
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
            isActionRunning = false
            exitAction()
            return@LaunchedEffect
        }
        val success = withContext(Dispatchers.IO) {
            runModuleAction(
                moduleId = moduleId,
                onStdout = {
                    tempText = "$it\n"
                    if (tempText.startsWith(" [H [J")) {
                        text = tempText.substring(6)
                    } else {
                        text += tempText
                    }
                    logContent.append(it).append("\n")
                },
                onStderr = {
                    logContent.append(it).append("\n")
                },
            )
        }
        isActionRunning = false
        if (fromShortcut) {
            activity?.let { act ->
                if (success) {
                    Toast.makeText(
                        act,
                        act.getString(R.string.module_action_success),
                        Toast.LENGTH_SHORT,
                    ).show()
                }
                act.finish()
            }
        }
    }

    ActionOutputScreen(
        text = text,
        isActionRunning = isActionRunning,
        logContent = logContent,
        onClose = exitAction,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ActionOutputScreen(
    text: String,
    isActionRunning: Boolean,
    logContent: StringBuilder,
    onClose: () -> Unit,
    title: String = stringResource(R.string.action),
    resultNotice: String? = null,
    logPrefix: String = "KernelSU_module_action_log",
) {
    val snackBarHost = LocalSnackbarHost.current
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()
    val scrollBehavior = rememberYukiAppBarScrollBehavior(scrollState)
    YukiPageScaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            YukiCollapsibleTopAppBar(
                title = title,
                actions = {
                    YukiTopBarIconButton(
                        onClick = {
                            if (!isActionRunning) {
                                scope.launch {
                                    val format = SimpleDateFormat("yyyy-MM-dd-HH-mm-ss", Locale.getDefault())
                                    val date = format.format(Date())
                                    val file = File(
                                        Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                                        "${logPrefix}_${date}.log",
                                    )
                                    file.writeText(logContent.toString())
                                    snackBarHost.showSnackbar("Log saved to ${file.absolutePath}")
                                }
                            }
                        },
                        enabled = !isActionRunning,
                        icon = Icons.Filled.Save,
                        contentDescription = stringResource(id = R.string.save_log),
                    )
                },
                scrollBehavior = scrollBehavior,
            )
        },
        floatingActionButton = {
            if (!isActionRunning) {
                YukiFab(onClick = onClose) {
                    YukiIcon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = stringResource(R.string.close),
                        tint = Color.White,
                    )
                }
            }
        },
        contentWindowInsets = WindowInsets.safeDrawing,
    ) { innerPadding ->
        val contentPadding = rememberYukiCompensatedPadding(scrollBehavior, innerPadding)
        KeyEventBlocker { it.key == Key.VolumeDown || it.key == Key.VolumeUp }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .yukiVerticalScroll(scrollState, scrollBehavior = scrollBehavior)
                .padding(contentPadding)
                .consumeWindowInsets(innerPadding),
        ) {
            val motion = LocalYukiMotion.current
            LaunchedEffect(text, motion) {
                if (motion.enabled) scrollState.animateScrollTo(scrollState.maxValue, motion.effects())
                else scrollState.scrollTo(scrollState.maxValue)
            }
            resultNotice?.let {
                Text(it, modifier = Modifier.padding(16.dp), color = MaterialTheme.colorScheme.primary)
            }
            Text(
                modifier = Modifier.padding(16.dp),
                text = text,
                fontSize = MaterialTheme.typography.bodySmall.fontSize,
                fontFamily = FontFamily.Monospace,
                lineHeight = MaterialTheme.typography.bodySmall.lineHeight,
            )
        }
    }
}
