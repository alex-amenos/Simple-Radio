package com.alxnophis.simpleradio.radioplayer.playback.car

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import androidx.annotation.DrawableRes
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import com.alxnophis.simpleradio.radioplayer.R
import com.alxnophis.simpleradio.radioplayer.data.model.RadioStation
import com.alxnophis.simpleradio.radioplayer.playback.technicalDescription

internal const val ROOT_ID = "radio.root"
internal const val FAVORITES_ID = "radio.favorites"
internal const val NO_FAVORITES_ID = "radio.favorites.empty"

/** The nodes of the browse tree: the root, one Favorites tab and its stations. */
internal class RadioBrowseItems(
    private val context: Context,
) {
    fun root(): MediaItem = folder(ROOT_ID, context.getString(R.string.radioplayer_car_favorites), null)

    fun favoritesFolder(): MediaItem =
        folder(FAVORITES_ID, context.getString(R.string.radioplayer_car_favorites), resourceUri(R.drawable.radioplayer_ic_car_favorites))

    // Cars draw their own generic text for an empty list, so the hint is an empty folder that says what to do.
    fun noFavorites(): MediaItem = folder(NO_FAVORITES_ID, context.getString(R.string.radioplayer_car_no_favorites), null)

    fun station(station: RadioStation): MediaItem =
        MediaItem
            .Builder()
            .setMediaId(station.id)
            .setMediaMetadata(
                MediaMetadata
                    .Builder()
                    .setTitle(station.name)
                    .setArtist(station.technicalDescription())
                    .setArtworkUri(artworkUri(station))
                    .setIsBrowsable(false)
                    .setIsPlayable(true)
                    .setMediaType(MediaMetadata.MEDIA_TYPE_RADIO_STATION)
                    .build(),
            ).build()

    private fun folder(
        id: String,
        title: String,
        artworkUri: Uri?,
    ): MediaItem =
        MediaItem
            .Builder()
            .setMediaId(id)
            .setMediaMetadata(
                MediaMetadata
                    .Builder()
                    .setTitle(title)
                    .setArtworkUri(artworkUri)
                    .setIsBrowsable(true)
                    .setIsPlayable(false)
                    .setMediaType(MediaMetadata.MEDIA_TYPE_FOLDER_RADIO_STATIONS)
                    .build(),
            ).build()

    private fun artworkUri(station: RadioStation): Uri =
        if (station.faviconUrl == null) {
            resourceUri(R.drawable.radioplayer_ic_car_station)
        } else {
            StationArtProvider.uriFor(context, station.id)
        }

    private fun resourceUri(
        @DrawableRes id: Int,
    ): Uri =
        Uri
            .Builder()
            .scheme(ContentResolver.SCHEME_ANDROID_RESOURCE)
            .authority(context.resources.getResourcePackageName(id))
            .appendPath(context.resources.getResourceTypeName(id))
            .appendPath(context.resources.getResourceEntryName(id))
            .build()
}
