package com.alxnophis.simpleradio.search.ui.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alxnophis.simpleradio.core.data.repository.DefaultCountryRepository
import com.alxnophis.simpleradio.search.data.model.SearchError
import com.alxnophis.simpleradio.search.domain.usecase.ObserveFavoriteIdsUseCase
import com.alxnophis.simpleradio.search.domain.usecase.SearchStationsUseCase
import com.alxnophis.simpleradio.search.domain.usecase.SetStationFavoriteUseCase
import com.alxnophis.simpleradio.search.ui.contract.SearchEvent
import com.alxnophis.simpleradio.search.ui.contract.SearchStatus
import com.alxnophis.simpleradio.search.ui.contract.SearchUiState
import com.alxnophis.simpleradio.search.ui.model.SearchStationUiModel
import com.alxnophis.simpleradio.storage.favorites.model.FavoriteStation
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toImmutableSet
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

internal const val SEARCH_DEBOUNCE_MILLIS = 400L
internal const val KEY_SEARCH_REQUEST = "search_request"
private const val STOP_TIMEOUT_MILLIS = 5_000L

/** Longest the very first search waits for the default country before it goes out without one. */
internal const val DEFAULT_COUNTRY_TIMEOUT_MILLIS = 2_000L

@OptIn(ExperimentalCoroutinesApi::class)
internal class SearchViewModel(
    private val searchStations: SearchStationsUseCase,
    observeFavoriteIds: ObserveFavoriteIdsUseCase,
    private val setStationFavorite: SetStationFavoriteUseCase,
    private val defaultCountryRepository: DefaultCountryRepository,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {
    private val isInitialLaunch: Boolean = !savedStateHandle.contains(KEY_SEARCH_REQUEST)

    /**
     * False only on a fresh launch, until the default country from the settings has been applied (or given up on). The first search waits
     * for it, so a worldwide request is never sent just to be cancelled when the default country arrives.
     */
    private val defaultCountryResolved = MutableStateFlow(!isInitialLaunch)

    private val request: StateFlow<SearchRequest> = savedStateHandle.getStateFlow(KEY_SEARCH_REQUEST, SearchRequest())

    private val results: Flow<SearchResults> =
        flow {
            defaultCountryResolved.first { it }
            emitAll(request.flatMapLatest { current -> search(current) })
        }

    init {
        if (isInitialLaunch) {
            viewModelScope.launch {
                try {
                    val defaultCountry =
                        withTimeoutOrNull(DEFAULT_COUNTRY_TIMEOUT_MILLIS) {
                            defaultCountryRepository.observeDefaultCountry().firstOrNull()
                        }
                    if (defaultCountry != null && request.value.country == null) {
                        updateRequest { copy(country = defaultCountry) }
                    }
                } finally {
                    defaultCountryResolved.value = true
                }
            }
        }
    }

    val uiState: StateFlow<SearchUiState> =
        combine(
            request,
            results.onStart { emit(SearchResults(SearchStatus.Loading)) },
            observeFavoriteIds().onStart { emit(emptySet()) },
        ) { current, found, favoriteIds ->
            val favoriteSet = favoriteIds.toImmutableSet()
            val stationUiModels =
                found.items
                    .map { item ->
                        SearchStationUiModel(
                            station = item.station,
                            country = item.country,
                            isFavorite = item.station.id in favoriteSet,
                        )
                    }.toImmutableList()
            SearchUiState(
                status = found.status,
                query = current.query,
                selectedCountry = current.country,
                stations = stationUiModels,
                favoriteIds = favoriteSet,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = SearchUiState.initialState.copy(query = request.value.query, selectedCountry = request.value.country),
        )

    fun handleEvent(event: SearchEvent) {
        when (event) {
            is SearchEvent.QueryChanged -> {
                updateRequest { copy(query = event.query, debounce = true) }
            }

            is SearchEvent.CountrySelected -> {
                updateRequest { copy(country = event.country, debounce = false) }
            }

            SearchEvent.Retry -> {
                updateRequest { copy(attempt = attempt + 1, debounce = false) }
            }

            is SearchEvent.ToggleFavorite -> {
                val favorite = event.station.id !in uiState.value.favoriteIds
                viewModelScope.launch { setStationFavorite(event.station, favorite) }
            }
        }
    }

    private fun search(searchRequest: SearchRequest): Flow<SearchResults> =
        flow {
            if (searchRequest.debounce) delay(SEARCH_DEBOUNCE_MILLIS)
            emit(SearchResults(SearchStatus.Loading))
            emit(
                searchStations(name = searchRequest.query, countryCode = searchRequest.country?.code).fold(
                    { error -> SearchResults(error.toStatus()) },
                    { stations -> stations.toSearchResults(filteredByCountry = searchRequest.country != null) },
                ),
            )
        }

    private fun SearchError.toStatus(): SearchStatus =
        when (this) {
            SearchError.NetworkUnavailable -> SearchStatus.Offline
            SearchError.ServerError -> SearchStatus.Error
        }

    private fun updateRequest(reduce: SearchRequest.() -> SearchRequest) {
        savedStateHandle[KEY_SEARCH_REQUEST] = request.value.reduce()
    }

    private fun List<FavoriteStation>.toSearchResults(filteredByCountry: Boolean): SearchResults =
        SearchResults(
            status = if (isEmpty()) SearchStatus.Empty else SearchStatus.Content,
            items =
                map { station ->
                    SearchResultItem(
                        station = station,
                        // The country is only informative when the results are not already filtered by one. It depends on the
                        // filter the results were fetched with, not on the current request, so stale results keep their own.
                        country = station.country.takeUnless { filteredByCountry },
                    )
                }.toImmutableList(),
        )

    private data class SearchResultItem(
        val station: FavoriteStation,
        val country: String?,
    )

    private data class SearchResults(
        val status: SearchStatus,
        val items: ImmutableList<SearchResultItem> = persistentListOf(),
    )
}
