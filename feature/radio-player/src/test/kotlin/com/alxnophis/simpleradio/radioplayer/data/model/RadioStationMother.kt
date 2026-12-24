package com.alxnophis.simpleradio.radioplayer.data.model

internal object RadioStationMother {
    fun create(
        id: String = "station-1",
        name: String = "Cadena SER",
        streamUrl: String = "https://example.com/ser.mp3",
        faviconUrl: String? = "https://example.com/ser.png",
        codec: String? = "MP3",
        bitrate: Int? = 128,
        country: String? = "Spain",
        tags: String? = "news,talk",
        countryCode: String? = "ES",
        votes: Int? = 42,
    ) = RadioStation(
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
    )
}
