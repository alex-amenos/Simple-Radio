package com.alxnophis.simpleradio.core.crash

import java.io.File

/** Keeps only the last crash report in a single private file. None of its operations throws. */
internal class CrashReportStore(
    directory: File,
) {
    private val file = File(directory, FILE_NAME)

    fun save(report: String) {
        runCatching { file.writeText(report) }
    }

    fun read(): String? =
        runCatching {
            if (file.exists()) {
                file
                    .readText()
                    .takeIf { it.isNotBlank() }
            } else {
                null
            }
        }.getOrNull()

    fun clear() {
        runCatching { file.delete() }
    }

    private companion object {
        const val FILE_NAME = "crash_report.txt"
    }
}
