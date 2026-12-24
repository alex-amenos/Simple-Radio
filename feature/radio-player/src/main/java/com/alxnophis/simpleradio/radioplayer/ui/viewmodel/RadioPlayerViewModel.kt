package com.alxnophis.simpleradio.radioplayer.ui.viewmodel

import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import timber.log.Timber
import com.alxnophis.simpleradio.radioplayer.data.mapper.toFavoriteStation
import com.alxnophis.simpleradio.radioplayer.playback.RadioPlayer
import com.alxnophis.simpleradio.radioplayer.playback.RadioPlayerSnapshot
import com.alxnophis.simpleradio.radioplayer.ui.contract.RadioPlayerEvent
import com.alxnophis.simpleradio.radioplayer.ui.contract.RadioPlayerUiState
import com.alxnophis.simpleradio.storage.favorites.repository.FavoriteStationsRepository

@OptIn(ExperimentalCoroutinesApi::class)
internal class RadioPlayerViewModel(
    private val player: RadioPlayer,
    private val favorites: FavoriteStationsRepository,
    initialUiState: RadioPlayerUiState = RadioPlayerUiState.initialState,
    private val clock: () -> Long = { SystemClock.elapsedRealtime() },
) : ViewModel() {
    init {
        player.connect()
    }

    private val sleepTimerRemaining: Flow<Long?> =
        player.snapshot
            .map { it.sleepTimerDeadlineMillis }
            .distinctUntilChanged()
            .flatMapLatest { deadline -> sleepTimerCountdown(deadline) }
            .catch { throwable -> Timber.e(throwable, "Error in sleep timer countdown") }

    private val toggleMutex = Mutex()

    private val favoriteIds: Flow<Set<String>?> =
        favorites
            .observeFavoriteIds()
            .map<Set<String>, Set<String>?> { it }
            // The player must not wait for the database to show what is playing.
            .onStart { emit(null) }
            .catch { throwable ->
                Timber.e(throwable, "Error observing favorite stations")
                emit(null)
            }

    val uiState: StateFlow<RadioPlayerUiState> =
        combine(player.snapshot, sleepTimerRemaining, favoriteIds) { snapshot, remaining, ids ->
            snapshot.toUiState(remaining, ids)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(stopTimeoutMillis = STOP_TIMEOUT_MILLIS),
            initialValue = initialUiState,
        )

    fun handleEvent(event: RadioPlayerEvent) {
        when (event) {
            RadioPlayerEvent.Play -> player.play()
            RadioPlayerEvent.Pause -> player.pause()
            RadioPlayerEvent.Stop -> player.stop()
            RadioPlayerEvent.Next -> player.next()
            RadioPlayerEvent.Previous -> player.previous()
            RadioPlayerEvent.Retry -> player.retry()
            RadioPlayerEvent.ToggleFavorite -> toggleFavorite()
            is RadioPlayerEvent.SetSleepTimer -> player.setSleepTimer(event.minutes)
        }
    }

    /** Reads the player and the repository, not the UI state, which can lag behind a change of station. */
    private fun toggleFavorite() {
        val station = player.snapshot.value.station ?: return
        viewModelScope.launch {
            // One toggle at a time: a second tap must see what the first one wrote.
            toggleMutex.withLock {
                if (station.id in favorites.observeFavoriteIds().first()) {
                    favorites.remove(station.id)
                } else {
                    favorites.add(station.toFavoriteStation())
                }
            }
        }
    }

    private fun sleepTimerCountdown(deadline: Long?): Flow<Long?> =
        flow {
            if (deadline != null) {
                var remaining = deadline - clock()
                while (remaining > ZERO_MILLIS) {
                    emit(remaining)
                    delay(millisUntilDisplayChange(remaining))
                    remaining = deadline - clock()
                }
            }
            emit(null)
        }

    private fun millisUntilDisplayChange(remainingMillis: Long): Long =
        if (remainingMillis < MINUTE_MILLIS) remainingMillis else remainingMillis % MINUTE_MILLIS + 1

    private fun RadioPlayerSnapshot.toUiState(
        sleepTimerRemainingMillis: Long?,
        favoriteIds: Set<String>?,
    ): RadioPlayerUiState =
        RadioPlayerUiState(
            stationName = stationName,
            artworkUri = artworkUri?.toString(),
            status = status,
            canPrevious = hasPrevious,
            canNext = hasNext,
            sleepTimerRemainingMillis = sleepTimerRemainingMillis,
            isFavorite = station?.let { current -> favoriteIds?.contains(current.id) },
        )

    private companion object {
        const val ZERO_MILLIS = 0L
        const val MINUTE_MILLIS = 60_000L
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
