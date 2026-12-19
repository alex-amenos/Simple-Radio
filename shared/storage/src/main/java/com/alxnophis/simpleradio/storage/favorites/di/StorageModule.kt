package com.alxnophis.simpleradio.storage.favorites.di

import android.annotation.SuppressLint
import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.dataStoreFile
import androidx.room.Room
import com.alxnophis.simpleradio.storage.favorites.data.FavoriteStationsRepositoryImpl
import com.alxnophis.simpleradio.storage.favorites.data.FavoritesSortPreferencesRepositoryImpl
import com.alxnophis.simpleradio.storage.favorites.data.StorageDatabase
import com.alxnophis.simpleradio.storage.favorites.data.StoredFavoritesSort
import com.alxnophis.simpleradio.storage.favorites.repository.FavoriteStationsRepository
import com.alxnophis.simpleradio.storage.favorites.repository.FavoritesSortPreferencesRepository
import com.alxnophis.simpleradio.storage.preferences.EncryptedJsonSerializer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import com.alxnophis.simpleradio.core.base.crypto.DataCipher
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.core.qualifier.named
import org.koin.dsl.module
import timber.log.Timber

internal val favoritesSortCorruptionHandler =
    ReplaceFileCorruptionHandler<StoredFavoritesSort> { cause ->
        Timber.e(cause, "Favorites sort preferences are corrupted, restoring defaults")
        StoredFavoritesSort()
    }

private const val FAVORITES_SORT_FILE_NAME = "favorites_sort_preferences"

internal fun favoritesSortSerializer(cipher: DataCipher) =
    EncryptedJsonSerializer(
        serializer = StoredFavoritesSort.serializer(),
        defaultValue = StoredFavoritesSort(),
        cipher = cipher,
        associatedData = FAVORITES_SORT_FILE_NAME,
    )

// The DataStore lives as long as the process, like the Koin singleton that holds it, so its scope is never cancelled.
@SuppressLint("InlineCoroutineScope")
private fun favoritesSortDataStore(
    context: Context,
    cipher: DataCipher,
): DataStore<StoredFavoritesSort> =
    DataStoreFactory.create(
        serializer = favoritesSortSerializer(cipher),
        corruptionHandler = favoritesSortCorruptionHandler,
        scope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
        produceFile = { context.dataStoreFile(FAVORITES_SORT_FILE_NAME) },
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
        single<DataStore<StoredFavoritesSort>>(named(FAVORITES_SORT_FILE_NAME)) { favoritesSortDataStore(androidContext(), get()) }
        single<FavoritesSortPreferencesRepository> { FavoritesSortPreferencesRepositoryImpl(get(named(FAVORITES_SORT_FILE_NAME))) }
    }
