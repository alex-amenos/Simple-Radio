package com.alxnophis.simpleradio.storage.favorites

import app.cash.turbine.test
import com.alxnophis.simpleradio.storage.favorites.data.FavoriteStationDao
import com.alxnophis.simpleradio.storage.favorites.data.FavoriteStationEntity
import com.alxnophis.simpleradio.storage.favorites.data.FavoriteStationsRepositoryImpl
import com.alxnophis.simpleradio.storage.favorites.model.FavoriteStationMother
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.amshove.kluent.shouldBeEqualTo
import org.junit.jupiter.api.Test

private const val ADDED_AT = 1_700_000_000_000L

internal class FavoriteStationsRepositoryImplTest {
    private val dao = InMemoryFavoriteStationDao()
    private var now = 0L
    private val repository = FavoriteStationsRepositoryImpl(dao) { now }

    @Test
    fun `GIVEN no favorites WHEN observing favorites THEN emits empty list`() =
        runTest {
            repository.observeFavorites().test {
                awaitItem() shouldBeEqualTo emptyList()
            }
        }

    @Test
    fun `GIVEN a station WHEN added THEN it is emitted as favorite`() =
        runTest {
            repository.add(station("1"))

            repository.observeFavorites().test {
                awaitItem() shouldBeEqualTo listOf(station("1"))
            }
            repository.observeFavoriteIds().test {
                awaitItem() shouldBeEqualTo setOf("1")
            }
        }

    @Test
    fun `GIVEN several favorites WHEN observing THEN most recently added comes first`() =
        runTest {
            now = 1
            repository.add(station("old"))
            now = 2
            repository.add(station("new"))

            repository.observeFavorites().test {
                awaitItem() shouldBeEqualTo
                    listOf(
                        station("new").copy(addedAt = 2),
                        station("old").copy(addedAt = 1),
                    )
            }
        }

    @Test
    fun `GIVEN a station with every field WHEN added THEN observeFavorites returns the same values`() =
        runTest {
            val fullStation = FavoriteStationMother.create(id = "full")
            now = ADDED_AT
            repository.add(fullStation)

            repository.observeFavorites().test {
                awaitItem() shouldBeEqualTo listOf(fullStation.copy(addedAt = ADDED_AT))
            }
        }

    @Test
    fun `GIVEN a station without optional fields WHEN added THEN observeFavorites returns null for them`() =
        runTest {
            val stationWithoutOptionals =
                station("1").copy(
                    faviconUrl = null,
                    codec = null,
                    bitrate = null,
                    country = null,
                    changeUuid = null,
                    serverUuid = null,
                    url = null,
                    homepage = null,
                    tags = null,
                    countryCode = null,
                    iso31662 = null,
                    state = null,
                    language = null,
                    languageCodes = null,
                    votes = null,
                    lastChangeTime = null,
                    hls = null,
                    lastCheckOk = null,
                    lastCheckTime = null,
                    lastCheckOkTime = null,
                    lastLocalCheckTime = null,
                    clickTimestamp = null,
                    clickCount = null,
                    clickTrend = null,
                    sslError = null,
                    geoLat = null,
                    geoLong = null,
                    hasExtendedInfo = null,
                )
            repository.add(stationWithoutOptionals)

            repository.observeFavorites().test {
                awaitItem() shouldBeEqualTo listOf(stationWithoutOptionals)
            }
        }

    @Test
    fun `GIVEN a favorite WHEN removed THEN it is no longer emitted`() =
        runTest {
            repository.add(station("1"))
            repository.add(station("2"))

            repository.remove("1")

            repository.observeFavoriteIds().test {
                awaitItem() shouldBeEqualTo setOf("2")
            }
        }

    private fun station(id: String) = FavoriteStationMother.create(id = id)

    private class InMemoryFavoriteStationDao : FavoriteStationDao {
        private val entities = MutableStateFlow<List<FavoriteStationEntity>>(emptyList())

        override fun observeAll(): Flow<List<FavoriteStationEntity>> = entities.map { list -> list.sortedByDescending { it.addedAt } }

        override fun observeIds(): Flow<List<String>> = entities.map { list -> list.map { it.id } }

        override suspend fun insert(station: FavoriteStationEntity) {
            entities.value = entities.value.filterNot { it.id == station.id } + station
        }

        override suspend fun delete(stationId: String) {
            entities.value = entities.value.filterNot { it.id == stationId }
        }
    }
}
