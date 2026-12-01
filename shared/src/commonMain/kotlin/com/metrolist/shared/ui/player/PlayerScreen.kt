/*
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

@file:OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class)

package com.metrolist.shared.ui.player

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.shared.cast.CastState
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.action_like
import com.metrolist.shared.generated.resources.add_to_playlist
import com.metrolist.shared.generated.resources.album_art
import com.metrolist.shared.generated.resources.artists
import com.metrolist.shared.generated.resources.collapse
import com.metrolist.shared.generated.resources.details
import com.metrolist.shared.generated.resources.edit_lyrics
import com.metrolist.shared.generated.resources.lyrics
import com.metrolist.shared.generated.resources.menu_seek_backward
import com.metrolist.shared.generated.resources.menu_seek_forward
import com.metrolist.shared.generated.resources.more_options
import com.metrolist.shared.generated.resources.next
import com.metrolist.shared.generated.resources.now_playing_upper
import com.metrolist.shared.generated.resources.pause
import com.metrolist.shared.generated.resources.play
import com.metrolist.shared.generated.resources.playback_reconnecting
import com.metrolist.shared.generated.resources.player_block_track
import com.metrolist.shared.generated.resources.player_blocklist_label
import com.metrolist.shared.generated.resources.player_info_label
import com.metrolist.shared.generated.resources.player_track_position
import com.metrolist.shared.generated.resources.player_unblock_track
import com.metrolist.shared.generated.resources.previous
import com.metrolist.shared.generated.resources.queue
import com.metrolist.shared.generated.resources.repeat
import com.metrolist.shared.generated.resources.seek_feedback_description
import com.metrolist.shared.generated.resources.seek_feedback_seconds
import com.metrolist.shared.generated.resources.share
import com.metrolist.shared.generated.resources.shuffle
import com.metrolist.shared.generated.resources.unknown
import com.metrolist.shared.generated.resources.unlike
import com.metrolist.shared.generated.resources.up_next
import com.metrolist.shared.playback.LocalPlayerSession
import com.metrolist.shared.playback.SleepTimerState
import com.metrolist.shared.settings.BlockedContent
import com.metrolist.shared.settings.PlayerBackgroundStyle
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.state.SongLikeState
import com.metrolist.shared.ui.LocalIsInPipMode
import com.metrolist.shared.ui.LocalIsTv
import com.metrolist.shared.ui.components.BottomSheetState
import com.metrolist.shared.ui.components.CrossfadeArtwork
import com.metrolist.shared.ui.components.LoadingScreen
import com.metrolist.shared.ui.components.PopupVisibility
import com.metrolist.shared.ui.components.SleepTimerDialog
import com.metrolist.shared.ui.components.adjacentArtworkUrls
import com.metrolist.shared.ui.components.focusOutline
import com.metrolist.shared.ui.components.lyrics.LyricsOffsetEditor
import com.metrolist.shared.ui.haptics.HapticEvent
import com.metrolist.shared.ui.haptics.rememberMetrolistHaptics
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.navigation.NavigationBackHandler
import com.metrolist.shared.ui.utils.supportsNativeBlur
import com.metrolist.shared.viewmodels.PlayerViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource

/**
 * Mathematical smoothstep S-curve scrim gradient that eliminates color banding.
 */
fun smoothScrimBrush(
    from: Color,
    to: Color,
    startFraction: Float = 0f,
    endFraction: Float = 1f,
    startY: Float = 0f,
    endY: Float = Float.POSITIVE_INFINITY,
    steps: Int = 24,
): Brush =
    Brush.verticalGradient(
        colorStops =
            Array(steps + 1) { i ->
                val t = i / steps.toFloat()
                val position = startFraction + (endFraction - startFraction) * t
                position to lerp(from, to, t * t * (3f - 2f * t))
            },
        startY = startY,
        endY = endY,
    )

