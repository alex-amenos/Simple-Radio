package com.alxnophis.simpleradio.storage.favorites.repository

import com.alxnophis.simpleradio.storage.favorites.preferences.FavoritesSortCriterion
import com.alxnophis.simpleradio.storage.favorites.preferences.FavoritesSortDirection
import com.alxnophis.simpleradio.storage.favorites.preferences.FavoritesSortPreference
import kotlinx.coroutines.flow.Flow

interface FavoritesSortPreferencesRepository {
    fun observeSortPreference(): Flow<FavoritesSortPreference>

    suspend fun updateCriterion(criterion: FavoritesSortCriterion)

    suspend fun updateDirection(direction: FavoritesSortDirection)
}
