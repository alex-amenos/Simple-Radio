package com.alxnophis.simpleradio.radioplayer.ui.composable

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alxnophis.simpleradio.core.ui.adaptive.rememberShouldUseSideLayout
import com.alxnophis.simpleradio.core.ui.composable.CoreStationIcon
import com.alxnophis.simpleradio.core.ui.theme.AppTheme
import com.alxnophis.simpleradio.radioplayer.R
import com.alxnophis.simpleradio.radioplayer.playback.RadioPlaybackStatus
import com.alxnophis.simpleradio.radioplayer.ui.contract.RadioPlayerEvent
import com.alxnophis.simpleradio.radioplayer.ui.contract.RadioPlayerUiState
import com.alxnophis.simpleradio.radioplayer.ui.viewmodel.RadioPlayerViewModel
import org.koin.androidx.compose.koinViewModel

private val SLEEP_TIMER_OPTIONS_MINUTES = listOf(15, 30, 60)
private const val ICON_RATIO = 0.6f
private const val TITLE_MAX_LINES = 2
private const val LANDSCAPE_ICON_HEIGHT_RATIO = 0.4f
private val MIN_LANDSCAPE_ICON_SIZE = 96.dp
private val MAX_LANDSCAPE_ICON_SIZE = 160.dp
private val PRIMARY_ICON_SIZE = 64.dp
private val RIPPLE_CORNER_RADIUS = 16.dp
private val BANNER_MAX_WIDTH = 420.dp

@Composable
fun RadioPlayerFeature(onBack: () -> Unit) {
    val viewModel = koinViewModel<RadioPlayerViewModel>()
    RadioPlayerScreen(
        uiState = viewModel.uiState.collectAsStateWithLifecycle().value,
        onBack = onBack,
        handleEvent = viewModel::handleEvent,
    )
}

@Composable
internal fun RadioPlayerScreen(
    uiState: RadioPlayerUiState,
    onBack: () -> Unit,
    handleEvent: (RadioPlayerEvent) -> Unit,
) {
    var showTimerSheet by rememberSaveable { mutableStateOf(false) }

    BoxWithConstraints(
        modifier =
            Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surface)
                .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        val useSideLayout = rememberShouldUseSideLayout()
        val landscapeIconSize = (maxHeight * LANDSCAPE_ICON_HEIGHT_RATIO).coerceIn(MIN_LANDSCAPE_ICON_SIZE, MAX_LANDSCAPE_ICON_SIZE)
        val onTimer = { showTimerSheet = true }
        if (useSideLayout) {
            RadioPlayerLandscapeLayout(
                uiState = uiState,
                iconSize = landscapeIconSize,
                handleEvent = handleEvent,
                onTimer = onTimer,
            )
        } else {
            RadioPlayerPortraitLayout(
                uiState = uiState,
                handleEvent = handleEvent,
                onTimer = onTimer,
            )
        }

        BackButton(
            onClick = onBack,
            modifier =
                Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 16.dp, top = 8.dp),
        )

        uiState.isFavorite?.let { isFavorite ->
            FavoriteButton(
                stationName = uiState.stationName.orEmpty(),
                isFavorite = isFavorite,
                onClick = { handleEvent(RadioPlayerEvent.ToggleFavorite) },
                modifier =
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(end = 16.dp, top = 8.dp),
            )
        }

        if (uiState.status == RadioPlaybackStatus.Error) {
            ErrorBanner(
                onRetry = { handleEvent(RadioPlayerEvent.Retry) },
                modifier =
                    if (useSideLayout) {
                        Modifier
                            .align(Alignment.TopCenter)
                            // Clear of the back button and the star in a narrow side layout, such as split screen.
                            .padding(start = 80.dp, end = 80.dp, top = 16.dp)
                            .widthIn(max = BANNER_MAX_WIDTH)
                    } else {
                        Modifier
                            .align(Alignment.TopCenter)
                            .padding(start = 80.dp, end = 80.dp, top = 16.dp)
                    },
            )
        }
    }

    if (showTimerSheet) {
        SleepTimerSheet(
            onDismiss = { showTimerSheet = false },
            onSelect = { minutes ->
                handleEvent(RadioPlayerEvent.SetSleepTimer(minutes))
                showTimerSheet = false
            },
        )
    }
}

