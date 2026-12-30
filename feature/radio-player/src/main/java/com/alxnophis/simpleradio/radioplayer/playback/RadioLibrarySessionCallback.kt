package com.alxnophis.simpleradio.radioplayer.playback

import android.content.Context
import android.os.Build
import android.os.Bundle
import androidx.media3.common.Player
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.LibraryResult
import androidx.media3.session.MediaLibraryService.LibraryParams
import androidx.media3.session.MediaLibraryService.MediaLibrarySession
import androidx.media3.session.MediaSession
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionError
import androidx.media3.session.SessionResult
import arrow.core.Either
import arrow.core.raise.either
import com.alxnophis.simpleradio.kotlin.constants.ZERO_INT
import com.alxnophis.simpleradio.radioplayer.R
import com.alxnophis.simpleradio.radioplayer.playback.car.CarErrorBanner
import com.alxnophis.simpleradio.radioplayer.playback.car.CarStationLogos
import com.alxnophis.simpleradio.radioplayer.playback.car.FAVORITES_ID
import com.alxnophis.simpleradio.radioplayer.playback.car.ROOT_ID
import com.alxnophis.simpleradio.radioplayer.playback.car.RadioBrowseItems
import com.alxnophis.simpleradio.radioplayer.playback.car.RadioLibrary
import com.alxnophis.simpleradio.radioplayer.playback.car.RadioLibraryError
import com.alxnophis.simpleradio.radioplayer.playback.car.RadioQueue
import com.google.common.collect.ImmutableList
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.SettableFuture
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import timber.log.Timber

private const val UNIDENTIFIED_PACKAGE = "android.media.session.MediaController"

/**
 * Decides what each controller may do.
 *
 * This app keeps sending complete items, as before. Any other controller (Android Auto, a voice assistant) only names a station, by id or
 * by a spoken query, and the URL to play is always resolved here. Apps the system does not trust cannot connect at all.
 */
