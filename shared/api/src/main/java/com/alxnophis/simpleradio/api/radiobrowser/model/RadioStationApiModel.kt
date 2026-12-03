package com.alxnophis.simpleradio.api.radiobrowser.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class RadioStationApiModel(
    @SerialName("changeuuid") val changeUuid: String? = null,
    @SerialName("stationuuid") val stationUuid: String,
    @SerialName("serveruuid") val serverUuid: String? = null,
    @SerialName("name") val name: String,
    @SerialName("url") val url: String? = null,
    @SerialName("url_resolved") val urlResolved: String? = null,
    @SerialName("homepage") val homepage: String? = null,
    @SerialName("favicon") val favicon: String? = null,
    @SerialName("tags") val tags: String? = null,
    @SerialName("country") val country: String? = null,
    @SerialName("countrycode") val countryCode: String? = null,
    @SerialName("iso_3166_2") val iso31662: String? = null,
    @SerialName("state") val state: String? = null,
    @SerialName("language") val language: String? = null,
    @SerialName("languagecodes") val languageCodes: String? = null,
    @SerialName("votes") val votes: Int? = null,
    @SerialName("lastchangetime_iso8601") val lastChangeTime: String? = null,
    @SerialName("codec") val codec: String? = null,
    @SerialName("bitrate") val bitrate: Int? = null,
    @SerialName("hls") @Serializable(with = ZeroOneBooleanSerializer::class) val hls: Boolean? = null,
    @SerialName("lastcheckok") @Serializable(with = ZeroOneBooleanSerializer::class) val lastCheckOk: Boolean? = null,
    @SerialName("lastchecktime_iso8601") val lastCheckTime: String? = null,
    @SerialName("lastcheckoktime_iso8601") val lastCheckOkTime: String? = null,
    @SerialName("lastlocalchecktime_iso8601") val lastLocalCheckTime: String? = null,
    @SerialName("clicktimestamp_iso8601") val clickTimestamp: String? = null,
    @SerialName("clickcount") val clickCount: Int? = null,
    @SerialName("clicktrend") val clickTrend: Int? = null,
    @SerialName("ssl_error") @Serializable(with = ZeroOneBooleanSerializer::class) val sslError: Boolean? = null,
    @SerialName("geo_lat") val geoLat: Double? = null,
    @SerialName("geo_long") val geoLong: Double? = null,
    @SerialName("has_extended_info") val hasExtendedInfo: Boolean? = null,
)
