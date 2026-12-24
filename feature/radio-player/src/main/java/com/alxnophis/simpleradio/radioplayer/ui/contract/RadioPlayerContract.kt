package com.alxnophis.simpleradio.radioplayer.ui.contract

import androidx.compose.runtime.Immutable
import arrow.optics.optics
import com.alxnophis.simpleradio.core.ui.viewmodel.UiEvent
import com.alxnophis.simpleradio.core.ui.viewmodel.UiState
import com.alxnophis.simpleradio.radioplayer.playback.RadioPlaybackStatus

internal sealed interface RadioPlayerEvent : UiEvent {
    data object Play : RadioPlayerEvent

    data object Pause : RadioPlayerEvent

    data object Stop : RadioPlayerEvent

    data object Next : RadioPlayerEvent

    data object Previous : RadioPlayerEvent

    data object Retry : RadioPlayerEvent

    data object ToggleFavorite : RadioPlayerEvent

    data class SetSleepTimer(
        val minutes: Int?,
    ) : RadioPlayerEvent
}

@optics
@Immutable
internal data class RadioPlayerUiState(
    val stationName: String?,
    val artworkUri: String?,
    val status: RadioPlaybackStatus,
    val canPrevious: Boolean,
    val canNext: Boolean,
    val sleepTimerRemainingMillis: Long?,
    /** Null when there is no station that can be saved, or its state is not known yet. */
    val isFavorite: Boolean?,
) : UiState {
    internal companion object {
        val initialState =
            RadioPlayerUiState(
                stationName = null,
                artworkUri = null,
                status = RadioPlaybackStatus.Idle,
                canPrevious = false,
                canNext = false,
                sleepTimerRemainingMillis = null,
                isFavorite = null,
            )
    }
}
