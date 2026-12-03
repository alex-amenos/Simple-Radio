package com.alxnophis.simpleradio.storage.favorites.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.alxnophis.simpleradio.storage.favorites.preferences.FavoritesSortCriterion
import com.alxnophis.simpleradio.storage.favorites.preferences.FavoritesSortDirection
import com.alxnophis.simpleradio.storage.favorites.preferences.FavoritesSortPreference
import com.alxnophis.simpleradio.storage.favorites.repository.FavoritesSortPreferencesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

internal class FavoritesSortPreferencesRepositoryImpl(
    private val dataStore: DataStore<Preferences>,
) : FavoritesSortPreferencesRepository {
    override fun observeSortPreference(): Flow<FavoritesSortPreference> =
        dataStore.data.map { preferences ->
            FavoritesSortPreference(
                criterion = preferences[CRITERION_KEY].toEnumOrDefault(FavoritesSortPreference.default.criterion),
                direction = preferences[DIRECTION_KEY].toEnumOrDefault(FavoritesSortPreference.default.direction),
            )
        }

    override suspend fun updateCriterion(criterion: FavoritesSortCriterion) {
        dataStore.edit { preferences -> preferences[CRITERION_KEY] = criterion.name }
    }

    override suspend fun updateDirection(direction: FavoritesSortDirection) {
        dataStore.edit { preferences -> preferences[DIRECTION_KEY] = direction.name }
    }

    private inline fun <reified T : Enum<T>> String?.toEnumOrDefault(default: T): T = enumValues<T>().firstOrNull { it.name == this } ?: default

    private companion object {
        val CRITERION_KEY = stringPreferencesKey("favorites_sort_criterion")
        val DIRECTION_KEY = stringPreferencesKey("favorites_sort_direction")
    }
}
