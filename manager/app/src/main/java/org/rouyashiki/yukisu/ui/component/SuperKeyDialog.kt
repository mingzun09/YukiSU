package org.rouyashiki.yukisu.ui.component
import org.rouyashiki.yukisu.ui.kit.YukiLoadingIndicator

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedSecureTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.itos.coui.dialog.CouiDialogDefaults
import com.itos.coui.icon.Icon as CouiIcon
import com.itos.coui.icons.CouiIcons
import com.itos.coui.theme.CouiTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import org.rouyashiki.yukisu.R
import org.rouyashiki.yukisu.ui.kit.YukiDialog
import org.rouyashiki.yukisu.ui.theme.ThemeColors
import org.rouyashiki.yukisu.ui.theme.ThemeConfig
import org.rouyashiki.yukisu.ui.theme.ThemeManager

sealed interface SuperKeyAuthResult {
    data class Success(val superKey: String) : SuperKeyAuthResult
    object Canceled : SuperKeyAuthResult
    data class Error(val message: String) : SuperKeyAuthResult
}

interface SuperKeyDialogHandle {
    val isShown: Boolean
    fun show()
    fun hide()
    suspend fun awaitSuperKey(): SuperKeyAuthResult
}

class SuperKeyDialogState : SuperKeyDialogHandle {
    internal var isVisible by mutableStateOf(false)
        private set

    internal var onResult: ((SuperKeyAuthResult) -> Unit)? = null

    override val isShown: Boolean
        get() = isVisible

    override fun show() {
        isVisible = true
    }

    override fun hide() {
        isVisible = false
    }

    override suspend fun awaitSuperKey(): SuperKeyAuthResult {
        return kotlinx.coroutines.suspendCancellableCoroutine { continuation ->
            onResult = { result ->
                if (continuation.isActive) {
                    continuation.resumeWith(Result.success(result))
                }
                onResult = null
            }
            show()
            continuation.invokeOnCancellation {
                hide()
                onResult = null
            }
        }
    }

    internal fun submitResult(result: SuperKeyAuthResult) {
        onResult?.invoke(result)
        hide()
    }
}

@Composable
fun rememberSuperKeyDialog(): SuperKeyDialogHandle = remember { SuperKeyDialogState() }

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun SuperKeyDialog(
    state: SuperKeyDialogHandle,
    title: String = stringResource(id = R.string.superkey_auth_title),
    subtitle: String = stringResource(id = R.string.superkey_auth_subtitle),
    onAuthenticate: suspend (String) -> Boolean,
    onResult: (SuperKeyAuthResult) -> Unit = {},
) {
    if (state !is SuperKeyDialogState) return

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val authFailedMessage = stringResource(id = R.string.superkey_auth_failed)
    val emptyKeyMessage = stringResource(id = R.string.superkey_input_hint)
    val superKeyState = rememberTextFieldState()
    val superKeyInput = superKeyState.text.toString()
    var isPasswordVisible by rememberSaveable { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    fun checkEasterEgg(input: String) {
        if (input.equals("transright", ignoreCase = true) && !ThemeConfig.isTransPrideUnlocked) {
            ThemeManager.unlockTransPride(context)
            ThemeConfig.currentTheme = ThemeColors.TransPride
            ThemeManager.saveThemeColors(context, "trans")
            Toast.makeText(context, "🏳️‍⚧️ Trans Rights! ✨", Toast.LENGTH_LONG).show()
        }
    }

    LaunchedEffect(superKeyState) {
        snapshotFlow { superKeyState.text.toString() }
            .drop(1)
            .collect { newValue ->
                errorMessage = null
                checkEasterEgg(newValue)
            }
    }

    LaunchedEffect(state.isVisible) {
        if (state.isVisible) {
            delay(120)
            try {
                focusRequester.requestFocus()
            } catch (_: Exception) {
            }
        } else {
            superKeyState.clearText()
            isLoading = false
            errorMessage = null
        }
    }

    val cancelAction: () -> Unit = {
        if (!isLoading) {
            val result = SuperKeyAuthResult.Canceled
            state.submitResult(result)
            onResult(result)
        }
    }

    val submitAuth: () -> Unit = {
        if (!isLoading) {
            val keyToSubmit = superKeyState.text.toString()
            if (keyToSubmit.isBlank()) {
                errorMessage = emptyKeyMessage
            } else {
                keyboardController?.hide()
                isLoading = true
                scope.launch {
                    try {
                        val success = onAuthenticate(keyToSubmit)
                        if (success) {
                            val result = SuperKeyAuthResult.Success(keyToSubmit)
                            state.submitResult(result)
                            onResult(result)
                        } else {
                            errorMessage = authFailedMessage
                            isLoading = false
                        }
                    } catch (e: Exception) {
                        errorMessage = e.message ?: authFailedMessage
                        isLoading = false
                    }
                }
            }
        }
    }

    YukiDialog(
        visible = state.isVisible,
        title = title,
        message = subtitle,
        onDismissRequest = cancelAction,
        confirmText = stringResource(id = R.string.superkey_authenticate),
        confirmEnabled = !isLoading && superKeyInput.isNotBlank(),
        onConfirm = submitAuth,
        dismissText = stringResource(id = android.R.string.cancel),
        onDismissAction = cancelAction,
        properties = DialogProperties(
            dismissOnBackPress = !isLoading,
            dismissOnClickOutside = !isLoading,
            usePlatformDefaultWidth = false,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = CouiDialogDefaults.contentPadding),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (isLoading) {
                YukiLoadingIndicator(size = 24.dp)
            } else {
                CouiIcon(
                    imageVector = CouiIcons.Filled.ShieldKey,
                    contentDescription = null,
                    modifier = Modifier.size(32.dp),
                    tint = CouiTheme.colorScheme.controlAccent,
                )
            }
            OutlinedSecureTextField(
                state = superKeyState,
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester),
                label = { Text(stringResource(id = R.string.superkey_input_hint)) },
                placeholder = { Text(stringResource(id = R.string.superkey_input_placeholder)) },
                textObfuscationMode = if (isPasswordVisible) {
                    TextObfuscationMode.Visible
                } else {
                    TextObfuscationMode.Hidden
                },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Done,
                ),
                onKeyboardAction = { submitAuth() },
                trailingIcon = {
                    IconButton(onClick = { isPasswordVisible = !isPasswordVisible }) {
                        Icon(
                            imageVector = if (isPasswordVisible) {
                                Icons.Default.VisibilityOff
                            } else {
                                Icons.Default.Visibility
                            },
                            contentDescription = if (isPasswordVisible) {
                                stringResource(id = R.string.hide_password)
                            } else {
                                stringResource(id = R.string.show_password)
                            },
                        )
                    }
                },
                isError = errorMessage != null,
                supportingText = errorMessage?.let { { Text(it) } },
                enabled = !isLoading,
                shape = RoundedCornerShape(14.dp),
            )
            Spacer(Modifier.height(4.dp))
        }
    }
}
