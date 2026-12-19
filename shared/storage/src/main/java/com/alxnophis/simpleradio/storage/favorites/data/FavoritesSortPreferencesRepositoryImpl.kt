package com.alxnophis.simpleradio.storage.favorites.data

import androidx.datastore.core.DataStore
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
    private val dataStore: DataStore<StoredFavoritesSort>,
) : FavoritesSortPreferencesRepository {
    override fun observeSortPreference(): Flow<FavoritesSortPreference> =
        dataStore.data
            .catch { cause ->
                if (cause !is IOException) throw cause
                Timber.e(cause, "Failed to read favorites sort preferences, using defaults")
                emit(StoredFavoritesSort())
            }.map { stored ->
                FavoritesSortPreference(
                    criterion = stored.criterion.toEnumOrDefault(FavoritesSortPreference.default.criterion),
                    direction = stored.direction.toEnumOrDefault(FavoritesSortPreference.default.direction),
                )
            }

    override suspend fun updateCriterion(criterion: FavoritesSortCriterion) {
        try {
            dataStore.updateData { it.copy(criterion = criterion.name) }
        } catch (exception: IOException) {
            Timber.e(exception, "Failed to save the favorites sort criterion")
        }
    }

    override suspend fun updateDirection(direction: FavoritesSortDirection) {
        try {
            dataStore.updateData { it.copy(direction = direction.name) }
        } catch (exception: IOException) {
            Timber.e(exception, "Failed to save the favorites sort direction")
        }
    }

    private inline fun <reified T : Enum<T>> String?.toEnumOrDefault(default: T): T = enumValues<T>().firstOrNull { it.name == this } ?: default
}
