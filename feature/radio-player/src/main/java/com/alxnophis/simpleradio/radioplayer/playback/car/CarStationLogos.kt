package com.alxnophis.simpleradio.radioplayer.playback.car

import android.content.Context
import android.net.Uri
import coil.ImageLoader
import coil.annotation.ExperimentalCoilApi
import coil.imageLoader
import coil.request.CachePolicy
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.alxnophis.simpleradio.radioplayer.data.model.RadioStation
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import java.io.File
import java.time.Duration

private const val MAX_DOWNLOADS = 3
private const val DOWNLOAD_TIMEOUT_SECONDS = 10L
private const val LOGO_SIZE_PX = 256

// A logo is tried once per app launch. The service that owns CarStationLogos can be recreated within one, so this outlives it.
private val failedSinceLaunch = mutableSetOf<String>()

/** The file Coil keeps for the logo at [url], shared with the logos the phone app has already shown. */
@OptIn(ExperimentalCoilApi::class)
internal fun ImageLoader.cachedLogo(url: String): File? = diskCache?.openSnapshot(url)?.use { it.data.toFile() }

/** A loader that shares the app's disk cache, with a total time limit and few downloads at once. */
@OptIn(ExperimentalCoilApi::class)
private fun coilDownload(context: Context): suspend (String) -> Boolean {
    val loader =
        context.imageLoader
            .newBuilder()
            .callFactory(OkHttpClient.Builder().callTimeout(Duration.ofSeconds(DOWNLOAD_TIMEOUT_SECONDS)).build())
            .fetcherDispatcher(Dispatchers.IO.limitedParallelism(MAX_DOWNLOADS))
            // Some logo servers forbid caching, and the car reads the logo from the disk cache.
            .respectCacheHeaders(false)
            .build()
    return { url ->
        val request =
            ImageRequest
                .Builder(context)
                .data(url)
                .diskCacheKey(url)
                .memoryCachePolicy(CachePolicy.DISABLED)
                .size(LOGO_SIZE_PX)
                .build()
        val arrived = loader.execute(request) is SuccessResult
        // Coil stores the bytes before decoding them, so what is not an image has to be removed.
        if (!arrived) loader.diskCache?.remove(url)
        arrived
    }
}

/**
 * Downloads the station logos and says which ones the car can draw. It shows its generic icon for the rest, and [onDownloaded] tells it to
 * ask again once one arrives.
 */
internal class CarStationLogos(
    private val context: Context,
    private val scope: CoroutineScope,
    private val download: suspend (String) -> Boolean = coilDownload(context),
    private val cached: (String) -> File? = { context.imageLoader.cachedLogo(it) },
    private val failed: MutableSet<String> = failedSinceLaunch,
    private val onDownloaded: () -> Unit,
) {
    private val pending = mutableSetOf<String>()

    /** The downloaded logo, or null while there is none, which starts the download. */
    fun ready(station: RadioStation): Uri? {
        val url = station.faviconUrl?.takeIf(::canDraw) ?: return null
        if (cached(url) != null) return StationArtProvider.uriFor(context, station.id)
        download(url)
        return null
    }

    /** False when the player would be left with a blank space: no logo, a format it cannot draw or one that failed. */
    fun canLoad(url: String?): Boolean = url != null && canDraw(url) && url !in failed

    private fun canDraw(url: String): Boolean = url.startsWith("https://", ignoreCase = true) && !url.contains(".svg", ignoreCase = true)

    private fun download(url: String) {
        if (url in failed || !pending.add(url)) return
        scope.launch {
            val arrived = download.invoke(url)
            pending.remove(url)
            if (arrived) onDownloaded() else failed.add(url)
        }
    }
}
