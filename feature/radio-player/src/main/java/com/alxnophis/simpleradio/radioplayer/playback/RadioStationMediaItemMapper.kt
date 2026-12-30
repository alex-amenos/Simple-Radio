package com.alxnophis.simpleradio.radioplayer.playback

import android.net.Uri
import android.os.Bundle
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import com.alxnophis.simpleradio.radioplayer.data.model.RadioStation

private const val KEY_NAME = "station_name"
private const val KEY_STREAM_URL = "station_stream_url"
private const val KEY_FAVICON_URL = "station_favicon_url"
private const val KEY_CODEC = "station_codec"
private const val KEY_BITRATE = "station_bitrate"
private const val KEY_COUNTRY = "station_country"
private const val KEY_TAGS = "station_tags"
private const val KEY_COUNTRY_CODE = "station_country_code"
private const val KEY_VOTES = "station_votes"

internal fun RadioStation.toMediaItem(): MediaItem =
    MediaItem
        .Builder()
        .setMediaId(id)
        .setUri(streamUrl)
        .setMediaMetadata(
            MediaMetadata
                .Builder()
                .setTitle(name)
                .setArtist(technicalDescription())
                .setArtworkUri(faviconUrl?.let(Uri::parse))
                .setExtras(toExtras())
                .build(),
        ).setLiveConfiguration(
            MediaItem.LiveConfiguration
                .Builder()
                .setMaxPlaybackSpeed(1.0f)
                .build(),
        ).build()

/**
 * The whole station travels with the item, because a controller receives neither the stream URL nor most of the fields otherwise.
 * The media id already carries the station id.
 */
private fun RadioStation.toExtras(): Bundle =
    Bundle().apply {
        putString(KEY_NAME, name)
        putString(KEY_STREAM_URL, streamUrl)
        putString(KEY_FAVICON_URL, faviconUrl)
        putString(KEY_CODEC, codec)
        bitrate?.let { putInt(KEY_BITRATE, it) }
        putString(KEY_COUNTRY, country)
        putString(KEY_TAGS, tags)
        putString(KEY_COUNTRY_CODE, countryCode)
        votes?.let { putInt(KEY_VOTES, it) }
    }

/** The logo for the phone UI. It comes from the station, because the artwork may hold the icon the car shows for a logo it cannot draw. */
internal fun MediaMetadata.stationLogoUri(): Uri? {
    val station = extras?.takeIf { it.containsKey(KEY_NAME) } ?: return artworkUri
    return station.getString(KEY_FAVICON_URL)?.let(Uri::parse)
}

/** The station this item was built from, or null when the item does not carry one. */
internal fun MediaItem.toRadioStation(): RadioStation? {
    val extras = mediaMetadata.extras ?: return null
    val name = extras.getString(KEY_NAME) ?: return null
    val streamUrl = extras.getString(KEY_STREAM_URL) ?: return null
    return RadioStation(
        id = mediaId,
        name = name,
        streamUrl = streamUrl,
        faviconUrl = extras.getString(KEY_FAVICON_URL),
        codec = extras.getString(KEY_CODEC),
        bitrate = extras.getIntOrNull(KEY_BITRATE),
        country = extras.getString(KEY_COUNTRY),
        tags = extras.getString(KEY_TAGS),
        countryCode = extras.getString(KEY_COUNTRY_CODE),
        votes = extras.getIntOrNull(KEY_VOTES),
    )
}

private fun Bundle.getIntOrNull(key: String): Int? = if (containsKey(key)) getInt(key) else null

/** `MP3 · 128 kbps` from whatever the station reports, or null when it reports neither, so the notification shows only the name. */
internal fun RadioStation.technicalDescription(): String? =
    listOfNotNull(codec, bitrate?.let { "$it kbps" })
        .joinToString(" · ")
        .ifEmpty { null }
