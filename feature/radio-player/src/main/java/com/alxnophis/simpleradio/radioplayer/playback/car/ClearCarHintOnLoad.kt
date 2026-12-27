package com.alxnophis.simpleradio.radioplayer.playback.car

import androidx.media3.common.Player

/**
 * The car keeps the "no favorites" hint, a fatal error without playback controls, until it browses successfully again.
 * A station can be started from the phone without that happening, so loading one clears the hint.
 */
internal class ClearCarHintOnLoad(
    private val clear: () -> Unit,
) : Player.Listener {
    override fun onPlaybackStateChanged(playbackState: Int) {
        if (playbackState != Player.STATE_IDLE && playbackState != Player.STATE_ENDED) clear()
    }
}
