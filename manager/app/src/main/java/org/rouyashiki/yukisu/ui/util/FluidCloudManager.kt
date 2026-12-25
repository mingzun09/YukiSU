package org.rouyashiki.yukisu.ui.util

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.annotation.RequiresApi
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.rouyashiki.yukisu.R
import org.rouyashiki.yukisu.ui.MainActivity

enum class FluidCloudStatus {
    Ongoing,
    Success,
    Failed,
}

/**
 * ColorOS Fluid Cloud (流体云) / Android 16+ Live Updates integration manager.
 *
 * On ColorOS 16/17 (Android 16/17, API 36+), ColorOS natively renders Android's standard
 * Promoted Ongoing Notifications (`POST_PROMOTED_NOTIFICATIONS` + `setRequestPromotedOngoing(true)`
 * + `setShortCriticalText(...)` + `Notification.ProgressStyle`) directly inside the Fluid Cloud
 * status-bar capsule and expanded live panel without requiring OPPO enterprise UPK whitelisting.
 * On API 31–35 devices, it gracefully degrades to a silent ongoing progress notification.
 */
object FluidCloudManager {
    internal const val PREF_FLUID_CLOUD_ENABLED = "fluid_cloud_enabled"
    internal const val CHANNEL_ID = "yukisu_fluid_cloud"

    private const val ID_DOWNLOAD = 20401
    private const val ID_FLASH = 20402
    private const val ID_ACTION = 20403
    private const val ID_PREVIEW = 20404

    private const val COLOR_BRAND_BLUE = 0xFF2B72FF.toInt()
    private const val COLOR_SUCCESS_GREEN = 0xFF17A34A.toInt()
    private const val COLOR_DANGER_RED = 0xFFE53935.toInt()

    @Volatile
    private var previewJob: Job? = null

    fun isEnabled(context: Context): Boolean =
        context.getSharedPreferences("settings", Context.MODE_PRIVATE)
            .getBoolean(PREF_FLUID_CLOUD_ENABLED, true)

