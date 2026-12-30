package com.alxnophis.simpleradio.radioplayer.playback.car

import android.content.Context
import android.net.Uri
import com.alxnophis.simpleradio.radioplayer.data.model.RadioStation
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileNotFoundException
import java.security.MessageDigest

private const val MAX_DOWNLOADS = 3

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
 * Which station logos the car can draw. It shows its generic icon for the rest, and [onDownloaded] tells it to ask again once one arrives.
 */
internal class CarLogos(
    private val context: Context,
    private val scope: CoroutineScope,
    private val downloader: LogoDownloader = LogoDownloader(),
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO.limitedParallelism(MAX_DOWNLOADS),
    private val onDownloaded: () -> Unit,
) {
    private val pending = mutableSetOf<String>()

    /** The downloaded logo, or null while there is none, which starts the download. */
    fun ready(station: RadioStation): Uri? {
        val url = station.faviconUrl?.takeIf(::canDraw) ?: return null
        if (logoFile(context, url).exists()) return StationArtProvider.uriFor(context, station.id)
        download(url)
        return null
    }

    /** False when the player would be left with a blank space: no logo, a format it cannot draw or one that just failed. */
    fun canLoad(url: String?): Boolean = url != null && canDraw(url) && downloader.canFetch(url)

    private fun canDraw(url: String): Boolean = url.startsWith("https://", ignoreCase = true) && !url.contains(".svg", ignoreCase = true)

    private fun download(url: String) {
        if (!downloader.canFetch(url) || !pending.add(url)) return
        scope.launch {
            val arrived =
                withContext(dispatcher) {
                    try {
                        downloader.fetch(url, logoFile(context, url))
                        true
                    } catch (exception: FileNotFoundException) {
                        // The generic icon stays, and the downloader has already logged why.
                        false
                    }
                }
            pending.remove(url)
            if (arrived) onDownloaded()
        }
    }
}