@Composable
private fun RadioPlayerPortraitLayout(
    uiState: RadioPlayerUiState,
    handleEvent: (RadioPlayerEvent) -> Unit,
    onTimer: () -> Unit,
) {
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(48.dp, Alignment.CenterVertically),
    ) {
        PlayerInfo(
            uiState = uiState,
            iconSize = 200.dp,
        )
        PlayerControls(
            uiState = uiState,
            handleEvent = handleEvent,
            onTimer = onTimer,
        )
    }
}

@Composable
private fun RadioPlayerLandscapeLayout(
    uiState: RadioPlayerUiState,
    iconSize: Dp,
    handleEvent: (RadioPlayerEvent) -> Unit,
    onTimer: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(32.dp),
    ) {
        PlayerInfo(
            uiState = uiState,
            iconSize = iconSize,
            modifier = Modifier.weight(1f),
        )
        PlayerControls(
            uiState = uiState,
            handleEvent = handleEvent,
            onTimer = onTimer,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun PlayerInfo(
    uiState: RadioPlayerUiState,
    iconSize: Dp,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
    ) {
        CoreStationIcon(faviconUrl = uiState.artworkUri, size = iconSize)
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = uiState.stationName.orEmpty(),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                minLines = TITLE_MAX_LINES,
                maxLines = TITLE_MAX_LINES,
                color = Color.Transparent,
                modifier = Modifier.clearAndSetSemantics {},
            )
            Text(
                text = uiState.stationName.orEmpty(),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                maxLines = TITLE_MAX_LINES,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        if (uiState.status != RadioPlaybackStatus.Idle && uiState.status != RadioPlaybackStatus.Error) {
            PlaybackStatusChip(status = uiState.status)
        }
    }
}

@Composable
private fun PlayerControls(
    uiState: RadioPlayerUiState,
    handleEvent: (RadioPlayerEvent) -> Unit,
    onTimer: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        ControlsRow(
            uiState = uiState,
            onAction = handleEvent,
        )
        Spacer(modifier = Modifier.height(12.dp))
        SecondaryRow(
            uiState = uiState,
            onStop = { handleEvent(RadioPlayerEvent.Stop) },
            onTimer = onTimer,
        )
        uiState.sleepTimerRemainingMillis?.let { remaining ->
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = stringResource(R.string.radioplayer_sleep_remaining, formatRemaining(remaining)),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun BackButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    IconButton(
        onClick = onClick,
        modifier = modifier.size(48.dp),
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
            contentDescription = stringResource(R.string.radioplayer_back),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun FavoriteButton(
    stationName: String,
    isFavorite: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    IconButton(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
            onClick()
        },
        modifier = modifier.size(48.dp),
    ) {
        Icon(
            imageVector = if (isFavorite) Icons.Filled.Star else Icons.Filled.StarBorder,
            contentDescription =
                stringResource(
                    if (isFavorite) R.string.radioplayer_cd_remove_favorite else R.string.radioplayer_cd_add_favorite,
                    stationName,
                ),
            tint = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun PlaybackStatusChip(status: RadioPlaybackStatus) {
    val label =
        when (status) {
            RadioPlaybackStatus.Playing -> stringResource(R.string.radioplayer_status_live)
            RadioPlaybackStatus.Paused -> stringResource(R.string.radioplayer_status_paused)
            else -> stringResource(R.string.radioplayer_status_connecting)
        }
    Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            StatusDot(pulsing = status == RadioPlaybackStatus.Playing)
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

/**
 * The infinite transition only exists while [pulsing], and its value is read in a graphics layer, so the dot animates without
 * recomposing the chip on every frame.
 */
@Composable
private fun StatusDot(pulsing: Boolean) {
    val dotModifier = Modifier.size(8.dp)
    if (pulsing) {
        val pulseAlpha =
            rememberInfiniteTransition(label = "livePulse").animateFloat(
                initialValue = 1f,
                targetValue = 0.25f,
                animationSpec = infiniteRepeatable(tween(durationMillis = 700), RepeatMode.Reverse),
                label = "livePulseAlpha",
            )
        Box(
            modifier =
                dotModifier
                    .graphicsLayer { alpha = pulseAlpha.value }
                    .background(MaterialTheme.colorScheme.primary, CircleShape),
        )
    } else {
        Box(modifier = dotModifier.background(MaterialTheme.colorScheme.primary, CircleShape))
    }
}

@Composable
private fun ErrorBanner(
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.semantics { liveRegion = LiveRegionMode.Polite },
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.errorContainer,
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.CloudOff,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onErrorContainer,
            )
            Text(
                text = stringResource(R.string.radioplayer_offline_message),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onErrorContainer,
            )
            TextButton(onClick = onRetry) {
                Text(text = stringResource(R.string.radioplayer_retry))
            }
        }
    }
}

@Composable
private fun ControlsRow(
    uiState: RadioPlayerUiState,
    onAction: (RadioPlayerEvent) -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val onHapticAction: (RadioPlayerEvent) -> Unit = { event ->
        haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
        onAction(event)
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        RoundControl(
            icon = Icons.Rounded.SkipPrevious,
            description = stringResource(R.string.radioplayer_previous),
            size = 68.dp,
            enabled = uiState.canPrevious,
            onClick = { onHapticAction(RadioPlayerEvent.Previous) },
        )
        PlayPauseButton(uiState = uiState, onAction = onHapticAction)
        RoundControl(
            icon = Icons.Rounded.SkipNext,
            description = stringResource(R.string.radioplayer_next),
            size = 68.dp,
            enabled = uiState.canNext,
            onClick = { onHapticAction(RadioPlayerEvent.Next) },
        )
    }
}

@Composable
private fun PlayPauseButton(
    uiState: RadioPlayerUiState,
    onAction: (RadioPlayerEvent) -> Unit,
) {
    val isPlaying = uiState.status == RadioPlaybackStatus.Playing
    val isError = uiState.status == RadioPlaybackStatus.Error
    val onClick: () -> Unit =
        when {
            isError -> {
                { onAction(RadioPlayerEvent.Retry) }
            }

            isPlaying -> {
                { onAction(RadioPlayerEvent.Pause) }
            }

            else -> {
                { onAction(RadioPlayerEvent.Play) }
            }
        }
    Box(
        modifier =
            Modifier
                .size(108.dp)
                .clip(RoundedCornerShape(RIPPLE_CORNER_RADIUS))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(bounded = true),
                    role = Role.Button,
                    onClick = onClick,
                ),
        contentAlignment = Alignment.Center,
    ) {
        when {
            uiState.status == RadioPlaybackStatus.Buffering -> {
                val connecting = stringResource(R.string.radioplayer_status_connecting)
                CircularProgressIndicator(
                    modifier =
                        Modifier
                            .size(44.dp)
                            .semantics { contentDescription = connecting },
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            isError -> {
                Icon(
                    Icons.Rounded.PlayArrow,
                    stringResource(R.string.radioplayer_retry),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(PRIMARY_ICON_SIZE),
                )
            }

            isPlaying -> {
                Icon(
                    Icons.Rounded.Pause,
                    stringResource(R.string.radioplayer_pause),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(PRIMARY_ICON_SIZE),
                )
            }

            else -> {
                Icon(
                    Icons.Rounded.PlayArrow,
                    stringResource(R.string.radioplayer_play),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(PRIMARY_ICON_SIZE),
                )
            }
        }
    }
}

@Composable
private fun SecondaryRow(
    uiState: RadioPlayerUiState,
    onStop: () -> Unit,
    onTimer: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        RoundControl(
            icon = Icons.Rounded.Stop,
            description = stringResource(R.string.radioplayer_stop),
            size = 60.dp,
            enabled = uiState.status != RadioPlaybackStatus.Idle,
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                onStop()
            },
        )
        RoundControl(
            icon = Icons.Rounded.Timer,
            description = stringResource(R.string.radioplayer_sleep_timer),
            size = 60.dp,
            enabled = true,
            onClick = onTimer,
        )
    }
}

@Composable
private fun RoundControl(
    icon: ImageVector,
    description: String,
    size: Dp,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier =
            Modifier
                .size(size)
                .clip(RoundedCornerShape(RIPPLE_CORNER_RADIUS))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(bounded = true),
                    enabled = enabled,
                    role = Role.Button,
                    onClick = onClick,
                ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (enabled) 1f else 0.38f),
            modifier = Modifier.size(size * ICON_RATIO),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SleepTimerSheet(
    onDismiss: () -> Unit,
    onSelect: (Int?) -> Unit,
) {
    // In short windows (phone in landscape) the content does not fit, so the sheet opens fully expanded and its content scrolls.
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.radioplayer_sleep_title),
                style = MaterialTheme.typography.titleLarge,
            )
            Spacer(modifier = Modifier.height(8.dp))
            SLEEP_TIMER_OPTIONS_MINUTES.forEach { minutes ->
                OutlinedButton(
                    onClick = { onSelect(minutes) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(text = stringResource(R.string.radioplayer_sleep_minutes, minutes))
                }
            }
            Button(
                onClick = { onSelect(null) },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(text = stringResource(R.string.radioplayer_sleep_off))
            }
        }
    }
}

