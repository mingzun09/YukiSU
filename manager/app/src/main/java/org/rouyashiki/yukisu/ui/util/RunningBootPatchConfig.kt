package org.rouyashiki.yukisu.ui.util

import android.util.Log
import com.topjohnwu.superuser.Shell
import com.topjohnwu.superuser.io.SuFile
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.rouyashiki.yukisu.Natives
import org.rouyashiki.yukisu.ksuApp
import java.io.File
import java.nio.charset.StandardCharsets

private const val RUNNING_CONFIG_TAG = "RunningBootPatchConfig"

private val CAPSULE_MAGIC = byteArrayOf(
    'K'.code.toByte(),
    'S'.code.toByte(),
    'U'.code.toByte(),
    'L'.code.toByte(),
    'K'.code.toByte(),
    'M'.code.toByte(),
    '1'.code.toByte(),
    0,
)
private const val CAPSULE_LEGACY_HEADER_SIZE = 96
private const val CAPSULE_V2_HEADER_SIZE = 112
private const val CAPSULE_MAX_PARAMS_SIZE = 4096

// "KSUICFG1" in little-endian byte order (mirrors uapi/imgpatch_config.h).
private const val IMGPATCH_CONFIG_MAGIC = 0x314746434955534bL
private const val IMGPATCH_CONFIG_VERSION = 1
private const val IMGPATCH_CONFIG_SIZE = 512
private const val IMGPATCH_CONFIG_FLAG_ALLOW_SHELL = 1L shl 0
private const val IMGPATCH_CONFIG_FLAG_ENABLE_ADBD = 1L shl 1
private const val IMGPATCH_CONFIG_FLAG_UTS_BOOT = 1L shl 2
private const val IMGPATCH_CONFIG_FLAG_BUNDLED = 1L shl 3
private const val IMGPATCH_CONFIG_VALID_FLAGS =
    IMGPATCH_CONFIG_FLAG_ALLOW_SHELL or
        IMGPATCH_CONFIG_FLAG_ENABLE_ADBD or
        IMGPATCH_CONFIG_FLAG_UTS_BOOT or
        IMGPATCH_CONFIG_FLAG_BUNDLED

internal val bootForceFeatureIds: List<Pair<Int, String>> = listOf(
    Natives.FEATURE_SU_COMPAT to "su_compat",
    Natives.FEATURE_KERNEL_UMOUNT to "kernel_umount",
    Natives.FEATURE_SULOG to "sulog",
    Natives.FEATURE_ADB_ROOT to "adb_root",
    Natives.FEATURE_SELINUX_HIDE to "selinux_hide",
    Natives.FEATURE_SHELL_SU_ADB_ONLY to "shell_su_adb_only",
    Natives.FEATURE_AVC_SPOOF to "avc_spoof",
)

private val featureNameByIdOrName: Map<String, String> = buildMap {
    for ((id, name) in bootForceFeatureIds) {
        put(name, name)
        put(id.toString(), name)
    }
}

/**
 * Snapshot of patch-time modifications detected on the currently running boot image / kernel.
 * Every field defaults to unmodified (disabled / empty) when no patch override is present.
 */
data class RunningBootPatchConfig(
    val allowShell: Boolean = false,
    val enableAdb: Boolean = false,
    val noPreinit: Boolean = false,
    val noCustomRc: Boolean = false,
    val forcedFeatures: List<String> = emptyList(),
    val blockModules: String = "",
    val signatureBypass: Boolean = false,
    val embedLkmInBoot: Boolean = false,
) {
    val hasBlockedModules: Boolean
        get() = blockModules.isNotEmpty()
}

internal data class ParsedBootModuleParams(
    val allowShell: Boolean = false,
    val noPreinit: Boolean = false,
    val noCustomRc: Boolean = false,
    val forcedFeatures: List<String> = emptyList(),
    val blockModules: String = "",
)

internal data class ParsedImgPatchCapsule(
    val moduleParams: ParsedBootModuleParams = ParsedBootModuleParams(),
    val allowShellFlag: Boolean = false,
    val enableAdbFlag: Boolean = false,
)

private data class RamdiskPatchSnapshot(
    val moduleParams: ParsedBootModuleParams = ParsedBootModuleParams(),
    val legacyAllowShell: Boolean = false,
    val enableAdb: Boolean = false,
)

/**
 * Parses Linux kernel `kstrtobool` parameter values (`1/y/t/on/true` vs `0/n/f/off/false`).
 */
