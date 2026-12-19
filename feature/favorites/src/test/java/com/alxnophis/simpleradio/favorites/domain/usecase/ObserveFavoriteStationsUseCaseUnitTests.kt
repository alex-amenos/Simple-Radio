package com.alxnophis.simpleradio.favorites.domain.usecase

import app.cash.turbine.test
import com.alxnophis.simpleradio.storage.favorites.model.FavoriteStation
import com.alxnophis.simpleradio.storage.favorites.preferences.FavoritesSortCriterion
import com.alxnophis.simpleradio.storage.favorites.preferences.FavoritesSortDirection
import com.alxnophis.simpleradio.storage.favorites.preferences.FavoritesSortPreference
import com.alxnophis.simpleradio.storage.favorites.repository.FavoriteStationsRepository
import com.alxnophis.simpleradio.storage.favorites.repository.FavoritesSortPreferencesRepository
import com.alxnophis.simpleradio.storage.favorites.model.FavoriteStationMother
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.amshove.kluent.shouldBeEqualTo
import org.junit.jupiter.api.Test

internal class ObserveFavoriteStationsUseCaseUnitTests {
    private val bravo = station("1", name = "Radio Bravo", votes = 10, addedAt = 200L)
    private val alpha = station("2", name = "Alpha FM", votes = 300, addedAt = 100L)
    private val stations = MutableStateFlow(listOf(bravo, alpha))
    private val sortPreferences = FakeFavoritesSortPreferencesRepository()

    @Test
    fun `GIVEN default preference WHEN observed THEN stations are ordered newest first`() =
        runTest {
            useCase(testScheduler).invoke().test {
                awaitItem() shouldBeEqualTo listOf(bravo, alpha)
            }
        }

    @Test
    fun `GIVEN a preference change WHEN observed THEN the list is re-emitted in the new order`() =
        runTest {
            useCase(testScheduler).invoke().test {
                awaitItem() shouldBeEqualTo listOf(bravo, alpha)

                sortPreferences.preference.value =
                    FavoritesSortPreference(FavoritesSortCriterion.NAME, FavoritesSortDirection.ASCENDING)

                awaitItem() shouldBeEqualTo listOf(alpha, bravo)
            }
        }

    private fun useCase(scheduler: TestCoroutineScheduler) =
        ObserveFavoriteStationsUseCase(
            repository = FakeFavoriteStationsRepository(stations),
            sortPreferences = sortPreferences,
            dispatcher = UnconfinedTestDispatcher(scheduler),
        )

    private fun station(
        id: String,
        name: String,
        votes: Int?,
        addedAt: Long,
    ) = FavoriteStationMother.create(id = id, name = name, votes = votes, addedAt = addedAt)

    private class FakeFavoriteStationsRepository(
        private val stations: MutableStateFlow<List<FavoriteStation>>,
    ) : FavoriteStationsRepository {
        override fun observeFavorites(): Flow<List<FavoriteStation>> = stations

        override fun observeFavoriteIds(): Flow<Set<String>> = stations.map { list -> list.map { it.id }.toSet() }

        override suspend fun add(station: FavoriteStation) {
            stations.update { it + station }
        }

        override suspend fun remove(stationId: String) {
            stations.update { it.filterNot { it.id == stationId } }
        }
    }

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
}
