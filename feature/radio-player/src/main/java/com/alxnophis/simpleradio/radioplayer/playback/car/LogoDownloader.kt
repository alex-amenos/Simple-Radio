package com.alxnophis.simpleradio.radioplayer.playback.car

import android.os.SystemClock
import timber.log.Timber
import java.io.File
import java.io.FileNotFoundException
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.net.HttpURLConnection
import java.net.MalformedURLException
import java.net.URL
import java.util.concurrent.ConcurrentHashMap

private const val TIMEOUT_MILLIS = 3_000

// The timeouts apply to each read, so without this a server that trickles bytes would hold a download thread for hours.
private const val DEADLINE_MILLIS = 10_000L
private const val RETRY_NETWORK_MILLIS = 30_000L
private const val RETRY_BROKEN_MILLIS = 5 * 60_000L
private const val MAX_BYTES = 2 * 1024 * 1024

/** Downloads a logo to a file, and does not ask again for a while for one that failed. */
internal class LogoDownloader(
    private val open: (String) -> HttpURLConnection = { URL(it).openConnection() as HttpURLConnection },
    private val now: () -> Long = SystemClock::elapsedRealtime,
) {
    private val retryAt = ConcurrentHashMap<String, Long>()

    /** False while a logo that failed is waiting to be tried again. */
    fun canFetch(url: String): Boolean = now() >= (retryAt[url] ?: 0L)

    fun fetch(
        url: String,
        target: File,
    ) {
        if (!canFetch(url)) throw FileNotFoundException("Logo not available")
        target.parentFile?.mkdirs()
        val partial = File.createTempFile("logo", null, target.parentFile)
        try {
            download(url, partial)
            if (!partial.renameTo(target)) throw IOException("Could not store the logo")
        } catch (exception: Exception) {
            // Any failure, a malformed address included, only means there is no logo.
            Timber.d(exception, "Station logo could not be downloaded")
            retryAt[url] = now() + retryDelay(exception)
            throw FileNotFoundException("Logo not available")
        } finally {
            partial.delete()
        }
    }

    private fun download(
        url: String,
        target: File,
    ) {
        val deadline = now() + DEADLINE_MILLIS
        val connection = open(url)
        connection.connectTimeout = TIMEOUT_MILLIS
        connection.readTimeout = TIMEOUT_MILLIS
        try {
            val code = connection.responseCode
            if (code >= HttpURLConnection.HTTP_INTERNAL_ERROR) throw IOException("HTTP $code")
            if (code != HttpURLConnection.HTTP_OK) throw BrokenLogoException("HTTP $code")
            connection.inputStream.use { input -> target.outputStream().use { output -> input.copyLogo(output, deadline) } }
        } finally {
            connection.disconnect()
        }
    }

    private fun InputStream.copyLogo(
        output: OutputStream,
        deadline: Long,
    ) {
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
        var total = 0
        while (true) {
            val read = read(buffer)
            if (read < 0) return
            total += read
            if (total > MAX_BYTES) throw BrokenLogoException("Logo is too large")
            if (now() > deadline) throw BrokenLogoException("Logo takes too long")
            output.write(buffer, 0, read)
        }
    }

    // A network drop passes soon. A wrong address or a bad image stays wrong.
    private fun retryDelay(exception: Exception): Long =
        when (exception) {
            is BrokenLogoException, is MalformedURLException, is RuntimeException -> RETRY_BROKEN_MILLIS
            else -> RETRY_NETWORK_MILLIS
        }

    private class BrokenLogoException(
        message: String,
    ) : IOException(message)
}
