package org.rouyashiki.yukisu.ui.kit

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.itos.coui.button.CouiButtonStyle
import com.itos.coui.dialog.CouiDialogAction
import com.itos.coui.dialog.CouiDialogDefaults
import com.itos.coui.dialog.CouiDialogPlacement
import com.itos.coui.dialog.CouiSingleChoiceItem
import com.itos.coui.dialog.Dialog as CouiDialog
import com.itos.coui.dialog.InputDialog as CouiInputDialog
import com.itos.coui.dialog.LoadingDialog as CouiLoadingDialog
import com.itos.coui.dialog.SingleChoiceDialog as CouiSingleChoiceDialog
import com.itos.coui.icon.Icon as CouiIcon
import com.itos.coui.menu.rememberCouiWindowBackdrop
import com.itos.coui.shape.CouiCapsuleShape
import com.itos.coui.shape.CouiShape
import com.itos.coui.sheet.BottomSheet as CouiBottomSheet
import com.itos.coui.sheet.CouiSheetButton
import com.itos.coui.sheet.CouiSheetDefaults
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text as CouiText
import com.itos.coui.theme.CouiTheme
import org.rouyashiki.yukisu.ui.theme.LocalIsLargeScreen
import org.rouyashiki.yukisu.ui.theme.LocalYukiVisualEffects

data class YukiSingleChoiceOption<T : Any>(
    val value: T,
    val title: String,
    val subtitle: String? = null,
    val icon: ImageVector? = null,
    val enabled: Boolean = true,
)

@Composable
internal fun defaultCouiDialogPlacement(): CouiDialogPlacement =
    if (LocalIsLargeScreen.current) CouiDialogPlacement.Center else CouiDialogPlacement.Bottom

/**
 * [CouiDialog] already wraps its content slot in a vertical scroll container,
 * so custom content inside [YukiDialog] must not nest another unbounded `verticalScroll`.
 */
@Composable
fun Modifier.yukiDialogVerticalScroll(): Modifier = this

/**
 * Pure COUI-Kit persistent Dialog:
 * uses [com.itos.coui.dialog.Dialog] with persistent `visible`, API 33+ Fast Kawase glass
 * material (controlled by [LocalYukiVisualEffects.visualBlurEnabled]), and responsive placement
 * (Center on large screens >= 600.dp, Bottom on phones).
 */
@Composable
fun YukiDialog(
    visible: Boolean,
    title: String?,
    onDismissRequest: () -> Unit,
    confirmText: String,
    onConfirm: () -> Unit,
    message: String? = null,
    dismissText: String? = null,
    onDismissAction: (() -> Unit)? = null,
    neutralText: String? = null,
    onNeutralAction: (() -> Unit)? = null,
    destructive: Boolean = false,
    confirmEnabled: Boolean = true,
    placement: CouiDialogPlacement = defaultCouiDialogPlacement(),
    properties: DialogProperties = DialogProperties(usePlatformDefaultWidth = false),
    content: @Composable ColumnScope.() -> Unit = {},
) {
    val visualEffects = LocalYukiVisualEffects.current
    val backdrop = if (visualEffects.visualBlurEnabled) rememberCouiWindowBackdrop() else null
    val dark = CouiTheme.isDark
    val material = if (visualEffects.visualBlurEnabled && backdrop != null && CouiDialogDefaults.isMaterialSupported()) {
        CouiDialogDefaults.material(dark)
    } else {
        null
    }
    val confirmColors = if (destructive) {
        CouiDialogDefaults.primaryActionColors(CouiDialogDefaults.colors(dark).destructive)
    } else {
        null
    }
    CouiDialog(
        visible = visible,
        onDismissRequest = onDismissRequest,
        title = title,
        message = message,
        placement = placement,
        backdrop = backdrop,
        material = material,
        themeTint = Color.Transparent,
        properties = properties,
        confirmAction = CouiDialogAction(
            text = confirmText.ifBlank { stringResource(android.R.string.ok) },
            onClick = onConfirm,
            enabled = confirmEnabled,
            style = CouiButtonStyle.Primary,
            colors = confirmColors,
        ),
        dismissAction = dismissText?.takeIf { it.isNotBlank() }?.let {
            CouiDialogAction(
                text = it,
                onClick = onDismissAction ?: onDismissRequest,
                style = CouiButtonStyle.Secondary,
            )
        },
        neutralAction = neutralText?.takeIf { it.isNotBlank() }?.let {
            CouiDialogAction(
                text = it,
                onClick = onNeutralAction ?: onDismissRequest,
            )
        },
        content = content,
    )
}

/**
 * Pure COUI-Kit persistent Single-Choice Dialog.
 */
