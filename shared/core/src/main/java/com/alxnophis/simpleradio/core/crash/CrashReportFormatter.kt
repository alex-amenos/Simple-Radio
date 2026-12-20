package com.alxnophis.simpleradio.core.crash

internal data class CrashEnvironment(
    val versionName: String,
    val versionCode: Long,
    val buildType: String,
    val androidRelease: String,
    val sdkInt: Int,
    val device: String,
)

internal object CrashReportFormatter {
    const val MAX_REPORT_CHARS = 20_000

    fun format(
        environment: CrashEnvironment,
        threadName: String,
        throwable: Throwable,
    ): String =
        runCatching {
            val header =
                buildString {
                    appendLine("App: ${environment.versionName} (${environment.versionCode}) ${environment.buildType}")
                    appendLine("Android: ${environment.androidRelease} (API ${environment.sdkInt})")
                    appendLine("Device: ${environment.device}")
                    appendLine("Thread: $threadName")
                    appendLine()
                }
            fit(header, stackTraceOf(throwable))
        }.getOrElse { "Crash report unavailable: ${throwable.javaClass.name}" }

    /**
     * Keeps the header, the start of the trace and its end. The end holds the last `Caused by:`,
     * which is usually the root cause, so cutting only the tail would lose the part that matters most.
     */
    private fun fit(
        header: String,
        trace: String,
    ): String {
        if (header.length + trace.length <= MAX_REPORT_CHARS) return header + trace
        val budget = MAX_REPORT_CHARS - header.length - MARKER_RESERVE
        if (budget <= 0) return (header + trace).take(MAX_REPORT_CHARS)
        val head = budget / HEAD_SHARE_DIVISOR
        val tail = budget - head
        val omitted = trace.length - head - tail
        return header + trace.take(head) + "\n... truncated $omitted chars ...\n" + trace.takeLast(tail)
    }

    private fun stackTraceOf(throwable: Throwable): String =
        runCatching { throwable.stackTraceToString() }
            .getOrElse { "Unprintable throwable: ${throwable.javaClass.name}" }

    private const val MARKER_RESERVE = 50
    private const val HEAD_SHARE_DIVISOR = 3
}
