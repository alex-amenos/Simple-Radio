package com.alxnophis.simpleradio.radioplayer.ui.composable.provider

import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import com.alxnophis.simpleradio.radioplayer.playback.RadioPlaybackStatus
import com.alxnophis.simpleradio.radioplayer.ui.contract.RadioPlayerUiState

internal class RadioPlayerPreviewProvider : PreviewParameterProvider<RadioPlayerUiState> {
    private val playing =
        RadioPlayerUiState(
            stationName = "Catalunya Ràdio",
            artworkUri = null,
            status = RadioPlaybackStatus.Playing,
            canPrevious = true,
            canNext = true,
            sleepTimerRemainingMillis = 754_000L,
            isFavorite = false,
        )

    private val error =
        playing.copy(
            stationName = "Cadena SER",
            status = RadioPlaybackStatus.Error,
            canPrevious = false,
            canNext = false,
            sleepTimerRemainingMillis = null,
            isFavorite = true,
        )

    private val longName = "The Very Long Name of an International Radio Station for Two Lines"

    override val values: Sequence<RadioPlayerUiState>
        get() =
            sequenceOf(
                playing,
                playing.copy(stationName = longName),
                error,
                error.copy(stationName = longName, isFavorite = false),
                RadioPlayerUiState.initialState,
            )
}
