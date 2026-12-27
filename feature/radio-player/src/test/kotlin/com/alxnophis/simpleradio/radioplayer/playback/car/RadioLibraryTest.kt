package com.alxnophis.simpleradio.radioplayer.playback.car

import arrow.core.Either
import arrow.core.left
import arrow.core.right
import arrow.retrofit.adapter.either.networkhandling.CallError
import com.alxnophis.simpleradio.api.radiobrowser.RadioBrowserSearchService
import com.alxnophis.simpleradio.api.radiobrowser.model.RadioStationApiModel
import com.alxnophis.simpleradio.api.radiobrowser.model.RadioStationApiModelMother
import com.alxnophis.simpleradio.api.testing.CallErrorMother
import com.alxnophis.simpleradio.storage.favorites.model.FavoriteStation
import com.alxnophis.simpleradio.storage.favorites.model.FavoriteStationMother
import com.alxnophis.simpleradio.storage.favorites.preferences.FavoritesSortCriterion
import com.alxnophis.simpleradio.storage.favorites.preferences.FavoritesSortDirection
import com.alxnophis.simpleradio.storage.favorites.preferences.FavoritesSortPreference
import com.alxnophis.simpleradio.storage.favorites.repository.FavoriteStationsRepository
import com.alxnophis.simpleradio.storage.favorites.repository.FavoritesSortPreferencesRepository
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.amshove.kluent.shouldBeEqualTo
import org.junit.jupiter.api.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.anyOrNull
import org.mockito.kotlin.doReturn
import org.mockito.kotlin.mock

internal class RadioLibraryTest {
    private val cadena = FavoriteStationMother.create(id = "1", name = "Cadena SER")
    private val rock = FavoriteStationMother.create(id = "2", name = "Róck FM")

    @Test
    fun `GIVEN favorites WHEN listed THEN they follow the sort preference of the phone`() =
        runTest {
            val library = library(listOf(rock, cadena))

            library.favoriteStations().map { it.id } shouldBeEqualTo listOf("1", "2")
        }

    @Test
    fun `GIVEN a favorite id WHEN queued THEN all favorites are queued starting at it`() =
        runTest {
            val queue = library(listOf(cadena, rock)).queueForId("2").getOrNull()

            queue?.stations?.map { it.id } shouldBeEqualTo listOf("1", "2")
            queue?.startIndex shouldBeEqualTo 1
        }

    @Test
    fun `GIVEN an unknown id WHEN queued THEN the station is not found`() =
        runTest {
            library(listOf(cadena)).queueForId("9") shouldBeEqualTo RadioLibraryError.StationNotFound.left()
        }

    @Test
    fun `GIVEN a blank query WHEN searched THEN the first favorite plays`() =
        runTest {
            library(listOf(rock, cadena)).queueForSearch(" ").getOrNull()?.startIndex shouldBeEqualTo 0
        }

    @Test
    fun `GIVEN a blank query and no favorites WHEN searched THEN there is nothing to play`() =
        runTest {
            library(emptyList()).queueForSearch("") shouldBeEqualTo RadioLibraryError.NoFavorites.left()
        }

    @Test
    fun `GIVEN a query matching a favorite without accents WHEN searched THEN the favorite plays`() =
        runTest {
            val queue = library(listOf(cadena, rock)).queueForSearch("rock fm").getOrNull()

            queue?.startIndex shouldBeEqualTo 1
        }

    @Test
    fun `GIVEN a query matching no favorite WHEN searched THEN the directory results are queued`() =
        runTest {
            val found = RadioStationApiModelMother.create(id = "7", urlResolved = "https://example.com/7")
            val library = library(listOf(cadena), listOf(found).right())

            library
                .queueForSearch("jazz")
                .getOrNull()
                ?.stations
                ?.map { it.id } shouldBeEqualTo listOf("7")
        }

    @Test
    fun `GIVEN only insecure results WHEN searched THEN the station is not found`() =
        runTest {
            val found = RadioStationApiModelMother.create(id = "7", urlResolved = "http://example.com/7")

            library(emptyList(), listOf(found).right()).queueForSearch("jazz") shouldBeEqualTo RadioLibraryError.StationNotFound.left()
        }

    @Test
    fun `GIVEN no connectivity WHEN searched THEN the error says so`() =
        runTest {
            val library = library(emptyList(), Either.Left(CallErrorMother.noConnectivityError()))

            library.queueForSearch("jazz") shouldBeEqualTo RadioLibraryError.NoConnection.left()
        }

    private fun library(
        stations: List<FavoriteStation>,
        found: Either<CallError, List<RadioStationApiModel>> = emptyList<RadioStationApiModel>().right(),
    ): RadioLibrary {
        val favorites: FavoriteStationsRepository = mock { on { observeFavorites() } doReturn flowOf(stations) }
        val sort: FavoritesSortPreferencesRepository =
            mock {
                on { observeSortPreference() } doReturn
                    flowOf(FavoritesSortPreference(FavoritesSortCriterion.NAME, FavoritesSortDirection.ASCENDING))
            }
        val service: RadioBrowserSearchService =
            mock {
                onBlocking { searchStations(anyOrNull(), anyOrNull(), any(), any(), any(), any()) } doReturn found
            }
        return RadioLibrary(favorites, sort, service)
    }
}
