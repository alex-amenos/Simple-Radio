package com.alxnophis.simpleradio.storage.favorites.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.alxnophis.simpleradio.storage.favorites.preferences.FavoritesSortCriterion
import com.alxnophis.simpleradio.storage.favorites.preferences.FavoritesSortDirection
import com.alxnophis.simpleradio.storage.favorites.preferences.FavoritesSortPreference
import com.alxnophis.simpleradio.storage.favorites.repository.FavoritesSortPreferencesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import timber.log.Timber
import java.io.IOException

internal class FavoritesSortPreferencesRepositoryImpl(
    private val dataStore: DataStore<Preferences>,
) : FavoritesSortPreferencesRepository {
    override fun observeSortPreference(): Flow<FavoritesSortPreference> =
        dataStore.data
            .catch { cause ->
                if (cause !is IOException) throw cause
                Timber.e(cause, "Failed to read favorites sort preferences, using defaults")
                emit(emptyPreferences())
            }.map { preferences ->
                FavoritesSortPreference(
                    criterion = preferences[CRITERION_KEY].toEnumOrDefault(FavoritesSortPreference.default.criterion),
                    direction = preferences[DIRECTION_KEY].toEnumOrDefault(FavoritesSortPreference.default.direction),
                )
            }

    override suspend fun updateCriterion(criterion: FavoritesSortCriterion) {
        try {
            dataStore.edit { preferences -> preferences[CRITERION_KEY] = criterion.name }
        } catch (exception: IOException) {
            Timber.e(exception, "Failed to save the favorites sort criterion")
        }
    }

    override suspend fun updateDirection(direction: FavoritesSortDirection) {
        try {
            dataStore.edit { preferences -> preferences[DIRECTION_KEY] = direction.name }
        } catch (exception: IOException) {
            Timber.e(exception, "Failed to save the favorites sort direction")
        }
    }

    private inline fun <reified T : Enum<T>> String?.toEnumOrDefault(default: T): T = enumValues<T>().firstOrNull { it.name == this } ?: default

    private companion object {
        val CRITERION_KEY = stringPreferencesKey("favorites_sort_criterion")
        val DIRECTION_KEY = stringPreferencesKey("favorites_sort_direction")
    }
}
