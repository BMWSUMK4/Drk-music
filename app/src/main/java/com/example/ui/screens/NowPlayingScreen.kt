package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AppSettings
import com.example.data.model.PlayerDeckStyle
import com.example.data.model.RepeatModeOption
import com.example.data.model.Track
import com.example.data.model.TrackSource
import com.example.player.PlaybackUiState
import com.example.ui.LyricsUiState
import com.example.ui.components.AudioVisualizerCanvas
import com.example.ui.components.SourceBadge
import com.example.ui.components.TrackArtwork
import com.example.ui.components.formatDurationMs
import com.example.ui.theme.AcousticCyan
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.SignalEmerald
import com.example.ui.theme.SignalRose
import com.example.ui.theme.VinylAmber

private enum class NowPlayingTab { DECK, LYRICS, QUEUE }

@Composable
fun NowPlayingScreen(
    playbackState: PlaybackUiState,
    settings: AppSettings,
    lyricsState: LyricsUiState,
    downloadProgress: Float?,
    onClose: () -> Unit,
    onPlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleFavorite: (Track) -> Unit,
    onDownloadTrack: (Track) -> Unit,
    onAddToPlaylist: (Track) -> Unit,
    onOpenEqualizer: () -> Unit,
    onCycleDeckStyle: (PlayerDeckStyle) -> Unit,
    onSetPlaybackSpeed: (Float) -> Unit,
    onSetSleepTimer: (Int) -> Unit,
    onSleepAfterTrack: () -> Unit,
    onSkipToQueueIndex: (Int) -> Unit,
    onMoveQueueItem: (Int, Int) -> Unit,
    onRemoveFromQueue: (Int) -> Unit,
    onSaveQueueAsPlaylist: (String) -> Unit,
    onClearQueue: () -> Unit,
    onAdjustLyricsOffset: (Long) -> Unit,
    onResetLyricsOffset: () -> Unit,
    onToggleRomanize: (Boolean) -> Unit,
    onImportCustomLrc: (String, String) -> Unit
) {
    BackHandler { onClose() }

    val track = playbackState.currentTrack
    LaunchedEffect(track) {
        if (track == null) onClose()
    }
    if (track == null) return

    var activeTab by remember { mutableStateOf(NowPlayingTab.DECK) }
    var showSleepDialog by remember { mutableStateOf(false) }
    var showSpeedDialog by remember { mutableStateOf(false) }
    var showCustomLrcDialog by remember { mutableStateOf(false) }
    var showLyricCardQuote by remember { mutableStateOf<String?>(null) }
    var showSaveQueueDialog by remember { mutableStateOf(false) }

    val bgBrush = if (settings.glassBlurEnabled) {
        Brush.verticalGradient(
            listOf(
                ElectricViolet.copy(alpha = 0.24f),
                MaterialTheme.colorScheme.background,
                AcousticCyan.copy(alpha = 0.14f),
                MaterialTheme.colorScheme.background
            )
        )
    } else {
        Brush.verticalGradient(
            listOf(MaterialTheme.colorScheme.background, MaterialTheme.colorScheme.surface)
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .background(bgBrush)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .testTag("now_playing_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("now_playing_close_btn")
                ) {
                    Icon(
                        Icons.Filled.KeyboardArrowDown,
                        contentDescription = "Minimize player",
                        modifier = Modifier.size(30.dp)
                    )
                }

                // Mode Switcher Pills: Deck / Lyrics / Queue
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.8f))
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    val modes = listOf(
                        Triple(NowPlayingTab.DECK, "Deck", Icons.Filled.Album),
                        Triple(NowPlayingTab.LYRICS, "Lyrics", Icons.Filled.Lyrics),
                        Triple(NowPlayingTab.QUEUE, "Queue", Icons.AutoMirrored.Filled.QueueMusic)
                    )
                    modes.forEach { (tab, label, icon) ->
                        val selected = activeTab == tab
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    if (selected) MaterialTheme.colorScheme.primary else Color.Transparent
                                )
                                .clickable { activeTab = tab }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                .testTag("now_playing_tab_${tab.name.lowercase()}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = label,
                                tint = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Cycle Deck Skin button
                IconButton(
                    onClick = {
                        val next = when (settings.deckStyle) {
                            PlayerDeckStyle.TURNTABLE -> PlayerDeckStyle.GLASSMORPHIC
                            PlayerDeckStyle.GLASSMORPHIC -> PlayerDeckStyle.MINIMAL
                            PlayerDeckStyle.MINIMAL -> PlayerDeckStyle.TURNTABLE
                        }
                        onCycleDeckStyle(next)
                    },
                    modifier = Modifier.testTag("cycle_deck_style_btn")
                ) {
                    Icon(
                        Icons.Filled.Style,
                        contentDescription = "Switch player skin (${settings.deckStyle.label})",
                        tint = AcousticCyan
                    )
                }
            }

            // Center Stage Content
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                AnimatedContent(targetState = activeTab, label = "np_center") { tab ->
                    when (tab) {
                        NowPlayingTab.DECK -> PlayerDeckContent(
                            track = track,
                            deckStyle = settings.deckStyle,
                            isPlaying = playbackState.isPlaying,
                            errorMessage = playbackState.errorMessage,
                            onArtworkClick = onPlayPause
                        )
                        NowPlayingTab.LYRICS -> SynchronizedLyricsPane(
                            track = track,
                            lyricsState = lyricsState,
                            positionMs = playbackState.positionMs,
                            lyricsOffsetMs = settings.lyricsOffsetMs,
                            romanize = settings.romanizeLyrics,
                            onSeekToLine = onSeekTo,
                            onAdjustOffset = onAdjustLyricsOffset,
                            onResetOffset = onResetLyricsOffset,
                            onToggleRomanize = onToggleRomanize,
                            onOpenCustomLrc = { showCustomLrcDialog = true },
                            onShareLyricCard = { quote -> showLyricCardQuote = quote }
                        )
                        NowPlayingTab.QUEUE -> UpNextQueuePane(
                            queue = playbackState.queue,
                            currentIndex = playbackState.currentIndex,
                            onSelectTrack = onSkipToQueueIndex,
                            onMoveItem = onMoveQueueItem,
                            onRemoveItem = onRemoveFromQueue,
                            onSaveAsPlaylist = { showSaveQueueDialog = true },
                            onClearQueue = onClearQueue
                        )
                    }
                }
            }

            // Track Metadata & Actions Row
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SourceBadge(source = track.source)
                            if (track.bitrateKbps != null) {
                                Text(
                                    text = "${track.bitrateKbps} kbps",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (playbackState.sleepTimerRemainingMs > 0) {
                                Text(
                                    text = "Sleep ${formatDurationMs(playbackState.sleepTimerRemainingMs)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = VinylAmber
                                )
                            } else if (playbackState.sleepAfterCurrentTrack) {
                                Text(
                                    text = "Sleep after track",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = VinylAmber
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = track.title,
                            style = MaterialTheme.typography.headlineMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = track.artist,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (!track.isLiveStream && track.source != TrackSource.LOCAL) {
                            val isDownloaded = track.source == TrackSource.DOWNLOADED
                            IconButton(
                                onClick = { if (!isDownloaded) onDownloadTrack(track) },
                                modifier = Modifier.testTag("np_download_btn")
                            ) {
                                when {
                                    downloadProgress != null -> CircularProgressIndicator(
                                        progress = { downloadProgress },
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.dp,
                                        color = AcousticCyan
                                    )
                                    isDownloaded -> Icon(
                                        Icons.Filled.CheckCircle,
                                        contentDescription = "Downloaded offline",
                                        tint = SignalEmerald
                                    )
                                    else -> Icon(
                                        Icons.Filled.Download,
                                        contentDescription = "Download offline",
                                        tint = AcousticCyan
                                    )
                                }
                            }
                        }
                        IconButton(
                            onClick = { onToggleFavorite(track) },
                            modifier = Modifier.testTag("np_favorite_btn")
                        ) {
                            Icon(
                                imageVector = if (track.isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                contentDescription = if (track.isFavorite) "Remove favorite" else "Favorite",
                                tint = if (track.isFavorite) SignalRose else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Seekbar (or Live Radio Status Pill)
                if (track.isLiveStream) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(SignalRose)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "LIVE RADIO BROADCAST · ${track.country ?: "GLOBAL"}",
                            style = MaterialTheme.typography.labelMedium,
                            color = SignalRose
                        )
                    }
                } else {
                    var isDragging by remember { mutableStateOf(false) }
                    var sliderValue by remember { mutableFloatStateOf(0f) }
                    val dur = playbackState.durationMs.coerceAtLeast(1L)
                    val displayFraction = if (isDragging) sliderValue else (playbackState.positionMs.toFloat() / dur.toFloat()).coerceIn(0f, 1f)

                    Slider(
                        value = displayFraction,
                        onValueChange = {
                            isDragging = true
                            sliderValue = it
                        },
                        onValueChangeFinished = {
                            onSeekTo((sliderValue * dur).toLong())
                            isDragging = false
                        },
                        colors = SliderDefaults.colors(
                            thumbColor = ElectricViolet,
                            activeTrackColor = ElectricViolet,
                            inactiveTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = formatDurationMs(if (isDragging) (sliderValue * dur).toLong() else playbackState.positionMs),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = formatDurationMs(playbackState.durationMs),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Primary Transport Controls
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onToggleShuffle, modifier = Modifier.testTag("np_shuffle_btn")) {
                        Icon(
                            Icons.Filled.Shuffle,
                            contentDescription = "Shuffle",
                            tint = if (playbackState.shuffleEnabled) AcousticCyan else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onSkipPrevious,
                        modifier = Modifier
                            .size(52.dp)
                            .testTag("np_prev_btn")
                    ) {
                        Icon(
                            Icons.Filled.SkipPrevious,
                            contentDescription = "Previous",
                            modifier = Modifier.size(34.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(68.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(ElectricViolet, AcousticCyan)))
                            .clickable(onClick = onPlayPause)
                            .testTag("np_play_pause_btn"),
                        contentAlignment = Alignment.Center
                    ) {
                        if (playbackState.isBuffering) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(28.dp)
                            )
                        } else {
                            Icon(
                                imageVector = if (playbackState.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = if (playbackState.isPlaying) "Pause" else "Play",
                                tint = Color.White,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = onSkipNext,
                        modifier = Modifier
                            .size(52.dp)
                            .testTag("np_next_btn")
                    ) {
                        Icon(
                            Icons.Filled.SkipNext,
                            contentDescription = "Next",
                            modifier = Modifier.size(34.dp)
                        )
                    }
                    IconButton(onClick = onCycleRepeat, modifier = Modifier.testTag("np_repeat_btn")) {
                        Icon(
                            imageVector = if (playbackState.repeatMode == RepeatModeOption.ONE) Icons.Filled.RepeatOne else Icons.Filled.Repeat,
                            contentDescription = "Repeat: ${playbackState.repeatMode.label}",
                            tint = if (playbackState.repeatMode != RepeatModeOption.OFF) ElectricViolet else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Secondary Studio Controls Strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 6.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onOpenEqualizer, modifier = Modifier.testTag("np_eq_btn")) {
                        Icon(
                            Icons.Filled.Equalizer,
                            contentDescription = "Equalizer & AutoEQ",
                            tint = if (settings.dsp.eqEnabled) ElectricViolet else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { showSpeedDialog = true }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Filled.Speed,
                                contentDescription = "Playback speed",
                                tint = if (playbackState.playbackSpeed != 1f) AcousticCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    IconButton(onClick = { showSleepDialog = true }) {
                        Icon(
                            Icons.Filled.Bedtime,
                            contentDescription = "Sleep Timer",
                            tint = if (playbackState.sleepTimerRemainingMs > 0 || playbackState.sleepAfterCurrentTrack) VinylAmber else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { onAddToPlaylist(track) }) {
                        Icon(
                            Icons.AutoMirrored.Filled.PlaylistAdd,
                            contentDescription = "Add to playlist",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Optional Bottom Audio Visualizer
                if (settings.visualizerEnabled) {
                    AudioVisualizerCanvas(
                        isPlaying = playbackState.isPlaying,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(34.dp)
                            .padding(bottom = 4.dp)
                    )
                }
            }
        }
    }

    // Sleep Timer Dialog
    if (showSleepDialog) {
        AlertDialog(
            onDismissRequest = { showSleepDialog = false },
            title = { Text("Sleep Timer") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0 to "Off", 15 to "15 minutes", 30 to "30 minutes", 45 to "45 minutes", 60 to "60 minutes").forEach { (mins, label) ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    onSetSleepTimer(mins)
                                    showSleepDialog = false
                                },
                            color = MaterialTheme.colorScheme.surfaceContainerHigh
                        ) {
                            Text(label, modifier = Modifier.padding(14.dp), style = MaterialTheme.typography.titleSmall)
                        }
                    }
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                onSleepAfterTrack()
                                showSleepDialog = false
                            },
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text("End of Current Track", modifier = Modifier.padding(14.dp), style = MaterialTheme.typography.titleSmall)
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showSleepDialog = false }) { Text("Close") } }
        )
    }

    // Playback Speed Dialog
    if (showSpeedDialog) {
        AlertDialog(
            onDismissRequest = { showSpeedDialog = false },
            title = { Text("Playback Speed") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Current: %.2fx".format(playbackState.playbackSpeed),
                        style = MaterialTheme.typography.labelLarge,
                        color = AcousticCyan
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { spd ->
                            FilterChip(
                                selected = playbackState.playbackSpeed == spd,
                                onClick = { onSetPlaybackSpeed(spd) },
                                label = { Text("${spd}x") }
                            )
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showSpeedDialog = false }) { Text("Done") } }
        )
    }

    // Custom LRC Importer Dialog
    if (showCustomLrcDialog) {
        var lrcInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCustomLrcDialog = false },
            title = { Text("Custom Synced LRC Lyrics") },
            text = {
                OutlinedTextField(
                    value = lrcInput,
                    onValueChange = { lrcInput = it },
                    label = { Text("Paste [mm:ss.xx] LRC or plain lyrics") },
                    minLines = 5,
                    maxLines = 9,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (lrcInput.isNotBlank()) {
                        onImportCustomLrc(track.id, lrcInput)
                        showCustomLrcDialog = false
                    }
                }) { Text("Save Lyrics") }
            },
            dismissButton = { TextButton(onClick = { showCustomLrcDialog = false }) { Text("Cancel") } }
        )
    }

    // Shareable Lyric Card Dialog
    if (showLyricCardQuote != null) {
        val context = LocalContext.current
        val quote = showLyricCardQuote!!
        AlertDialog(
            onDismissRequest = { showLyricCardQuote = null },
            title = { Text("Shareable Lyric Card") },
            text = {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            Brush.linearGradient(listOf(Color(0xFF1F1147), Color(0xFF0A2438), Color(0xFF12141C)))
                        )
                        .border(1.dp, ElectricViolet.copy(alpha = 0.6f), RoundedCornerShape(20.dp))
                        .padding(20.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text(
                            text = "“$quote”",
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White,
                            lineHeight = 28.sp
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TrackArtwork(artworkUrl = track.artworkUrl, contentDescription = track.title, size = 36.dp)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(track.title, style = MaterialTheme.typography.titleSmall, color = Color.White)
                                Text("${track.artist} · Levyra", style = MaterialTheme.typography.labelSmall, color = AcousticCyan)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, "“$quote”\n— ${track.title} by ${track.artist} (via Levyra)")
                    }
                    context.startActivity(Intent.createChooser(shareIntent, "Share Lyric Card"))
                    showLyricCardQuote = null
                }) {
                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Share")
                }
            },
            dismissButton = { TextButton(onClick = { showLyricCardQuote = null }) { Text("Close") } }
        )
    }

    // Save Queue As Playlist Dialog
    if (showSaveQueueDialog) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showSaveQueueDialog = false },
            title = { Text("Save Queue as Playlist") },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Playlist Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (name.isNotBlank()) {
                        onSaveQueueAsPlaylist(name)
                        showSaveQueueDialog = false
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showSaveQueueDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun PlayerDeckContent(
    track: Track,
    deckStyle: PlayerDeckStyle,
    isPlaying: Boolean,
    errorMessage: String?,
    onArtworkClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier.fillMaxSize()
    ) {
        when (deckStyle) {
            PlayerDeckStyle.TURNTABLE -> InteractiveVinylTurntable(
                artworkUrl = track.artworkUrl,
                title = track.title,
                isPlaying = isPlaying,
                onClick = onArtworkClick
            )
            PlayerDeckStyle.GLASSMORPHIC -> {
                Box(
                    modifier = Modifier
                        .size(280.dp)
                        .clip(RoundedCornerShape(28.dp))
                        .border(
                            1.5.dp,
                            Brush.linearGradient(listOf(ElectricViolet.copy(alpha = 0.7f), AcousticCyan.copy(alpha = 0.5f))),
                            RoundedCornerShape(28.dp)
                        )
                        .clickable(onClick = onArtworkClick),
                    contentAlignment = Alignment.Center
                ) {
                    TrackArtwork(
                        artworkUrl = track.artworkUrl,
                        contentDescription = track.title,
                        size = 280.dp,
                        shape = RoundedCornerShape(28.dp)
                    )
                }
            }
            PlayerDeckStyle.MINIMAL -> {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.7f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onArtworkClick)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        TrackArtwork(
                            artworkUrl = track.artworkUrl,
                            contentDescription = track.title,
                            size = 144.dp,
                            shape = RoundedCornerShape(20.dp)
                        )
                        Text(
                            text = track.album.ifBlank { track.genre },
                            style = MaterialTheme.typography.labelLarge,
                            color = AcousticCyan
                        )
                        AudioVisualizerCanvas(
                            isPlaying = isPlaying,
                            barCount = 24,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(64.dp)
                        )
                    }
                }
            }
        }

        if (errorMessage != null) {
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = errorMessage,
                style = MaterialTheme.typography.bodySmall,
                color = SignalRose,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun InteractiveVinylTurntable(
    artworkUrl: String?,
    title: String,
    isPlaying: Boolean,
    onClick: () -> Unit
) {
    val rotation = remember { Animatable(0f) }
    LaunchedEffect(isPlaying) {
        if (!isPlaying) return@LaunchedEffect
        while (true) {
            val start = rotation.value % 360f
            rotation.snapTo(start)
            rotation.animateTo(
                targetValue = start + 360f,
                animationSpec = tween(durationMillis = 12000, easing = LinearEasing)
            )
        }
    }
    val tonearmAngle by animateFloatAsState(
        targetValue = if (isPlaying) 24f else 0f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 200f),
        label = "tonearm_angle"
    )

    Box(
        modifier = Modifier
            .size(292.dp)
            .clickable(onClick = onClick)
            .testTag("vinyl_turntable_platter"),
        contentAlignment = Alignment.Center
    ) {
        // Outer Ambient Platter Glow + Grooves (hardware-accelerated rotation)
        Canvas(
            modifier = Modifier
                .size(276.dp)
                .graphicsLayer { rotationZ = rotation.value }
        ) {
            val radius = size.minDimension / 2f
            val center = Offset(size.width / 2f, size.height / 2f)

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF1F222E), Color(0xFF0A0B0F), Color(0xFF151822)),
                    center = center,
                    radius = radius
                ),
                radius = radius
            )
            drawCircle(
                brush = Brush.sweepGradient(
                    listOf(ElectricViolet, AcousticCyan, VinylAmber.copy(alpha = 0.5f), ElectricViolet)
                ),
                radius = radius - 2.dp.toPx(),
                style = Stroke(width = 2.5.dp.toPx())
            )
            for (rStep in 1..9) {
                val grooveRadius = radius * (0.48f + rStep * 0.052f)
                drawCircle(
                    color = Color.White.copy(alpha = if (rStep % 2 == 0) 0.09f else 0.04f),
                    radius = grooveRadius,
                    style = Stroke(width = 1.dp.toPx())
                )
            }
        }

        // Spinning Center Label Artwork
        Box(
            modifier = Modifier
                .size(132.dp)
                .graphicsLayer { rotationZ = rotation.value }
                .clip(CircleShape)
                .border(2.dp, ElectricViolet.copy(alpha = 0.7f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            TrackArtwork(
                artworkUrl = artworkUrl,
                contentDescription = title,
                size = 132.dp,
                shape = CircleShape
            )
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF0A0B0F))
                    .border(2.dp, Color.White.copy(alpha = 0.7f), CircleShape)
            )
        }

        // Animated Tonearm Overlay (Top-Right Pivot)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val pivot = Offset(size.width * 0.88f, size.height * 0.14f)
            drawCircle(color = Color(0xFF2B3042), radius = 14.dp.toPx(), center = pivot)
            drawCircle(color = AcousticCyan, radius = 5.dp.toPx(), center = pivot)

            val rad = Math.toRadians((112f + tonearmAngle).toDouble())
            val armLen = size.minDimension * 0.44f
            val tip = Offset(
                x = pivot.x + (kotlin.math.cos(rad) * armLen).toFloat(),
                y = pivot.y + (kotlin.math.sin(rad) * armLen).toFloat()
            )
            drawLine(
                color = Color(0xFFD2D8EC),
                start = pivot,
                end = tip,
                strokeWidth = 4.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawCircle(color = VinylAmber, radius = 6.dp.toPx(), center = tip)
        }
    }
}

