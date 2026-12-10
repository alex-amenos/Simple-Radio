package com.alxnophis.simpleradio.storage.favorites.data

import androidx.room.Database
import androidx.room.RoomDatabase

// Schema version stays at 1 until the first release: no migrations are written before then, so a debug install with an older schema
// must be uninstalled (or have its data cleared) after the entity changes.
@Database(
    entities = [FavoriteStationEntity::class],
    version = 1,
    exportSchema = true,
)
internal abstract class StorageDatabase : RoomDatabase() {
    abstract fun favoriteStationDao(): FavoriteStationDao

    companion object {
        const val NAME = "storage.db"
    }
}
