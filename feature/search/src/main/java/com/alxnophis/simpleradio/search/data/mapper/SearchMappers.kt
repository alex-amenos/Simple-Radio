package com.alxnophis.simpleradio.search.data.mapper

import com.alxnophis.simpleradio.api.radiobrowser.model.RadioStationApiModel
import com.alxnophis.simpleradio.storage.favorites.model.FavoriteStation

private const val HTTPS_SCHEME = "https"

internal fun RadioStationApiModel.toStationOrNull(): FavoriteStation? {
    val resolvedUrl = urlResolved?.takeIf { it.isNotBlank() } ?: return null
    if (!resolvedUrl.startsWith("$HTTPS_SCHEME://", ignoreCase = true)) return null
    return FavoriteStation(
        id = stationUuid,
        name = name.trim(),
        streamUrl = resolvedUrl,
        faviconUrl = favicon?.takeIf { it.isNotBlank() && it.startsWith("$HTTPS_SCHEME://", ignoreCase = true) },
        codec = codec?.takeIf { it.isNotBlank() },
        bitrate = bitrate,
        country = country?.takeIf { it.isNotBlank() },
        tags = tags,
        countryCode = countryCode,
        votes = votes,
    )
}
