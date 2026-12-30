package com.alxnophis.simpleradio.radioplayer.playback

import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import com.alxnophis.simpleradio.radioplayer.data.model.RadioStationMother
import org.amshove.kluent.shouldBeEqualTo
import org.amshove.kluent.shouldBeNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
@UnstableApi
internal class RadioStationMediaItemMapperTest {
    @Test
    fun `GIVEN a station WHEN mapped THEN the media id and uri are the station id and stream url`() {
        val mediaItem = RadioStationMother.create(id = "uuid-9", streamUrl = "https://example.com/live.m3u8").toMediaItem()

        mediaItem.mediaId shouldBeEqualTo "uuid-9"
        mediaItem.localConfiguration?.uri.toString() shouldBeEqualTo "https://example.com/live.m3u8"
    }

    @Test
    fun `GIVEN a station WHEN mapped THEN the title is the station name and the artist describes codec and bitrate`() {
        val mediaItem = RadioStationMother.create(name = "Cadena SER", codec = "MP3", bitrate = 128).toMediaItem()

        mediaItem.mediaMetadata.title.toString() shouldBeEqualTo "Cadena SER"
        mediaItem.mediaMetadata.artist.toString() shouldBeEqualTo "MP3 · 128 kbps"
    }

    @Test
    fun `GIVEN a station without codec and bitrate WHEN mapped THEN there is no artist`() {
        val mediaItem = RadioStationMother.create(codec = null, bitrate = null).toMediaItem()

        mediaItem.mediaMetadata.artist.shouldBeNull()
    }

    @Test
    fun `GIVEN a station with favicon WHEN mapped THEN the artwork uri is the favicon`() {
        val mediaItem = RadioStationMother.create(faviconUrl = "https://example.com/ser.png").toMediaItem()

        mediaItem.mediaMetadata.artworkUri.toString() shouldBeEqualTo "https://example.com/ser.png"
    }

    @Test
    fun `GIVEN a station without favicon WHEN mapped THEN there is no artwork uri`() {
        val mediaItem = RadioStationMother.create(faviconUrl = null).toMediaItem()

        mediaItem.mediaMetadata.artworkUri.shouldBeNull()
    }

    @Test
    fun `GIVEN an item whose artwork is the car icon WHEN the phone reads its logo THEN it is the station favicon`() {
        val item = RadioStationMother.create(faviconUrl = "https://example.com/logo.svg").toMediaItem()
        val replaced =
            item.mediaMetadata
                .buildUpon()
                .setArtworkUri(Uri.parse("android.resource://app/drawable/car"))
                .build()

        replaced.stationLogoUri().toString() shouldBeEqualTo "https://example.com/logo.svg"
    }

    @Test
    fun `GIVEN a station WHEN mapped THEN the live playback speed is fixed at 1x`() {
        val mediaItem = RadioStationMother.create().toMediaItem()

        mediaItem.liveConfiguration.maxPlaybackSpeed shouldBeEqualTo 1.0f
    }

    @Test
    fun `GIVEN a media item sent through a bundle WHEN read THEN the station is complete`() {
        val station = RadioStationMother.create()

        MediaItem.fromBundle(station.toMediaItem().toBundle()).toRadioStation() shouldBeEqualTo station
    }

    @Test
    fun `GIVEN a station with null fields WHEN round tripped THEN they stay null`() {
        val station =
            RadioStationMother.create(
                faviconUrl = null,
                codec = null,
                bitrate = null,
                country = null,
                tags = null,
                countryCode = null,
                votes = null,
            )

        MediaItem.fromBundle(station.toMediaItem().toBundle()).toRadioStation() shouldBeEqualTo station
    }

    @Test
    fun `GIVEN a media item without station extras WHEN read THEN there is no station`() {
        MediaItem
            .Builder()
            .setMediaId("uuid-9")
            .build()
            .toRadioStation()
            .shouldBeNull()
    }
}
