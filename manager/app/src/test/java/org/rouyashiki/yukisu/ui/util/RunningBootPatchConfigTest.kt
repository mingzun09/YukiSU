package org.rouyashiki.yukisu.ui.util

import org.rouyashiki.yukisu.Natives
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.charset.StandardCharsets
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RunningBootPatchConfigTest {
    @Test
    fun emptyOrDefaultKsuConfigLeavesAllOverridesDisabled() {
        assertEquals(ParsedBootModuleParams(), parseKsuConfigParams(""))
        assertEquals(ParsedBootModuleParams(), parseKsuConfigParams("   \n\t  "))
        assertEquals(
            ParsedBootModuleParams(),
            parseKsuConfigParams("bundled=1 imgpatch=1 uts_boot_global=1"),
        )
    }

    @Test
    fun parsesFullRamdiskKsuConfigParamsAccurately() {
        val parsed = parseKsuConfigParams(
            "bundled=1 allow_shell=1 norc=1 preinit=0 " +
                "force_feature=108:1,su_compat:0,adb_root:0x1 " +
                "block_modules=oplus_secure_guard,vr uts_boot_global=1",
        )
        assertTrue(parsed.allowShell)
        assertTrue(parsed.noCustomRc)
        assertTrue(parsed.noPreinit)
        assertEquals(
            listOf("su_compat=0", "adb_root=1", "avc_spoof=1"),
            parsed.forcedFeatures,
        )
        assertEquals("oplus_secure_guard,vr", parsed.blockModules)
    }

    @Test
    fun parsesKernelBoolVariantsAndRepeatedForceFeatureOverrides() {
        val parsed = parseKsuConfigParams(
            "allow_shell=off norc=Y preinit=true " +
                "force_feature=su_compat:1 force_feature=0:0,kernel_umount:1 " +
                "block_modules=mkp",
        )
        assertFalse(parsed.allowShell)
        assertTrue(parsed.noCustomRc)
        assertFalse(parsed.noPreinit)
        assertEquals(listOf("su_compat=0", "kernel_umount=1"), parsed.forcedFeatures)
        assertEquals("mkp", parsed.blockModules)

        val bareFlags = parseKsuConfigParams("allow_shell norc preinit=false")
        assertTrue(bareFlags.allowShell)
        assertTrue(bareFlags.noCustomRc)
        assertTrue(bareFlags.noPreinit)
    }

    @Test
    fun ignoresInvalidBlockModulesAndInvalidForceFeatures() {
        val parsed = parseKsuConfigParams(
            "force_feature=unknown:1,su_compat:notanumber,badentry " +
                "block_modules=bad-name!",
        )
        assertEquals(emptyList(), parsed.forcedFeatures)
        assertEquals("", parsed.blockModules)
    }

    @Test
    fun validatesYukiAdbDebugPropsWithoutFalsePositives() {
        assertFalse(hasYukiAdbDebugProps(""))
        assertFalse(hasYukiAdbDebugProps("ro.debuggable=1\n"))
        assertFalse(hasYukiAdbDebugProps("ro.debuggable=1\nro.force.debuggable=1\n"))
        assertTrue(
            hasYukiAdbDebugProps(
                "ro.debuggable=1\nro.force.debuggable=1\nro.adb.secure=0\n",
            ),
        )
        assertTrue(
            hasYukiAdbDebugProps(
                "# comment\nro.debuggable=1\nro.force.debuggable=1\nro.adb.secure=0\npersist.custom=1\n",
            ),
        )
    }

    @Test
    fun parsesImgPatchCapsuleModuleParamsAndEmbeddedConfigStruct() {
        val kernel = buildSyntheticImgPatchKernel(
            moduleParams = "imgpatch=1 norc=1 preinit=0 force_feature=kernel_umount:0 block_modules=mkp,vr",
            imgPatchFlags = (1L shl 0) or (1L shl 1) or (1L shl 3), // ALLOW_SHELL | ENABLE_ADBD | BUNDLED
        )
        val parsed = parseImgPatchCapsuleConfig(kernel)
        assertNotNull(parsed)
        assertTrue(parsed.allowShellFlag)
        assertTrue(parsed.enableAdbFlag)
        assertTrue(parsed.moduleParams.noCustomRc)
        assertTrue(parsed.moduleParams.noPreinit)
        assertEquals(listOf("kernel_umount=0"), parsed.moduleParams.forcedFeatures)
        assertEquals("mkp,vr", parsed.moduleParams.blockModules)
    }

    @Test
    fun stockKernelAndUnmodifiedImgPatchCapsuleProduceNoOverrides() {
        val stockKernel = ByteArray(1024)
        assertNull(parseImgPatchCapsuleConfig(stockKernel))

        val unmodifiedImgPatch = buildSyntheticImgPatchKernel(
            moduleParams = "imgpatch=1",
            imgPatchFlags = 1L shl 3, // BUNDLED only
        )
        val parsed = parseImgPatchCapsuleConfig(unmodifiedImgPatch)
        assertNotNull(parsed)
        assertFalse(parsed.allowShellFlag)
        assertFalse(parsed.enableAdbFlag)
        assertEquals(ParsedBootModuleParams(), parsed.moduleParams)
    }

    @Test
    fun readsForcedFeaturesFromKernelFlagsAndMergesWithRuntimePrecedence() {
        val flagsById = mapOf(
            Natives.FEATURE_SU_COMPAT to (Natives.FEATURE_FLAG_SUPPORTED or Natives.FEATURE_FLAG_FORCED),
            Natives.FEATURE_KERNEL_UMOUNT to Natives.FEATURE_FLAG_SUPPORTED, // not forced
            Natives.FEATURE_AVC_SPOOF to (Natives.FEATURE_FLAG_SUPPORTED or Natives.FEATURE_FLAG_FORCED),
        )
        val valuesById = mapOf(
            Natives.FEATURE_SU_COMPAT to 0L,
            Natives.FEATURE_KERNEL_UMOUNT to 1L,
            Natives.FEATURE_AVC_SPOOF to 1L,
        )
        val kernelForced = readForcedFeaturesFromKernel(
            readFlags = { id -> flagsById[id] ?: 0 },
            readValue = { id -> valuesById[id] ?: -1L },
        )
        assertEquals(listOf("su_compat=0", "avc_spoof=1"), kernelForced)

        val merged = mergeRunningBootPatchConfig(
            embedLkmInBoot = false,
            signatureBypass = true,
            kernelForcedFeatures = kernelForced,
            moduleParams = ParsedBootModuleParams(
                allowShell = false,
                noPreinit = true,
                noCustomRc = false,
                forcedFeatures = listOf("su_compat=1", "adb_root=1"),
                blockModules = "oplus_secure_guard",
            ),
            legacyAllowShell = true,
            enableAdb = true,
        )
        assertTrue(merged.allowShell)
        assertTrue(merged.enableAdb)
        assertTrue(merged.noPreinit)
        assertFalse(merged.noCustomRc)
        assertTrue(merged.signatureBypass)
        assertFalse(merged.embedLkmInBoot)
        assertTrue(merged.hasBlockedModules)
        assertEquals("oplus_secure_guard", merged.blockModules)
        // Kernel runtime truth (su_compat=0) wins over stale text value (su_compat=1), while preserving adb_root=1.
        assertEquals(
            listOf("su_compat=0", "adb_root=1", "avc_spoof=1"),
            merged.forcedFeatures,
        )
    }

    private fun buildSyntheticImgPatchKernel(
        moduleParams: String,
        imgPatchFlags: Long,
    ): ByteArray {
        val capsuleOffset = 128 // 16-byte aligned and >= 64
        val headerSize = 112
        val moduleSize = 640
        val moduleOffset = headerSize
        val paramsBytes = (moduleParams + "\u0000").toByteArray(StandardCharsets.UTF_8)
        val paramsOffset = moduleOffset + moduleSize
        val capsuleSize = ((paramsOffset + paramsBytes.size + 15) / 16) * 16
        val image = ByteArray(capsuleOffset + capsuleSize)
        val buf = ByteBuffer.wrap(image).order(ByteOrder.LITTLE_ENDIAN)

        val magic = "KSULKM1\u0000".toByteArray(StandardCharsets.US_ASCII)
        System.arraycopy(magic, 0, image, capsuleOffset, magic.size)
        buf.putInt(capsuleOffset + 8, 2) // version = 2
        buf.putInt(capsuleOffset + 12, headerSize)
        buf.putLong(capsuleOffset + 16, capsuleSize.toLong())
        buf.putLong(capsuleOffset + 24, moduleOffset.toLong())
        buf.putLong(capsuleOffset + 32, moduleSize.toLong())
        buf.putLong(capsuleOffset + 96, paramsOffset.toLong())
        buf.putLong(capsuleOffset + 104, paramsBytes.size.toLong())

        // Embedded struct ksu_imgpatch_config ("KSUICFG1") inside module payload.
        val cfgOffset = capsuleOffset + moduleOffset + 32
        buf.putLong(cfgOffset, 0x314746434955534bL)
        buf.putInt(cfgOffset + 8, 1) // version
        buf.putInt(cfgOffset + 12, 512) // size
        buf.putLong(cfgOffset + 16, imgPatchFlags)

        System.arraycopy(paramsBytes, 0, image, capsuleOffset + paramsOffset, paramsBytes.size)
        return image
    }
}