@Composable
private fun formatRemaining(millis: Long): String {
    val minutes = millis / 60_000
    return if (minutes == 0L) {
        stringResource(R.string.radioplayer_sleep_remaining_under_minute)
    } else {
        stringResource(R.string.radioplayer_sleep_remaining_minutes, minutes)
    }
}

@PreviewLightDark
@Preview(name = "Landscape", widthDp = 891, heightDp = 411, showBackground = true)
@Composable
private fun RadioPlayerScreenPreview() {
    AppTheme {
        RadioPlayerScreen(
            uiState =
                RadioPlayerUiState(
                    stationName = "Catalunya Ràdio",
                    artworkUri = null,
                    status = RadioPlaybackStatus.Playing,
                    canPrevious = true,
                    canNext = true,
                    sleepTimerRemainingMillis = 754_000L,
                    isFavorite = false,
                ),
            onBack = {},
            handleEvent = {},
        )
    }
}

@PreviewLightDark
@Preview(name = "Landscape", widthDp = 891, heightDp = 411, showBackground = true)
@Composable
private fun RadioPlayerScreenErrorPreview() {
    AppTheme {
        RadioPlayerScreen(
            uiState =
                RadioPlayerUiState(
                    stationName = "Cadena SER",
                    artworkUri = null,
                    status = RadioPlaybackStatus.Error,
                    canPrevious = false,
                    canNext = false,
                    sleepTimerRemainingMillis = null,
                    isFavorite = true,
                ),
            onBack = {},
            handleEvent = {},
        )
    }
}

