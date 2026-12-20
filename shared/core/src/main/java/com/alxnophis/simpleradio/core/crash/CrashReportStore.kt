package com.alxnophis.simpleradio.core.crash

import android.content.Context
import java.io.File
import java.io.IOException

/**
 * Keeps crash reports as plain text files in a private directory, newest first, and forgets the oldest ones.
 *
 * This is not a preference store, so [com.alxnophis.simpleradio.core.base.crypto.DataCipher] is not used: the file lives in
 * the app private storage and it is the user who decides, after reading it, whether it leaves the device.
 *
 * It does not depend on Koin, so it can be read from the crash handler and from the first screen alike.
 */
class CrashReportStore(
    private val directory: File,
    private val maxReports: Int = DEFAULT_MAX_REPORTS,
) {
    init {
        require(maxReports > 0) { "maxReports must be positive" }
    }

    /**
     * Writes the report and returns whether it was saved. It never throws: it runs while the app is crashing, and a
     * problem here must not replace the original crash.
     */
    fun save(
        text: String,
        timestampMillis: Long,
    ): Boolean =
        try {
            if (!directory.isDirectory && !directory.mkdirs() && !directory.isDirectory) throw IOException("Cannot create $directory")
            val target = File(directory, fileName(timestampMillis))
            // Write aside and rename, so a process killed in the middle never leaves a half written report.
            val temporary = File(directory, "${target.name}$TEMPORARY_SUFFIX")
            temporary.writeText(text)
            if (!temporary.renameTo(target)) throw IOException("Cannot rename $temporary")
            trim()
            true
        } catch (_: Exception) {
            false
        }

    /** The most recent report, or `null` when there is none or it cannot be read. */
    fun latest(): CrashReport? = all().firstOrNull()

    /** Every readable report, newest first. */
    fun all(): List<CrashReport> =
        reportFiles().mapNotNull { file ->
            try {
                CrashReport(id = file.name, timestampMillis = timestampOf(file), text = file.readText())
            } catch (_: IOException) {
                null
            }
        }

    fun delete(id: String) {
        // The id comes from a file name this store wrote, but never trust it to leave the directory.
        if (id != File(id).name) return
        File(directory, id).delete()
    }

    fun clear() {
        directory.listFiles()?.forEach(File::delete)
    }

    private fun trim() {
        reportFiles().drop(maxReports).forEach(File::delete)
        // A temporary file only survives when the process died while writing it.
        directory.listFiles { file -> file.name.endsWith(TEMPORARY_SUFFIX) }?.forEach(File::delete)
    }

    private fun reportFiles(): List<File> =
        directory
            .listFiles { file -> file.isFile && file.name.startsWith(PREFIX) && file.name.endsWith(EXTENSION) }
            .orEmpty()
            .sortedByDescending(File::getName)

    private fun timestampOf(file: File): Long = file.name.removePrefix(PREFIX).removeSuffix(EXTENSION).toLongOrNull() ?: file.lastModified()

    // The timestamp has a fixed width, so sorting the names is sorting by time.
    private fun fileName(timestampMillis: Long): String {
        val digits = timestampMillis.coerceAtLeast(0).toString().padStart(TIMESTAMP_DIGITS, '0')
        return "$PREFIX$digits$EXTENSION"
    }

    companion object {
        const val DEFAULT_MAX_REPORTS = 5
        private const val DIRECTORY_NAME = "crash_reports"
        private const val PREFIX = "crash_"
        private const val EXTENSION = ".txt"
        private const val TEMPORARY_SUFFIX = ".tmp"
        private const val TIMESTAMP_DIGITS = 13

        fun from(context: Context): CrashReportStore = CrashReportStore(File(context.applicationContext.filesDir, DIRECTORY_NAME))
    }
}
