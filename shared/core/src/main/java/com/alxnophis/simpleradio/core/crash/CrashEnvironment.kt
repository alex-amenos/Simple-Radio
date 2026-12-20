package com.alxnophis.simpleradio.core.crash

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.pm.PackageInfoCompat
import com.alxnophis.simpleradio.core.BuildConfig
import java.util.Locale

/**
 * What a developer needs to know about the build and the device to reproduce a crash.
 * The stack trace of a release build is obfuscated, so the version and build type are what lets it be matched with a `mapping.txt`.
 */
data class CrashEnvironment(
    val applicationId: String,
    val versionName: String,
    val versionCode: Long,
    val buildType: String,
    val androidRelease: String,
    val sdkInt: Int,
    val manufacturer: String,
    val model: String,
    val locale: String,
) {
    companion object {
        /** Reads the environment once, at install time, so the crash handler never has to call into the system. */
        fun from(context: Context): CrashEnvironment {
            val packageInfo =
                try {
                    context.packageManager.getPackageInfo(context.packageName, 0)
                } catch (_: PackageManager.NameNotFoundException) {
                    null
                }
            return CrashEnvironment(
                applicationId = context.packageName,
                versionName = packageInfo?.versionName.orEmpty(),
                versionCode = packageInfo?.let(PackageInfoCompat::getLongVersionCode) ?: 0L,
                buildType = BuildConfig.BUILD_TYPE,
                androidRelease = Build.VERSION.RELEASE.orEmpty(),
                sdkInt = Build.VERSION.SDK_INT,
                manufacturer = Build.MANUFACTURER.orEmpty(),
                model = Build.MODEL.orEmpty(),
                locale = Locale.getDefault().toLanguageTag(),
            )
        }
    }
}
