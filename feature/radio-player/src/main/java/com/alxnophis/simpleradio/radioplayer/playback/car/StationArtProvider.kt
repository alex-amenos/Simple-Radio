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
import coil.imageLoader
import com.alxnophis.simpleradio.storage.favorites.repository.FavoriteStationsRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import java.io.FileNotFoundException

/**
 * Serves a downloaded logo of a favorite station as a `content://` URI.
 *
 * It takes a station id and never a URL, and it downloads nothing: [CarStationLogos] does.
 * Only this app, the car and the system may read it.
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
        if (!isAllowedCaller(context)) throw SecurityException("Station logos are not available to this app")
        val faviconUrl = faviconUrlOf(uri.lastPathSegment) ?: throw FileNotFoundException("No logo for $uri")
        val logo = context.imageLoader.cachedLogo(faviconUrl) ?: throw FileNotFoundException("Logo not downloaded")
        return ParcelFileDescriptor.open(logo, ParcelFileDescriptor.MODE_READ_ONLY)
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
