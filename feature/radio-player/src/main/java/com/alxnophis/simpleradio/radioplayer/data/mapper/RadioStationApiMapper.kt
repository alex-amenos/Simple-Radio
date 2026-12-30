package com.alxnophis.simpleradio.radioplayer.data.mapper

import com.alxnophis.simpleradio.api.radiobrowser.model.RadioStationApiModel
import com.alxnophis.simpleradio.radioplayer.data.model.RadioStation

private const val HTTPS_PREFIX = "https://"

// Same rules as the search screen mapper, repeated on purpose because feature modules do not depend on each other.
internal fun RadioStationApiModel.toRadioStationOrNull(): RadioStation? {
    val resolvedUrl = urlResolved?.takeIf { it.startsWith(HTTPS_PREFIX, ignoreCase = true) } ?: return null
    return RadioStation(
        id = stationUuid,
        name = name.trim(),
        streamUrl = resolvedUrl,
        faviconUrl = favicon?.takeIf { it.startsWith(HTTPS_PREFIX, ignoreCase = true) },
        codec = codec?.takeIf { it.isNotBlank() },
        bitrate = bitrate,
        country = country?.takeIf { it.isNotBlank() },
        tags = tags,
        countryCode = countryCode,
        votes = votes,
    )
}
