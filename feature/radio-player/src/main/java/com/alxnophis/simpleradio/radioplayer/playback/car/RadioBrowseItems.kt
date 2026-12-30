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

/** The nodes of the browse tree: the root, one Favorites tab and its stations. */
internal class RadioBrowseItems(
    private val context: Context,
    private val logos: CarStationLogos,
) {
    fun root(): MediaItem = folder(ROOT_ID, context.getString(R.string.radioplayer_car_favorites), null)

    fun favoritesFolder(): MediaItem =
        folder(FAVORITES_ID, context.getString(R.string.radioplayer_car_favorites), resourceUri(R.drawable.radioplayer_ic_car_favorites))

    fun noFavoritesMessage(): String = context.getString(R.string.radioplayer_car_no_favorites)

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

    // The player and the notification take the artwork of the playing item, so it needs a replacement when it would be blank.
    fun withCarArtwork(item: MediaItem): MediaItem {
        if (logos.canLoad(item.mediaMetadata.artworkUri?.toString())) return item
        return item
            .buildUpon()
            .setMediaMetadata(
                item.mediaMetadata
                    .buildUpon()
                    .setArtworkUri(resourceUri(R.drawable.radioplayer_ic_car_station))
                    .build(),
            ).build()
    }

    private fun artworkUri(station: RadioStation): Uri = logos.ready(station) ?: resourceUri(R.drawable.radioplayer_ic_car_station)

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
