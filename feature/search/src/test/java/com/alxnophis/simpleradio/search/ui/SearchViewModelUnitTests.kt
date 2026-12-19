package com.alxnophis.simpleradio.search.ui

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import arrow.core.Either
import arrow.core.left
import arrow.core.right
import com.alxnophis.simpleradio.core.model.Country
import com.alxnophis.simpleradio.core.data.repository.DefaultCountryRepository
import com.alxnophis.simpleradio.search.data.model.SearchError
import com.alxnophis.simpleradio.search.data.repository.SearchStationsRepository
import com.alxnophis.simpleradio.search.domain.usecase.ObserveFavoriteIdsUseCase
import com.alxnophis.simpleradio.search.domain.usecase.SearchStationsUseCase
import com.alxnophis.simpleradio.search.domain.usecase.SetStationFavoriteUseCase
import com.alxnophis.simpleradio.search.ui.contract.SearchEvent
import com.alxnophis.simpleradio.search.ui.contract.SearchStatus
import com.alxnophis.simpleradio.search.ui.viewmodel.DEFAULT_COUNTRY_TIMEOUT_MILLIS
import com.alxnophis.simpleradio.search.ui.viewmodel.KEY_SEARCH_REQUEST
import com.alxnophis.simpleradio.search.ui.viewmodel.SEARCH_DEBOUNCE_MILLIS
import com.alxnophis.simpleradio.search.ui.viewmodel.SearchRequest
import com.alxnophis.simpleradio.search.ui.viewmodel.SearchViewModel
import com.alxnophis.simpleradio.search.ui.contract.SearchUiState
import com.alxnophis.simpleradio.search.ui.model.SearchStationUiModel
import com.alxnophis.simpleradio.storage.favorites.model.FavoriteStation
import com.alxnophis.simpleradio.storage.favorites.repository.FavoriteStationsRepository
import com.alxnophis.simpleradio.testing.base.BaseViewModelUnitTest
import com.alxnophis.simpleradio.storage.favorites.model.FavoriteStationMother
import kotlinx.collections.immutable.ImmutableSet
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentSetOf
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.amshove.kluent.shouldBeEqualTo
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
internal class SearchViewModelUnitTests : BaseViewModelUnitTest() {
    private val searchRepository = FakeSearchStationsRepository()
    private val favoritesRepository = FakeFavoriteStationsRepository()

    @Test
    fun `GIVEN stations available WHEN view model is initialized THEN content is shown`() =
        runTest {
            val station = station("1")
            searchRepository.stations = listOf(station).right()

            val viewModel = viewModelMother().subscribed(this)
            testScheduler.advanceUntilIdle()

            viewModel.uiState.value shouldBeEqualTo contentState(station)
        }

    @Test
    fun `GIVEN stations returned WHEN loaded THEN ui models expose station details and favorite state`() =
        runTest {
            val testStation = station("1")
            searchRepository.stations = listOf(testStation).right()
            favoritesRepository.add(testStation)

            val viewModel = viewModelMother().subscribed(this)
            testScheduler.advanceUntilIdle()

            viewModel.uiState.value shouldBeEqualTo
                contentState(
                    testStation,
                    isFavorite = true,
                    favoriteIds = persistentSetOf(testStation.id),
                )
        }

    @Test
    fun `GIVEN a country selected WHEN stations are loaded THEN their country is hidden`() =
        runTest {
            val station = station("1")
            searchRepository.stations = listOf(station).right()
            val viewModel = viewModelMother().subscribed(this)
            testScheduler.advanceUntilIdle()
            viewModel.uiState.value shouldBeEqualTo contentState(station)

            viewModel.handleEvent(SearchEvent.CountrySelected(Country("ES", "Spain")))
            testScheduler.advanceUntilIdle()

            viewModel.uiState.value shouldBeEqualTo contentState(station, selectedCountry = Country("ES", "Spain"), country = null)
        }

    @Test
    fun `GIVEN no results WHEN searching THEN empty status is shown`() =
        runTest {
            searchRepository.stations = emptyList<FavoriteStation>().right()

            val viewModel = viewModelMother().subscribed(this)
            testScheduler.advanceUntilIdle()

            viewModel.uiState.value shouldBeEqualTo SearchUiState.initialState.copy(status = SearchStatus.Empty)
        }

    @Test
    fun `GIVEN a failing search WHEN retrying after recovery THEN content is shown`() =
        runTest {
            searchRepository.stations = SearchError.ServerError.left()
            val viewModel = viewModelMother().subscribed(this)
            testScheduler.advanceUntilIdle()
            viewModel.uiState.value shouldBeEqualTo SearchUiState.initialState.copy(status = SearchStatus.Error)

            val station = station("1")
            searchRepository.stations = listOf(station).right()
            viewModel.handleEvent(SearchEvent.Retry)
            testScheduler.advanceUntilIdle()

            viewModel.uiState.value shouldBeEqualTo contentState(station)
        }