internal fun parseKernelBool(raw: String): Boolean? {
    val value = raw.trim()
    if (value.isEmpty()) return null
    return when (value.lowercase()) {
        "1", "y", "t", "yes", "true", "on" -> true
        "0", "n", "f", "no", "false", "off" -> false
        else -> when (value[0].lowercaseChar()) {
            'y', 't', '1' -> true
            'n', 'f', '0' -> false
            else -> null
        }
    }
}

private fun parseUnsignedLong(raw: String): ULong? {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return null
    return if (trimmed.startsWith("0x", ignoreCase = true)) {
        trimmed.substring(2).toULongOrNull(16)
    } else {
        trimmed.toULongOrNull(10)
    }
}

/**
 * Canonicalizes a feature override map into the fixed [bootForceFeatureNames] UI ordering.
 */
internal fun canonicalizeForcedFeatures(entries: Map<String, Boolean>): List<String> =
    bootForceFeatureNames.mapNotNull { name ->
        val enabled = entries[name] ?: return@mapNotNull null
        "$name=${if (enabled) 1 else 0}"
    }

/**
 * Parses whitespace-separated `ksu_config` or ImgPatch capsule `module_params` tokens
 * produced by `KsuConfigArgs::module_params()` in `userspace/ksud/src/boot/boot_config.hpp`.
 */
internal fun parseKsuConfigParams(text: String): ParsedBootModuleParams {
    if (text.isBlank()) return ParsedBootModuleParams()

    var allowShell = false
    var noPreinit = false
    var noCustomRc = false
    var blockModules = ""
    val forcedMap = LinkedHashMap<String, Boolean>()

    for (token in text.trim().split(Regex("\\s+"))) {
        if (token.isEmpty()) continue
        val eq = token.indexOf('=')
        val key = if (eq >= 0) token.substring(0, eq) else token
        val value = if (eq >= 0) token.substring(eq + 1) else null

        when (key) {
            "allow_shell" -> {
                allowShell = if (value == null) true else parseKernelBool(value) ?: allowShell
            }

            "norc" -> {
                noCustomRc = if (value == null) true else parseKernelBool(value) ?: noCustomRc
            }

            "preinit" -> {
                if (value != null) {
                    parseKernelBool(value)?.let { preinitEnabled ->
                        noPreinit = !preinitEnabled
                    }
                }
            }

            "force_feature" -> {
                if (!value.isNullOrEmpty()) {
                    for (entry in value.split(',')) {
                        if (entry.isEmpty()) continue
                        val sep = entry.indexOf(':')
                        if (sep <= 0 || sep >= entry.length - 1) continue
                        val rawName = entry.substring(0, sep)
                        val rawValue = entry.substring(sep + 1)
                        val canonicalName = featureNameByIdOrName[rawName] ?: continue
                        val parsedVal = parseUnsignedLong(rawValue) ?: continue
                        forcedMap[canonicalName] = parsedVal != 0UL
                    }
                }
            }

            "block_modules" -> {
                if (!value.isNullOrEmpty()) {
                    normalizeBlockModules(value)?.takeIf { it.isNotEmpty() }?.let { normalized ->
                        blockModules = normalized
                    }
                }
            }
        }
    }

    return ParsedBootModuleParams(
        allowShell = allowShell,
        noPreinit = noPreinit,
        noCustomRc = noCustomRc,
        forcedFeatures = canonicalizeForcedFeatures(forcedMap),
        blockModules = blockModules,
    )
}

/**
 * Verifies that `/adb_debug.prop` matches YukiSU's `--enable-adbd` payload
 * (`ro.debuggable=1`, `ro.force.debuggable=1`, `ro.adb.secure=0`).
 */
internal fun hasYukiAdbDebugProps(content: String): Boolean {
    if (content.isBlank()) return false
    val props = HashMap<String, String>()
    content.lineSequence().forEach { rawLine ->
        val line = rawLine.trim()
        if (line.isEmpty() || line.startsWith('#')) return@forEach
        val eq = line.indexOf('=')
        if (eq <= 0) return@forEach
        props[line.substring(0, eq).trim()] = line.substring(eq + 1).trim()
    }
    return props["ro.debuggable"] == "1" &&
        props["ro.force.debuggable"] == "1" &&
        props["ro.adb.secure"] == "0"
}

