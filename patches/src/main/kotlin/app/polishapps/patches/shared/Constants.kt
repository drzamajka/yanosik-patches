package app.polishapps.patches.shared

import app.morphe.patcher.patch.ApkFileType
import app.morphe.patcher.patch.AppTarget
import app.morphe.patcher.patch.Compatibility
import app.morphe.patcher.patch.SupportedAbi

object Constants {
    const val YANOSIK_26_8_1 = "26.8.1"
    const val YANOSIK_26_9_0 = "26.9.0"
    const val YANOSIK_26_10_0 = "26.10.0"
    const val YANOSIK_26_11_0 = "26.11.0"
    const val YANOSIK_26_11_1 = "26.11.1"

    private val TARGET_26_8_1 = AppTarget(
        version = YANOSIK_26_8_1,
        versionCodes = mapOf(SupportedAbi.ARM64_V8A to 6001507, SupportedAbi.ARMEABI_V7A to 6001507),
    )
    private val TARGET_26_9_0 = AppTarget(
        version = YANOSIK_26_9_0,
        versionCodes = mapOf(SupportedAbi.ARM64_V8A to 6001512),
    )
    private val TARGET_26_10_0 = AppTarget(
        version = YANOSIK_26_10_0,
        versionCodes = mapOf(SupportedAbi.ARM64_V8A to 6012223),
    )

    private val TARGET_26_11_0 = AppTarget(
        version = YANOSIK_26_11_0,
        versionCodes = mapOf(SupportedAbi.ARM64_V8A to 6012229),
        minSdk = 28,
    )

    private val TARGET_26_11_1 = AppTarget(
        version = YANOSIK_26_11_1,
        versionCodes = mapOf(SupportedAbi.ARM64_V8A to 6012232),
        isExperimental = true,
        minSdk = 29,
        description = "Experimental. The tested PairIP build redirected to Google Play on launch after signing.",
    )

    private fun yanosik(vararg targets: AppTarget) = Compatibility(
        name = "Yanosik",
        packageName = "pl.neptis.yanosik.mobi.android",
        apkFileType = ApkFileType.APKM,
        appIconColor = 0xD4443C,
        targets = targets.toList(),
    )

    /**
     * Yanosik is distributed by APKMirror as an APKM bundle.
     *
     * Targets are pinned to exact version codes because the obfuscated class names the patches rely
     * on (gbf, kbb, fz1, ...) change between releases. Each patch keeps its targets per version, see
     * [targetsFor].
     */
    val COMPATIBILITY_YANOSIK = yanosik(TARGET_26_8_1, TARGET_26_9_0, TARGET_26_10_0, TARGET_26_11_0)

    val COMPATIBILITY_YANOSIK_WITH_PREVIEW = yanosik(
        TARGET_26_8_1, TARGET_26_9_0, TARGET_26_10_0, TARGET_26_11_0, TARGET_26_11_1,
    )

    val COMPATIBILITY_YANOSIK_26_11 = yanosik(TARGET_26_11_0, TARGET_26_11_1)
}
