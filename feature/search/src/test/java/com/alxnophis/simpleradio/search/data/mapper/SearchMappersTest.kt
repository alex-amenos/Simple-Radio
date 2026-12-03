package com.alxnophis.simpleradio.search.data.mapper

import com.alxnophis.simpleradio.api.radiobrowser.model.RadioStationApiModel
import com.alxnophis.simpleradio.storage.favorites.model.FavoriteStation
import org.amshove.kluent.shouldBeEqualTo
import org.amshove.kluent.shouldBeNull
import org.junit.jupiter.api.Test

internal class SearchMappersTest {
    @Test
    fun `GIVEN api url and resolved url differ WHEN mapped THEN url and streamUrl keep their own values`() {
        val station =
            apiStation(
                url = "http://example.com/station",
                urlResolved = "https://example.com/stream",
            ).toStationOrNull()

        station?.url shouldBeEqualTo "http://example.com/station"
        station?.streamUrl shouldBeEqualTo "https://example.com/stream"
    }

    @Test
    fun `GIVEN resolved url is not https WHEN mapped THEN station is dropped`() {
        apiStation(urlResolved = "http://example.com/stream").toStationOrNull().shouldBeNull()
    }

    @Test
    fun `GIVEN an API station with every field WHEN mapped THEN every field is copied`() {
        val api =
            RadioStationApiModel(
                changeUuid = "change-uuid",
                stationUuid = "station-uuid",
                serverUuid = "server-uuid",
                name = "Station Name",
                url = "http://example.com/station",
                urlResolved = "https://example.com/stream",
                homepage = "https://example.com/home",
                favicon = "https://example.com/favicon.png",
                tags = "jazz,rock",
                country = "Spain",
                countryCode = "ES",
                iso31662 = "ES-M",
                state = "Madrid",
                language = "spanish",
                languageCodes = "es",
                votes = 42,
                lastChangeTime = "2026-01-01T10:00:00Z",
                codec = "MP3",
                bitrate = 128,
                hls = true,
                lastCheckOk = true,
                lastCheckTime = "2026-01-02T10:00:00Z",
                lastCheckOkTime = "2026-01-03T10:00:00Z",
                lastLocalCheckTime = "2026-01-04T10:00:00Z",
                clickTimestamp = "2026-01-05T10:00:00Z",
                clickCount = 7,
                clickTrend = -3,
                sslError = false,
                geoLat = 40.4168,
                geoLong = -3.7038,
                hasExtendedInfo = true,
            )

        val station = api.toStationOrNull()

        station shouldBeEqualTo
            FavoriteStation(
                id = "station-uuid",
                name = "Station Name",
                streamUrl = "https://example.com/stream",
                faviconUrl = "https://example.com/favicon.png",
                codec = "MP3",
                bitrate = 128,
                country = "Spain",
                changeUuid = "change-uuid",
                serverUuid = "server-uuid",
                url = "http://example.com/station",
                homepage = "https://example.com/home",
                tags = "jazz,rock",
                countryCode = "ES",
                iso31662 = "ES-M",
                state = "Madrid",
                language = "spanish",
                languageCodes = "es",
                votes = 42,
                lastChangeTime = "2026-01-01T10:00:00Z",
                hls = true,
                lastCheckOk = true,
                lastCheckTime = "2026-01-02T10:00:00Z",
                lastCheckOkTime = "2026-01-03T10:00:00Z",
                lastLocalCheckTime = "2026-01-04T10:00:00Z",
                clickTimestamp = "2026-01-05T10:00:00Z",
                clickCount = 7,
                clickTrend = -3,
                sslError = false,
                geoLat = 40.4168,
                geoLong = -3.7038,
                hasExtendedInfo = true,
            )
    }

    private fun apiStation(
        url: String? = null,
        urlResolved: String? = "https://example.com/stream",
        votes: Int? = null,
        hls: Boolean? = null,
    ) = RadioStationApiModel(
        stationUuid = "1",
        name = "Station",
        url = url,
        urlResolved = urlResolved,
        homepage = "https://example.com",
        votes = votes,
        hls = hls,
    )
}