@Composable
internal fun Modifier.artworkSwipe(
    enabled: Boolean,
    sensitivity: Float,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
): Modifier {
    if (!enabled) return this
    val currentOnPrevious by rememberUpdatedState(onPrevious)
    val currentOnNext by rememberUpdatedState(onNext)
    var totalDrag by remember { mutableFloatStateOf(0f) }
    var dragging by remember { mutableStateOf(false) }
    val offset =
        animateFloatAsState(
            targetValue = totalDrag,
            animationSpec =
                if (dragging) {
                    snap()
                } else {
                    spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMedium,
                    )
                },
            label = "artworkSwipe",
        )
    return graphicsLayer { translationX = offset.value }
        .pointerInput(sensitivity) {
            detectHorizontalDragGestures(
                onDragStart = { dragging = true },
                onHorizontalDrag = { change, dragAmount ->
                    change.consume()
                    totalDrag += dragAmount
                },
                onDragEnd = {
                    val threshold = artworkSwipeThresholdPx(size.width.toFloat(), sensitivity)
                    when {
                        totalDrag >= threshold -> currentOnPrevious()
                        totalDrag <= -threshold -> currentOnNext()
                    }
                    dragging = false
                    totalDrag = 0f
                },
                onDragCancel = {
                    dragging = false
                    totalDrag = 0f
                },
            )
        }
}

@Composable
internal fun Modifier.artworkSeekGestures(
    seekEnabled: Boolean,
    stepMs: Long,
    onTap: (() -> Unit)?,
    tapLabel: String?,
    progressive: Boolean = false,
    onSeek: (Long) -> Unit,
): Modifier {
    if (!seekEnabled && onTap != null) {
        return focusOutline(RoundedCornerShape(16.dp)).clickable(
            interactionSource = null,
            indication = null,
            onClickLabel = tapLabel,
            onClick = onTap,
        )
    }
    if (!seekEnabled) return this
    val currentOnTap by rememberUpdatedState(onTap)
    val currentOnSeek by rememberUpdatedState(onSeek)
    val currentProgressive by rememberUpdatedState(progressive)
    var skipMultiplier by remember { mutableStateOf(1) }
    var lastTapMark by remember { mutableStateOf<TimeMark?>(null) }
    return this
        .focusOutline(RoundedCornerShape(16.dp))
        .semantics {
            if (onTap != null) {
                role = Role.Button
                onClick(label = tapLabel) {
                    onTap()
                    true
                }
            }
        }.onKeyEvent { event ->
            if (onTap != null && (event.key == Key.Enter || event.key == Key.DirectionCenter || event.key == Key.Spacebar)) {
                if (event.type == KeyEventType.KeyUp) onTap()
                true
            } else {
                false
            }
        }.focusable(enabled = onTap != null)
        .pointerInput(stepMs) {
            detectTapGestures(
                onTap = { currentOnTap?.invoke() },
                onDoubleTap = { offset ->
                    val elapsedMs = lastTapMark?.elapsedNow()?.inWholeMilliseconds ?: Long.MAX_VALUE
                    skipMultiplier =
                        if (currentProgressive) nextSeekMultiplier(skipMultiplier, elapsedMs) else 1
                    lastTapMark = TimeSource.Monotonic.markNow()
                    val amount = stepMs * skipMultiplier
                    currentOnSeek(if (offset.x < size.width / 2f) -amount else amount)
                },
            )
        }
}

internal fun nextSeekMultiplier(
    previousMultiplier: Int,
    elapsedMs: Long,
    thresholdMs: Long = 1_000L,
): Int = if (elapsedMs in 0 until thresholdMs) previousMultiplier + 1 else 1

internal data class SeekFeedback(
    val deltaMs: Long,
    val nonce: Int,
)

