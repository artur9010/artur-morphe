package app.artur9010.patches.shared

import app.morphe.patcher.patch.ApkFileType
import app.morphe.patcher.patch.AppTarget
import app.morphe.patcher.patch.Compatibility

object Constants {
    /**
     * Glovo ships as an XAPK on APKPure (base APK plus ABI and density splits).
     *
     * The patches below target obfuscated class names, which R8 renames on every release, so the
     * compatibility is pinned to the exact version and version code the patches were written for.
     */
    val COMPATIBILITY_GLOVO = Compatibility(
        name = "Glovo",
        packageName = "com.glovo",
        description = "Food, groceries and courier delivery",
        apkFileType = ApkFileType.XAPK,
        // Background color of the Glovo launcher icon.
        appIconColor = 0xFFC333,
        targets = listOf(
            AppTarget(version = "2026.49.0", versionCode = 430120),
        ),
    )
}
