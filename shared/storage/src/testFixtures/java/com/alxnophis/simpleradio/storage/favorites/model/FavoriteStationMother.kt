package com.alxnophis.simpleradio.storage.favorites.model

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
        tags: String? = "news,talk",
        countryCode: String? = "ES",
        votes: Int? = 42,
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
            tags = tags,
            countryCode = countryCode,
            votes = votes,
            addedAt = addedAt,
        )
}
