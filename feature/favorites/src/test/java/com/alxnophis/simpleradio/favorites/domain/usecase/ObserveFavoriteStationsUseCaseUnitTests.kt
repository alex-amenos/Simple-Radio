package com.alxnophis.simpleradio.favorites.domain.usecase

import app.cash.turbine.test
import com.alxnophis.simpleradio.storage.favorites.model.FavoriteStation
import com.alxnophis.simpleradio.storage.favorites.preferences.FavoritesSortCriterion
import com.alxnophis.simpleradio.storage.favorites.preferences.FavoritesSortDirection
import com.alxnophis.simpleradio.storage.favorites.preferences.FavoritesSortPreference
import com.alxnophis.simpleradio.storage.favorites.repository.FavoriteStationsRepository
import com.alxnophis.simpleradio.storage.favorites.repository.FavoritesSortPreferencesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.runTest
import org.amshove.kluent.shouldBeEqualTo
import org.junit.jupiter.api.Test

internal class ObserveFavoriteStationsUseCaseUnitTests {
    private val stations =
        MutableStateFlow(
            listOf(
                station("1", name = "Radio Bravo", votes = 10, addedAt = 200L),
                station("2", name = "Alpha FM", votes = 300, addedAt = 100L),
            ),
        )
    private val sortPreferences = FakeFavoritesSortPreferencesRepository()

    @Test
    fun `GIVEN default preference WHEN observed THEN stations are ordered newest first`() =
        runTest {
            useCase().invoke().test {
                awaitItem().ids() shouldBeEqualTo listOf("1", "2")
            }
        }

    @Test
    fun `GIVEN a preference change WHEN observed THEN the list is re-emitted in the new order`() =
        runTest {
            useCase().invoke().test {
                awaitItem().ids() shouldBeEqualTo listOf("1", "2")

                sortPreferences.preference.value =
                    FavoritesSortPreference(FavoritesSortCriterion.NAME, FavoritesSortDirection.ASCENDING)

                awaitItem().ids() shouldBeEqualTo listOf("2", "1")
            }
        }

    private fun useCase() =
        ObserveFavoriteStationsUseCase(
            repository = FakeFavoriteStationsRepository(stations),
            sortPreferences = sortPreferences,
        )

    private fun List<FavoriteStation>.ids() = map { it.id }

    private fun station(
        id: String,
        name: String,
        votes: Int?,
        addedAt: Long,
    ) = FavoriteStation(
        id = id,
        name = name,
        streamUrl = "https://example.com/$id",
        faviconUrl = null,
        codec = "MP3",
        bitrate = 128,
        country = "Spain",
        votes = votes,
        addedAt = addedAt,
    )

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