@Composable
internal fun SeekFeedbackOverlay(
    feedback: SeekFeedback?,
    visible: Boolean,
    modifier: Modifier = Modifier,
) {
    val spatialSpec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    val effectsSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    val deltaMs = feedback?.deltaMs ?: 0L
    val forward = deltaMs >= 0L
    val label = stringResource(Res.string.seek_feedback_seconds, (abs(deltaMs) / 1000L).toInt())
    val directionLabel = stringResource(if (forward) Res.string.menu_seek_forward else Res.string.menu_seek_backward)
    val seekDescription = stringResource(Res.string.seek_feedback_description, directionLabel, label)
    val density = LocalDensity.current
    val nudgeDistance = with(density) { 12.dp.toPx() }
    val supportsBlur = supportsNativeBlur()
    val labelShadow =
        remember(density) {
            Shadow(
                color = Color.Black.copy(alpha = 0.55f),
                offset = Offset(0f, with(density) { 1.dp.toPx() }),
                blurRadius = with(density) { 6.dp.toPx() },
            )
        }

    val arrowNudge = remember { Animatable(0f) }
    LaunchedEffect(feedback?.nonce) {
        if (feedback == null) return@LaunchedEffect
        arrowNudge.snapTo(if (forward) nudgeDistance else -nudgeDistance)
        arrowNudge.animateTo(0f, animationSpec = spatialSpec)
    }

    AnimatedVisibility(
        visible = visible,
        enter = scaleIn(initialScale = 0.7f, animationSpec = spatialSpec) + fadeIn(animationSpec = effectsSpec),
        exit = scaleOut(targetScale = 0.9f, animationSpec = spatialSpec) + fadeOut(animationSpec = effectsSpec),
        modifier = modifier,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier =
                Modifier
                    .size(96.dp)
                    .semantics(mergeDescendants = true) {
                        contentDescription = seekDescription
                        liveRegion = LiveRegionMode.Polite
                    },
        ) {
            Box(modifier = Modifier.size(32.dp)) {
                if (supportsBlur) {
                    Icon(
                        imageVector = MetrolistIcons.Outlined.FastForward,
                        contentDescription = null,
                        tint = Color.Black.copy(alpha = 0.45f),
                        modifier =
                            Modifier
                                .fillMaxSize()
                                .offset(y = 1.dp)
                                .blur(6.dp, BlurredEdgeTreatment.Unbounded)
                                .graphicsLayer {
                                    if (!forward) scaleX = -1f
                                    translationX = arrowNudge.value
                                },
                    )
                }
                Icon(
                    imageVector = MetrolistIcons.Outlined.FastForward,
                    contentDescription = null,
                    tint = Color.White,
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                if (!forward) scaleX = -1f
                                translationX = arrowNudge.value
                            },
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = label,
                color = Color.White,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, shadow = labelShadow),
            )
        }
    }
}

