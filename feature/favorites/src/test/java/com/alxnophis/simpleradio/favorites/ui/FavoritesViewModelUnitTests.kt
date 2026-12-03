package com.alxnophis.simpleradio.favorites.ui

import app.cash.turbine.test
import com.alxnophis.simpleradio.favorites.domain.usecase.ObserveFavoriteStationsUseCase
import com.alxnophis.simpleradio.favorites.domain.usecase.RemoveFavoriteStationUseCase
import com.alxnophis.simpleradio.favorites.ui.contract.FavoritesEvent
import com.alxnophis.simpleradio.favorites.ui.contract.FavoritesStatus
import com.alxnophis.simpleradio.favorites.ui.viewmodel.FavoritesViewModel
import com.alxnophis.simpleradio.storage.favorites.model.FavoriteStation
import com.alxnophis.simpleradio.storage.favorites.preferences.FavoritesSortCriterion
import com.alxnophis.simpleradio.storage.favorites.preferences.FavoritesSortDirection
import com.alxnophis.simpleradio.storage.favorites.preferences.FavoritesSortPreference
import com.alxnophis.simpleradio.storage.favorites.repository.FavoriteStationsRepository
import com.alxnophis.simpleradio.storage.favorites.repository.FavoritesSortPreferencesRepository
import com.alxnophis.simpleradio.testing.base.BaseViewModelUnitTest
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.amshove.kluent.shouldBeEqualTo
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
internal class FavoritesViewModelUnitTests : BaseViewModelUnitTest() {
    private val repository = FakeFavoriteStationsRepository()
    private val sortPreferences = FakeFavoritesSortPreferencesRepository()

    @Test
    fun `GIVEN no favorites WHEN view model is initialized THEN status is empty`() =
        runTest {
            val viewModel = viewModelMother()

            viewModel.uiState.test {
                awaitItem().status shouldBeEqualTo FavoritesStatus.Loading
                testScheduler.advanceUntilIdle()
                val state = awaitItem()
                state.status shouldBeEqualTo FavoritesStatus.Empty
                state.stations shouldBeEqualTo emptyList()
            }
        }

    @Test
    fun `GIVEN persisted favorites WHEN view model is initialized THEN content with stations is shown`() =
        runTest {
            repository.stations.value = listOf(station("1"), station("2"))
            val viewModel = viewModelMother()

            viewModel.uiState.test {
                awaitItem().status shouldBeEqualTo FavoritesStatus.Loading
                testScheduler.advanceUntilIdle()
                val state = awaitItem()
                state.status shouldBeEqualTo FavoritesStatus.Content
                state.stations.map { it.id } shouldBeEqualTo listOf("1", "2")
            }
        }

    @Test
    fun `GIVEN a favorite WHEN removed THEN it disappears and empty state is shown`() =
        runTest {
            repository.stations.value = listOf(station("1"))
            val viewModel = viewModelMother()

            viewModel.uiState.test {
                awaitItem().status shouldBeEqualTo FavoritesStatus.Loading
                testScheduler.advanceUntilIdle()
                awaitItem().status shouldBeEqualTo FavoritesStatus.Content

                viewModel.handleEvent(FavoritesEvent.Remove("1"))
                testScheduler.advanceUntilIdle()

                awaitItem().status shouldBeEqualTo FavoritesStatus.Empty
            }
        }

    @Test
    fun `GIVEN the sort preference changes WHEN observed THEN the favorites are reordered`() =
        runTest {
            repository.stations.value =
                listOf(
                    station("1", name = "Radio Bravo", addedAt = 200L),
                    station("2", name = "Alpha FM", addedAt = 100L),
                )
            val viewModel = viewModelMother()

            viewModel.uiState.test {
                awaitItem().status shouldBeEqualTo FavoritesStatus.Loading
                testScheduler.advanceUntilIdle()
                awaitItem().stations.map { it.id } shouldBeEqualTo listOf("1", "2")

                sortPreferences.preference.value =
                    FavoritesSortPreference(FavoritesSortCriterion.NAME, FavoritesSortDirection.ASCENDING)
                testScheduler.advanceUntilIdle()

                awaitItem().stations.map { it.id } shouldBeEqualTo listOf("2", "1")
            }
        }

    @Test
    fun `GIVEN no subscribers WHEN view model is created THEN favorites are not observed`() =
        runTest {
            viewModelMother()
            testScheduler.advanceUntilIdle()

            repository.stations.subscriptionCount.value shouldBeEqualTo 0
        }

    private fun viewModelMother() =
        FavoritesViewModel(
            observeFavoriteStations = ObserveFavoriteStationsUseCase(repository, sortPreferences),
            removeFavoriteStation = RemoveFavoriteStationUseCase(repository),
        )

    private fun station(
        id: String,
        name: String = "Station $id",
        addedAt: Long = 0L,
    ) = FavoriteStation(
        id = id,
        name = name,
        streamUrl = "https://example.com/$id",
        faviconUrl = null,
        codec = "MP3",
        bitrate = 128,
        country = "Spain",
        addedAt = addedAt,
    )

    private class FakeFavoritesSortPreferencesRepository : FavoritesSortPreferencesRepository {
        val preference = MutableStateFlow(FavoritesSortPreference.default)

        override fun observeSortPreference(): Flow<FavoritesSortPreference> = preference

        override suspend fun updateCriterion(criterion: FavoritesSortCriterion) {
            preference.value = preference.value.copy(criterion = criterion)
        }

        override suspend fun updateDirection(direction: FavoritesSortDirection) {
            preference.value = preference.value.copy(direction = direction)
        }
    }

    private class FakeFavoriteStationsRepository : FavoriteStationsRepository {
        val stations = MutableStateFlow<List<FavoriteStation>>(emptyList())

        override fun observeFavorites(): Flow<List<FavoriteStation>> = stations

        override fun observeFavoriteIds(): Flow<Set<String>> = stations.map { list -> list.map { it.id }.toSet() }

        override suspend fun add(station: FavoriteStation) {
            stations.value = stations.value + station
        }

        override suspend fun remove(stationId: String) {
            stations.value = stations.value.filterNot { it.id == stationId }
        }
    }
}
