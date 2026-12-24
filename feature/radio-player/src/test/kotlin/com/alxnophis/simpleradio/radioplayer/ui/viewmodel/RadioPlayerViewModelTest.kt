package com.alxnophis.simpleradio.radioplayer.ui.viewmodel

import com.alxnophis.simpleradio.radioplayer.data.mapper.toFavoriteStation
import com.alxnophis.simpleradio.radioplayer.data.model.RadioStation
import com.alxnophis.simpleradio.radioplayer.data.model.RadioStationMother
import com.alxnophis.simpleradio.radioplayer.playback.RadioPlaybackStatus
import com.alxnophis.simpleradio.radioplayer.playback.RadioPlayerSnapshot
import com.alxnophis.simpleradio.radioplayer.playback.RadioPlayer
import com.alxnophis.simpleradio.radioplayer.ui.contract.RadioPlayerEvent
import com.alxnophis.simpleradio.storage.favorites.model.FavoriteStation
import com.alxnophis.simpleradio.storage.favorites.repository.FavoriteStationsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.amshove.kluent.shouldBeEqualTo
import org.amshove.kluent.shouldBeNull
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
internal class RadioPlayerViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val uiCollector = CoroutineScope(dispatcher)

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @AfterEach
    fun tearDown() {
        uiCollector.cancel()
        Dispatchers.resetMain()
    }

    @Test
    fun `GIVEN first station WHEN snapshot is collected THEN canPrevious is false`() {
        val player = FakeRadioPlayer(RadioPlayerSnapshot(stationName = "Cadena SER", hasPrevious = false, hasNext = true))

        val viewModel = RadioPlayerViewModel(player, FakeFavoriteStationsRepository()).subscribed()
        dispatcher.scheduler.advanceUntilIdle()

        viewModel.uiState.value.canPrevious shouldBeEqualTo false
        viewModel.uiState.value.canNext shouldBeEqualTo true
    }

    @Test
    fun `GIVEN last station WHEN snapshot is collected THEN canNext is false`() {
        val player = FakeRadioPlayer(RadioPlayerSnapshot(stationName = "Cadena SER", hasPrevious = true, hasNext = false))

        val viewModel = RadioPlayerViewModel(player, FakeFavoriteStationsRepository()).subscribed()
        dispatcher.scheduler.advanceUntilIdle()

        viewModel.uiState.value.canNext shouldBeEqualTo false
    }

    @Test
    fun `GIVEN error status WHEN Retry is handled THEN player retry is called`() {
        val player = FakeRadioPlayer(RadioPlayerSnapshot(status = RadioPlaybackStatus.Error))
        val viewModel = RadioPlayerViewModel(player, FakeFavoriteStationsRepository())

        viewModel.handleEvent(RadioPlayerEvent.Retry)

        player.retryCount shouldBeEqualTo 1
    }

    @Test
    fun `GIVEN playing WHEN Stop is handled THEN player stop is called`() {
        val player = FakeRadioPlayer(RadioPlayerSnapshot(status = RadioPlaybackStatus.Playing))
        val viewModel = RadioPlayerViewModel(player, FakeFavoriteStationsRepository())

        viewModel.handleEvent(RadioPlayerEvent.Stop)

        player.stopCount shouldBeEqualTo 1
    }

    @Test
    fun `GIVEN a sleep deadline WHEN time elapses THEN countdown is updated only when the displayed minute changes`() {
        val player = FakeRadioPlayer(RadioPlayerSnapshot(sleepTimerDeadlineMillis = 180_000L))
        val viewModel = RadioPlayerViewModel(player, FakeFavoriteStationsRepository(), clock = { dispatcher.scheduler.currentTime }).subscribed()

        dispatcher.scheduler.runCurrent()
        viewModel.uiState.value.sleepTimerRemainingMillis shouldBeEqualTo 180_000L

        dispatcher.scheduler.advanceTimeBy(1L)
        dispatcher.scheduler.runCurrent()
        viewModel.uiState.value.sleepTimerRemainingMillis shouldBeEqualTo 179_999L

        dispatcher.scheduler.advanceTimeBy(59_999L)
        dispatcher.scheduler.runCurrent()
        viewModel.uiState.value.sleepTimerRemainingMillis shouldBeEqualTo 179_999L

        dispatcher.scheduler.advanceTimeBy(1L)
        dispatcher.scheduler.runCurrent()
        viewModel.uiState.value.sleepTimerRemainingMillis shouldBeEqualTo 119_999L
    }

    @Test
    fun `GIVEN a sleep deadline WHEN the deadline passes THEN remaining countdown is null`() {
        val player = FakeRadioPlayer(RadioPlayerSnapshot(sleepTimerDeadlineMillis = 3_000L))
        val viewModel = RadioPlayerViewModel(player, FakeFavoriteStationsRepository(), clock = { dispatcher.scheduler.currentTime }).subscribed()

        dispatcher.scheduler.advanceUntilIdle()

        viewModel.uiState.value.sleepTimerRemainingMillis
            .shouldBeNull()
    }

    @Test
    fun `GIVEN no sleep deadline WHEN snapshot is collected THEN remaining countdown is null`() {
        val player = FakeRadioPlayer(RadioPlayerSnapshot(stationName = "Cadena SER"))
        val viewModel = RadioPlayerViewModel(player, FakeFavoriteStationsRepository(), clock = { dispatcher.scheduler.currentTime }).subscribed()

        dispatcher.scheduler.advanceUntilIdle()

        viewModel.uiState.value.sleepTimerRemainingMillis
            .shouldBeNull()
    }

    @Test
    fun `GIVEN no subscribers WHEN view model is created THEN snapshot is not observed`() {
        val player = FakeRadioPlayer(RadioPlayerSnapshot(stationName = "Cadena SER"))

        RadioPlayerViewModel(player, FakeFavoriteStationsRepository())
        dispatcher.scheduler.advanceUntilIdle()

        player.snapshotSubscribers shouldBeEqualTo 0
    }

    private val station = RadioStationMother.create()

    @Test
    fun `GIVEN the current station is a favorite WHEN collected THEN isFavorite is true`() {
        val favorites = FakeFavoriteStationsRepository(station.toFavoriteStation())

        val viewModel = RadioPlayerViewModel(playerOf(station), favorites).subscribed()
        dispatcher.scheduler.advanceUntilIdle()

        viewModel.uiState.value.isFavorite shouldBeEqualTo true
    }

    @Test
    fun `GIVEN the current station is not a favorite WHEN collected THEN isFavorite is false`() {
        val viewModel = RadioPlayerViewModel(playerOf(station), FakeFavoriteStationsRepository()).subscribed()
        dispatcher.scheduler.advanceUntilIdle()

        viewModel.uiState.value.isFavorite shouldBeEqualTo false
    }

    @Test
    fun `GIVEN no station data WHEN collected THEN isFavorite is null`() {
        val viewModel = RadioPlayerViewModel(playerOf(null), FakeFavoriteStationsRepository()).subscribed()
        dispatcher.scheduler.advanceUntilIdle()

        viewModel.uiState.value.isFavorite
            .shouldBeNull()
    }

    @Test
    fun `GIVEN not a favorite WHEN ToggleFavorite THEN the station is added`() {
        val favorites = FakeFavoriteStationsRepository()
        val viewModel = RadioPlayerViewModel(playerOf(station), favorites).subscribed()

        viewModel.handleEvent(RadioPlayerEvent.ToggleFavorite)
        dispatcher.scheduler.advanceUntilIdle()

        favorites.stations.value shouldBeEqualTo listOf(station.toFavoriteStation())
        viewModel.uiState.value.isFavorite shouldBeEqualTo true
    }

    @Test
    fun `GIVEN a favorite WHEN ToggleFavorite THEN it is removed and playback is untouched`() {
        val player = playerOf(station)
        val favorites = FakeFavoriteStationsRepository(station.toFavoriteStation())
        val viewModel = RadioPlayerViewModel(player, favorites).subscribed()

        viewModel.handleEvent(RadioPlayerEvent.ToggleFavorite)
        dispatcher.scheduler.advanceUntilIdle()

        favorites.stations.value shouldBeEqualTo emptyList()
        viewModel.uiState.value.isFavorite shouldBeEqualTo false
        player.stopCount shouldBeEqualTo 0
    }

    @Test
    fun `GIVEN the station changed WHEN ToggleFavorite THEN the new station is added`() {
        val other = RadioStationMother.create(id = "station-2", name = "Los 40")
        val player = playerOf(station)
        val favorites = FakeFavoriteStationsRepository()
        val viewModel = RadioPlayerViewModel(player, favorites)

        player.emit(RadioPlayerSnapshot(station = other))
        viewModel.handleEvent(RadioPlayerEvent.ToggleFavorite)
        dispatcher.scheduler.advanceUntilIdle()

        favorites.stations.value shouldBeEqualTo listOf(other.toFavoriteStation())
    }

    @Test
    fun `GIVEN no station data WHEN ToggleFavorite THEN nothing changes`() {
        val favorites = FakeFavoriteStationsRepository()
        val viewModel = RadioPlayerViewModel(playerOf(null), favorites)

        viewModel.handleEvent(RadioPlayerEvent.ToggleFavorite)
        dispatcher.scheduler.advanceUntilIdle()

        favorites.stations.value shouldBeEqualTo emptyList()
    }

    @Test
    fun `GIVEN a slow write WHEN the star is tapped twice THEN the station ends as it started`() {
        val favorites = FakeFavoriteStationsRepository(writeDelayMillis = 100L)
        val viewModel = RadioPlayerViewModel(playerOf(station), favorites)

        viewModel.handleEvent(RadioPlayerEvent.ToggleFavorite)
        viewModel.handleEvent(RadioPlayerEvent.ToggleFavorite)
        dispatcher.scheduler.advanceUntilIdle()

        favorites.stations.value shouldBeEqualTo emptyList()
    }

    private fun playerOf(station: RadioStation?) = FakeRadioPlayer(RadioPlayerSnapshot(station = station))

    // uiState is shared WhileSubscribed, so the UI collector is simulated to keep it updated.
    private fun RadioPlayerViewModel.subscribed(): RadioPlayerViewModel = apply { uiCollector.launch { uiState.collect {} } }

    private class FakeRadioPlayer(
        initial: RadioPlayerSnapshot,
    ) : RadioPlayer {
        private val _snapshot = MutableStateFlow(initial)
        override val snapshot: StateFlow<RadioPlayerSnapshot> = _snapshot
        val snapshotSubscribers: Int
            get() = _snapshot.subscriptionCount.value
        var retryCount = 0
        var stopCount = 0

        fun emit(snapshot: RadioPlayerSnapshot) {
            _snapshot.value = snapshot
        }

        override fun connect() = Unit

        override fun playQueue(
            stations: List<RadioStation>,
            startIndex: Int,
        ) = Unit

        override fun play() = Unit

        override fun pause() = Unit

        override fun stop() {
            stopCount++
        }

        override fun next() = Unit

        override fun previous() = Unit

        override fun retry() {
            retryCount++
        }

        override fun setSleepTimer(minutes: Int?) = Unit

        override fun release() = Unit
    }

    private class FakeFavoriteStationsRepository(
        vararg initial: FavoriteStation,
        private val writeDelayMillis: Long = 0L,
    ) : FavoriteStationsRepository {
        val stations = MutableStateFlow(initial.toList())

        override fun observeFavorites() = stations

        override fun observeFavoriteIds() = stations.map { list -> list.map { it.id }.toSet() }

        override suspend fun add(station: FavoriteStation) {
            delay(writeDelayMillis)
            stations.update { it + station }
        }

        override suspend fun remove(stationId: String) = stations.update { list -> list.filterNot { it.id == stationId } }
    }
}
