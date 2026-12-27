package com.alxnophis.simpleradio.radioplayer.playback.car

import androidx.media3.common.PlaybackException
import androidx.media3.common.util.UnstableApi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Shows the car why a request failed. `sendError` alone publishes and clears the error at once, too fast for the car to draw it.
 */
@UnstableApi
internal class CarErrorBanner(
    private val scope: CoroutineScope,
    private val apply: (PlaybackException?) -> Unit,
) {
    private var pending: Job? = null

    fun show(message: String) {
        pending?.cancel()
        apply(PlaybackException(message, null, PlaybackException.ERROR_CODE_UNSPECIFIED))
        pending =
            scope.launch {
                delay(VISIBLE_MILLIS)
                apply(null)
            }
    }

    fun dismiss() {
        if (pending?.isActive != true) return
        pending?.cancel()
        apply(null)
    }

    private companion object {
        const val VISIBLE_MILLIS = 8_000L
    }
}
