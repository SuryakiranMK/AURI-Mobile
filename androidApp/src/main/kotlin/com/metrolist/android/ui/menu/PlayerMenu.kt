/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.metrolist.android.ui.menu

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterExitState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.android.LocalListenTogetherManager
import com.metrolist.android.LocalPlaylistAdder
import com.metrolist.android.listentogether.AndroidListenTogetherManager
import com.metrolist.android.playback.AudioCacheManager
import com.metrolist.android.playback.LocalPlayerConnection
import com.metrolist.android.playback.SongDownloadManager
import com.metrolist.android.playback.launchSystemEqualizer
import com.metrolist.android.ui.component.rememberMetroEqProfilePicker
import com.metrolist.android.ui.download.rememberDownloadPermissionGate
import com.metrolist.shared.db.MusicDatabase
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.action_download
import com.metrolist.shared.generated.resources.action_like
import com.metrolist.shared.generated.resources.add_to_library
import com.metrolist.shared.generated.resources.add_to_playlist
import com.metrolist.shared.generated.resources.add_to_queue
import com.metrolist.shared.generated.resources.back
import com.metrolist.shared.generated.resources.blocked_artists_count
import com.metrolist.shared.generated.resources.close
import com.metrolist.shared.generated.resources.could_not_queue_download
import com.metrolist.shared.generated.resources.disliked_song
import com.metrolist.shared.generated.resources.download_not_found
import com.metrolist.shared.generated.resources.equalizer
import com.metrolist.shared.generated.resources.listen_together
import com.metrolist.shared.generated.resources.menu_dismiss_queue
import com.metrolist.shared.generated.resources.menu_report
import com.metrolist.shared.generated.resources.percent_symbol
import com.metrolist.shared.generated.resources.pin_to_speed_dial
import com.metrolist.shared.generated.resources.play_next
import com.metrolist.shared.generated.resources.playback_speed
import com.metrolist.shared.generated.resources.queued_song
import com.metrolist.shared.generated.resources.remove_download
import com.metrolist.shared.generated.resources.remove_from_library
import com.metrolist.shared.generated.resources.removed_dislike
import com.metrolist.shared.generated.resources.removed_download
import com.metrolist.shared.generated.resources.share
import com.metrolist.shared.generated.resources.sleep_timer
import com.metrolist.shared.generated.resources.song_details
import com.metrolist.shared.generated.resources.start_radio
import com.metrolist.shared.generated.resources.suggested_to_host
import com.metrolist.shared.generated.resources.system_equalizer_unavailable
import com.metrolist.shared.generated.resources.tempo_and_pitch
import com.metrolist.shared.generated.resources.unknown
import com.metrolist.shared.generated.resources.unknown_artist
import com.metrolist.shared.generated.resources.unpin_from_speed_dial
import com.metrolist.shared.generated.resources.view_album
import com.metrolist.shared.generated.resources.view_artist
import com.metrolist.shared.generated.resources.volume
import com.metrolist.shared.listentogether.ListenTogetherRoomRole
import com.metrolist.shared.model.previewAspectRatio
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.state.SongLibraryState
import com.metrolist.shared.state.SongLikeState
import com.metrolist.shared.ui.LocalIsTv
import com.metrolist.shared.ui.components.PlayerMenuAction
import com.metrolist.shared.ui.components.PlayerMenuActionGroup
import com.metrolist.shared.ui.components.PlayerMenuPrimaryActions
import com.metrolist.shared.ui.components.PopupVisibility
import com.metrolist.shared.ui.components.TempoPitchControls
import com.metrolist.shared.ui.components.rememberModalSheetState
import com.metrolist.shared.ui.equalizer.EqualizerDialog
import com.metrolist.shared.ui.equalizer.MetroEqSheet
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.menu.ExpressiveMediaMenuHeader
import com.metrolist.shared.ui.menu.albumNavigationMenuAction
import com.metrolist.shared.ui.menu.artistLinksText
import com.metrolist.shared.ui.menu.artistNavigationMenuAction
import com.metrolist.shared.ui.menu.blockArtistMenuAction
import com.metrolist.shared.ui.menu.dislikeMenuAction
import com.metrolist.shared.ui.menu.equalizerMenuAction
import com.metrolist.shared.ui.menu.rememberDeleteUploadAction
import com.metrolist.shared.ui.menu.songPrimaryActions
import com.metrolist.shared.ui.menu.suggestToHostMenuAction
import com.metrolist.shared.ui.menu.tempoPitchMenuAction
import com.metrolist.shared.ui.navigation.NavigationBackHandler
import com.metrolist.shared.ui.navigation.acceptsInput
import com.metrolist.shared.ui.navigation.blockInput
import com.metrolist.shared.ui.navigation.rememberNavigationMotion
import com.metrolist.shared.ui.theme.ComponentShapes
import com.metrolist.shared.utils.formatDuration
import com.metrolist.shared.utils.formatPlaybackSpeed
import com.metrolist.shared.viewmodels.PlayerViewModel
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PlayerMenu(
    playerViewModel: PlayerViewModel,
    volume: Float,
    onVolumeChange: (Float) -> Unit,
    playbackSpeed: Float,
    onPlaybackSpeedChange: (Float) -> Unit,
    playbackPitch: Float,
    onPlaybackPitchChange: (Float) -> Unit,
    onDismiss: () -> Unit,
    onNavigateToAlbum: (String) -> Unit = {},
    onNavigateToArtist: (String) -> Unit = {},
    onNavigateToListenTogether: () -> Unit = {},
    onShowSongDetails: () -> Unit = onDismiss,
    onShowSleepTimer: () -> Unit = {},
    extraActions: List<PlayerMenuAction> = emptyList(),
) {
    val suggestedToHostText = stringResource(Res.string.suggested_to_host)

    val uiState by playerViewModel.uiState.collectAsState()
    val currentSong = uiState.currentSong
    val songTitle = currentSong?.title ?: stringResource(Res.string.unknown)
    val artistName = currentSong?.artists?.joinToString(", ") { it.name } ?: stringResource(Res.string.unknown_artist)
    val thumbnail = currentSong?.displayThumbnail
    val firstArtistId = currentSong?.artists?.firstOrNull()?.id
    val blockedArtistText = pluralStringResource(Res.plurals.blocked_artists_count, 1, 1)
    val dislikedText = stringResource(Res.string.disliked_song)
    val removedDislikeText = stringResource(Res.string.removed_dislike)
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val database: MusicDatabase = koinInject()
    val deleteUploadAction = currentSong?.toSongItem()?.let { rememberDeleteUploadAction(it, database, onDismiss) }
    val downloadManager: SongDownloadManager = koinInject()
    val audioCacheManager: AudioCacheManager = koinInject()
    val requireDownloadNotifications = rememberDownloadPermissionGate()
    val listenTogetherManager = LocalListenTogetherManager.current
    val listenTogetherRole by listenTogetherManager?.role?.collectAsState()
        ?: remember { mutableStateOf(ListenTogetherRoomRole.NONE) }
    val isInListenTogetherRoom by listenTogetherManager?.isInRoom?.collectAsState()
        ?: remember { mutableStateOf(false) }

    val isGuest = isInListenTogetherRoom && listenTogetherRole == ListenTogetherRoomRole.GUEST

    val systemEqualizerUnavailable = stringResource(Res.string.system_equalizer_unavailable)
    val systemEqualizerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {}
    val playerConnection = LocalPlayerConnection.current
    val currentPlaybackResource by playerConnection?.currentPlaybackResource?.collectAsState() ?: remember { mutableStateOf(null) }

    val addToPlaylist = LocalPlaylistAdder.current
    val isTv = LocalIsTv.current
    val menuSheetState = rememberModalSheetState()
    var showPlaybackSpeed by remember { mutableStateOf(false) }
    var showEqualizer by remember { mutableStateOf(false) }
    if (showEqualizer) {
        EqualizerDialog(
            onDismiss = { if (isTv) showEqualizer = false else onDismiss() },
            rememberProfilePicker = { onPicked -> rememberMetroEqProfilePicker(onPicked) },
            onOpenSystemEqualizer = {
                if (!launchSystemEqualizer(context, playerConnection?.audioSessionId ?: 0) {
                        systemEqualizerLauncher.launch(it)
                    }
                ) {
                    Toast.makeText(context, systemEqualizerUnavailable, Toast.LENGTH_SHORT).show()
                }
            },
            metroEqContent =
                if (isTv) {
                    null
                } else {
                    { close, searchAutoEq ->
                        MetroEqSheet(
                            onDismiss = close,
                            varispeed = Settings.shared.varispeed,
                            rememberProfilePicker = { onPicked -> rememberMetroEqProfilePicker(onPicked) },
                            initialAutoEqSearch = searchAutoEq,
                        ) { onBack ->
                            TempoPitchControls(
                                speed = playbackSpeed,
                                pitch = playbackPitch,
                                onSpeedChange = onPlaybackSpeedChange,
                                onPitchChange = onPlaybackPitchChange,
                                speedEnabled = !isInListenTogetherRoom,
                                varispeed = Settings.shared.varispeed,
                                onDone = onBack,
                            )
                        }
                    }
                },
        )
        if (!isTv) return
    }
    var downloadRefreshKey by remember { mutableIntStateOf(0) }
    var isDownloaded by remember(currentSong?.id) { mutableStateOf(false) }
    val isDisliked = currentSong?.id?.let { SongLikeState.isDisliked(it) } ?: false

    LaunchedEffect(currentSong?.id, downloadRefreshKey) {
        val songId = currentSong?.id
        isDownloaded =
            if (songId == null) {
                false
            } else {
                audioCacheManager.isDownloaded(songId)
            }
    }

    val artistAction = artistNavigationMenuAction(currentSong?.artists.orEmpty(), onNavigateToArtist, onDismiss)
    MediaMenuBottomSheet(
        onDismissRequest = onDismiss,
        scrollContent = false,
        sheetState = menuSheetState,
    ) {
        val motion = rememberNavigationMotion()
        NavigationBackHandler(enabled = showPlaybackSpeed && !isTv) { showPlaybackSpeed = false }
        AnimatedContent(
            targetState = showPlaybackSpeed,
            transitionSpec = { motion.transition(isPop = !targetState) },
            label = "playerMenuTempoPitch",
        ) { playbackSpeedPage ->
            Box(Modifier.blockInput(!transition.acceptsInput(EnterExitState.Visible))) {
                if (playbackSpeedPage) {
                    PlaybackSpeedPage(
                        speed = playbackSpeed,
                        onSpeedChange = onPlaybackSpeedChange,
                        pitch = playbackPitch,
                        onPitchChange = onPlaybackPitchChange,
                        speedEnabled = !isInListenTogetherRoom,
                        varispeed = Settings.shared.varispeed,
                        onBack = { showPlaybackSpeed = false },
                    )
                } else {
                    Column(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(
                                    bottom = 16.dp + WindowInsets.systemBars.asPaddingValues().calculateBottomPadding(),
                                ),
                    ) {
                        // 1. Header (Image 3): Song title, Artist • Duration, Thumbs up button, Close 'X' button
                        Row(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(
                                    text = songTitle,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, fontSize = 18.sp),
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                val durationFormatted = formatDuration(currentSong?.duration ?: 0L)
                                Text(
                                    text = if (durationFormatted.isNotBlank()) "$artistName • $durationFormatted" else artistName,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                                    color = Color(0xFF9E9E9E),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }

                            val isLiked = currentSong?.id?.let { SongLikeState.isLiked(it) } ?: false
                            IconButton(
                                onClick = {
                                    playerViewModel.toggleLike()
                                },
                                modifier = Modifier.size(40.dp),
                            ) {
                                Icon(
                                    imageVector = if (isLiked) MetrolistIcons.Filled.ThumbUp else MetrolistIcons.Outlined.ThumbUp,
                                    contentDescription = stringResource(Res.string.action_like),
                                    tint = if (isLiked) MaterialTheme.colorScheme.primary else Color.White,
                                    modifier = Modifier.size(24.dp),
                                )
                            }

                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier.size(40.dp),
                            ) {
                                Icon(
                                    imageVector = MetrolistIcons.Outlined.Close,
                                    contentDescription = stringResource(Res.string.close),
                                    tint = Color.White,
                                    modifier = Modifier.size(24.dp),
                                )
                            }
                        }

                        HorizontalDivider(
                            color = Color.White.copy(alpha = 0.10f),
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                        )

                        // 2. Top 3 quick action cards side-by-side: 'Play next', 'Save to playlist', 'Share'
                        val queuedSongText = stringResource(Res.string.queued_song, songTitle)
                        Row(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            QuickActionCard(
                                icon = MetrolistIcons.AutoMirrored.Outlined.QueueMusic,
                                label = stringResource(Res.string.play_next),
                                onClick = {
                                    currentSong?.toSongItem()?.let { song ->
                                        playerConnection?.playNext(song)
                                        Toast.makeText(context, queuedSongText, Toast.LENGTH_SHORT).show()
                                    }
                                    onDismiss()
                                },
                                modifier = Modifier.weight(1f),
                            )

                            QuickActionCard(
                                icon = MetrolistIcons.AutoMirrored.Outlined.PlaylistAdd,
                                label = stringResource(Res.string.add_to_playlist),
                                onClick = {
                                    currentSong?.toSongItem()?.let { song ->
                                        addToPlaylist(listOf(song))
                                    }
                                    onDismiss()
                                },
                                modifier = Modifier.weight(1f),
                            )

                            QuickActionCard(
                                icon = MetrolistIcons.Outlined.Share,
                                label = stringResource(Res.string.share),
                                onClick = {
                                    playerViewModel.shareSong()
                                    onDismiss()
                                },
                                modifier = Modifier.weight(1f),
                            )
                        }

                        HorizontalDivider(
                            color = Color.White.copy(alpha = 0.10f),
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                        )

                        // 3. Vertical list of actions with clean white outline icons
                        LazyColumn(
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            // 1. Start mix
                            item {
                                MenuRowItem(
                                    icon = MetrolistIcons.Outlined.Radio,
                                    title = stringResource(Res.string.start_radio),
                                    onClick = {
                                        currentSong?.toSongItem()?.let { playerViewModel.startRadio(it) }
                                        onDismiss()
                                    },
                                )
                            }

                            // 2. Add to queue
                            item {
                                MenuRowItem(
                                    icon = MetrolistIcons.AutoMirrored.Outlined.QueueMusic,
                                    title = stringResource(Res.string.add_to_queue),
                                    onClick = {
                                        currentSong?.toSongItem()?.let { song ->
                                            playerConnection?.addToQueue(listOf(song))
                                            Toast.makeText(context, queuedSongText, Toast.LENGTH_SHORT).show()
                                        }
                                        onDismiss()
                                    },
                                )
                            }

                            // 3. Save to library
                            item {
                                val inLibrary = currentSong?.toSongItem()?.let { SongLibraryState.isInLibrary(it) } ?: false
                                MenuRowItem(
                                    icon = if (inLibrary) MetrolistIcons.Outlined.LibraryMusic else MetrolistIcons.Outlined.Bookmark,
                                    title =
                                        stringResource(
                                            if (inLibrary) Res.string.remove_from_library else Res.string.add_to_library,
                                        ),
                                    onClick = {
                                        currentSong?.toSongItem()?.let { SongLibraryState.toggle(it) }
                                        onDismiss()
                                    },
                                )
                            }

                            // 4. Download
                            item {
                                MenuRowItem(
                                    icon = if (isDownloaded) MetrolistIcons.Outlined.OfflinePin else MetrolistIcons.Outlined.Download,
                                    title =
                                        stringResource(
                                            if (isDownloaded) Res.string.remove_download else Res.string.action_download,
                                        ),
                                    onClick = {
                                        val song = currentSong?.toSongItem()
                                        if (song != null) {
                                            if (isDownloaded) {
                                                coroutineScope.launch {
                                                    val removed = downloadManager.removeDownload(song)
                                                    Toast
                                                        .makeText(
                                                            context,
                                                            getString(
                                                                if (removed) Res.string.removed_download else Res.string.download_not_found,
                                                            ),
                                                            Toast.LENGTH_SHORT,
                                                        ).show()
                                                    downloadRefreshKey++
                                                    onDismiss()
                                                }
                                            } else {
                                                requireDownloadNotifications {
                                                    coroutineScope.launch {
                                                        val ok = downloadManager.download(song)
                                                        Toast
                                                            .makeText(
                                                                context,
                                                                if (ok) {
                                                                    getString(
                                                                        Res.string.queued_song,
                                                                        song.title,
                                                                    )
                                                                } else {
                                                                    getString(Res.string.could_not_queue_download)
                                                                },
                                                                Toast.LENGTH_SHORT,
                                                            ).show()
                                                        if (ok) downloadRefreshKey++
                                                        onDismiss()
                                                    }
                                                }
                                            }
                                        }
                                    },
                                )
                            }

                            // 5. Go to album
                            item {
                                MenuRowItem(
                                    icon = MetrolistIcons.Outlined.Album,
                                    title = stringResource(Res.string.view_album),
                                    enabled = currentSong?.albumId != null,
                                    onClick = {
                                        currentSong?.albumId?.let { onNavigateToAlbum(it) }
                                        onDismiss()
                                    },
                                )
                            }

                            // 6. Go to artist
                            item {
                                MenuRowItem(
                                    icon = MetrolistIcons.Outlined.Person,
                                    title = stringResource(Res.string.view_artist),
                                    enabled = firstArtistId != null,
                                    onClick = {
                                        firstArtistId?.let { onNavigateToArtist(it) }
                                        onDismiss()
                                    },
                                )
                            }

                            // 7. View song credits
                            item {
                                MenuRowItem(
                                    icon = MetrolistIcons.Outlined.Info,
                                    title = stringResource(Res.string.song_details),
                                    onClick = onShowSongDetails,
                                )
                            }

                            // 8. Pin to speed dial
                            item {
                                val speedDialToggle = currentSong?.toSongItem()?.let { rememberSpeedDialToggle(it) }
                                val isPinned = speedDialToggle?.isPinned == true
                                MenuRowItem(
                                    icon = if (isPinned) MetrolistIcons.Outlined.KeepOff else MetrolistIcons.Outlined.PushPin,
                                    title =
                                        stringResource(
                                            if (isPinned) Res.string.unpin_from_speed_dial else Res.string.pin_to_speed_dial,
                                        ),
                                    onClick = {
                                        speedDialToggle?.toggle()
                                        onDismiss()
                                    },
                                )
                            }

                            // 9. Dismiss queue
                            item {
                                MenuRowItem(
                                    icon = MetrolistIcons.Outlined.Close,
                                    title = stringResource(Res.string.menu_dismiss_queue),
                                    onClick = {
                                        playerConnection?.stop()
                                        onDismiss()
                                    },
                                )
                            }

                            // 10. Report
                            item {
                                val reportText = stringResource(Res.string.menu_report)
                                MenuRowItem(
                                    icon = MetrolistIcons.Outlined.Flag,
                                    title = reportText,
                                    onClick = {
                                        Toast.makeText(context, reportText, Toast.LENGTH_SHORT).show()
                                        onDismiss()
                                    },
                                )
                            }

                            // 11. Sleep timer
                            item {
                                MenuRowItem(
                                    icon = MetrolistIcons.Outlined.Bedtime,
                                    title = stringResource(Res.string.sleep_timer),
                                    onClick = {
                                        onDismiss()
                                        onShowSleepTimer()
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlaybackSpeedPage(
    speed: Float,
    onSpeedChange: (Float) -> Unit,
    pitch: Float,
    onPitchChange: (Float) -> Unit,
    speedEnabled: Boolean,
    varispeed: Boolean,
    onBack: () -> Unit,
) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = stringResource(if (varispeed) Res.string.playback_speed else Res.string.tempo_and_pitch),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
        )

        TempoPitchControls(speed, pitch, onSpeedChange, onPitchChange, speedEnabled, varispeed, onDone = onBack)
    }
}

@Composable
private fun QuickActionCard(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(68.dp),
        shape = RoundedCornerShape(12.dp),
        color = Color(0x1AFFFFFF),
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = Color.White,
                modifier = Modifier.size(22.dp),
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun MenuRowItem(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .clickable(enabled = enabled, onClick = onClick)
                .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = if (enabled) Color.White else Color.White.copy(alpha = 0.38f),
            modifier = Modifier.size(24.dp),
        )
        Spacer(modifier = Modifier.width(18.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp, fontWeight = FontWeight.Normal),
            color = if (enabled) Color.White else Color.White.copy(alpha = 0.38f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
