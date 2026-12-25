package org.rouyashiki.yukisu.ui.component

import android.text.format.Formatter
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.itos.coui.dialog.CouiDialogDefaults
import org.rouyashiki.yukisu.ui.kit.YukiDialog
import org.rouyashiki.yukisu.ui.kit.YukiIndeterminateProgress
import org.rouyashiki.yukisu.ui.kit.YukiLinearProgress
import org.rouyashiki.yukisu.ui.util.DownloadProgress

@Composable
fun DownloadProgressDialog(
    title: String,
    message: String,
    progress: DownloadProgress,
    onCancel: () -> Unit,
    visible: Boolean = true,
) {
    val context = LocalContext.current
    val downloaded = Formatter.formatShortFileSize(context, progress.downloadedBytes)
    val status = progress.totalBytes?.takeIf { it > 0L }?.let { totalBytes ->
        val percent = ((progress.downloadedBytes * 100L) / totalBytes).coerceIn(0L, 100L)
        "$percent% · $downloaded / ${Formatter.formatShortFileSize(context, totalBytes)}"
    } ?: downloaded

    YukiDialog(
        visible = visible,
        title = title,
        message = message,
        onDismissRequest = onCancel,
        confirmText = stringResource(android.R.string.cancel),
        onConfirm = onCancel,
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = CouiDialogDefaults.contentPadding),
        ) {
            YukiDownloadProgressIndicator(
                progress = progress.fraction?.let { fraction -> { fraction } },
            )
            Spacer(Modifier.height(8.dp))
            Text(status)
        }
    }
}

@Composable
fun YukiDownloadProgressIndicator(progress: (() -> Float)? = null) {
    val modifier = Modifier
        .fillMaxWidth()
        .widthIn(min = 240.dp)
    if (progress != null) {
        YukiLinearProgress(progress = progress(), modifier = modifier)
    } else {
        YukiIndeterminateProgress(modifier = modifier)
    }
}
