package org.rouyashiki.yukisu.ui.component

import android.content.Context
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Help
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.itos.coui.dialog.CouiDialogDefaults
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.apache.commons.compress.archivers.zip.ZipFile
import org.rouyashiki.yukisu.R
import org.rouyashiki.yukisu.ui.kit.YukiCard
import org.rouyashiki.yukisu.ui.kit.YukiCardVariant
import org.rouyashiki.yukisu.ui.kit.YukiDialog
import org.rouyashiki.yukisu.ui.kit.YukiItemPosition
import org.rouyashiki.yukisu.ui.kit.YukiSection
import org.rouyashiki.yukisu.ui.kit.YukiSegmentedControl
import org.rouyashiki.yukisu.ui.kit.YukiSwitchItem
import org.rouyashiki.yukisu.ui.screen.partition.PartitionManagerHelper
import org.rouyashiki.yukisu.ui.screen.partition.formatSize
import org.rouyashiki.yukisu.ui.screen.partition.stageAk3Package
import org.rouyashiki.yukisu.ui.util.module.ModuleArchive
import java.io.File

enum class ZipType {
    MODULE,
    KERNEL,
    UNKNOWN,
}

data class ZipFileInfo(
    val uri: Uri,
    val type: ZipType,
    val name: String = "",
    val version: String = "",
    val versionCode: String = "",
    val author: String = "",
    val description: String = "",
    val kernelVersion: String = "",
    val supported: String = "",
    val displayName: String = "",
    val stagedPath: String = "",
    val size: Long = 0L,
    val packageSlotPolicy: String = "",
    val isAbDevice: Boolean = false,
    val currentSlot: String? = null,
    val otherSlot: String? = null,
)

data class Ak3FlashOptions(
    val targetSlot: String?,
    val useMkbootfs: Boolean,
)

object ZipFileDetector {

    private fun detectZipType(zip: ZipFile): ZipType {
        var hasModuleProp = false
        var hasToolsFolder = false
        var hasAnykernelSh = false

        for (entry in zip.entries.asSequence()) {
            val entryName = entry.name.replace('\\', '/').trimStart('/').lowercase()
            when {
                entryName == "module.prop" || entryName.endsWith("/module.prop") -> {
                    hasModuleProp = true
                }

                entryName == "tools" ||
                    entryName.startsWith("tools/") ||
                    entryName.contains("/tools/") -> {
                    hasToolsFolder = true
                }

                entryName == "anykernel.sh" || entryName.endsWith("/anykernel.sh") -> {
                    hasAnykernelSh = true
                }
            }
        }

        return when {
            hasModuleProp -> ZipType.MODULE
            hasToolsFolder && hasAnykernelSh -> ZipType.KERNEL
            else -> ZipType.UNKNOWN
        }
    }

    private fun parseModuleInfo(context: Context, uri: Uri, zip: ZipFile): ZipFileInfo {
        val zipInfo = ZipFileInfo(uri = uri, type = ZipType.MODULE)
        return try {
            val props = ModuleArchive.readProperties(zip)
            zipInfo.copy(
                name = props["name"] ?: context.getString(R.string.unknown_module),
                version = props["version"].orEmpty(),
                versionCode = props["versionCode"].orEmpty(),
                author = props["author"].orEmpty(),
                description = props["description"].orEmpty(),
            )
        } catch (_: Exception) {
            // Keep the package recognizable even if optional metadata is malformed.
            zipInfo
        }
    }

    private suspend fun parseKernelInfo(context: Context, uri: Uri): ZipFileInfo {
        val (displayName, cacheFile) = stageAk3Package(context, uri)
        try {
            val packageInfo = PartitionManagerHelper.inspectAk3Package(
                context,
                cacheFile.absolutePath,
            )
            val slotInfo = PartitionManagerHelper.getSlotInfo(context)
            return ZipFileInfo(
                uri = uri,
                type = ZipType.KERNEL,
                name = packageInfo.kernelName,
                supported = packageInfo.devices.joinToString(),
                displayName = displayName,
                stagedPath = cacheFile.absolutePath,
                size = cacheFile.length(),
                packageSlotPolicy = packageInfo.packageSlotPolicy.orEmpty(),
                isAbDevice = slotInfo?.isAbDevice == true,
                currentSlot = slotInfo?.currentSlot,
                otherSlot = slotInfo?.otherSlot,
            )
        } catch (error: Throwable) {
            cacheFile.delete()
            throw error
        }
    }