private fun ByteArray.readU32Le(offset: Int): Long {
    return (this[offset].toLong() and 0xFFL) or
        ((this[offset + 1].toLong() and 0xFFL) shl 8) or
        ((this[offset + 2].toLong() and 0xFFL) shl 16) or
        ((this[offset + 3].toLong() and 0xFFL) shl 24)
}

private fun ByteArray.readU64Le(offset: Int): Long {
    var result = 0L
    for (i in 0 until 8) {
        result = result or ((this[offset + i].toLong() and 0xFFL) shl (i * 8))
    }
    return result
}

private fun ByteArray.matchesAt(offset: Int, pattern: ByteArray): Boolean {
    if (offset < 0 || offset + pattern.size > size) return false
    for (i in pattern.indices) {
        if (this[offset + i] != pattern[i]) return false
    }
    return true
}

/**
 * Parses the direct-LKM ImgPatch capsule (`KSULKM1\0`) and embedded `struct ksu_imgpatch_config`
 * (`KSUICFG1`) from an unpacked ARM64 kernel `Image`.
 */
internal fun parseImgPatchCapsuleConfig(kernelBytes: ByteArray): ParsedImgPatchCapsule? {
    if (kernelBytes.size < 64 + CAPSULE_LEGACY_HEADER_SIZE) return null

    var matchedOffset = -1
    var matchedVersion = 0L
    var matchedHeaderSize = 0L
    var matchedCapsuleSize = 0L
    var matchedModuleOffset = 0L
    var matchedModuleSize = 0L

    var offset = 64
    val limit = kernelBytes.size - CAPSULE_LEGACY_HEADER_SIZE
    while (offset <= limit) {
        if (kernelBytes.matchesAt(offset, CAPSULE_MAGIC)) {
            val version = kernelBytes.readU32Le(offset + 8)
            val headerSize = kernelBytes.readU32Le(offset + 12)
            val capsuleSize = kernelBytes.readU64Le(offset + 16)
            val moduleOffset = kernelBytes.readU64Le(offset + 24)
            val moduleSize = kernelBytes.readU64Le(offset + 32)
            val remaining = (kernelBytes.size - offset).toLong()
            val minHeader = if (version == 1L) CAPSULE_LEGACY_HEADER_SIZE else CAPSULE_V2_HEADER_SIZE
            if ((version == 1L || version == 2L) &&
                headerSize >= minHeader &&
                capsuleSize in headerSize..remaining &&
                moduleOffset >= headerSize &&
                moduleSize >= 0L &&
                moduleOffset <= capsuleSize - moduleSize
            ) {
                matchedOffset = offset
                matchedVersion = version
                matchedHeaderSize = headerSize
                matchedCapsuleSize = capsuleSize
                matchedModuleOffset = moduleOffset
                matchedModuleSize = moduleSize
                break
            }
        }
        offset += 16
    }

    if (matchedOffset < 0) return null

    var parsedParams = ParsedBootModuleParams()
    if (matchedVersion >= 2L && matchedHeaderSize >= CAPSULE_V2_HEADER_SIZE) {
        val paramsRelOffset = kernelBytes.readU64Le(matchedOffset + 96)
        val paramsSize = kernelBytes.readU64Le(matchedOffset + 104)
        if (paramsSize in 1L..CAPSULE_MAX_PARAMS_SIZE.toLong() &&
            paramsRelOffset >= matchedHeaderSize &&
            paramsRelOffset <= matchedCapsuleSize - paramsSize
        ) {
            val start = matchedOffset + paramsRelOffset.toInt()
            val rawLen = paramsSize.toInt()
            var end = start
            val maxEnd = start + rawLen
            while (end < maxEnd && kernelBytes[end] != 0.toByte()) {
                end++
            }
            if (end > start) {
                val paramsText = String(kernelBytes, start, end - start, StandardCharsets.UTF_8)
                parsedParams = parseKsuConfigParams(paramsText)
            }
        }
    }

    var allowShellFlag = false
    var enableAdbFlag = false
    val moduleStart = matchedOffset + matchedModuleOffset.toInt()
    val moduleEnd = moduleStart + matchedModuleSize.toInt()
    if (moduleEnd - moduleStart >= IMGPATCH_CONFIG_SIZE) {
        var cursor = moduleStart
        val cfgLimit = moduleEnd - IMGPATCH_CONFIG_SIZE
        while (cursor <= cfgLimit) {
            if (kernelBytes.readU64Le(cursor) == IMGPATCH_CONFIG_MAGIC) {
                val version = kernelBytes.readU32Le(cursor + 8)
                val size = kernelBytes.readU32Le(cursor + 12)
                val flags = kernelBytes.readU64Le(cursor + 16)
                if (version == IMGPATCH_CONFIG_VERSION.toLong() &&
                    size == IMGPATCH_CONFIG_SIZE.toLong() &&
                    (flags and IMGPATCH_CONFIG_VALID_FLAGS.inv()) == 0L
                ) {
                    allowShellFlag = (flags and IMGPATCH_CONFIG_FLAG_ALLOW_SHELL) != 0L
                    enableAdbFlag = (flags and IMGPATCH_CONFIG_FLAG_ENABLE_ADBD) != 0L
                    break
                }
            }
            cursor++
        }
    }

    return ParsedImgPatchCapsule(
        moduleParams = parsedParams,
        allowShellFlag = allowShellFlag,
        enableAdbFlag = enableAdbFlag,
    )
}

