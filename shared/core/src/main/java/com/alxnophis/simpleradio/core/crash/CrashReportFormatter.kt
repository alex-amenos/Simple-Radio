package com.alxnophis.simpleradio.core.crash

data class CrashEnvironment(
    val versionName: String,
    val versionCode: Long,
    val buildType: String,
    val androidRelease: String,
    val sdkInt: Int,
    val device: String,
)

object CrashReportFormatter {
    const val MAX_REPORT_CHARS = 20_000

    fun format(
        environment: CrashEnvironment,
        threadName: String,
        throwable: Throwable,
    ): String =
        runCatching {
            buildString {
                appendLine("App: ${environment.versionName} (${environment.versionCode}) ${environment.buildType}")
                appendLine("Android: ${environment.androidRelease} (API ${environment.sdkInt})")
                appendLine("Device: ${environment.device}")
                appendLine("Thread: $threadName")
                appendLine()
                append(stackTraceOf(throwable))
            }.take(MAX_REPORT_CHARS)
        }.getOrElse { "Crash report unavailable: ${throwable.javaClass.name}" }

    private fun stackTraceOf(throwable: Throwable): String =
        runCatching { throwable.stackTraceToString() }
            .getOrElse { "Unprintable throwable: ${throwable.javaClass.name}" }
}