    suspend fun detectAndParseZipFiles(
        context: Context,
        zipUris: List<Uri>,
    ): List<ZipFileInfo> = withContext(Dispatchers.IO) {
        val detected = zipUris.mapNotNull { uri ->
            val info = runCatching {
                ModuleArchive.withZip(context, uri) { zip ->
                    when (val type = detectZipType(zip)) {
                        ZipType.MODULE -> parseModuleInfo(context, uri, zip)
                        else -> ZipFileInfo(uri = uri, type = type)
                    }
                }
            }.getOrNull() ?: return@mapNotNull null
            when (info.type) {
                ZipType.MODULE -> info
                ZipType.KERNEL -> runCatching {
                    parseKernelInfo(context, uri)
                }.getOrNull()

                ZipType.UNKNOWN -> null
            }
        }
        if (detected.any { it.type == ZipType.KERNEL } &&
            (zipUris.size != 1 || detected.size != 1)
        ) {
            cleanupStagedFiles(detected)
            emptyList()
        } else {
            detected
        }
    }

    fun cleanupStagedFiles(zipFiles: List<ZipFileInfo>) {
        zipFiles.asSequence()
            .filter { it.type == ZipType.KERNEL && it.stagedPath.isNotBlank() }
            .map { File(it.stagedPath) }
            .forEach(File::delete)
    }
}