@Composable
private fun SynchronizedLyricsPane(
    track: Track,
    lyricsState: LyricsUiState,
    positionMs: Long,
    lyricsOffsetMs: Long,
    romanize: Boolean,
    onSeekToLine: (Long) -> Unit,
    onAdjustOffset: (Long) -> Unit,
    onResetOffset: () -> Unit,
    onToggleRomanize: (Boolean) -> Unit,
    onOpenCustomLrc: () -> Unit,
    onShareLyricCard: (String) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        // Lyrics Toolbar: Timing Offset, Romanize, Custom LRC
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = { onAdjustOffset(-250L) }, contentPadding = PaddingValues(horizontal = 6.dp)) {
                    Text("-0.25s", style = MaterialTheme.typography.labelMedium)
                }
                Text(
                    text = "%+.2fs".format(lyricsOffsetMs / 1000f),
                    style = MaterialTheme.typography.labelMedium,
                    color = AcousticCyan,
                    modifier = Modifier.clickable(onClick = onResetOffset)
                )
                TextButton(onClick = { onAdjustOffset(250L) }, contentPadding = PaddingValues(horizontal = 6.dp)) {
                    Text("+0.25s", style = MaterialTheme.typography.labelMedium)
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { onToggleRomanize(!romanize) }) {
                    Icon(
                        Icons.Filled.Translate,
                        contentDescription = "Toggle Romanization",
                        tint = if (romanize) ElectricViolet else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onOpenCustomLrc) {
                    Icon(
                        Icons.Filled.EditNote,
                        contentDescription = "Paste Custom LRC",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        val data = lyricsState.lyrics
        when {
            lyricsState.isLoading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        CircularProgressIndicator(color = ElectricViolet)
                        Text("Fetching synced lyrics from LRCLIB...", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            data != null && data.syncedLines.isNotEmpty() -> {
                val effectiveTime = (positionMs + lyricsOffsetMs).coerceAtLeast(0L)
                val activeIndex = remember(effectiveTime, data.syncedLines) {
                    data.syncedLines.indexOfLast { it.timeMs <= effectiveTime }.coerceAtLeast(0)
                }
                val listState = rememberLazyListState()
                LaunchedEffect(activeIndex) {
                    listState.animateScrollToItem((activeIndex - 2).coerceAtLeast(0))
                }

                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(vertical = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    itemsIndexed(data.syncedLines) { idx, line ->
                        val isActive = idx == activeIndex
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSeekToLine(line.timeMs) }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = line.text,
                                    style = if (isActive) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.titleMedium,
                                    color = if (isActive) Color.White else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium
                                )
                                if (romanize && !line.romanizedText.isNullOrBlank()) {
                                    Text(
                                        text = line.romanizedText,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = AcousticCyan.copy(alpha = if (isActive) 0.95f else 0.5f)
                                    )
                                }
                            }
                            if (isActive) {
                                IconButton(onClick = { onShareLyricCard(line.text) }) {
                                    Icon(
                                        Icons.Filled.Share,
                                        contentDescription = "Share lyric card",
                                        tint = AcousticCyan,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                    item {
                        Text(
                            text = "Synced via ${data.provider} · Tap any line to seek",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 12.dp)
                        )
                    }
                }
            }
            data != null && !data.plainLyrics.isNullOrBlank() -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    itemsIndexed(data.plainLyrics.lines().filter { it.isNotBlank() }) { _, line ->
                        Text(
                            text = line,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onShareLyricCard(line) }
                                .padding(vertical = 2.dp)
                        )
                    }
                }
            }
            else -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Icon(
                            imageVector = if (track.isLiveStream) Icons.Filled.Radio else Icons.Filled.Lyrics,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(40.dp)
                        )
                        Text(
                            text = lyricsState.error ?: "No lyrics found for this track.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        if (!track.isLiveStream) {
                            TextButton(onClick = onOpenCustomLrc) {
                                Text("Import / Paste Custom LRC")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UpNextQueuePane(
    queue: List<Track>,
    currentIndex: Int,
    onSelectTrack: (Int) -> Unit,
    onMoveItem: (Int, Int) -> Unit,
    onRemoveItem: (Int) -> Unit,
    onSaveAsPlaylist: () -> Unit,
    onClearQueue: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Unified Queue · ${queue.size} tracks",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row {
                TextButton(onClick = onSaveAsPlaylist) { Text("Save Playlist") }
                TextButton(onClick = onClearQueue) { Text("Clear", color = SignalRose) }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            itemsIndexed(queue, key = { idx, t -> "${idx}_${t.id}" }) { index, item ->
                val isCurrent = index == currentIndex
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onSelectTrack(index) },
                    color = if (isCurrent) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                    else MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.7f)
                ) {
                    Row(
                        modifier = Modifier.padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TrackArtwork(artworkUrl = item.artworkUrl, contentDescription = item.title, size = 42.dp)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = if (isCurrent) ElectricViolet else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                SourceBadge(source = item.source)
                                Text(
                                    text = item.artist,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        if (index > 0) {
                            IconButton(onClick = { onMoveItem(index, index - 1) }, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Filled.ArrowUpward, contentDescription = "Move up", modifier = Modifier.size(16.dp))
                            }
                        }
                        if (index < queue.lastIndex) {
                            IconButton(onClick = { onMoveItem(index, index + 1) }, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Filled.ArrowDownward, contentDescription = "Move down", modifier = Modifier.size(16.dp))
                            }
                        }
                        IconButton(onClick = { onRemoveItem(index) }, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Filled.Close, contentDescription = "Remove from queue", modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
    }
}
