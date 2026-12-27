package com.alxnophis.simpleradio.radioplayer.playback.car

import arrow.core.Either
import arrow.core.left
import arrow.core.raise.either
import arrow.core.right
import arrow.retrofit.adapter.either.networkhandling.CallError
import arrow.retrofit.adapter.either.networkhandling.IOError
import com.alxnophis.simpleradio.api.exception.NoConnectivityException
import com.alxnophis.simpleradio.api.radiobrowser.RadioBrowserSearchService
import com.alxnophis.simpleradio.radioplayer.data.mapper.toRadioStation
import com.alxnophis.simpleradio.radioplayer.data.mapper.toRadioStationOrNull
import com.alxnophis.simpleradio.radioplayer.data.model.RadioStation
import com.alxnophis.simpleradio.storage.favorites.repository.FavoriteStationsRepository
import com.alxnophis.simpleradio.storage.favorites.repository.FavoritesSortPreferencesRepository
import com.alxnophis.simpleradio.storage.favorites.sort.sortedFor
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import java.text.Normalizer

internal data class RadioQueue(
    val stations: List<RadioStation>,
    val startIndex: Int,
)

internal sealed interface RadioLibraryError {
    data object NoFavorites : RadioLibraryError

    data object StationNotFound : RadioLibraryError

    data object NoConnection : RadioLibraryError

    data object SearchFailed : RadioLibraryError
}

/** What a car, or a voice assistant, can browse and play. */
internal class RadioLibrary(
    private val favorites: FavoriteStationsRepository,
    private val sortPreferences: FavoritesSortPreferencesRepository,
    private val searchService: RadioBrowserSearchService,
) {
    /** The favorites in the order the phone shows them. */
    fun observeFavorites(): Flow<List<RadioStation>> =
        combine(favorites.observeFavorites(), sortPreferences.observeSortPreference()) { stations, preference ->
            stations.sortedFor(preference).map { it.toRadioStation() }
        }

    suspend fun favoriteStations(): List<RadioStation> = observeFavorites().first()

    suspend fun queueForId(stationId: String): Either<RadioLibraryError, RadioQueue> {
        val stations = favoriteStations()
        val index = stations.indexOfFirst { it.id == stationId }
        return if (index < 0) RadioLibraryError.StationNotFound.left() else RadioQueue(stations, index).right()
    }

    /** A blank query is a request such as "play the radio". Favorites win over the directory. */
    suspend fun queueForSearch(query: String): Either<RadioLibraryError, RadioQueue> {
        val stations = favoriteStations()
        if (query.isBlank()) {
            return if (stations.isEmpty()) RadioLibraryError.NoFavorites.left() else RadioQueue(stations, 0).right()
        }
        val wanted = query.normalized()
        val index = stations.indexOfFirst { wanted in it.name.normalized() }
        return if (index < 0) searchDirectory(query.trim()) else RadioQueue(stations, index).right()
    }

    private suspend fun searchDirectory(query: String): Either<RadioLibraryError, RadioQueue> =
        either {
            val found =
                searchService
                    .searchStations(name = query, limit = SEARCH_LIMIT)
                    .mapLeft { it.toLibraryError() }
                    .bind()
                    .mapNotNull { it.toRadioStationOrNull() }
                    .distinctBy { it.streamUrl }
            if (found.isEmpty()) raise(RadioLibraryError.StationNotFound)
            RadioQueue(found, 0)
        }

    private fun CallError.toLibraryError(): RadioLibraryError =
        if (this is IOError && cause is NoConnectivityException) RadioLibraryError.NoConnection else RadioLibraryError.SearchFailed

    private fun String.normalized(): String =
        Normalizer
            .normalize(trim(), Normalizer.Form.NFD)
            .replace(DIACRITICS, "")
            .lowercase()

    private companion object {
        const val SEARCH_LIMIT = 20
        val DIACRITICS = Regex("\\p{Mn}+")
    }
}
