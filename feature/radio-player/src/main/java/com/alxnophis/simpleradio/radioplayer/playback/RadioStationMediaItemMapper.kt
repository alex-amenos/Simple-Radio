package com.alxnophis.simpleradio.radioplayer.playback

import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import com.alxnophis.simpleradio.radioplayer.data.model.RadioStation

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
                .build(),
        ).setLiveConfiguration(
            MediaItem.LiveConfiguration
                .Builder()
                .setMaxPlaybackSpeed(1.0f)
                .build(),
        ).build()

/** `MP3 · 128 kbps` from whatever the station reports, or null when it reports neither, so the notification shows only the name. */
private fun RadioStation.technicalDescription(): String? =
    listOfNotNull(codec, bitrate?.let { "$it kbps" })
        .joinToString(" · ")
        .ifEmpty { null }
