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
import android.os.SystemClock
import com.alxnophis.simpleradio.storage.favorites.repository.FavoriteStationsRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import timber.log.Timber
import java.io.File
import java.io.FileNotFoundException
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Semaphore
import java.util.concurrent.TimeUnit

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
    private val failedAt = ConcurrentHashMap<String, Long>()
    private val downloads = Semaphore(MAX_DOWNLOADS)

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
        if (!file.exists()) fetch(faviconUrl, file)
        return ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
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

    // The car asks for every visible logo, and each wait holds a binder thread that playback commands also need. So downloads are
    // limited, and a logo that failed is not tried again for a while.
    private fun fetch(
        url: String,
        target: File,
    ) {
        val failure = failedAt[url]
        if (failure != null && SystemClock.elapsedRealtime() - failure < RETRY_AFTER_MILLIS) {
            throw FileNotFoundException("Logo not available")
        }
        if (!downloads.tryAcquire(TIMEOUT_MILLIS.toLong(), TimeUnit.MILLISECONDS)) throw FileNotFoundException("Logo not available yet")
        try {
            download(url, target)
        } catch (exception: FileNotFoundException) {
            failedAt[url] = SystemClock.elapsedRealtime()
            throw exception
        } finally {
            downloads.release()
        }
    }

    private fun download(
        url: String,
        target: File,
    ) {
        target.parentFile?.mkdirs()
        val partial = File.createTempFile("logo", null, target.parentFile)
        try {
            val connection = URL(url).openConnection() as HttpURLConnection
            connection.connectTimeout = TIMEOUT_MILLIS
            connection.readTimeout = TIMEOUT_MILLIS
            try {
                if (connection.responseCode != HttpURLConnection.HTTP_OK) throw IOException("HTTP ${connection.responseCode}")
                connection.inputStream.use { input -> partial.outputStream().use { output -> input.copyUpTo(output, MAX_BYTES) } }
            } finally {
                connection.disconnect()
            }
            if (!partial.renameTo(target)) throw IOException("Could not store the logo")
        } catch (exception: Exception) {
            // Any failure, a malformed address included, only means there is no logo.
            Timber.d(exception, "Station logo could not be downloaded")
            throw FileNotFoundException("Logo not available")
        } finally {
            partial.delete()
        }
    }

    private fun java.io.InputStream.copyUpTo(
        output: java.io.OutputStream,
        maxBytes: Int,
    ) {
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
        var total = 0
        while (true) {
            val read = read(buffer)
            if (read < 0) return
            total += read
            if (total > maxBytes) throw IOException("Logo is too large")
            output.write(buffer, 0, read)
        }
    }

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
        private const val TIMEOUT_MILLIS = 3_000
        private const val RETRY_AFTER_MILLIS = 5 * 60_000L
        private const val MAX_DOWNLOADS = 3
        private const val MAX_BYTES = 2 * 1024 * 1024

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
