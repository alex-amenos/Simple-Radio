package com.alxnophis.simpleradio.favorites.ui

import app.cash.turbine.test
import com.alxnophis.simpleradio.favorites.domain.usecase.ObserveFavoriteStationsUseCase
import com.alxnophis.simpleradio.favorites.domain.usecase.RemoveFavoriteStationUseCase
import com.alxnophis.simpleradio.favorites.ui.contract.FavoritesEvent
import com.alxnophis.simpleradio.favorites.ui.contract.FavoritesStatus
import com.alxnophis.simpleradio.favorites.ui.contract.FavoritesUiState
import com.alxnophis.simpleradio.favorites.ui.viewmodel.FavoritesViewModel
import com.alxnophis.simpleradio.storage.favorites.model.FavoriteStation
import com.alxnophis.simpleradio.storage.favorites.preferences.FavoritesSortCriterion
import com.alxnophis.simpleradio.storage.favorites.preferences.FavoritesSortDirection
import com.alxnophis.simpleradio.storage.favorites.preferences.FavoritesSortPreference
import com.alxnophis.simpleradio.storage.favorites.repository.FavoriteStationsRepository
import com.alxnophis.simpleradio.storage.favorites.repository.FavoritesSortPreferencesRepository
import com.alxnophis.simpleradio.testing.base.BaseViewModelUnitTest
import com.alxnophis.simpleradio.storage.favorites.model.FavoriteStationMother
import kotlinx.collections.immutable.persistentListOf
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
                awaitItem() shouldBeEqualTo FavoritesUiState.initialState
                testScheduler.advanceUntilIdle()
                awaitItem() shouldBeEqualTo FavoritesUiState(FavoritesStatus.Empty, persistentListOf())
            }
        }

    @Test
    fun `GIVEN persisted favorites WHEN view model is initialized THEN content with stations is shown`() =
        runTest {
            val first = station("1")
            val second = station("2")
            repository.stations.value = listOf(first, second)
            val viewModel = viewModelMother()

            viewModel.uiState.test {
                awaitItem() shouldBeEqualTo FavoritesUiState.initialState
                testScheduler.advanceUntilIdle()
                awaitItem() shouldBeEqualTo FavoritesUiState(FavoritesStatus.Content, persistentListOf(first, second))
            }
        }

    @Test
    fun `GIVEN a favorite WHEN removed THEN it disappears and empty state is shown`() =
        runTest {
            val favorite = station("1")
            repository.stations.value = listOf(favorite)
            val viewModel = viewModelMother()

            viewModel.uiState.test {
                awaitItem() shouldBeEqualTo FavoritesUiState.initialState
                testScheduler.advanceUntilIdle()
                awaitItem() shouldBeEqualTo FavoritesUiState(FavoritesStatus.Content, persistentListOf(favorite))

                viewModel.handleEvent(FavoritesEvent.Remove("1"))
                testScheduler.advanceUntilIdle()

                awaitItem() shouldBeEqualTo FavoritesUiState(FavoritesStatus.Empty, persistentListOf())
            }
        }

    @Test
    fun `GIVEN the sort preference changes WHEN observed THEN the favorites are reordered`() =
        runTest {
            val bravo = station("1", name = "Radio Bravo", addedAt = 200L)
            val alpha = station("2", name = "Alpha FM", addedAt = 100L)
            repository.stations.value = listOf(bravo, alpha)
            val viewModel = viewModelMother()

            viewModel.uiState.test {
                awaitItem() shouldBeEqualTo FavoritesUiState.initialState
                testScheduler.advanceUntilIdle()
                awaitItem() shouldBeEqualTo FavoritesUiState(FavoritesStatus.Content, persistentListOf(bravo, alpha))

                sortPreferences.preference.value =
                    FavoritesSortPreference(FavoritesSortCriterion.NAME, FavoritesSortDirection.ASCENDING)
                testScheduler.advanceUntilIdle()

                awaitItem() shouldBeEqualTo FavoritesUiState(FavoritesStatus.Content, persistentListOf(alpha, bravo))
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
            observeFavoriteStations = ObserveFavoriteStationsUseCase(repository, sortPreferences, testDispatcher),
            removeFavoriteStation = RemoveFavoriteStationUseCase(repository),
        )

    private fun station(
        id: String,
        name: String = "Station $id",
        addedAt: Long = 0L,
    ) = FavoriteStationMother.create(id = id, name = name, addedAt = addedAt)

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
