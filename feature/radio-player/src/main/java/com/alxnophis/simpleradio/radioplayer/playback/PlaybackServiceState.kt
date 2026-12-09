package com.alxnophis.simpleradio.radioplayer.playback

/**
 * Whether [PlaybackService] is alive in this process.
 *
 * It lets the mini player decide at launch whether there is a session to reconnect to, without binding the service (and building an
 * ExoPlayer on the main thread) for users who never press play.
 */
internal object PlaybackServiceState {
    @Volatile
    var isRunning: Boolean = false
}