internal fun readForcedFeaturesFromKernel(
    readFlags: (Int) -> Int = { id -> Natives.getFeatureFlags(id) },
    readValue: (Int) -> Long = { id -> Natives.getFeature(id) },
): List<String> {
    val forced = LinkedHashMap<String, Boolean>()
    for ((id, name) in bootForceFeatureIds) {
        val flags = runCatching { readFlags(id) }.getOrDefault(0)
        if (flags and Natives.FEATURE_FLAG_FORCED == 0) continue
        val value = runCatching { readValue(id) }.getOrDefault(-1L)
        if (value >= 0L) {
            forced[name] = value != 0L
        }
    }
    return canonicalizeForcedFeatures(forced)
}

internal fun mergeRunningBootPatchConfig(
    embedLkmInBoot: Boolean,
    signatureBypass: Boolean,
    kernelForcedFeatures: List<String>,
    moduleParams: ParsedBootModuleParams,
    legacyAllowShell: Boolean = false,
    imgPatchAllowShell: Boolean = false,
    enableAdb: Boolean = false,
): RunningBootPatchConfig {
    val mergedForced = LinkedHashMap<String, Boolean>()
    fun absorb(list: List<String>) {
        for (entry in list) {
            val eq = entry.indexOf('=')
            if (eq <= 0 || eq >= entry.length - 1) continue
            val name = entry.substring(0, eq)
            if (name !in bootForceFeatureNames) continue
            mergedForced[name] = entry.substring(eq + 1) == "1"
        }
    }
    absorb(moduleParams.forcedFeatures)
    // Kernel runtime truth overrides text config when both are available.
    absorb(kernelForcedFeatures)

    return RunningBootPatchConfig(
        allowShell = moduleParams.allowShell || legacyAllowShell || imgPatchAllowShell,
        enableAdb = enableAdb,
        noPreinit = moduleParams.noPreinit,
        noCustomRc = moduleParams.noCustomRc,
        forcedFeatures = canonicalizeForcedFeatures(mergedForced),
        blockModules = moduleParams.blockModules,
        signatureBypass = signatureBypass,
        embedLkmInBoot = embedLkmInBoot,
    )
}

private fun readSuTextFile(path: String): String? = runCatching {
    val file = SuFile.open(path)
    if (!file.isFile) return@runCatching null
    file.newInputStream().bufferedReader(StandardCharsets.UTF_8).use { it.readText() }
}.getOrNull()

private fun suFileExists(path: String): Boolean = runCatching {
    SuFile.open(path).isFile
}.getOrDefault(false)

private fun readSuBytes(path: String): ByteArray? = runCatching {
    val file = SuFile.open(path)
    if (!file.isFile) return@runCatching null
    file.newInputStream().use { it.readBytes() }
}.getOrNull()

private fun cleanupWorkDir(shell: Shell, workDir: File) {
    try {
        shell.newJob().add("rm -rf ${shellArg(workDir.absolutePath)}").exec()
    } catch (_: Throwable) {
    }
    try {
        workDir.deleteRecursively()
    } catch (_: Throwable) {
    }
}

