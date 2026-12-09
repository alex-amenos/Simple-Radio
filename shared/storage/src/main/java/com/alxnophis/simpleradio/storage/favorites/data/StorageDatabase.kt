package com.alxnophis.simpleradio.storage.favorites.data

import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.DeleteColumn
import androidx.room.RoomDatabase
import androidx.room.migration.AutoMigrationSpec

@Database(
    entities = [FavoriteStationEntity::class],
    version = 2,
    autoMigrations = [AutoMigration(from = 1, to = 2, spec = StorageDatabase.Migration1To2::class)],
    exportSchema = true,
)
internal abstract class StorageDatabase : RoomDatabase() {
    abstract fun favoriteStationDao(): FavoriteStationDao

    /** Version 2 keeps only the columns the app reads; the other API fields are dropped. */
    @DeleteColumn.Entries(
        DeleteColumn(tableName = "favorite_stations", columnName = "changeuuid"),
        DeleteColumn(tableName = "favorite_stations", columnName = "serveruuid"),
        DeleteColumn(tableName = "favorite_stations", columnName = "url"),
        DeleteColumn(tableName = "favorite_stations", columnName = "homepage"),
        DeleteColumn(tableName = "favorite_stations", columnName = "iso_3166_2"),
        DeleteColumn(tableName = "favorite_stations", columnName = "state"),
        DeleteColumn(tableName = "favorite_stations", columnName = "language"),
        DeleteColumn(tableName = "favorite_stations", columnName = "languagecodes"),
        DeleteColumn(tableName = "favorite_stations", columnName = "lastchangetime_iso8601"),
        DeleteColumn(tableName = "favorite_stations", columnName = "hls"),
        DeleteColumn(tableName = "favorite_stations", columnName = "lastcheckok"),
        DeleteColumn(tableName = "favorite_stations", columnName = "lastchecktime_iso8601"),
        DeleteColumn(tableName = "favorite_stations", columnName = "lastcheckoktime_iso8601"),
        DeleteColumn(tableName = "favorite_stations", columnName = "lastlocalchecktime_iso8601"),
        DeleteColumn(tableName = "favorite_stations", columnName = "clicktimestamp_iso8601"),
        DeleteColumn(tableName = "favorite_stations", columnName = "clickcount"),
        DeleteColumn(tableName = "favorite_stations", columnName = "clicktrend"),
        DeleteColumn(tableName = "favorite_stations", columnName = "ssl_error"),
        DeleteColumn(tableName = "favorite_stations", columnName = "geo_lat"),
        DeleteColumn(tableName = "favorite_stations", columnName = "geo_long"),
        DeleteColumn(tableName = "favorite_stations", columnName = "has_extended_info"),
    )
    class Migration1To2 : AutoMigrationSpec

    companion object {
        const val NAME = "storage.db"
    }
}
