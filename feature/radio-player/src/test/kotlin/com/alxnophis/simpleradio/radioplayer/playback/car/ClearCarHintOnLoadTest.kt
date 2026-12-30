package com.alxnophis.simpleradio.radioplayer.playback.car

import androidx.media3.common.Player
import org.amshove.kluent.shouldBeEqualTo
import org.junit.Test

internal class ClearCarHintOnLoadTest {
    private var cleared = 0
    private val listener = ClearCarHintOnLoad { cleared++ }

    @Test
    fun `GIVEN the hint WHEN a station is loaded THEN it is cleared`() {
        listener.onPlaybackStateChanged(Player.STATE_BUFFERING)
        listener.onPlaybackStateChanged(Player.STATE_READY)

        cleared shouldBeEqualTo 2
    }

    @Test
    fun `GIVEN the hint WHEN the player has nothing loaded THEN it stays`() {
        listener.onPlaybackStateChanged(Player.STATE_IDLE)
        listener.onPlaybackStateChanged(Player.STATE_ENDED)

        cleared shouldBeEqualTo 0
    }
}