private fun inspectActiveSlotImgPatchCapsule(shell: Shell, slotSuffix: String): ParsedImgPatchCapsule? {
    val bootDevice = "/dev/block/by-name/boot$slotSuffix"
    val workDir = File(ksuApp.cacheDir, "inspect-imgpatch-${System.nanoTime()}")
    if (!workDir.mkdirs()) return null
    try {
        val unpackCmd = "cd ${shellArg(workDir.absolutePath)} && " +
            ksudCmd("magiskboot unpack ${shellArg(bootDevice)}")
        val result = shell.newJob().add(unpackCmd).exec()
        val kernelPath = File(workDir, "kernel").absolutePath
        val kernelBytes = readSuBytes(kernelPath)
        if (kernelBytes == null || kernelBytes.isEmpty()) {
            Log.d(RUNNING_CONFIG_TAG, "ImgPatch unpack produced no kernel (exit=${result.code})")
            return null
        }
        return parseImgPatchCapsuleConfig(kernelBytes)
    } catch (error: Throwable) {
        if (error is CancellationException) throw error
        Log.w(RUNNING_CONFIG_TAG, "Failed to inspect active ImgPatch boot capsule", error)
        return null
    } finally {
        cleanupWorkDir(shell, workDir)
    }
}

private fun inspectActiveSlotRamdisk(shell: Shell, slotSuffix: String): RamdiskPatchSnapshot? {
    val candidates = listOf(
        "/dev/block/by-name/init_boot$slotSuffix",
        "/dev/block/by-name/boot$slotSuffix",
    )
    for (device in candidates) {
        val workDir = File(ksuApp.cacheDir, "inspect-ramdisk-${System.nanoTime()}")
        if (!workDir.mkdirs()) continue
        try {
            val unpackCmd = "cd ${shellArg(workDir.absolutePath)} && " +
                ksudCmd("magiskboot unpack ${shellArg(device)}")
            val unpackResult = shell.newJob().add(unpackCmd).exec()
            if (!unpackResult.isSuccess) continue

            val ramdiskPath = listOf(
                File(workDir, "ramdisk.cpio").absolutePath,
                File(workDir, "vendor_ramdisk/init_boot.cpio").absolutePath,
                File(workDir, "vendor_ramdisk/ramdisk.cpio").absolutePath,
            ).firstOrNull(::suFileExists) ?: continue

            val cpioArg = shellArg(ramdiskPath)
            val hasKsu = shell.newJob()
                .add(ksudCmd("magiskboot cpio $cpioArg ${shellArg("exists kernelsu.ko")}"))
                .exec().isSuccess
            if (!hasKsu) continue

            var parsedParams = ParsedBootModuleParams()
            val configPath = File(workDir, "ksu_config").absolutePath
            if (shell.newJob()
                    .add(ksudCmd("magiskboot cpio $cpioArg ${shellArg("exists ksu_config")}"))
                    .exec().isSuccess &&
                shell.newJob()
                    .add(
                        "cd ${shellArg(workDir.absolutePath)} && " +
                            ksudCmd("magiskboot cpio $cpioArg ${shellArg("extract ksu_config ksu_config")}")
                    )
                    .exec().isSuccess
            ) {
                readSuTextFile(configPath)?.let { text ->
                    parsedParams = parseKsuConfigParams(text)
                }
            }

            val legacyAllowShell = shell.newJob()
                .add(ksudCmd("magiskboot cpio $cpioArg ${shellArg("exists ksu_allow_shell")}"))
                .exec().isSuccess

            var enableAdb = false
            val adbPropsPath = File(workDir, "adb_debug.prop").absolutePath
            if (shell.newJob()
                    .add(ksudCmd("magiskboot cpio $cpioArg ${shellArg("exists force_debuggable")}"))
                    .exec().isSuccess &&
                shell.newJob()
                    .add(
                        "cd ${shellArg(workDir.absolutePath)} && " +
                            ksudCmd("magiskboot cpio $cpioArg ${shellArg("extract adb_debug.prop adb_debug.prop")}")
                    )
                    .exec().isSuccess
            ) {
                enableAdb = readSuTextFile(adbPropsPath)?.let(::hasYukiAdbDebugProps) == true
            }

            return RamdiskPatchSnapshot(
                moduleParams = parsedParams,
                legacyAllowShell = legacyAllowShell,
                enableAdb = enableAdb,
            )
        } catch (error: Throwable) {
            if (error is CancellationException) throw error
            Log.w(RUNNING_CONFIG_TAG, "Failed to inspect active ramdisk on $device", error)
        } finally {
            cleanupWorkDir(shell, workDir)
        }
    }
    return null
}

