package com.alxnophis.simpleradio.radioplayer.playback.car

import android.content.ContentProvider
import android.content.ContentResolver
import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.os.Binder
import android.os.ParcelFileDescriptor
import android.os.Process
import com.alxnophis.simpleradio.storage.favorites.repository.FavoriteStationsRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import timber.log.Timber
import java.io.File
import java.io.FileNotFoundException
import java.io.IOException
import java.net.MalformedURLException
import java.net.URL
import java.security.MessageDigest
import java.util.concurrent.Executors

/**
 * Serves the logo of a favorite station as a `content://` URI, downloading it the first time.
 *
 * It takes a station id and never a URL, so it cannot be used to make this app fetch an address of the caller's choosing.
 * Only this app, the car and the system may read it.
 */
internal class StationArtProvider :
    ContentProvider(),
    KoinComponent {
    private val favorites: FavoriteStationsRepository by inject()
    private val downloads = Executors.newFixedThreadPool(MAX_DOWNLOADS)

    internal var downloader = LogoDownloader()

    override fun onCreate(): Boolean = true

    override fun openFile(
        uri: Uri,
        mode: String,
    ): ParcelFileDescriptor {
        if (mode != "r") throw FileNotFoundException("Station logos are read only")
        val context = context ?: throw FileNotFoundException("No context")
        if (!isAllowedCaller(context)) throw SecurityException("Station logos are not available to this app")
        val faviconUrl = faviconUrlOf(uri.lastPathSegment) ?: throw FileNotFoundException("No logo for $uri")
        val file = File(File(context.cacheDir, CACHE_DIR), cacheName(faviconUrl))
        if (file.exists()) return ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
        if (!downloader.canFetch(faviconUrl) || !isWellFormed(faviconUrl)) throw FileNotFoundException("Logo not available")
        return downloadThroughPipe(faviconUrl, file)
    }

    private fun isWellFormed(url: String): Boolean =
        try {
            URL(url)
            true
        } catch (exception: MalformedURLException) {
            Timber.d(exception, "Station logo address is not valid")
            false
        }

    // The car asks for every visible logo, and playback commands need the same binder threads. So a download never runs on one:
    // the caller gets a pipe at once, and a few threads of our own fill it.
    private fun downloadThroughPipe(
        url: String,
        target: File,
    ): ParcelFileDescriptor {
        val (readSide, writeSide) = ParcelFileDescriptor.createReliablePipe()
        downloads.execute { fill(writeSide, url, target) }
        return readSide
    }

    private fun fill(
        pipe: ParcelFileDescriptor,
        url: String,
        target: File,
    ) {
        try {
            if (!target.exists()) downloader.fetch(url, target)
            ParcelFileDescriptor.AutoCloseOutputStream(pipe).use { output -> target.inputStream().use { it.copyTo(output) } }
        } catch (exception: IOException) {
            // Also reached when the caller stops reading before the logo is complete.
            Timber.d(exception, "Station logo could not be served")
            runCatching { pipe.closeWithError("Logo not available") }
        }
    }

    // Station ids are public, so whoever can open a logo can find out which stations are favorites.
    private fun isAllowedCaller(context: Context): Boolean {
        // A call from inside this process has no calling package.
        val caller = callingPackage ?: return Binder.getCallingUid() == Process.myUid()
        return caller == context.packageName || caller in LOGO_READERS
    }

    // openFile is a blocking call on a binder thread, so waiting for the database here does not block the main thread.
    private fun faviconUrlOf(stationId: String?): String? =
        runBlocking { favorites.observeFavorites().first() }
            .firstOrNull { it.id == stationId }
            ?.faviconUrl
            ?.takeIf { it.startsWith("https://", ignoreCase = true) }

    private fun cacheName(url: String): String =
        MessageDigest
            .getInstance("SHA-256")
            .digest(url.toByteArray())
            .joinToString("") { "%02x".format(it) }

    override fun getType(uri: Uri): String = "image/*"

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?,
    ): Cursor? = null

    override fun insert(
        uri: Uri,
        values: ContentValues?,
    ): Uri? = null

    override fun delete(
        uri: Uri,
        selection: String?,
        selectionArgs: Array<out String>?,
    ): Int = 0

    override fun update(
        uri: Uri,
        values: ContentValues?,
        selection: String?,
        selectionArgs: Array<out String>?,
    ): Int = 0

    companion object {
        // Android Auto, the system UI and the car's own media apps. A new car host that shows no logos needs to be added here.
        private val LOGO_READERS =
            setOf(
                "com.google.android.projection.gearhead",
                "com.android.systemui",
                "com.android.bluetooth",
                "com.android.car.media",
                "com.android.car.carlauncher",
            )
        private const val CACHE_DIR = "station_art"
        private const val MAX_DOWNLOADS = 3

        fun uriFor(
            context: Context,
            stationId: String,
        ): Uri =
            Uri
                .Builder()
                .scheme(ContentResolver.SCHEME_CONTENT)
                .authority("${context.packageName}.stationart")
                .appendPath(stationId)
                .build()
    }
}
