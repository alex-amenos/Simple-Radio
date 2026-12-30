package com.alxnophis.simpleradio.radioplayer.playback.car

import android.content.Context
import android.net.Uri
import android.os.SystemClock
import com.alxnophis.simpleradio.radioplayer.data.model.RadioStation
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap

private const val MAX_DOWNLOADS = 3
private const val TIMEOUT_MILLIS = 3_000

// The timeouts apply to each read, so without this a server that trickles bytes would hold a download thread for hours.
private const val DEADLINE_MILLIS = 10_000L
private const val RETRY_AFTER_MILLIS = 60_000L
private const val MAX_BYTES = 2 * 1024 * 1024

/** Where the logo at [url] is stored once downloaded. */
internal fun logoFile(
    context: Context,
    url: String,
): File {
    val name =
        MessageDigest
            .getInstance("SHA-256")
            .digest(url.toByteArray())
            .joinToString("") { "%02x".format(it) }
    return File(File(context.cacheDir, "station_art"), name)
}

/**
 * Downloads the station logos and says which ones the car can draw. It shows its generic icon for the rest, and [onDownloaded] tells it to
 * ask again once one arrives.
 */
internal class CarStationLogos(
    private val context: Context,
    private val scope: CoroutineScope,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO.limitedParallelism(MAX_DOWNLOADS),
    private val open: (String) -> HttpURLConnection = { URL(it).openConnection() as HttpURLConnection },
    private val now: () -> Long = SystemClock::elapsedRealtime,
    private val onDownloaded: () -> Unit,
) {
    private val pending = mutableSetOf<String>()
    private val retryAt = ConcurrentHashMap<String, Long>()

    /** The downloaded logo, or null while there is none, which starts the download. */
    fun ready(station: RadioStation): Uri? {
        val url = station.faviconUrl?.takeIf(::canDraw) ?: return null
        if (logoFile(context, url).exists()) return StationArtProvider.uriFor(context, station.id)
        download(url)
        return null
    }

    /** False when the player would be left with a blank space: no logo, a format it cannot draw or one that just failed. */
    fun canLoad(url: String?): Boolean = url != null && canDraw(url) && !failedRecently(url)

    private fun canDraw(url: String): Boolean = url.startsWith("https://", ignoreCase = true) && !url.contains(".svg", ignoreCase = true)

    private fun failedRecently(url: String): Boolean = now() < (retryAt[url] ?: 0L)

    private fun download(url: String) {
        if (failedRecently(url) || !pending.add(url)) return
        scope.launch {
            val arrived = withContext(dispatcher) { store(url, logoFile(context, url)) }
            pending.remove(url)
            if (arrived) onDownloaded()
        }
    }

    private fun store(
        url: String,
        target: File,
    ): Boolean {
        target.parentFile?.mkdirs()
        val partial = File.createTempFile("logo", null, target.parentFile)
        return try {
            fetch(url, partial)
            partial.renameTo(target)
        } catch (exception: Exception) {
            // Any failure, a malformed address included, only means the generic icon stays.
            Timber.d(exception, "Station logo could not be downloaded")
            retryAt[url] = now() + RETRY_AFTER_MILLIS
            false
        } finally {
            partial.delete()
        }
    }

    private fun fetch(
        url: String,
        target: File,
    ) {
        val deadline = now() + DEADLINE_MILLIS
        val connection = open(url)
        connection.connectTimeout = TIMEOUT_MILLIS
        connection.readTimeout = TIMEOUT_MILLIS
        try {
            if (connection.responseCode != HttpURLConnection.HTTP_OK) throw IOException("HTTP ${connection.responseCode}")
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
            if (total > MAX_BYTES) throw IOException("Logo is too large")
            if (now() > deadline) throw IOException("Logo takes too long")
            output.write(buffer, 0, read)
        }
    }
}