    @Test
    fun `GIVEN no connection WHEN searching THEN offline status is shown`() =
        runTest {
            searchRepository.stations = SearchError.NetworkUnavailable.left()

            val viewModel = viewModelMother().subscribed(this)
            testScheduler.advanceUntilIdle()

            viewModel.uiState.value shouldBeEqualTo SearchUiState.initialState.copy(status = SearchStatus.Offline)
        }

    @Test
    fun `GIVEN a saved request WHEN view model is recreated THEN query and country are restored and searched`() =
        runTest {
            val station = station("1")
            searchRepository.stations = listOf(station).right()
            val savedState =
                SavedStateHandle().apply {
                    set(KEY_SEARCH_REQUEST, SearchRequest(query = "jazz", country = Country("FR", "France")))
                }

            val viewModel = viewModelMother(savedState).subscribed(this)
            testScheduler.advanceUntilIdle()

            viewModel.uiState.value shouldBeEqualTo
                contentState(station, query = "jazz", selectedCountry = Country("FR", "France"), country = null)
            searchRepository.queries shouldBeEqualTo listOf("jazz" to "FR")
        }

    @Test
    fun `GIVEN a country WHEN selected THEN search runs immediately with its code`() =
        runTest {
            val viewModel = viewModelMother().subscribed(this)
            testScheduler.advanceUntilIdle()

            viewModel.handleEvent(SearchEvent.CountrySelected(Country("ES", "Spain")))
            testScheduler.advanceUntilIdle()

            searchRepository.queries shouldBeEqualTo listOf("" to null, "" to "ES")
            viewModel.uiState.value shouldBeEqualTo
                SearchUiState.initialState.copy(status = SearchStatus.Empty, selectedCountry = Country("ES", "Spain"))
        }

    @Test
    fun `GIVEN typing fast WHEN query changes THEN only the last query is searched after the debounce`() =
        runTest {
            val viewModel = viewModelMother().subscribed(this)
            testScheduler.advanceUntilIdle()

            viewModel.handleEvent(SearchEvent.QueryChanged("a"))
            testScheduler.advanceTimeBy(SEARCH_DEBOUNCE_MILLIS / 2)
            viewModel.handleEvent(SearchEvent.QueryChanged("ab"))
            testScheduler.advanceTimeBy(SEARCH_DEBOUNCE_MILLIS / 2)
            viewModel.handleEvent(SearchEvent.QueryChanged("abc"))
            testScheduler.advanceTimeBy(SEARCH_DEBOUNCE_MILLIS)
            testScheduler.advanceUntilIdle()

            searchRepository.queries shouldBeEqualTo listOf("" to null, "abc" to null)
        }

    @Test
    fun `GIVEN a station WHEN toggled twice THEN it is added and then removed from favorites`() =
        runTest {
            val station = station("1")
            val viewModel = viewModelMother().subscribed(this)
            testScheduler.advanceUntilIdle()

            viewModel.handleEvent(SearchEvent.ToggleFavorite(station))
            testScheduler.advanceUntilIdle()
            favoritesRepository
                .observeFavoriteIds()
                .map { "1" in it }
                .test {
                    awaitItem() shouldBeEqualTo true
                }

            viewModel.handleEvent(SearchEvent.ToggleFavorite(station))
            testScheduler.advanceUntilIdle()
            favoritesRepository
                .observeFavoriteIds()
                .map { "1" in it }
                .test {
                    awaitItem() shouldBeEqualTo false
                }
        }

    @Test
    fun `GIVEN a query and a country WHEN changed THEN they are saved in the saved state handle`() =
        runTest {
            val savedState = SavedStateHandle()
            val viewModel = viewModelMother(savedState).subscribed(this)

            viewModel.handleEvent(SearchEvent.QueryChanged("rock"))
            viewModel.handleEvent(SearchEvent.CountrySelected(Country("ES", "Spain")))

            savedState.get<SearchRequest>(KEY_SEARCH_REQUEST) shouldBeEqualTo
                SearchRequest(query = "rock", country = Country("ES", "Spain"))
        }

    @Test
    fun `GIVEN no subscribers WHEN view model is created THEN nothing is searched`() =
        runTest {
            viewModelMother()
            testScheduler.advanceUntilIdle()

            searchRepository.queries shouldBeEqualTo emptyList<Pair<String, String?>>()
        }

    @Test
    fun `GIVEN default country set in preferences and fresh launch WHEN view model is initialized THEN country is selected from preferences`() =
        runTest {
            val defaultCountryRepository = defaultCountryRepository(Country(code = "ES", name = "Spain"))
            val station = station("1")
            searchRepository.stations = listOf(station).right()

            val viewModel =
                viewModelMother(savedStateHandle = SavedStateHandle(), defaultCountryRepository = defaultCountryRepository).subscribed(this)
            testScheduler.advanceUntilIdle()

            viewModel.uiState.value shouldBeEqualTo contentState(station, selectedCountry = Country("ES", "Spain"), country = null)
        }

