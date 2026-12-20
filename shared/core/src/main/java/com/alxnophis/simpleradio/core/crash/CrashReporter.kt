package com.alxnophis.simpleradio.core.crash

import android.content.Context
import android.os.Build
import androidx.core.content.pm.PackageInfoCompat
import com.alxnophis.simpleradio.core.BuildConfig

/** Saves the crash and always hands control back to the previous handler, so the system reports it as before. */
class CrashUncaughtExceptionHandler(
    private val store: CrashReportStore,
    private val environment: CrashEnvironment,
    private val previous: Thread.UncaughtExceptionHandler?,
) : Thread.UncaughtExceptionHandler {
    override fun uncaughtException(
        thread: Thread,
        throwable: Throwable,
    ) {
        try {
            runCatching {
                store.save(CrashReportFormatter.format(environment, thread.name, throwable))
            }
        } finally {
            previous?.uncaughtException(thread, throwable)
        }
    }
}

object CrashReporter {
    fun install(context: Context) {
        val appContext = context.applicationContext
        Thread.setDefaultUncaughtExceptionHandler(
            CrashUncaughtExceptionHandler(
                store = CrashReportStore(appContext.filesDir),
                environment = environmentOf(appContext),
                previous = Thread.getDefaultUncaughtExceptionHandler(),
            ),
        )
    }

    private fun environmentOf(context: Context): CrashEnvironment {
        val packageInfo = runCatching { context.packageManager.getPackageInfo(context.packageName, 0) }.getOrNull()
        return CrashEnvironment(
            versionName = packageInfo?.versionName ?: UNKNOWN,
            versionCode = packageInfo?.let { PackageInfoCompat.getLongVersionCode(it) } ?: 0L,
            buildType = BuildConfig.BUILD_TYPE,
            androidRelease = Build.VERSION.RELEASE,
            sdkInt = Build.VERSION.SDK_INT,
            device = "${Build.MANUFACTURER} ${Build.MODEL}",
        )
    }

    private const val UNKNOWN = "unknown"
}