    fun setEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences("settings", Context.MODE_PRIVATE).edit {
            putBoolean(PREF_FLUID_CLOUD_ENABLED, enabled)
        }
        if (!enabled) {
            cancelAll(context)
        }
    }

    fun isNativeFluidCloudSupported(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA

    fun hasNotificationPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun canPostPromoted(context: Context): Boolean {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA) {
            manager.canPostPromotedNotifications()
        } else {
            manager.areNotificationsEnabled()
        }
    }

    fun openPromotionSettings(context: Context) {
        val packageName = context.packageName
        val primaryIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA) {
            Intent(Settings.ACTION_APP_NOTIFICATION_PROMOTION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
            }
        } else {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
            }
        }
        val fallbackIntent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
        }
        val target = primaryIntent.takeIf { it.resolveActivity(context.packageManager) != null }
            ?: fallbackIntent
        target.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            context.startActivity(target)
        } catch (_: Throwable) {
        }
    }

    fun updateDownload(
        context: Context,
        title: String,
        subtitle: String,
        progressPercent: Int?,
    ) {
        val capsuleText = if (progressPercent != null) {
            "${progressPercent.coerceIn(0, 100)}%"
        } else {
            context.getString(R.string.fluid_cloud_capsule_downloading)
        }
        postLiveNotification(
            context = context,
            id = ID_DOWNLOAD,
            title = title,
            subtitle = subtitle,
            capsuleText = capsuleText,
            progressPercent = progressPercent,
            status = FluidCloudStatus.Ongoing,
        )
    }

    fun cancelDownload(context: Context) {
        cancel(context, ID_DOWNLOAD)
    }

    fun updateFlash(
        context: Context,
        title: String,
        subtitle: String,
        status: FluidCloudStatus,
    ) {
        val capsuleText = when (status) {
            FluidCloudStatus.Ongoing -> context.getString(R.string.fluid_cloud_capsule_flashing)
            FluidCloudStatus.Success -> context.getString(R.string.fluid_cloud_capsule_done)
            FluidCloudStatus.Failed -> context.getString(R.string.fluid_cloud_capsule_failed)
        }
        val progress = when (status) {
            FluidCloudStatus.Ongoing -> null
            FluidCloudStatus.Success -> 100
            FluidCloudStatus.Failed -> 100
        }
        postLiveNotification(
            context = context,
            id = ID_FLASH,
            title = title,
            subtitle = subtitle,
            capsuleText = capsuleText,
            progressPercent = progress,
            status = status,
        )
    }

    fun cancelFlash(context: Context) {
        cancel(context, ID_FLASH)
    }

    fun updateModuleAction(
        context: Context,
        moduleId: String,
        status: FluidCloudStatus,
    ) {
        val title = context.getString(R.string.fluid_cloud_action_title, moduleId)
        val subtitle = when (status) {
            FluidCloudStatus.Ongoing -> context.getString(R.string.fluid_cloud_action_running)
            FluidCloudStatus.Success -> context.getString(R.string.fluid_cloud_capsule_done)
            FluidCloudStatus.Failed -> context.getString(R.string.fluid_cloud_capsule_failed)
        }
        val capsule = when (status) {
            FluidCloudStatus.Ongoing -> context.getString(R.string.fluid_cloud_capsule_running)
            FluidCloudStatus.Success -> context.getString(R.string.fluid_cloud_capsule_done)
            FluidCloudStatus.Failed -> context.getString(R.string.fluid_cloud_capsule_failed)
        }
        postLiveNotification(
            context = context,
            id = ID_ACTION,
            title = title,
            subtitle = subtitle,
            capsuleText = capsule,
            progressPercent = if (status == FluidCloudStatus.Ongoing) null else 100,
            status = status,
        )
    }

    fun cancelModuleAction(context: Context) {
        cancel(context, ID_ACTION)
    }

    fun showPreviewDemo(context: Context, scope: CoroutineScope) {
        val appContext = context.applicationContext
        previewJob?.cancel()
        previewJob = scope.launch {
            val title = appContext.getString(R.string.fluid_cloud_preview_title)
            val steps = listOf(15, 38, 64, 88, 100)
            for (pct in steps) {
                postLiveNotification(
                    context = appContext,
                    id = ID_PREVIEW,
                    title = title,
                    subtitle = appContext.getString(R.string.fluid_cloud_preview_progress, pct),
                    capsuleText = "$pct%",
                    progressPercent = pct,
                    status = FluidCloudStatus.Ongoing,
                )
                delay(650L)
            }
            postLiveNotification(
                context = appContext,
                id = ID_PREVIEW,
                title = title,
                subtitle = appContext.getString(R.string.fluid_cloud_preview_done),
                capsuleText = appContext.getString(R.string.fluid_cloud_capsule_done),
                progressPercent = 100,
                status = FluidCloudStatus.Success,
            )
            delay(2500L)
            cancel(appContext, ID_PREVIEW)
        }
    }

    fun cancelAll(context: Context) {
        previewJob?.cancel()
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        manager.cancel(ID_DOWNLOAD)
        manager.cancel(ID_FLASH)
        manager.cancel(ID_ACTION)
        manager.cancel(ID_PREVIEW)
    }

    private fun cancel(context: Context, id: Int) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        try {
            manager.cancel(id)
        } catch (_: Throwable) {
        }
    }

    @SuppressLint("MissingPermission")
    internal fun buildLiveNotification(
        context: Context,
        title: String,
        subtitle: String,
        capsuleText: String,
        progressPercent: Int?,
        status: FluidCloudStatus,
    ): Notification {
        ensureChannel(context)
        val ongoing = status == FluidCloudStatus.Ongoing
        val accentColor = when (status) {
            FluidCloudStatus.Ongoing -> COLOR_BRAND_BLUE
            FluidCloudStatus.Success -> COLOR_SUCCESS_GREEN
            FluidCloudStatus.Failed -> COLOR_DANGER_RED
        }
        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            0,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val builder = Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setContentTitle(title)
            .setContentText(subtitle)
            .setSubText(context.getString(R.string.app_name))
            .setColor(accentColor)
            .setCategory(Notification.CATEGORY_PROGRESS)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setOnlyAlertOnce(true)
            .setOngoing(ongoing)
            .setAutoCancel(!ongoing)
            .setContentIntent(contentIntent)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA) {
            applyPromotedFluidCloudStyle(
                builder = builder,
                capsuleText = capsuleText,
                progressPercent = progressPercent,
                accentColor = accentColor,
                ongoing = ongoing,
            )
        } else {
            if (progressPercent != null) {
                builder.setProgress(100, progressPercent.coerceIn(0, 100), false)
            } else if (ongoing) {
                builder.setProgress(0, 0, true)
            } else {
                builder.setProgress(0, 0, false)
            }
        }
        return builder.build()
    }

    @SuppressLint("InlinedApi")
    @RequiresApi(Build.VERSION_CODES.BAKLAVA)
    private fun applyPromotedFluidCloudStyle(
        builder: Notification.Builder,
        capsuleText: String,
        progressPercent: Int?,
        accentColor: Int,
        ongoing: Boolean,
    ) {
        val style = Notification.ProgressStyle()
            .setStyledByProgress(true)
            .addProgressSegment(
                Notification.ProgressStyle.Segment(100).setColor(accentColor),
            )
        if (progressPercent != null) {
            style.setProgress(progressPercent.coerceIn(0, 100))
        } else {
            style.setProgressIndeterminate(true)
        }
        // Set EXTRA_REQUEST_PROMOTED_ONGOING directly so both Android 16.0 (API 36.0)
        // and Android 16.1+/17 (API 36.1/37+) promote the capsule without NoSuchMethodError.
        val promotedExtras = Bundle(1).apply {
            putBoolean(Notification.EXTRA_REQUEST_PROMOTED_ONGOING, ongoing)
        }
        builder
            .addExtras(promotedExtras)
            .setShortCriticalText(capsuleText.take(10))
            .setStyle(style)
    }

    @SuppressLint("MissingPermission")
    private fun postLiveNotification(
        context: Context,
        id: Int,
        title: String,
        subtitle: String,
        capsuleText: String,
        progressPercent: Int?,
        status: FluidCloudStatus,
    ) {
        if (!isEnabled(context) || !hasNotificationPermission(context)) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        try {
            val notification = buildLiveNotification(
                context = context,
                title = title,
                subtitle = subtitle,
                capsuleText = capsuleText,
                progressPercent = progressPercent,
                status = status,
            )
            manager.notify(id, notification)
        } catch (_: Throwable) {
        }
    }

    private fun ensureChannel(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.fluid_cloud_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = context.getString(R.string.fluid_cloud_channel_desc)
            setSound(null, null)
            enableVibration(false)
            setShowBadge(false)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }
        manager.createNotificationChannel(channel)
    }
}
