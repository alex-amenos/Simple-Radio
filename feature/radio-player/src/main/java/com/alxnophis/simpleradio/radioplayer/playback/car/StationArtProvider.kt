package com.alxnophis.simpleradio.radioplayer.playback.car

import android.content.ContentProvider
import android.content.ContentResolver
import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.os.ParcelFileDescriptor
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

/**
 * Serves the logo of a favorite station as a `content://` URI, downloading it the first time.
 *
 * It takes a station id and never a URL, so another app cannot use it to make this app fetch an address of its choosing.
 */
internal class StationArtProvider :
    ContentProvider(),
    KoinComponent {
    private val favorites: FavoriteStationsRepository by inject()

    override fun onCreate(): Boolean = true

    override fun openFile(
        uri: Uri,
        mode: String,
    ): ParcelFileDescriptor {
        if (mode != "r") throw FileNotFoundException("Station logos are read only")
        val context = context ?: throw FileNotFoundException("No context")
        val faviconUrl = faviconUrlOf(uri.lastPathSegment) ?: throw FileNotFoundException("No logo for $uri")
        val file = File(File(context.cacheDir, CACHE_DIR), faviconUrl.hashCode().toUInt().toString())
        if (!file.exists()) download(faviconUrl, file)
        return ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
    }

    // openFile is a blocking call on a binder thread, so waiting for the database here does not block the main thread.
    private fun faviconUrlOf(stationId: String?): String? =
        runBlocking { favorites.observeFavorites().first() }
            .firstOrNull { it.id == stationId }
            ?.faviconUrl
            ?.takeIf { it.startsWith("https://", ignoreCase = true) }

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
        } catch (exception: IOException) {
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
        private const val CACHE_DIR = "station_art"
        private const val TIMEOUT_MILLIS = 5_000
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
