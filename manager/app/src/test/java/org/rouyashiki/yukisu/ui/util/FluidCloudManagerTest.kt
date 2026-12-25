package org.rouyashiki.yukisu.ui.util

import android.app.Application
import android.app.Notification
import android.content.Context
import android.os.Build
import androidx.core.content.edit
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34, 36], application = Application::class)
class FluidCloudManagerTest {
    private val context: Context get() = RuntimeEnvironment.getApplication()

    @Before
    fun setUp() {
        context.getSharedPreferences("settings", Context.MODE_PRIVATE).edit { clear() }
    }

    @Test
    fun fluidCloudPreferenceDefaultsToEnabledAndPersists() {
        assertTrue(FluidCloudManager.isEnabled(context))
        FluidCloudManager.setEnabled(context, false)
        assertFalse(FluidCloudManager.isEnabled(context))
        FluidCloudManager.setEnabled(context, true)
        assertTrue(FluidCloudManager.isEnabled(context))
    }

    @Test
    fun ongoingNotificationConfiguresPromotedProgressStyleOnApi36AndCompatProgressOnOlderApis() {
        val notification = FluidCloudManager.buildLiveNotification(
            context = context,
            title = "Flashing module",
            subtitle = "Installing...",
            capsuleText = "65%",
            progressPercent = 65,
            status = FluidCloudStatus.Ongoing,
        )
        assertTrue((notification.flags and Notification.FLAG_ONGOING_EVENT) != 0)
        assertEquals(FluidCloudManager.CHANNEL_ID, notification.channelId)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA) {
            assertEquals("65%", notification.shortCriticalText)
            assertTrue(notification.extras.getBoolean(Notification.EXTRA_REQUEST_PROMOTED_ONGOING, false))
        } else {
            assertEquals(65, notification.extras.getInt(Notification.EXTRA_PROGRESS))
            assertEquals(100, notification.extras.getInt(Notification.EXTRA_PROGRESS_MAX))
        }
    }

    @Test
    fun completedNotificationClearsOngoingAndEnablesAutoCancel() {
        val notification = FluidCloudManager.buildLiveNotification(
            context = context,
            title = "Flashing module",
            subtitle = "Done",
            capsuleText = "Done",
            progressPercent = 100,
            status = FluidCloudStatus.Success,
        )
        assertTrue((notification.flags and Notification.FLAG_ONGOING_EVENT) == 0)
        assertTrue((notification.flags and Notification.FLAG_AUTO_CANCEL) != 0)
    }
}
