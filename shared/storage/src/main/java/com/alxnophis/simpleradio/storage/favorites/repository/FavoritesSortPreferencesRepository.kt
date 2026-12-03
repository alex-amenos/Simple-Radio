package com.alxnophis.simpleradio.storage.favorites.repository

import com.alxnophis.simpleradio.storage.favorites.preferences.FavoritesSortPreference
import kotlinx.coroutines.flow.Flow

interface FavoritesSortPreferencesRepository {
    fun observeSortPreference(): Flow<FavoritesSortPreference>

    suspend fun updateSortPreference(preference: FavoritesSortPreference)
}
