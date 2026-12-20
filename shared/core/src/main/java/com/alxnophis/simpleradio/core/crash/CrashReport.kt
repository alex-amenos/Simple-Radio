package com.alxnophis.simpleradio.core.crash

/**
 * A crash saved on the device, waiting for the user to decide what to do with it.
 *
 * @property id Name of the file that holds the report. It is only meaningful to [CrashReportStore].
 * @property timestampMillis When the app crashed.
 * @property text The full human readable report, exactly what is shown to the user and what is sent.
 */
data class CrashReport(
    val id: String,
    val timestampMillis: Long,
    val text: String,
) {
    /** First line of the stack trace: the exception class and its message. */
    val summary: String
        get() =
            text
                .substringAfter(STACK_TRACE_HEADER, missingDelimiterValue = text)
                .lineSequence()
                .map(String::trim)
                .firstOrNull(String::isNotEmpty)
                .orEmpty()
                .take(MAX_SUMMARY_LENGTH)

    /** App line of the report: package, version, version code and build type. */
    val appInfo: String
        get() = lineValue(APP_FIELD)

    private fun lineValue(name: String): String =
        text
            .lineSequence()
            .firstOrNull { it.startsWith("$name: ") }
            ?.removePrefix("$name: ")
            .orEmpty()

    internal companion object {
        const val APP_FIELD = "App"
        const val STACK_TRACE_HEADER = "Stack trace:"
        private const val MAX_SUMMARY_LENGTH = 120
    }
}
