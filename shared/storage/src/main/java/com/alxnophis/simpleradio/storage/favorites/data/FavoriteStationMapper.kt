package com.alxnophis.simpleradio.storage.favorites.data

import com.alxnophis.simpleradio.storage.favorites.model.FavoriteStation

internal fun FavoriteStation.toEntity(addedAt: Long): FavoriteStationEntity =
    FavoriteStationEntity(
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

internal fun FavoriteStationEntity.toModel(): FavoriteStation =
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
