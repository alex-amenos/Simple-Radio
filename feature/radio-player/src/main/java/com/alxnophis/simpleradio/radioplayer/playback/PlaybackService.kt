package com.alxnophis.simpleradio.radioplayer.playback

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Intent
import android.os.Bundle
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaLibraryService
import com.alxnophis.simpleradio.kotlin.constants.ZERO_INT
import com.alxnophis.simpleradio.radioplayer.playback.car.CarStationLogos
import com.alxnophis.simpleradio.radioplayer.playback.car.ClearCarHintOnLoad
import com.alxnophis.simpleradio.radioplayer.playback.car.FAVORITES_ID
import com.alxnophis.simpleradio.radioplayer.playback.car.RadioLibrary
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import org.koin.android.ext.android.inject
import timber.log.Timber

@UnstableApi
class PlaybackService : MediaLibraryService() {
    private val library: RadioLibrary by inject()
    private var mediaSession: MediaLibrarySession? = null
    private var favoritesCount = 1
    private lateinit var player: ExoPlayer
    private lateinit var sleepTimer: RadioSleepTimer

    @SuppressLint("InlineCoroutineScope")
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    override fun onCreate() {
        super.onCreate()
        PlaybackServiceState.isRunning = true
        val audioAttributes =
            AudioAttributes
                .Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                .build()
        player =
            ExoPlayer
                .Builder(this)
                .setAudioAttributes(audioAttributes, true)
                .setLoadControl(RadioLoadControl.create())
                .setHandleAudioBecomingNoisy(true)
                // A radio stream plays with the screen off: hold the CPU and Wi-Fi awake only while it is playing.
                .setWakeMode(C.WAKE_MODE_NETWORK)
                .build()
        sleepTimer = RadioSleepTimer(serviceScope) { player.stop() }
        mediaSession =
            MediaLibrarySession
                .Builder(this, player, RadioLibrarySessionCallback(this, library, serviceScope, sleepTimer, carStationLogos()))
                .setSessionActivity(openPlayerPendingIntent())
                // Without this, Android Auto ignores the error that carries the "no favorites" message.
                .setLibraryErrorReplicationMode(MediaLibrarySession.LIBRARY_ERROR_REPLICATION_MODE_FATAL)
                .build()
        player.addListener(ClearCarHintOnLoad { mediaSession?.clearReplicatedLibraryError() })
        sleepTimer.deadlineMillis
            .onEach { deadline -> publishSleepDeadline(deadline) }
            .launchIn(serviceScope)
        // Keeps the list in the car up to date when favorites or their order change on the phone.
        library
            .observeFavorites()
            .distinctUntilChanged()
            .onEach { stations ->
                favoritesCount = stations.size.coerceAtLeast(1)
                reloadCarList()
            }.catch { throwable -> Timber.e(throwable, "Error observing favorite stations") }
            .launchIn(serviceScope)
    }

    private fun carStationLogos() = CarStationLogos(context = this, scope = serviceScope, onDownloaded = ::reloadCarList)

    private fun reloadCarList() {
        mediaSession?.notifyChildrenChanged(FAVORITES_ID, favoritesCount, null)
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaLibrarySession? = mediaSession

    override fun onDestroy() {
        PlaybackServiceState.isRunning = false
        sleepTimer.cancel()
        serviceScope.cancel()
        mediaSession?.run {
            release()
        }
        mediaSession = null
        player.release()
        super.onDestroy()
    }

    private fun openPlayerPendingIntent(): PendingIntent {
        val intent =
            packageManager
                .getLaunchIntentForPackage(packageName)
                ?.apply {
                    action = RadioPlayerIntent.ACTION_OPEN_PLAYER
                    addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                } ?: Intent()
        return PendingIntent.getActivity(
            this,
            ZERO_INT,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }

    private fun publishSleepDeadline(deadlineMillis: Long?) {
        val extras =
            Bundle().apply {
                deadlineMillis?.let { putLong(RadioSessionCommands.KEY_SLEEP_DEADLINE_MILLIS, it) }
            }
        mediaSession?.sessionExtras = extras
    }
}
