package com.alxnophis.simpleradio.testing.mother

import com.alxnophis.simpleradio.api.radiobrowser.model.RadioStationApiModel

/**
 * Object Mother for [RadioStationApiModel].
 *
 * Its defaults mirror those of [FavoriteStationMother] for the same [id], so
 * `RadioStationApiModelMother.create(id).toStationOrNull()` is equal to `FavoriteStationMother.create(id)`.
 * Keep both in sync when changing a default.
 */
object RadioStationApiModelMother {
    @Suppress("LongParameterList")
    fun create(
        id: String = "station-1",
        name: String = "Station $id",
        urlResolved: String? = "https://example.com/$id/stream",
        favicon: String? = "https://example.com/$id/favicon.png",
        codec: String? = "MP3",
        bitrate: Int? = 128,
        country: String? = "Spain",
        changeUuid: String? = "change-uuid-$id",
        serverUuid: String? = "server-uuid-$id",
        url: String? = "https://example.com/$id",
        homepage: String? = "https://example.com/$id/home",
        tags: String? = "news,talk",
        countryCode: String? = "ES",
        iso31662: String? = "ES-M",
        state: String? = "Madrid",
        language: String? = "spanish",
        languageCodes: String? = "es",
        votes: Int? = 42,
        lastChangeTime: String? = "2026-01-01T10:00:00Z",
        hls: Boolean? = false,
        lastCheckOk: Boolean? = true,
        lastCheckTime: String? = "2026-01-02T10:00:00Z",
        lastCheckOkTime: String? = "2026-01-03T10:00:00Z",
        lastLocalCheckTime: String? = "2026-01-04T10:00:00Z",
        clickTimestamp: String? = "2026-01-05T10:00:00Z",
        clickCount: Int? = 7,
        clickTrend: Int? = -3,
        sslError: Boolean? = false,
        geoLat: Double? = 40.4168,
        geoLong: Double? = -3.7038,
        hasExtendedInfo: Boolean? = true,
    ): RadioStationApiModel =
        RadioStationApiModel(
            changeUuid = changeUuid,
            stationUuid = id,
            serverUuid = serverUuid,
            name = name,
            url = url,
            urlResolved = urlResolved,
            homepage = homepage,
            favicon = favicon,
            tags = tags,
            country = country,
            countryCode = countryCode,
            iso31662 = iso31662,
            state = state,
            language = language,
            languageCodes = languageCodes,
            votes = votes,
            lastChangeTime = lastChangeTime,
            codec = codec,
            bitrate = bitrate,
            hls = hls,
            lastCheckOk = lastCheckOk,
            lastCheckTime = lastCheckTime,
            lastCheckOkTime = lastCheckOkTime,
            lastLocalCheckTime = lastLocalCheckTime,
            clickTimestamp = clickTimestamp,
            clickCount = clickCount,
            clickTrend = clickTrend,
            sslError = sslError,
            geoLat = geoLat,
            geoLong = geoLong,
            hasExtendedInfo = hasExtendedInfo,
        )
}