@Composable
fun <T : Any> YukiSingleChoiceDialog(
    visible: Boolean,
    title: String,
    options: List<YukiSingleChoiceOption<T>>,
    selectedValue: T?,
    onSelect: (T) -> Unit,
    onDismissRequest: () -> Unit,
    message: String? = null,
    dismissText: String = stringResource(android.R.string.cancel),
    placement: CouiDialogPlacement = defaultCouiDialogPlacement(),
) {
    if (options.isEmpty()) return
    val visualEffects = LocalYukiVisualEffects.current
    val backdrop = if (visualEffects.visualBlurEnabled) rememberCouiWindowBackdrop() else null
    val dark = CouiTheme.isDark
    val material = if (visualEffects.visualBlurEnabled && backdrop != null && CouiDialogDefaults.isMaterialSupported()) {
        CouiDialogDefaults.material(dark)
    } else {
        null
    }
    val couiItems = options.map { option ->
        val label = if (!option.subtitle.isNullOrBlank()) {
            "${option.title}\n${option.subtitle}"
        } else {
            option.title
        }
        CouiSingleChoiceItem(
            value = option.value,
            text = label,
            enabled = option.enabled,
            icon = option.icon?.let { iconVec ->
                {
                    CouiIcon(
                        imageVector = iconVec,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp),
                    )
                }
            },
        )
    }
    CouiSingleChoiceDialog(
        visible = visible,
        title = title,
        items = couiItems,
        selectedValue = selectedValue,
        onItemSelected = { value ->
            onSelect(value)
            onDismissRequest()
        },
        onDismissRequest = onDismissRequest,
        placement = placement,
        backdrop = backdrop,
        material = material,
        themeTint = Color.Transparent,
        actionRows = listOf(
            listOf(
                CouiDialogAction(
                    text = dismissText,
                    onClick = onDismissRequest,
                    style = CouiButtonStyle.Secondary,
                ),
            ),
        ),
        message = message,
    )
}

/**
 * Pure COUI-Kit persistent Multi-Choice Dialog built on [YukiDialog] + [YukiCheckbox].
 */
