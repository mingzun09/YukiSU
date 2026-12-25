package org.rouyashiki.yukisu.ui.component

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.itos.coui.switch.Switch as CouiSwitch

@Composable
fun YukiSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    onDragCheckedChange: ((Boolean) -> Unit)? = onCheckedChange,
    interactionSource: MutableInteractionSource? = null,
) {
    CouiSwitch(
        modifier = modifier,
        checked = checked,
        onCheckedChange = onCheckedChange,
        enabled = enabled,
        loading = loading,
        onDragCheckedChange = onDragCheckedChange,
        interactionSource = interactionSource,
    )
}
