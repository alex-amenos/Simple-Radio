package com.alxnophis.simpleradio.favorites.domain.usecase

import com.alxnophis.simpleradio.favorites.domain.sort.sortedFor
import com.alxnophis.simpleradio.storage.favorites.model.FavoriteStation
import com.alxnophis.simpleradio.storage.favorites.repository.FavoriteStationsRepository
import com.alxnophis.simpleradio.storage.favorites.repository.FavoritesSortPreferencesRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn

internal class ObserveFavoriteStationsUseCase(
    private val repository: FavoriteStationsRepository,
    private val sortPreferences: FavoritesSortPreferencesRepository,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
) {
    // Entity mapping and sorting grow with the list, so everything upstream of flowOn runs off the main thread.
    operator fun invoke(): Flow<List<FavoriteStation>> =
        combine(repository.observeFavorites(), sortPreferences.observeSortPreference()) { stations, preference ->
            stations.sortedFor(preference)
        }.flowOn(dispatcher)
}