@Composable
fun <T : Any> YukiMultiChoiceDialog(
    visible: Boolean,
    title: String,
    options: List<YukiSingleChoiceOption<T>>,
    initialSelection: Set<T>,
    onConfirm: (Set<T>) -> Unit,
    onDismissRequest: () -> Unit,
    maxChoices: Int = Int.MAX_VALUE,
    confirmText: String = stringResource(android.R.string.ok),
    dismissText: String = stringResource(android.R.string.cancel),
    neutralText: String? = null,
    onNeutralAction: (() -> Unit)? = null,
) {
    val selected = remember(initialSelection, visible) {
        mutableStateListOf<T>().apply { addAll(initialSelection) }
    }
    YukiDialog(
        visible = visible,
        title = title,
        onDismissRequest = onDismissRequest,
        confirmText = confirmText,
        onConfirm = {
            onConfirm(selected.toSet())
            onDismissRequest()
        },
        dismissText = dismissText,
        neutralText = neutralText,
        onNeutralAction = onNeutralAction,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = CouiDialogDefaults.contentPadding),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            options.forEach { option ->
                val isChecked = option.value in selected
                val canToggle = isChecked || selected.size < maxChoices
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(YukiShapes.small())
                        .clickable(enabled = option.enabled && canToggle) {
                            if (isChecked) {
                                selected.remove(option.value)
                            } else if (selected.size < maxChoices) {
                                selected.add(option.value)
                            }
                        }
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    YukiCheckbox(
                        checked = isChecked,
                        onCheckedChange = null,
                        enabled = option.enabled && canToggle,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = option.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Medium,
                        )
                        if (!option.subtitle.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = option.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = CouiTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Pure COUI-Kit persistent Text Input Dialog ([CouiInputDialog]).
 */
@Composable
fun YukiInputDialog(
    visible: Boolean,
    title: String,
    value: String,
    onValueChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismissRequest: () -> Unit,
    message: String? = null,
    placeholder: String? = null,
    confirmText: String = stringResource(android.R.string.ok),
    dismissText: String = stringResource(android.R.string.cancel),
    confirmEnabled: Boolean = true,
    placement: CouiDialogPlacement = defaultCouiDialogPlacement(),
) {
    val state = rememberTextFieldState(value)
    LaunchedEffect(state) {
        snapshotFlow { state.text.toString() }.collect { current ->
            if (current != value) onValueChange(current)
        }
    }
    LaunchedEffect(value) {
        if (state.text.toString() != value) {
            state.setTextAndPlaceCursorAtEnd(value)
        }
    }
    val visualEffects = LocalYukiVisualEffects.current
    val backdrop = if (visualEffects.visualBlurEnabled) rememberCouiWindowBackdrop() else null
    val material = if (visualEffects.visualBlurEnabled && backdrop != null && CouiDialogDefaults.isMaterialSupported()) {
        CouiDialogDefaults.material(CouiTheme.isDark)
    } else {
        null
    }
    CouiInputDialog(
        state = state,
        visible = visible,
        onDismissRequest = onDismissRequest,
        title = title,
        message = message,
        placeholder = placeholder,
        placement = placement,
        backdrop = backdrop,
        material = material,
        themeTint = Color.Transparent,
        confirmAction = CouiDialogAction(
            text = confirmText,
            onClick = onConfirm,
            enabled = confirmEnabled,
            style = CouiButtonStyle.Primary,
        ),
        dismissAction = CouiDialogAction(
            text = dismissText,
            onClick = onDismissRequest,
            style = CouiButtonStyle.Secondary,
        ),
    )
}

/**
 * Pure COUI-Kit persistent Loading Dialog ([CouiLoadingDialog]).
 */
@Composable
fun YukiLoadingDialog(
    visible: Boolean,
    message: String = "...",
) {
    val visualEffects = LocalYukiVisualEffects.current
    val backdrop = if (visualEffects.visualBlurEnabled) rememberCouiWindowBackdrop() else null
    val material = if (visualEffects.visualBlurEnabled && backdrop != null && CouiDialogDefaults.isMaterialSupported()) {
        CouiDialogDefaults.material(CouiTheme.isDark)
    } else {
        null
    }
    CouiLoadingDialog(
        visible = visible,
        message = message.ifBlank { "..." },
        backdrop = backdrop,
        material = material,
        themeTint = Color.Transparent,
    )
}

/**
 * Pure COUI-Kit persistent Bottom Sheet:
 * ALWAYS mounted [com.itos.coui.sheet.BottomSheet] driven by `visible: MutableState<Boolean>`.
 * In headless Robolectric test environments (`!canUseCouiDisplayEffects()`), renders a lightweight
 * COUI-styled dialog sheet without MD3E dependencies so unit tests remain deterministic.
 */
@Composable
fun YukiBottomSheet(
    visible: MutableState<Boolean>,
    modifier: Modifier = Modifier,
    title: String? = null,
    leadingActionLabel: String? = null,
    onLeadingAction: (() -> Unit)? = null,
    trailingActionLabel: String? = null,
    onTrailingAction: (() -> Unit)? = null,
    showDragHandle: Boolean = true,
    scrollableContent: Boolean = false,
    placement: CouiDialogPlacement = defaultCouiDialogPlacement(),
    onDismissRequest: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val dark = CouiTheme.isDark
    val visualEffects = LocalYukiVisualEffects.current
    if (canUseCouiDisplayEffects()) {
        val backdrop = if (visualEffects.visualBlurEnabled) rememberCouiWindowBackdrop() else null
        val material = if (visualEffects.visualBlurEnabled && backdrop != null && CouiDialogDefaults.isMaterialSupported()) {
            CouiDialogDefaults.material(dark)
        } else {
            null
        }
        CouiBottomSheet(
            modifier = modifier,
            visible = visible,
            onDismissRequest = onDismissRequest,
            dark = dark,
            colors = CouiDialogDefaults.themeColors(dark),
            backdrop = backdrop,
            material = material,
            themeTint = Color.Transparent,
            placement = placement,
            showDragHandle = showDragHandle,
            scrollableContent = scrollableContent,
            leadingButton = leadingActionLabel?.let { label ->
                CouiSheetButton(
                    label = label,
                    onClick = onLeadingAction ?: { visible.value = false },
                    enabled = visible.value,
                )
            },
            titleContent = title?.takeIf { it.isNotBlank() }?.let { t ->
                { CouiText(text = t, kind = CouiTextKind.SheetTitle) }
            },
            trailingButton = trailingActionLabel?.let { label ->
                CouiSheetButton(
                    label = label,
                    onClick = onTrailingAction ?: { visible.value = false },
                    enabled = visible.value,
                )
            },
            content = content,
        )
    } else if (visible.value) {
        Dialog(
            onDismissRequest = {
                if (onDismissRequest != null) onDismissRequest() else visible.value = false
            },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Surface(
                modifier = modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                shape = CouiShape(CouiSheetDefaults.cornerRadius, 3f),
                color = CouiTheme.colorScheme.surface,
                contentColor = CouiTheme.colorScheme.onSurface,
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    if (showDragHandle) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 10.dp, bottom = 4.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(36.dp)
                                    .height(4.dp)
                                    .clip(CouiCapsuleShape)
                                    .background(CouiTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)),
                            )
                        }
                    }
                    if (!title.isNullOrBlank()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            if (leadingActionLabel != null) {
                                YukiButton(
                                    onClick = onLeadingAction ?: { visible.value = false },
                                    style = YukiButtonStyle.Text,
                                ) { Text(leadingActionLabel) }
                            }
                            CouiText(text = title, kind = CouiTextKind.SheetTitle)
                            if (trailingActionLabel != null) {
                                YukiButton(
                                    onClick = onTrailingAction ?: { visible.value = false },
                                    style = YukiButtonStyle.Text,
                                ) { Text(trailingActionLabel) }
                            }
                        }
                    }
                    content()
                }
            }
        }
    }
}
