package com.alxnophis.simpleradio.storage.favorites.di

import android.content.Context
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.preferencesDataStore
import androidx.room.Room
import com.alxnophis.simpleradio.storage.favorites.data.FavoriteStationsRepositoryImpl
import com.alxnophis.simpleradio.storage.favorites.data.FavoritesSortPreferencesRepositoryImpl
import com.alxnophis.simpleradio.storage.favorites.data.StorageDatabase
import com.alxnophis.simpleradio.storage.favorites.repository.FavoriteStationsRepository
import com.alxnophis.simpleradio.storage.favorites.repository.FavoritesSortPreferencesRepository
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.module
import timber.log.Timber

internal val favoritesSortCorruptionHandler =
    ReplaceFileCorruptionHandler<Preferences> { cause ->
        Timber.e(cause, "Favorites sort preferences are corrupted, restoring defaults")
        emptyPreferences()
    }

private val Context.favoritesSortDataStore by preferencesDataStore(
    name = "favorites_sort",
    corruptionHandler = favoritesSortCorruptionHandler,
)

val storageModule: Module =
    module {
        single {
            Room
                .databaseBuilder(androidContext(), StorageDatabase::class.java, StorageDatabase.NAME)
                .build()
        }
        single { get<StorageDatabase>().favoriteStationDao() }
        single<FavoriteStationsRepository> { FavoriteStationsRepositoryImpl(get()) }
        single<FavoritesSortPreferencesRepository> { FavoritesSortPreferencesRepositoryImpl(androidContext().favoritesSortDataStore) }
    }