@Composable
fun InstallConfirmationDialog(
    show: Boolean,
    zipFiles: List<ZipFileInfo>,
    onConfirm: (List<ZipFileInfo>, Ak3FlashOptions?) -> Unit,
    onDismiss: () -> Unit,
) {
    val visible = show && zipFiles.isNotEmpty()
    var cachedZipFiles by remember { mutableStateOf(zipFiles) }
    if (zipFiles.isNotEmpty()) {
        cachedZipFiles = zipFiles
    }
    val displayFiles = if (zipFiles.isNotEmpty()) zipFiles else cachedZipFiles

    val resources = LocalResources.current
    val kernelFile = displayFiles.singleOrNull { it.type == ZipType.KERNEL }
    var useMkbootfs by rememberSaveable(kernelFile?.stagedPath) {
        mutableStateOf(false)
    }
    var selectedSlot by rememberSaveable(kernelFile?.stagedPath) {
        mutableStateOf(
            kernelFile?.currentSlot
                ?: kernelFile?.otherSlot
        )
    }
    val slotSelectionMissing = kernelFile?.isAbDevice == true && selectedSlot == null
    val slotConflict = kernelFile?.let {
        selectedSlot != null && !isSlotCompatible(
            selectedSlot = selectedSlot,
            currentSlot = it.currentSlot,
            packagePolicy = it.packageSlotPolicy,
        )
    } == true

    val title = if (kernelFile != null) {
        resources.getString(R.string.partition_ak3_preflight)
    } else if (displayFiles.size <= 1) {
        resources.getString(R.string.confirm_installation)
    } else {
        resources.getString(R.string.confirm_multiple_installation, displayFiles.size)
    }

    val confirmLabel = resources.getString(
        if (kernelFile != null) {
            R.string.partition_ak3_flash_now
        } else {
            R.string.install_confirm
        },
    )

    YukiDialog(
        visible = visible,
        title = title,
        onDismissRequest = onDismiss,
        confirmText = confirmLabel,
        confirmEnabled = !slotSelectionMissing && !slotConflict && zipFiles.isNotEmpty(),
        destructive = kernelFile != null,
        onConfirm = {
            if (zipFiles.isNotEmpty()) {
                onConfirm(
                    zipFiles,
                    kernelFile?.let {
                        Ak3FlashOptions(
                            targetSlot = selectedSlot,
                            useMkbootfs = useMkbootfs,
                        )
                    },
                )
            }
        },
        dismissText = resources.getString(android.R.string.cancel),
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 460.dp)
                .padding(horizontal = CouiDialogDefaults.contentPadding),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(displayFiles) { zipFile ->
                InstallItemCard(zipFile = zipFile)
            }

            kernelFile?.let { ak3 ->
                item {
                    Ak3SlotSelector(
                        zipFile = ak3,
                        selectedSlot = selectedSlot,
                        onSelected = { selectedSlot = it },
                    )
                }
                item {
                    Ak3MkbootfsOption(
                        checked = useMkbootfs,
                        enabled = true,
                        onCheckedChange = { useMkbootfs = it },
                    )
                }
                if (slotConflict) {
                    item {
                        Text(
                            text = resources.getString(
                                R.string.partition_ak3_slot_conflict,
                                ak3.packageSlotPolicy,
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
                item {
                    YukiCard(
                        variant = YukiCardVariant.Tonal,
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                        contentPadding = PaddingValues(12.dp),
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            YukiIcon(
                                imageVector = Icons.Filled.Warning,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = resources.getString(R.string.partition_ak3_trust_warning),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun isSlotCompatible(
    selectedSlot: String?,
    currentSlot: String?,
    packagePolicy: String,
): Boolean {
    if (selectedSlot == null || currentSlot == null) return true
    return when (packagePolicy.trim().lowercase()) {
        "active" -> selectedSlot == currentSlot
        "inactive" -> selectedSlot != currentSlot
        else -> true
    }
}

@Composable
private fun Ak3SlotSelector(
    zipFile: ZipFileInfo,
    selectedSlot: String?,
    onSelected: (String) -> Unit,
) {
    val resources = LocalResources.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = resources.getString(R.string.partition_ak3_target_slot),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (!zipFile.isAbDevice) {
            InfoRow(
                label = resources.getString(R.string.partition_info_slot),
                value = "/",
            )
            return@Column
        }

        val slots = listOfNotNull(zipFile.currentSlot, zipFile.otherSlot).distinct()
        if (slots.isNotEmpty()) {
            val labels = slots.map { slot ->
                if (slot == zipFile.currentSlot) {
                    resources.getString(R.string.partition_ak3_current_slot, slot)
                } else {
                    slot
                }
            }
            val selectedIndex = slots.indexOf(selectedSlot).coerceAtLeast(0)
            YukiSegmentedControl(
                labels = labels,
                selectedIndex = selectedIndex,
                onSelected = { idx -> slots.getOrNull(idx)?.let(onSelected) },
                small = true,
            )
        }
        zipFile.packageSlotPolicy.takeIf(String::isNotBlank)?.let { policy ->
            InfoRow(
                label = resources.getString(R.string.partition_ak3_package_slot_policy),
                value = policy,
            )
        }
    }
}

@Composable
private fun Ak3MkbootfsOption(
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val resources = LocalResources.current
    val title = resources.getString(R.string.partition_ak3_use_mkbootfs)
    val summary = resources.getString(R.string.partition_ak3_use_mkbootfs_summary)

    YukiSection {
        YukiSwitchItem(
            title = title,
            summary = summary,
            checked = checked,
            enabled = enabled,
            position = YukiItemPosition.Only,
            onCheckedChange = onCheckedChange,
        )
    }
}

@Composable
fun InstallItemCard(zipFile: ZipFileInfo) {
    val resources = LocalResources.current

    YukiCard(
        modifier = Modifier.fillMaxWidth(),
        variant = YukiCardVariant.Filled,
        containerColor = when (zipFile.type) {
            ZipType.MODULE -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
            ZipType.KERNEL -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.35f)
            ZipType.UNKNOWN -> MaterialTheme.colorScheme.surfaceContainerHigh
        },
        contentPadding = PaddingValues(16.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            YukiIcon(
                imageVector = when (zipFile.type) {
                    ZipType.MODULE -> Icons.Default.Extension
                    ZipType.KERNEL -> Icons.Default.Memory
                    ZipType.UNKNOWN -> Icons.AutoMirrored.Filled.Help
                },
                contentDescription = null,
                tint = when (zipFile.type) {
                    ZipType.MODULE -> MaterialTheme.colorScheme.primary
                    ZipType.KERNEL -> MaterialTheme.colorScheme.tertiary
                    ZipType.UNKNOWN -> MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = zipFile.name.ifEmpty {
                        when (zipFile.type) {
                            ZipType.MODULE -> resources.getString(R.string.unknown_module)
                            ZipType.KERNEL -> resources.getString(R.string.partition_unknown)
                            ZipType.UNKNOWN -> resources.getString(R.string.unknown_file)
                        }
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = when (zipFile.type) {
                        ZipType.MODULE -> resources.getString(R.string.module_package)
                        ZipType.KERNEL -> resources.getString(R.string.partition_ak3_package)
                        ZipType.UNKNOWN -> resources.getString(R.string.unknown_package)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        val hasDetails = zipFile.version.isNotEmpty() ||
            zipFile.author.isNotEmpty() ||
            zipFile.description.isNotEmpty() ||
            zipFile.supported.isNotEmpty() ||
            zipFile.displayName.isNotEmpty()
        if (hasDetails) {
            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                thickness = 0.5.dp,
            )
            Spacer(modifier = Modifier.height(8.dp))

            if (zipFile.displayName.isNotEmpty()) {
                InfoRow(
                    label = resources.getString(R.string.partition_ak3_package),
                    value = zipFile.displayName,
                )
                InfoRow(
                    label = resources.getString(R.string.partition_image_size),
                    value = formatSize(zipFile.size),
                )
            }
            if (zipFile.version.isNotEmpty()) {
                InfoRow(
                    label = resources.getString(R.string.version),
                    value = zipFile.version +
                        if (zipFile.versionCode.isNotEmpty()) {
                            " (${zipFile.versionCode})"
                        } else {
                            ""
                        },
                )
            }
            if (zipFile.author.isNotEmpty()) {
                InfoRow(
                    label = resources.getString(R.string.author),
                    value = zipFile.author,
                )
            }
            if (zipFile.description.isNotEmpty() && zipFile.type == ZipType.MODULE) {
                InfoRow(
                    label = resources.getString(R.string.description),
                    value = zipFile.description,
                )
            }
            if (zipFile.type == ZipType.KERNEL) {
                InfoRow(
                    label = resources.getString(R.string.partition_ak3_devices),
                    value = zipFile.supported.ifBlank {
                        resources.getString(R.string.partition_ak3_not_declared)
                    },
                )
            }
        }
    }
}

@Composable
fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            text = "$label:",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.widthIn(min = 60.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
    }
}
