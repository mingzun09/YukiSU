package org.rouyashiki.yukisu.ui.screen.moreSettings

import android.app.Application
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import com.itos.coui.theme.CouiTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.rouyashiki.yukisu.ui.kit.YukiSlider
import kotlin.math.roundToInt
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34, 36], application = Application::class)
@GraphicsMode(GraphicsMode.Mode.LEGACY)
class DpiSliderUiTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun draggingDpiSliderUpdatesTempDpiWithoutCancellingGesture() {
        var tempDpi by mutableIntStateOf(560)
        compose.setContent {
            CouiTheme {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 16.dp),
                ) {
                    YukiSlider(
                        value = tempDpi.toFloat(),
                        onValueChange = { newValue -> tempDpi = newValue.roundToInt() },
                        valueRange = 160f..600f,
                        steps = 21,
                        showTickMarks = false,
                        modifier = Modifier.testTag("dpi_slider"),
                    )
                }
            }
        }
        compose.waitForIdle()

        // Drag from right (~90%) toward the left (~20%) and verify the gesture updates tempDpi smoothly
        compose.onNodeWithTag("dpi_slider").performTouchInput {
            val y = centerY
            down(Offset(right * 0.9f, y))
            moveTo(Offset(right * 0.7f, y), delayMillis = 32L)
            moveTo(Offset(right * 0.5f, y), delayMillis = 32L)
            moveTo(Offset(right * 0.3f, y), delayMillis = 32L)
            moveTo(Offset(right * 0.2f, y), delayMillis = 32L)
            up()
        }
        compose.waitForIdle()

        assertTrue(tempDpi < 420, "Expected dragging left from 560 to lower DPI below 420, got $tempDpi")
        assertTrue(tempDpi in 160..600, "DPI out of bounds: $tempDpi")
        assertEquals(0, (tempDpi - 160) % 20, "DPI should align with 20-DPI steps (240/320/420/560 presets): $tempDpi")
    }
}