/**
 * Reads patch-time overrides from the currently running YukiSU boot image / kernel.
 *
 * Strategy:
 * 1. Kernel ioctls via [Natives] (load mode, SuperKey signature bypass, forced features).
 * 2. Live initramfs root files (`/ksu_config`, `/ksu_allow_shell`, `/force_debuggable`,
 *    `/adb_debug.prop`) when available — instant on modern GKI devices with zero block I/O.
 * 3. Targeted active-slot partition fallback via `ksud magiskboot` only for ImgPatch mode
 *    (where config lives in the kernel capsule) or legacy SAR devices where `/` is no longer
 *    initramfs.
 *
 * Returns an all-default [RunningBootPatchConfig] when KernelSU is inactive or no modifications
 * exist.
 */
suspend fun readRunningBootPatchConfig(): RunningBootPatchConfig = withContext(Dispatchers.IO) {
    val ksuActive = runCatching { Natives.isManager || Natives.version > 0 }.getOrDefault(false)
    if (!ksuActive) return@withContext RunningBootPatchConfig()

    val loadMode = runCatching { Natives.getLoadMode() }.getOrDefault(Natives.LOAD_MODE_UNKNOWN)
    val embedLkmInBoot = loadMode == Natives.LOAD_MODE_IMAGE_PATCH
    val signatureBypass = runCatching {
        Natives.isSuperKeyConfigured() && !Natives.isSignatureOk()
    }.getOrDefault(false)
    val kernelForcedFeatures = readForcedFeaturesFromKernel()

    if (!runCatching { rootAvailable() }.getOrDefault(false)) {
        return@withContext mergeRunningBootPatchConfig(
            embedLkmInBoot = embedLkmInBoot,
            signatureBypass = signatureBypass,
            kernelForcedFeatures = kernelForcedFeatures,
            moduleParams = ParsedBootModuleParams(),
        )
    }

    // Tier 1B: live initramfs files in `/` (works in <3ms on GKI devices).
    val rootEnableAdb = suFileExists("/force_debuggable") &&
        readSuTextFile("/adb_debug.prop")?.let(::hasYukiAdbDebugProps) == true

    if (loadMode == Natives.LOAD_MODE_IMAGE_PATCH) {
        // ImgPatch writes /force_debuggable + /adb_debug.prop to initramfs, while module_params
        // and ksu_imgpatch_config live in the active boot partition's kernel capsule.
        val capsule = runCatching {
            withNewRootShell {
                val slot = ksudReadString("boot-info slot-suffix", this)
                inspectActiveSlotImgPatchCapsule(this, slot)
            }
        }.getOrNull()

        return@withContext mergeRunningBootPatchConfig(
            embedLkmInBoot = true,
            signatureBypass = signatureBypass,
            kernelForcedFeatures = kernelForcedFeatures,
            moduleParams = capsule?.moduleParams ?: ParsedBootModuleParams(),
            imgPatchAllowShell = capsule?.allowShellFlag == true,
            enableAdb = rootEnableAdb || capsule?.enableAdbFlag == true,
        )
    }

    val rootKsuConfigText = readSuTextFile("/ksu_config")
    val rootLegacyAllowShell = suFileExists("/ksu_allow_shell")
    val initramfsVisibleAtRoot =
        rootKsuConfigText != null || rootLegacyAllowShell || suFileExists("/kernelsu.ko")

    if (initramfsVisibleAtRoot || loadMode == Natives.LOAD_MODE_LATE) {
        return@withContext mergeRunningBootPatchConfig(
            embedLkmInBoot = false,
            signatureBypass = signatureBypass,
            kernelForcedFeatures = kernelForcedFeatures,
            moduleParams = rootKsuConfigText?.let(::parseKsuConfigParams) ?: ParsedBootModuleParams(),
            legacyAllowShell = rootLegacyAllowShell,
            enableAdb = rootEnableAdb,
        )
    }

    // Tier 2 fallback: legacy SAR device where `/` switched away from initramfs.
    val ramdiskSnapshot = runCatching {
        withNewRootShell {
            val slot = ksudReadString("boot-info slot-suffix", this)
            inspectActiveSlotRamdisk(this, slot)
        }
    }.getOrNull()

    mergeRunningBootPatchConfig(
        embedLkmInBoot = false,
        signatureBypass = signatureBypass,
        kernelForcedFeatures = kernelForcedFeatures,
        moduleParams = ramdiskSnapshot?.moduleParams ?: ParsedBootModuleParams(),
        legacyAllowShell = rootLegacyAllowShell || ramdiskSnapshot?.legacyAllowShell == true,
        enableAdb = rootEnableAdb || ramdiskSnapshot?.enableAdb == true,
    )
}