@UnstableApi
internal class RadioLibrarySessionCallback(
    private val context: Context,
    private val library: RadioLibrary,
    private val scope: CoroutineScope,
    private val sleepTimer: RadioSleepTimer,
    logos: CarStationLogos,
) : MediaLibrarySession.Callback {
    private val items = RadioBrowseItems(context, logos)
    private var errorBanner: CarErrorBanner? = null

    override fun onConnect(
        session: MediaSession,
        controller: MediaSession.ControllerInfo,
    ): MediaSession.ConnectionResult {
        val isThisApp = controller.isThisApp()
        val canBrowse =
            isThisApp ||
                controller.isTrusted ||
                session.isAutoCompanionController(controller) ||
                session.isAutomotiveController(controller)
        if (!canBrowse && !controller.isUnidentifiedBeforeAndroid9()) return MediaSession.ConnectionResult.reject()
        val defaults =
            if (canBrowse) {
                MediaSession.ConnectionResult.DEFAULT_SESSION_AND_LIBRARY_COMMANDS
            } else {
                MediaSession.ConnectionResult.DEFAULT_SESSION_COMMANDS
            }
        // There is no search screen in the car, only voice, so the car must not offer one.
        val commands = defaults.buildUpon().remove(SessionCommand.COMMAND_CODE_LIBRARY_SEARCH)
        if (isThisApp) {
            commands
                .add(RadioSessionCommands.SET_SLEEP_TIMER)
                .add(RadioSessionCommands.CANCEL_SLEEP_TIMER)
        }
        return MediaSession.ConnectionResult
            .AcceptedResultBuilder(session, controller)
            .setAvailableSessionCommands(commands.build())
            .build()
    }

    override fun onCustomCommand(
        session: MediaSession,
        controller: MediaSession.ControllerInfo,
        customCommand: SessionCommand,
        args: Bundle,
    ): ListenableFuture<SessionResult> {
        when (customCommand) {
            RadioSessionCommands.SET_SLEEP_TIMER -> {
                val minutes = args.getInt(RadioSessionCommands.KEY_MINUTES, ZERO_INT)
                if (minutes > ZERO_INT) {
                    sleepTimer.start(minutes)
                } else {
                    sleepTimer.cancel()
                }
            }

            RadioSessionCommands.CANCEL_SLEEP_TIMER -> {
                sleepTimer.cancel()
            }
        }
        return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
    }

    override fun onGetLibraryRoot(
        session: MediaLibrarySession,
        browser: MediaSession.ControllerInfo,
        params: LibraryParams?,
    ): ListenableFuture<LibraryResult<MediaItem>> = Futures.immediateFuture(LibraryResult.ofItem(items.root(), params))

    override fun onGetItem(
        session: MediaLibrarySession,
        browser: MediaSession.ControllerInfo,
        mediaId: String,
    ): ListenableFuture<LibraryResult<MediaItem>> =
        future {
            val item =
                when (mediaId) {
                    ROOT_ID -> items.root()
                    FAVORITES_ID -> items.favoritesFolder()
                    else -> library.favoriteStations().firstOrNull { it.id == mediaId }?.let(items::station)
                }
            if (item == null) LibraryResult.ofError(SessionError.ERROR_BAD_VALUE) else LibraryResult.ofItem(item, null)
        }

    override fun onGetChildren(
        session: MediaLibrarySession,
        browser: MediaSession.ControllerInfo,
        parentId: String,
        page: Int,
        pageSize: Int,
        params: LibraryParams?,
    ): ListenableFuture<LibraryResult<ImmutableList<MediaItem>>> =
        future {
            val children =
                when (parentId) {
                    ROOT_ID -> listOf(items.favoritesFolder())
                    FAVORITES_ID -> library.favoriteStations().map(items::station)
                    else -> null
                }
            if (children == null) {
                LibraryResult.ofError(SessionError.ERROR_BAD_VALUE)
            } else if (children.isEmpty() && session.player.hasNothingLoaded()) {
                noFavoritesError()
            } else {
                val from = (page.toLong() * pageSize).coerceAtMost(children.size.toLong()).toInt()
                val to = (from.toLong() + pageSize).coerceAtMost(children.size.toLong()).toInt()
                LibraryResult.ofItemList(children.subList(from, to), params)
            }
        }

    // The hint is a fatal error that takes the playback controls away, so it must not replace a loaded station.
    private fun Player.hasNothingLoaded(): Boolean = playbackState == Player.STATE_IDLE || playbackState == Player.STATE_ENDED

    // Cars draw their own generic text for an empty list and open any row as a folder, so the hint is an error.
    // Media3 passes only the authentication and parental control errors on to Android Auto, hence this code.
    private fun noFavoritesError(): LibraryResult<ImmutableList<MediaItem>> =
        LibraryResult.ofError(SessionError(SessionError.ERROR_SESSION_AUTHENTICATION_EXPIRED, items.noFavoritesMessage()))

    override fun onAddMediaItems(
        mediaSession: MediaSession,
        controller: MediaSession.ControllerInfo,
        mediaItems: List<MediaItem>,
    ): ListenableFuture<List<MediaItem>> {
        if (controller.isThisApp()) return super.onAddMediaItems(mediaSession, controller, mediaItems.map(items::withCarArtwork))
        return playable(mediaSession) {
            either {
                mediaItems.flatMap { item ->
                    val queue = queueFor(item).bind()
                    listOf(items.withCarArtwork(queue.stations[queue.startIndex].toMediaItem()))
                }
            }
        }
    }

    override fun onSetMediaItems(
        mediaSession: MediaSession,
        controller: MediaSession.ControllerInfo,
        mediaItems: List<MediaItem>,
        startIndex: Int,
        startPositionMs: Long,
    ): ListenableFuture<MediaSession.MediaItemsWithStartPosition> {
        if (controller.isThisApp()) {
            return super.onSetMediaItems(mediaSession, controller, mediaItems, startIndex, startPositionMs)
        }
        return playable(mediaSession) {
            either {
                val requested = mediaItems.getOrNull(startIndex) ?: mediaItems.firstOrNull() ?: raise(RadioLibraryError.StationNotFound)
                // The car names one station. The rest of its list becomes the queue, so previous and next work.
                val queue = queueFor(requested).bind()
                MediaSession.MediaItemsWithStartPosition(
                    queue.stations.map { items.withCarArtwork(it.toMediaItem()) },
                    queue.startIndex,
                    C.TIME_UNSET,
                )
            }
        }
    }

    private suspend fun queueFor(item: MediaItem): Either<RadioLibraryError, RadioQueue> {
        val query = item.requestMetadata.searchQuery
        return if (query != null) library.queueForSearch(query) else library.queueForId(item.mediaId)
    }

    private fun MediaSession.ControllerInfo.isThisApp(): Boolean = packageName == context.packageName

    // Before Android 9 the system does not say who sends a media button, so headsets and the notification arrive like this.
    private fun MediaSession.ControllerInfo.isUnidentifiedBeforeAndroid9(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.P && packageName == UNIDENTIFIED_PACKAGE

    private fun <T> future(block: suspend () -> T): ListenableFuture<T> {
        val result = SettableFuture.create<T>()
        answer(result) { result.set(block()) }
        return result
    }

    // The scope has no exception handler, so a failure that escaped the coroutine, such as a database error, would crash the app.
    private fun <T> answer(
        result: SettableFuture<T>,
        block: suspend () -> Unit,
    ) {
        val job =
            scope.launch {
                try {
                    block()
                } catch (cancellation: CancellationException) {
                    throw cancellation
                } catch (exception: Exception) {
                    Timber.e(exception, "Library request failed")
                    result.setException(exception)
                }
            }
        // A cancelled service must not leave the controller waiting forever.
        job.invokeOnCompletion { cause -> if (cause != null) result.setException(cause) }
    }

    /** Like [future], but a station that cannot be resolved is reported to the car with a message. */
    private fun <T> playable(
        session: MediaSession,
        block: suspend () -> Either<RadioLibraryError, T>,
    ): ListenableFuture<T> {
        val result = SettableFuture.create<T>()
        val banner = bannerFor(session)
        banner.dismiss()
        answer(result) {
            block().fold(
                { error ->
                    val message = context.getString(error.messageRes())
                    session.sendError(SessionError(SessionError.ERROR_BAD_VALUE, message))
                    banner.show(message)
                    result.setException(UnsupportedOperationException(error.toString()))
                },
                { value -> result.set(value) },
            )
        }
        return result
    }

    // The car reads the platform session, which Media3 drives through the notification controller.
    private fun bannerFor(session: MediaSession): CarErrorBanner =
        errorBanner ?: CarErrorBanner(scope) { error ->
            session.mediaNotificationControllerInfo?.let { session.setPlaybackException(it, error) }
        }.also { errorBanner = it }

    private fun RadioLibraryError.messageRes(): Int =
        when (this) {
            RadioLibraryError.NoFavorites -> R.string.radioplayer_car_no_favorites
            RadioLibraryError.StationNotFound -> R.string.radioplayer_car_station_not_found
            RadioLibraryError.NoConnection -> R.string.radioplayer_car_no_connection
            RadioLibraryError.SearchFailed -> R.string.radioplayer_car_search_failed
        }
}
