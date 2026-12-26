package org.rouyashiki.yukisu.ui.component

import android.app.Application
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.itos.coui.theme.CouiTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.rouyashiki.yukisu.ui.theme.LocalIsLargeScreen
import org.rouyashiki.yukisu.ui.theme.LocalYukiVisualEffects
import org.rouyashiki.yukisu.ui.theme.YukiVisualEffects
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34, 36], application = Application::class)
@GraphicsMode(GraphicsMode.Mode.LEGACY)
class ConfirmMarkdownDialogTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun markdownChangelogConfirmDialogOpensAndConfirmsWithoutNestedScrollCrash() {
        lateinit var confirmDialog: ConfirmDialogHandle
        lateinit var scope: CoroutineScope
        var result: ConfirmResult? = null

        compose.setContent {
            CouiTheme {
                CompositionLocalProvider(
                    LocalIsLargeScreen provides false,
                    LocalYukiVisualEffects provides YukiVisualEffects(visualBlurEnabled = false),
                ) {
                    scope = rememberCoroutineScope()
                    confirmDialog = rememberConfirmDialog()
                }
            }
        }
        compose.waitForIdle()

        val longChangelog = buildString {
            appendLine("# Release v2.4.0")
            appendLine()
            repeat(40) { i ->
                appendLine("- Change item #$i with **bold** and `code`")
            }
        }

        scope.launch {
            result = confirmDialog.awaitConfirm(
                title = "Changelog",
                content = longChangelog,
                markdown = true,
                confirm = "Update",
                dismiss = "Cancel",
            )
        }
        compose.waitForIdle()

        compose.onNodeWithText("Changelog").assertIsDisplayed()
        compose.onNodeWithText("Update").assertIsDisplayed().performClick()
        compose.waitForIdle()

        assertEquals(ConfirmResult.Confirmed, result)
    }
}