@Preview(name = "Landscape small", widthDp = 640, heightDp = 320, showBackground = true)
@Composable
private fun RadioPlayerScreenSmallLandscapePreview() {
    AppTheme {
        RadioPlayerScreen(
            uiState =
                RadioPlayerUiState(
                    stationName = "The Very Long Name of an International Radio Station for Two Lines",
                    artworkUri = null,
                    status = RadioPlaybackStatus.Playing,
                    canPrevious = true,
                    canNext = true,
                    sleepTimerRemainingMillis = 754_000L,
                    isFavorite = false,
                ),
            onBack = {},
            handleEvent = {},
        )
    }
}

@Preview(name = "Landscape large font", widthDp = 891, heightDp = 411, fontScale = 1.5f, showBackground = true)
@Composable
private fun RadioPlayerScreenLargeFontLandscapePreview() {
    AppTheme {
        RadioPlayerScreen(
            uiState =
                RadioPlayerUiState(
                    stationName = "Catalunya Ràdio",
                    artworkUri = null,
                    status = RadioPlaybackStatus.Playing,
                    canPrevious = true,
                    canNext = true,
                    sleepTimerRemainingMillis = 754_000L,
                    isFavorite = false,
                ),
            onBack = {},
            handleEvent = {},
        )
    }
}
