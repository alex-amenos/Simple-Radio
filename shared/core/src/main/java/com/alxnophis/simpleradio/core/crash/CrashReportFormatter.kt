package com.alxnophis.simpleradio.core.crash

import java.time.Instant

/** Builds the text of a crash report. It only uses the JVM, so it is tested without Android. */
object CrashReportFormatter {
    internal const val MAX_STACK_TRACE_LENGTH = 24_000

    fun format(
        environment: CrashEnvironment,
        threadName: String,
        throwable: Throwable,
        timestampMillis: Long,
    ): String =
        buildString {
            appendLine("Simple Radio crash report")
            appendLine("Time: ${Instant.ofEpochMilli(timestampMillis)}")
            appendLine(
                "${CrashReport.APP_FIELD}: ${environment.applicationId} ${environment.versionName} " +
                    "(${environment.versionCode}) ${environment.buildType}",
            )
            appendLine("Android: ${environment.androidRelease} (API ${environment.sdkInt})")
            appendLine("Device: ${environment.manufacturer} ${environment.model}")
            appendLine("Locale: ${environment.locale}")
            appendLine("Thread: $threadName")
            appendLine()
            appendLine(CrashReport.STACK_TRACE_HEADER)
            append(stackTrace(throwable))
        }

    /**
     * A very deep or very chained exception can be huge. The top of the trace shows where it was thrown and the end
     * has the root cause, so when it is too long the middle is the part that goes.
     */
    private fun stackTrace(throwable: Throwable): String {
        val trace =
            try {
                throwable.stackTraceToString()
            } catch (_: Throwable) {
                // A throwable whose own toString or getMessage throws must not hide the crash.
                "${throwable.javaClass.name}: <the stack trace could not be printed>"
            }
        return trace.abbreviate(MAX_STACK_TRACE_LENGTH).trimEnd()
    }
}

/** Keeps the start (40%) and the end (60%) of the text and says how much was left out in between. */
internal fun String.abbreviate(maxLength: Int): String {
    if (length <= maxLength) return this
    val omitted = length - maxLength
    val marker = "\n[... $omitted characters omitted ...]\n"
    val budget = (maxLength - marker.length).coerceAtLeast(0)
    val head = (budget * HEAD_SHARE).toInt()
    val tail = budget - head
    return safeSubstring(0, head) + marker + safeSubstring(length - tail, length)
}

private fun String.safeSubstring(
    start: Int,
    end: Int,
): String {
    var from = start
    var to = end
    // Do not cut a surrogate pair in half: it would not survive being encoded.
    if (from in 1 until length && this[from].isLowSurrogate()) from++
    if (to in 1 until length && this[to - 1].isHighSurrogate()) to--
    return if (from >= to) "" else substring(from, to)
}

private const val HEAD_SHARE = 0.4
