package com.alxnophis.simpleradio.testing.mother

import com.alxnophis.simpleradio.storage.favorites.model.FavoriteStation

/**
 * Object Mother for [FavoriteStation].
 *
 * Every property of the model is exposed with a realistic, fully populated default, so a test only
 * overrides what it cares about and can compare whole objects instead of field by field.
 * Values derived from [id] keep stations created with different ids distinguishable.
 */
object FavoriteStationMother {
    @Suppress("LongParameterList")
    fun create(
        id: String = "station-1",
        name: String = "Station $id",
        streamUrl: String = "https://example.com/$id/stream",
        faviconUrl: String? = "https://example.com/$id/favicon.png",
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
        addedAt: Long = 0L,
    ): FavoriteStation =
        FavoriteStation(
            id = id,
            name = name,
            streamUrl = streamUrl,
            faviconUrl = faviconUrl,
            codec = codec,
            bitrate = bitrate,
            country = country,
            changeUuid = changeUuid,
            serverUuid = serverUuid,
            url = url,
            homepage = homepage,
            tags = tags,
            countryCode = countryCode,
            iso31662 = iso31662,
            state = state,
            language = language,
            languageCodes = languageCodes,
            votes = votes,
            lastChangeTime = lastChangeTime,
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
            addedAt = addedAt,
        )
}
