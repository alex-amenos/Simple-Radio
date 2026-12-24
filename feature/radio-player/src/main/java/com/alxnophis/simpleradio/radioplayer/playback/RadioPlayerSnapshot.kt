package com.alxnophis.simpleradio.radioplayer.playback

import android.net.Uri
import com.alxnophis.simpleradio.radioplayer.data.model.RadioStation

internal data class RadioPlayerSnapshot(
    val stationId: String? = null,
    val station: RadioStation? = null,
    val stationName: String? = null,
    val artworkUri: Uri? = null,
    val status: RadioPlaybackStatus = RadioPlaybackStatus.Idle,
    val hasPrevious: Boolean = false,
    val hasNext: Boolean = false,
    val sleepTimerDeadlineMillis: Long? = null,
)