@Composable
fun PlayerScreen(
    viewModel: PlayerViewModel,
    bottomSheetState: BottomSheetState,
    onClose: () -> Unit = {},
    onNavigateToAlbum: (String) -> Unit = {},
    onNavigateToArtist: (String) -> Unit = {},
    onNavigateToListenTogether: () -> Unit = {},
    onNavigateToIntegrations: () -> Unit = {},
    modifier: Modifier = Modifier,
    requestPlayPauseFocus: Boolean = false,
    onPlayPauseFocusRequested: () -> Unit = {},
    onLyricsVisibleChange: (Boolean) -> Unit = {},
    isScreenVisible: Boolean = true,
) {
    val isPlayerContentVisible by remember(bottomSheetState) {
        derivedStateOf { bottomSheetState.value > bottomSheetState.collapsedBound && !bottomSheetState.isCollapsed }
    }
    val playerContentState =
        resolvePlayerContentState(
            isContentVisible = isPlayerContentVisible,
            isSettledExpanded = bottomSheetState.isSettledExpanded,
            isScreenVisible = isScreenVisible,
            isInPipMode = LocalIsInPipMode.current,
        )
    val uiState by viewModel.uiState.collectWhilePlayerActive(isPlayerContentVisible && isScreenVisible)
    val windowSize = LocalWindowInfo.current.containerSize
    val isTv = LocalIsTv.current

    val currentSongs = remember(viewModel) { viewModel.uiState.map { it.currentSong }.distinctUntilChanged() }
    val artworkPrefetchUrls by remember(viewModel) {
        viewModel.uiState.map { it.adjacentArtworkUrls() }.distinctUntilChanged()
    }.collectAsState(viewModel.uiState.value.adjacentArtworkUrls())
    val playerThumbnailStyle = Settings.shared.playerThumbnailStyle
    val artworkRequestSize = playerArtworkRequestSize(windowSize, playerThumbnailStyle, false)
    val trackPresentation = rememberPlayerTrackPresentation(currentSongs, artworkRequestSize, artworkPrefetchUrls, isScreenVisible)
    val currentSong = trackPresentation.song
    val repeatMode = uiState.repeatMode
    val isShuffleOn = uiState.isShuffleOn
    val duration = if (currentSong?.id == uiState.currentSong?.id) uiState.duration else currentSong?.duration ?: 0L
    val isLiked = currentSong?.isLiked == true

    val displaysPlayingSong = currentSong?.id == uiState.currentSong?.id
    val toggleDisplayedLike = { if (displaysPlayingSong) viewModel.toggleLike() }

    SideEffect { onLyricsVisibleChange(uiState.isLyricsVisible) }

    val platform = LocalPlayerPlatform.current
    val playerConnection = LocalPlayerSession.current
    val isReconnecting by playerConnection?.isReconnecting?.collectWhilePlayerActive(isPlayerContentVisible && isScreenVisible)
        ?: remember { mutableStateOf(false) }
    val isPlaybackLoading by playerConnection?.isPlaybackLoading?.collectWhilePlayerActive(isPlayerContentVisible && isScreenVisible)
        ?: remember { mutableStateOf(false) }
    val wantsPlayback by viewModel.wantsPlaybackState.collectWhilePlayerActive(isPlayerContentVisible && isScreenVisible)
    val sleepTimerState by playerConnection?.sleepTimerState?.collectWhilePlayerActive(isPlayerContentVisible && isScreenVisible)
        ?: remember { mutableStateOf(SleepTimerState()) }
    val playbackResource by playerConnection?.currentPlaybackResource?.collectWhilePlayerActive(isPlayerContentVisible && isScreenVisible)
        ?: remember { mutableStateOf(null) }
    val isListenTogetherGuest = platform.isListenTogetherGuest()
    val castState by playerConnection?.castState?.collectWhilePlayerActive(isPlayerContentVisible && isScreenVisible)
        ?: remember { mutableStateOf(CastState()) }
    val isPlaying =
        uiState.isPlaying ||
            (wantsPlayback && !castState.isConnected && (isPlaybackLoading || playbackResource == null))

    var showDeviceConnectSheet by remember { mutableStateOf(false) }
    var showPlayerMenu by remember { mutableStateOf(false) }
    var showSongDetails by remember { mutableStateOf(false) }
    var showSleepTimerDialog by remember { mutableStateOf(false) }
    var showLyricsMenu by remember { mutableStateOf(false) }
    var showLyricsOffsetEditor by rememberSaveable(currentSong?.id) { mutableStateOf(false) }

    val shareLyricsAction = platform.lyricsShareAction(viewModel)

    val hapticManager = rememberMetrolistHaptics()
    var seekFeedback by remember { mutableStateOf<SeekFeedback?>(null) }
    var seekFeedbackVisible by remember { mutableStateOf(false) }
    val artworkSeekStepMs = Settings.shared.seekDurationSeconds * 1000L
    val onArtworkSeek: (Long) -> Unit = { deltaMs ->
        viewModel.seekBy(deltaMs)
        hapticManager.perform(HapticEvent.PRESS)
        seekFeedback = SeekFeedback(deltaMs = deltaMs, nonce = (seekFeedback?.nonce ?: 0) + 1)
    }
    LaunchedEffect(seekFeedback) {
        if (seekFeedback != null) {
            seekFeedbackVisible = true
            delay(650)
            seekFeedbackVisible = false
        }
    }

    val isPlayerBackHandlerEnabled by remember(bottomSheetState) {
        derivedStateOf { bottomSheetState.progress > 0.2f && !bottomSheetState.isDismissed }
    }

    val artworkSwipeEnabled =
        shouldEnableArtworkSwipe(
            enabled = Settings.shared.swipeThumbnail,
            isTv = isTv,
            touchExplorationEnabled = platform.isTouchExplorationEnabled(),
        )

    val playPauseFocusRequester = remember { FocusRequester() }
    LaunchedEffect(currentSong?.id) {
        currentSong?.let { song ->
            viewModel.loadLyrics(song)
        }
    }
    LaunchedEffect(bottomSheetState.isExpanded, requestPlayPauseFocus, currentSong?.id) {
        if (bottomSheetState.isExpanded && requestPlayPauseFocus) {
            runCatching { playPauseFocusRequester.requestFocus() }
            onPlayPauseFocusRequested()
        }
    }

    platform.PlayerWindowEffects(
        hideSystemBars = false,
        lockLandscape = false,
        lightStatusBars = false,
    )

    val dominantColor =
        remember(uiState.dominantColor, uiState.gradientColors) {
            uiState.dominantColor.takeIf { it != Color.Unspecified && it.alpha > 0.05f }
                ?: uiState.gradientColors.firstOrNull()
                ?: Color(0xFF8B5CF6)
        }
    val oledBlack = Color(0xFF05030E)

    val queueSession = rememberQueueSession(viewModel)
    val queueFocusRequester = remember { FocusRequester() }
    val queueFocusModifier = if (isTv) Modifier.focusRequester(queueFocusRequester).focusGroup() else Modifier

    val addToPlaylist = platform.rememberPlaylistAdder()
    val queueName = uiState.queueTitle?.takeIf { it.isNotBlank() } ?: stringResource(Res.string.up_next)
    Box(modifier = modifier.fillMaxSize()) {
        NavigationBackHandler(enabled = isPlayerBackHandlerEnabled) {
            when {
                showLyricsOffsetEditor -> showLyricsOffsetEditor = false
                uiState.isLyricsVisible -> viewModel.setLyricsVisible(false)
                else -> onClose()
            }
        }

        val artworkTone = lerp(Color.Black, dominantColor, 0.65f)
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    listOf(
                        artworkTone,
                        lerp(artworkTone, Color.Black, 0.55f),
                    ),
                ),
            ),
        ) {
            if (Settings.shared.playerBackgroundStyle == PlayerBackgroundStyle.BLURRED_ARTWORK) {
                currentSong?.displayThumbnail?.let {
                    PlayerBlurredArtworkBackground(thumbnailUrl = it, alpha = 1f, isLyricsVisible = false)
                }
            }
            PlayerQueueTransition(
                queueName = queueName,
                onSaveQueue = { addToPlaylist(viewModel.getQueueSongs(uiState.queueEntryKeys.toSet())) },
                backEnabled = isPlayerBackHandlerEnabled && !uiState.isLyricsVisible,
                header = {
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(
                            onClick = {
                                hapticManager.perform(HapticEvent.PRESS)
                                onClose()
                            },
                            modifier = Modifier.size(44.dp),
                        ) {
                            Icon(
                                imageVector = MetrolistIcons.Outlined.KeyboardArrowDown,
                                contentDescription = stringResource(Res.string.collapse),
                                tint = Color.White,
                                modifier = Modifier.size(28.dp),
                            )
                        }

                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                stringResource(Res.string.now_playing_upper),
                                color = Color.White,
                                style = MaterialTheme.typography.labelMedium,
                            )
                            if (uiState.currentQueueIndex in uiState.queueItems.indices) {
                                Text(
                                    stringResource(
                                        Res.string.player_track_position,
                                        uiState.currentQueueIndex + 1,
                                        uiState.queueItems.size,
                                    ),
                                    color = Color.White,
                                    style = MaterialTheme.typography.titleSmall,
                                )
                            }
                        }

                        IconButton(
                            onClick = {
                                hapticManager.perform(HapticEvent.PRESS)
                                showPlayerMenu = true
                            },
                            modifier = Modifier.size(44.dp),
                        ) {
                            Icon(
                                imageVector = MetrolistIcons.Outlined.MoreVert,
                                contentDescription = stringResource(Res.string.more_options),
                                tint = Color.White,
                                modifier = Modifier.size(26.dp),
                            )
                        }
                    }
                },
                artwork = { artworkModifier ->
                    Box(
                        modifier =
                            artworkModifier
                                .shadow(
                                    elevation = 20.dp,
                                    shape = RoundedCornerShape(16.dp),
                                    spotColor = dominantColor.copy(alpha = 0.55f),
                                    ambientColor = Color.Black.copy(alpha = 0.55f),
                                ).clip(RoundedCornerShape(16.dp))
                                .artworkSwipe(
                                    enabled = artworkSwipeEnabled,
                                    sensitivity = Settings.shared.swipeSensitivity,
                                    onPrevious = viewModel::previous,
                                    onNext = viewModel::next,
                                ).artworkSeekGestures(
                                    seekEnabled = !isListenTogetherGuest,
                                    stepMs = artworkSeekStepMs,
                                    onTap = null,
                                    tapLabel = null,
                                    progressive = Settings.shared.seekExtraSeconds,
                                    onSeek = onArtworkSeek,
                                ),
                    ) {
                        CrossfadeArtwork(
                            currentUrl = currentSong?.displayThumbnail,
                            nextUrl = null,
                            progress = { 1f },
                            contentDescription = stringResource(Res.string.album_art),
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize(),
                            animate = LocalPlayerContentActive.current,
                        )
                        SeekFeedbackOverlay(
                            feedback = seekFeedback,
                            visible = seekFeedbackVisible,
                            modifier = Modifier.align(Alignment.Center),
                        )
                    }
                },
                metadata = {
                    Column(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp),
                        horizontalAlignment = Alignment.Start,
                    ) {
                        Text(
                            text = currentSong?.title ?: stringResource(Res.string.unknown),
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold, fontSize = 24.sp),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .clickable(enabled = currentSong?.albumId != null) {
                                        currentSong?.albumId?.let(onNavigateToAlbum)
                                    },
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = currentSong?.artists?.joinToString { it.name } ?: "",
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp),
                            color = Color(0xFF9E9E9E),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .clickable(enabled = currentSong?.artists?.firstOrNull()?.id != null) {
                                        currentSong
                                            ?.artists
                                            ?.firstOrNull()
                                            ?.id
                                            ?.let(onNavigateToArtist)
                                    },
                        )
                    }
                },
                actions = {
                    val song = currentSong
                    val blocked = BlockedContent.isSongBlocked(song?.id)
                    Row(
                        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        PlayerAction(
                            if (isLiked) MetrolistIcons.Filled.Favorite else MetrolistIcons.Outlined.FavoriteBorder,
                            stringResource(if (isLiked) Res.string.unlike else Res.string.action_like),
                            enabled = song != null && displaysPlayingSong,
                            selected = isLiked,
                            text = null,
                        ) { toggleDisplayedLike() }
                        PlayerAction(
                            MetrolistIcons.Outlined.Block,
                            stringResource(if (blocked) Res.string.player_unblock_track else Res.string.player_block_track),
                            enabled = song != null && displaysPlayingSong,
                            selected = blocked,
                            text = stringResource(Res.string.player_blocklist_label),
                        ) {
                            song?.let {
                                if (BlockedContent.isSongBlocked(it.id)) {
                                    if (!SongLikeState.removeDislike(it.id)) BlockedContent.unblockSong(it.id)
                                } else {
                                    BlockedContent.rememberDislikedSong(it.toSongItem())
                                }
                            }
                        }
                        PlayerAction(MetrolistIcons.Outlined.Lyrics, stringResource(Res.string.lyrics), enabled = song != null) {
                            viewModel.setLyricsVisible(true)
                        }
                        PlayerAction(
                            MetrolistIcons.AutoMirrored.Outlined.PlaylistAdd,
                            stringResource(Res.string.add_to_playlist),
                            enabled =
                                song != null,
                        ) {
                            song?.let { addToPlaylist(listOf(it.toSongItem())) }
                        }
                        PlayerAction(
                            MetrolistIcons.Outlined.Info,
                            stringResource(Res.string.player_info_label),
                            enabled =
                                song != null && displaysPlayingSong,
                        ) {
                            showSongDetails = true
                        }
                    }
                },
                transport = {
                    Column {
                        Column(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 24.dp, vertical = 2.dp),
                        ) {
                            PlayerProgressSlider(
                                viewModel = viewModel,
                                duration = duration,
                                isPlaying = isPlaying,
                                textBackgroundColor = Color.White,
                                canSeek = !isListenTogetherGuest,
                                isCasting = castState.isConnected,
                                songId = currentSong?.id,
                                progressColor = Color.White,
                                isLive = uiState.isLive || playbackResource?.isLive == true,
                            )
                        }

                        Row(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconButton(
                                onClick = {
                                    hapticManager.perform(HapticEvent.PRESS)
                                    viewModel.toggleShuffle()
                                },
                                modifier = Modifier.size(48.dp),
                            ) {
                                Icon(
                                    imageVector = MetrolistIcons.Rounded.Shuffle,
                                    contentDescription = stringResource(Res.string.shuffle),
                                    tint = if (isShuffleOn) MaterialTheme.colorScheme.primary else Color.White,
                                    modifier = Modifier.size(24.dp),
                                )
                            }

                            IconButton(
                                onClick = {
                                    hapticManager.perform(HapticEvent.PRESS)
                                    viewModel.previous()
                                },
                                modifier = Modifier.size(56.dp),
                            ) {
                                Icon(
                                    imageVector = MetrolistIcons.Rounded.SkipPrevious,
                                    contentDescription = stringResource(Res.string.previous),
                                    tint = Color.White,
                                    modifier = Modifier.size(38.dp),
                                )
                            }

                            Box(
                                modifier =
                                    Modifier
                                        .size(68.dp)
                                        .clip(CircleShape)
                                        .background(Color.White)
                                        .focusRequester(playPauseFocusRequester)
                                        .clickable {
                                            hapticManager.perform(HapticEvent.PRESS)
                                            viewModel.togglePlayPause()
                                        },
                                contentAlignment = Alignment.Center,
                            ) {
                                if (isPlaybackLoading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(32.dp),
                                        color = Color.Black,
                                        strokeWidth = 3.dp,
                                    )
                                } else {
                                    Icon(
                                        imageVector = if (isPlaying) MetrolistIcons.Rounded.Pause else MetrolistIcons.Rounded.PlayArrow,
                                        contentDescription = stringResource(if (isPlaying) Res.string.pause else Res.string.play),
                                        tint = Color.Black,
                                        modifier = Modifier.size(38.dp),
                                    )
                                }
                            }

                            IconButton(
                                onClick = {
                                    hapticManager.perform(HapticEvent.PRESS)
                                    viewModel.next()
                                },
                                modifier = Modifier.size(56.dp),
                            ) {
                                Icon(
                                    imageVector = MetrolistIcons.Rounded.SkipNext,
                                    contentDescription = stringResource(Res.string.next),
                                    tint = Color.White,
                                    modifier = Modifier.size(38.dp),
                                )
                            }

                            IconButton(
                                onClick = {
                                    hapticManager.perform(HapticEvent.PRESS)
                                    viewModel.toggleRepeat()
                                },
                                modifier = Modifier.size(48.dp),
                            ) {
                                val isRepeatActive = repeatMode != 0
                                Icon(
                                    imageVector = if (repeatMode == 1) MetrolistIcons.Rounded.RepeatOne else MetrolistIcons.Rounded.Repeat,
                                    contentDescription = stringResource(Res.string.repeat),
                                    tint = if (isRepeatActive) MaterialTheme.colorScheme.primary else Color.White,
                                    modifier = Modifier.size(24.dp),
                                )
                            }
                        }
                    }
                },
                compactControls = {
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = currentSong?.title ?: "",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = currentSong?.artists?.joinToString { it.name } ?: "",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF94A3B8),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        IconButton(onClick = viewModel::previous) {
                            Icon(
                                MetrolistIcons.Rounded.SkipPrevious,
                                contentDescription = stringResource(Res.string.previous),
                                tint = Color.White,
                                modifier = Modifier.size(28.dp),
                            )
                        }
                        IconButton(onClick = viewModel::togglePlayPause) {
                            Icon(
                                if (isPlaying) MetrolistIcons.Rounded.Pause else MetrolistIcons.Rounded.PlayArrow,
                                contentDescription = stringResource(if (isPlaying) Res.string.pause else Res.string.play),
                                tint = Color.White,
                                modifier = Modifier.size(32.dp),
                            )
                        }
                        IconButton(onClick = viewModel::next) {
                            Icon(
                                MetrolistIcons.Rounded.SkipNext,
                                contentDescription = stringResource(Res.string.next),
                                tint = Color.White,
                                modifier = Modifier.size(28.dp),
                            )
                        }
                    }
                },
                queue = { collapse ->
                    QueueScreen(
                        session = queueSession,
                        viewModel = viewModel,
                        onClose = collapse,
                        onShowSleepTimer = { showSleepTimerDialog = true },
                        onNavigateToAlbum = onNavigateToAlbum,
                        onNavigateToArtist = onNavigateToArtist,
                        onNavigateToListenTogether = onNavigateToListenTogether,
                        modifier = Modifier.fillMaxSize().then(queueFocusModifier),
                        backHandlerEnabled = isPlayerBackHandlerEnabled && !uiState.isLyricsVisible,
                        handleDismissalBack = false,
                        playerQueue = !isTv,
                    )
                },
            )

            // Fullscreen / Expanded Lyrics View
            AnimatedVisibility(
                visible = uiState.isLyricsVisible,
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut(),
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = oledBlack,
                ) {
                    Column(
                        modifier =
                            Modifier
                                .fillMaxSize()
                                .statusBarsPadding()
                                .navigationBarsPadding(),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconButton(onClick = { viewModel.setLyricsVisible(false) }) {
                                Icon(
                                    imageVector = MetrolistIcons.Outlined.KeyboardArrowDown,
                                    contentDescription = stringResource(Res.string.collapse),
                                    tint = Color.White,
                                )
                            }
                            Text(
                                text = stringResource(Res.string.lyrics),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                                modifier = Modifier.padding(start = 8.dp),
                            )
                            Spacer(modifier = Modifier.weight(1f))
                            IconButton(onClick = { showLyricsOffsetEditor = !showLyricsOffsetEditor }) {
                                Icon(
                                    imageVector = MetrolistIcons.Outlined.Sync,
                                    contentDescription = stringResource(Res.string.edit_lyrics),
                                    tint = Color.White,
                                )
                            }
                            IconButton(onClick = {
                                val textToShare = uiState.lyrics.joinToString("\n") { it.text }
                                if (textToShare.isNotBlank()) {
                                    shareLyricsAction?.invoke(textToShare)
                                }
                            }) {
                                Icon(
                                    imageVector = MetrolistIcons.Outlined.Share,
                                    contentDescription = stringResource(Res.string.share),
                                    tint = Color.White,
                                )
                            }
                        }

                        if (showLyricsOffsetEditor) {
                            LyricsOffsetEditor(
                                offsetMs = uiState.lyricsOffsetMs,
                                onOffsetChange = { offset -> currentSong?.let { viewModel.setLyricsOffset(it.id, offset) } },
                                onDone = { showLyricsOffsetEditor = false },
                                contentColor = Color.White,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            )
                        }

                        LyricsViewWithPosition(
                            viewModel = viewModel,
                            lyrics = uiState.lyrics,
                            songwriters = uiState.lyricsSongwriters,
                            agents = uiState.lyricsAgents,
                            provider = uiState.rawLyricsProvider,
                            timingOffsetMs = uiState.lyricsOffsetMs,
                            onSeek = { targetMs, _ ->
                                if (duration > 0L) {
                                    viewModel.seekTo(targetMs.toFloat() / duration, duration, currentSong?.id)
                                }
                            },
                            isLoading = isPlaybackLoading && playerContentState.isActive,
                            textColor = Color.White,
                            isCasting = castState.isConnected,
                            isBuffering = castState.isBuffering,
                            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                        )
                    }
                }
            }

            if (isReconnecting) {
                Text(
                    text = stringResource(Res.string.playback_reconnecting),
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(8.dp),
                )
            }

            if (playerContentState.isActive && shouldShowPlayerLoadingScreen(isPlaybackLoading && !isReconnecting, false)) {
                LoadingScreen()
            }

            if (showDeviceConnectSheet) {
                platform.DeviceConnectSheet(
                    onDismiss = { showDeviceConnectSheet = false },
                    onNavigateToIntegrations = {
                        showDeviceConnectSheet = false
                        onNavigateToIntegrations()
                    },
                )
            }

            PopupVisibility(visible = showPlayerMenu) {
                platform.PlayerMenu(
                    viewModel = viewModel,
                    onDismiss = { showPlayerMenu = false },
                    onNavigateToAlbum = onNavigateToAlbum,
                    onNavigateToArtist = onNavigateToArtist,
                    onNavigateToListenTogether = onNavigateToListenTogether,
                    onShowSongDetails = {
                        showPlayerMenu = false
                        showSongDetails = true
                    },
                    onShowSleepTimer = {
                        showPlayerMenu = false
                        showSleepTimerDialog = true
                    },
                    extraActions = emptyList(),
                )
            }

            PopupVisibility(visible = showSongDetails) {
                platform.SongDetailsSheet(viewModel = viewModel, onDismiss = { showSongDetails = false })
            }

            PopupVisibility(visible = showSleepTimerDialog) {
                SleepTimerDialog(
                    state = sleepTimerState,
                    onDismiss = { showSleepTimerDialog = false },
                    onStart = { durationMs, fadeOut, finishCurrentSong ->
                        playerConnection?.startSleepTimer(durationMs, fadeOut, finishCurrentSong)
                    },
                    onStopAfterCurrentSong = { fadeOut -> playerConnection?.stopAfterCurrentSong(fadeOut) },
                    onCancelTimer = { playerConnection?.cancelSleepTimer() },
                )
            }

            PopupVisibility(visible = showLyricsMenu) {
                platform.LyricsMenu(
                    viewModel = viewModel,
                    onDismiss = { showLyricsMenu = false },
                    onShowLyricsOffset = {
                        showLyricsMenu = false
                        showLyricsOffsetEditor = true
                    },
                )
            }
        }
    }
}

@Composable
private fun PlayerAction(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    selected: Boolean = false,
    text: String? = label,
    onClick: () -> Unit,
) {
    val tint = if (selected) Color.Black else Color.White
    Box(
        Modifier.height(48.dp).clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            Modifier
                .clip(CircleShape)
                .background(if (selected) Color.White else Color.White.copy(alpha = 0.14f))
                .padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = label.takeIf { it != text }, tint = tint, modifier = Modifier.size(20.dp))
            if (text != null) Text(text, color = tint, style = MaterialTheme.typography.labelLarge, maxLines = 1)
        }
    }
}