    @Test
    fun `GIVEN a default country WHEN the first search runs THEN it is filtered by that country and no worldwide request is sent`() =
        runTest {
            val defaultCountryRepository = defaultCountryRepository(Country(code = "ES", name = "Spain"))

            viewModelMother(defaultCountryRepository = defaultCountryRepository).subscribed(this)
            testScheduler.advanceUntilIdle()

            searchRepository.queries shouldBeEqualTo listOf("" to "ES")
        }

    @Test
    fun `GIVEN a default country that is slow to load WHEN the first search is requested THEN it waits for it`() =
        runTest {
            val defaultCountryFlow = MutableSharedFlow<Country?>()
            val defaultCountryRepository =
                object : DefaultCountryRepository {
                    override fun observeDefaultCountry(): Flow<Country?> = defaultCountryFlow
                }

            viewModelMother(defaultCountryRepository = defaultCountryRepository).subscribed(this)
            testScheduler.advanceTimeBy(DEFAULT_COUNTRY_TIMEOUT_MILLIS / 2)
            searchRepository.queries shouldBeEqualTo emptyList<Pair<String, String?>>()

            defaultCountryFlow.emit(Country(code = "FR", name = "France"))
            testScheduler.advanceUntilIdle()

            searchRepository.queries shouldBeEqualTo listOf("" to "FR")
        }

    @Test
    fun `GIVEN a default country that never loads WHEN the timeout passes THEN the search goes out without a country`() =
        runTest {
            val defaultCountryRepository =
                object : DefaultCountryRepository {
                    override fun observeDefaultCountry(): Flow<Country?> = MutableSharedFlow()
                }

            viewModelMother(defaultCountryRepository = defaultCountryRepository).subscribed(this)
            testScheduler.advanceTimeBy(DEFAULT_COUNTRY_TIMEOUT_MILLIS + 1)
            testScheduler.advanceUntilIdle()

            searchRepository.queries shouldBeEqualTo listOf("" to null)
        }

    private fun viewModelMother(
        savedStateHandle: SavedStateHandle = SavedStateHandle(),
        defaultCountryRepository: DefaultCountryRepository = defaultCountryRepository(null),
    ) = SearchViewModel(
        searchStations = SearchStationsUseCase(searchRepository),
        observeFavoriteIds = ObserveFavoriteIdsUseCase(favoritesRepository),
        setStationFavorite = SetStationFavoriteUseCase(favoritesRepository),
        defaultCountryRepository = defaultCountryRepository,
        savedStateHandle = savedStateHandle,
    )

    private fun defaultCountryRepository(country: Country?) =
        object : DefaultCountryRepository {
            override fun observeDefaultCountry(): Flow<Country?> = flowOf(country)
        }

    private fun SearchViewModel.subscribed(testScope: TestScope): SearchViewModel =
        apply { testScope.backgroundScope.launch(start = kotlinx.coroutines.CoroutineStart.UNDISPATCHED) { uiState.collect {} } }

    private fun station(id: String) = FavoriteStationMother.create(id = id)

    private fun contentState(
        station: FavoriteStation,
        query: String = "",
        selectedCountry: Country? = null,
        country: String? = station.country,
        isFavorite: Boolean = false,
        favoriteIds: ImmutableSet<String> = persistentSetOf(),
    ) = SearchUiState(
        status = SearchStatus.Content,
        query = query,
        selectedCountry = selectedCountry,
        stations =
            persistentListOf(
                SearchStationUiModel(
                    station = station,
                    country = country,
                    isFavorite = isFavorite,
                ),
            ),
        favoriteIds = favoriteIds,
    )

    private class FakeSearchStationsRepository : SearchStationsRepository {
        var stations: Either<SearchError, List<FavoriteStation>> = emptyList<FavoriteStation>().right()
        val queries = mutableListOf<Pair<String, String?>>()

        override suspend fun searchStations(
            name: String,
            countryCode: String?,
        ): Either<SearchError, List<FavoriteStation>> {
            queries += name to countryCode
            return stations
        }
    }

    private class FakeFavoriteStationsRepository : FavoriteStationsRepository {
        private val stations = MutableStateFlow<List<FavoriteStation>>(emptyList())

        override fun observeFavorites(): Flow<List<FavoriteStation>> = stations

        override fun observeFavoriteIds(): Flow<Set<String>> =
            stations.map { list ->
                list
                    .map { it.id }
                    .toSet()
            }

        override suspend fun add(station: FavoriteStation) {
            stations.value = stations.value + station
        }

        override suspend fun remove(stationId: String) {
            stations.value = stations.value.filterNot { it.id == stationId }
        }
    }
}
