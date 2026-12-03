package com.alxnophis.simpleradio.storage.favorites.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "favorite_stations")
internal data class FavoriteStationEntity(
    @PrimaryKey @ColumnInfo(name = "id") val id: String,
    @ColumnInfo(name = "name") val name: String,
    @ColumnInfo(name = "stream_url") val streamUrl: String,
    @ColumnInfo(name = "favicon_url") val faviconUrl: String?,
    @ColumnInfo(name = "codec") val codec: String?,
    @ColumnInfo(name = "bitrate") val bitrate: Int?,
    @ColumnInfo(name = "country") val country: String?,
    @ColumnInfo(name = "changeuuid") val changeUuid: String?,
    @ColumnInfo(name = "serveruuid") val serverUuid: String?,
    @ColumnInfo(name = "url") val url: String?,
    @ColumnInfo(name = "homepage") val homepage: String?,
    @ColumnInfo(name = "tags") val tags: String?,
    @ColumnInfo(name = "countrycode") val countryCode: String?,
    @ColumnInfo(name = "iso_3166_2") val iso31662: String?,
    @ColumnInfo(name = "state") val state: String?,
    @ColumnInfo(name = "language") val language: String?,
    @ColumnInfo(name = "languagecodes") val languageCodes: String?,
    @ColumnInfo(name = "votes") val votes: Int?,
    @ColumnInfo(name = "lastchangetime_iso8601") val lastChangeTime: String?,
    @ColumnInfo(name = "hls") val hls: Boolean?,
    @ColumnInfo(name = "lastcheckok") val lastCheckOk: Boolean?,
    @ColumnInfo(name = "lastchecktime_iso8601") val lastCheckTime: String?,
    @ColumnInfo(name = "lastcheckoktime_iso8601") val lastCheckOkTime: String?,
    @ColumnInfo(name = "lastlocalchecktime_iso8601") val lastLocalCheckTime: String?,
    @ColumnInfo(name = "clicktimestamp_iso8601") val clickTimestamp: String?,
    @ColumnInfo(name = "clickcount") val clickCount: Int?,
    @ColumnInfo(name = "clicktrend") val clickTrend: Int?,
    @ColumnInfo(name = "ssl_error") val sslError: Boolean?,
    @ColumnInfo(name = "geo_lat") val geoLat: Double?,
    @ColumnInfo(name = "geo_long") val geoLong: Double?,
    @ColumnInfo(name = "has_extended_info") val hasExtendedInfo: Boolean?,
    @ColumnInfo(name = "added_at") val addedAt: Long,
)
