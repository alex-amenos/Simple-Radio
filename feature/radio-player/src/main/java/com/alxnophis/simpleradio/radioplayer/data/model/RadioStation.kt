package com.alxnophis.simpleradio.radioplayer.data.model

internal data class RadioStation(
    val id: String,
    val name: String,
    val streamUrl: String,
    val faviconUrl: String?,
    val codec: String?,
    val bitrate: Int?,
    val country: String?,
    val tags: String?,
    val countryCode: String?,
    val votes: Int?,
)
