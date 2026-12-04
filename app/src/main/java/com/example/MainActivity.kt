package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.model.Track
import com.example.data.model.TrackSource
import com.example.ui.LevyraViewModel
import com.example.ui.components.AddToPlaylistDialog
import com.example.ui.components.CreatePlaylistDialog
import com.example.ui.components.MiniPlayerBar
import com.example.ui.components.TrackOptionsSheet
import com.example.ui.screens.EqualizerScreen
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.ExploreSection
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.MixLabScreen
import com.example.ui.screens.NowPlayingScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.LevyraTheme

private enum class MainTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("Home", Icons.Filled.Home, Icons.Outlined.Home),
    EXPLORE("Explore", Icons.Filled.Explore, Icons.Outlined.Explore),
    LIBRARY("Library", Icons.Filled.LibraryMusic, Icons.Outlined.LibraryMusic),
    MIX_LAB("Mix Lab", Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: LevyraViewModel = viewModel()
            LevyraAppRoot(viewModel = viewModel)
        }
    }
}

@Composable
fun LevyraAppRoot(viewModel: LevyraViewModel) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val discovery by viewModel.discovery.collectAsStateWithLifecycle()
    val allTracks by viewModel.allLibraryTracks.collectAsStateWithLifecycle()
    val localTracks by viewModel.localTracks.collectAsStateWithLifecycle()
    val offlineTracks by viewModel.offlineTracks.collectAsStateWithLifecycle()
    val favoriteTracks by viewModel.favoriteTracks.collectAsStateWithLifecycle()
    val recentlyPlayed by viewModel.recentlyPlayed.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val customEqPresets by viewModel.customEqPresets.collectAsStateWithLifecycle()
    val insights by viewModel.insights.collectAsStateWithLifecycle()
    val lyricsState by viewModel.lyricsState.collectAsStateWithLifecycle()
    val downloadProgress by viewModel.downloadProgress.collectAsStateWithLifecycle()
    val mixLabTracks by viewModel.mixLabTracks.collectAsStateWithLifecycle()
    val isBuildingMix by viewModel.isBuildingMix.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(MainTab.HOME) }
    var exploreInitialSection by remember { mutableStateOf(ExploreSection.SEARCH) }

    var showNowPlaying by remember { mutableStateOf(false) }
    var showEqualizer by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }

    var optionsTrack by remember { mutableStateOf<Track?>(null) }
    var playlistTargetTrack by remember { mutableStateOf<Track?>(null) }
    var showCreatePlaylistDialog by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.consumeMessage()
    }

    val favoriteIds = remember(favoriteTracks) { favoriteTracks.map { it.id }.toSet() }
    val offlineIds = remember(offlineTracks) { offlineTracks.map { it.id }.toSet() }

    LevyraTheme(
        themeMode = settings.themeMode,
        dynamicColor = settings.dynamicColor
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.statusBars,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    Column {
                        if (playbackState.currentTrack != null) {
                            MiniPlayerBar(
                                playbackState = playbackState,
                                onExpandClick = { showNowPlaying = true },
                                onPlayPauseClick = { viewModel.playerController.togglePlayPause() },
                                onSkipNextClick = { viewModel.playerController.skipNext() }
                            )
                        }
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            MainTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = {
                                        if (tab == MainTab.EXPLORE && currentTab != MainTab.EXPLORE) {
                                            exploreInitialSection = ExploreSection.SEARCH
                                        }
                                        currentTab = tab
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = { Text(tab.label) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                    ),
                                    modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                when (currentTab) {
                    MainTab.HOME -> HomeScreen(
                        discovery = discovery,
                        recentlyPlayed = recentlyPlayed,
                        localCount = localTracks.size,
                        insights = insights,
                        currentTrackId = playbackState.currentTrack?.id,
                        downloadProgress = downloadProgress,
                        onGenreSelect = { viewModel.loadTrending(it) },
                        onPlayTracks = { list, idx -> viewModel.playTrackList(list, idx) },
                        onTrackMoreClick = { optionsTrack = it },
                        onPlayRadio = { viewModel.playRadioStation(it) },
                        onOpenEqualizer = { showEqualizer = true },
                        onOpenSettings = { showSettings = true },
                        onOpenSongFinder = {
                            exploreInitialSection = ExploreSection.RECOGNIZE
                            currentTab = MainTab.EXPLORE
                        },
                        onOpenMixLab = { currentTab = MainTab.MIX_LAB },
                        onOpenRadioHub = {
                            exploreInitialSection = ExploreSection.RADIO
                            currentTab = MainTab.EXPLORE
                        },
                        contentPadding = innerPadding
                    )

                    MainTab.EXPLORE -> ExploreScreen(
                        initialSection = exploreInitialSection,
                        discovery = discovery,
                        localLibraryTracks = allTracks,
                        currentTrackId = playbackState.currentTrack?.id,
                        downloadProgress = downloadProgress,
                        onSearchQueryChange = { viewModel.onSearchQueryChange(it) },
                        onPlayTracks = { list, idx -> viewModel.playTrackList(list, idx) },
                        onTrackMoreClick = { optionsTrack = it },
                        onFilterRadio = { q, c, t -> viewModel.filterRadio(q, c, t) },
                        onPlayRadio = { viewModel.playRadioStation(it) },
                        onSetRecognizing = { viewModel.setRecognizingState(it) },
                        onMatchRecognizedPhrase = { viewModel.matchRecognizedPhrase(it) },
                        contentPadding = innerPadding
                    )

                    MainTab.LIBRARY -> LibraryScreen(
                        allTracks = allTracks,
                        localTracks = localTracks,
                        offlineTracks = offlineTracks,
                        favoriteTracks = favoriteTracks,
                        playlists = playlists,
                        currentTrackId = playbackState.currentTrack?.id,
                        downloadProgress = downloadProgress,
                        observePlaylistTracks = { viewModel.observePlaylistTracks(it) },
                        onPlayTracks = { list, idx -> viewModel.playTrackList(list, idx) },
                        onTrackMoreClick = { optionsTrack = it },
                        onImportAudioUris = { viewModel.importAudioFiles(it) },
                        onScanDeviceMusic = { viewModel.scanDeviceLibrary() },
                        onCreatePlaylistClick = { showCreatePlaylistDialog = true },
                        onDeletePlaylist = { viewModel.deletePlaylist(it) },
                        onRemoveFromPlaylist = { plId, trId -> viewModel.removeTrackFromPlaylist(plId, trId) },
                        contentPadding = innerPadding
                    )

                    MainTab.MIX_LAB -> MixLabScreen(
                        insights = insights,
                        dsp = settings.dsp,
                        mixTracks = mixLabTracks,
                        isBuildingMix = isBuildingMix,
                        currentTrackId = playbackState.currentTrack?.id,
                        downloadProgress = downloadProgress,
                        onBuildMix = { moods, incLocal, incOnline ->
                            viewModel.buildSmartMix(moods, incLocal, incOnline)
                        },
                        onPlayTracks = { list, idx -> viewModel.playTrackList(list, idx) },
                        onTrackMoreClick = { optionsTrack = it },
                        onOpenEqualizer = { showEqualizer = true },
                        contentPadding = innerPadding
                    )
                }
            }

            // Full-Screen Now Playing Overlay
            AnimatedVisibility(
                visible = showNowPlaying && playbackState.currentTrack != null,
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
            ) {
                val activeTrack = playbackState.currentTrack
                NowPlayingScreen(
                    playbackState = playbackState,
                    settings = settings,
                    lyricsState = lyricsState,
                    downloadProgress = activeTrack?.let { downloadProgress[it.id] },
                    onClose = { showNowPlaying = false },
                    onPlayPause = { viewModel.playerController.togglePlayPause() },
                    onSeekTo = { viewModel.playerController.seekTo(it) },
                    onSkipNext = { viewModel.playerController.skipNext() },
                    onSkipPrevious = { viewModel.playerController.skipPrevious() },
                    onToggleShuffle = { viewModel.playerController.toggleShuffle() },
                    onCycleRepeat = { viewModel.playerController.cycleRepeatMode() },
                    onToggleFavorite = { viewModel.toggleFavorite(it) },
                    onDownloadTrack = { viewModel.downloadTrack(it) },
                    onAddToPlaylist = { playlistTargetTrack = it },
                    onOpenEqualizer = { showEqualizer = true },
                    onCycleDeckStyle = { viewModel.setDeckStyle(it) },
                    onSetPlaybackSpeed = { viewModel.playerController.setPlaybackSpeed(it) },
                    onSetSleepTimer = { viewModel.playerController.startSleepTimer(it) },
                    onSleepAfterTrack = { viewModel.playerController.setSleepAfterCurrentTrack() },
                    onSkipToQueueIndex = { viewModel.playerController.skipToQueueIndex(it) },
                    onMoveQueueItem = { from, to -> viewModel.playerController.moveQueueItem(from, to) },
                    onRemoveFromQueue = { viewModel.playerController.removeFromQueue(it) },
                    onSaveQueueAsPlaylist = { viewModel.saveCurrentQueueAsPlaylist(it) },
                    onClearQueue = {
                        viewModel.playerController.clearQueue()
                        showNowPlaying = false
                    },
                    onAdjustLyricsOffset = { viewModel.adjustLyricsOffset(it) },
                    onResetLyricsOffset = { viewModel.resetLyricsOffset() },
                    onToggleRomanize = { viewModel.setRomanizeLyrics(it) },
                    onImportCustomLrc = { trId, raw -> viewModel.importCustomLrc(trId, raw) }
                )
            }

            // Full-Screen Equalizer & AutoEQ Overlay
            AnimatedVisibility(
                visible = showEqualizer,
                enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut()
            ) {
                EqualizerScreen(
                    dsp = settings.dsp,
                    customPresets = customEqPresets,
                    onClose = { showEqualizer = false },
                    onSetEqEnabled = { viewModel.setEqEnabled(it) },
                    onUpdateBand = { idx, gain -> viewModel.updateEqBand(idx, gain) },
                    onApplyProfile = { viewModel.applyAutoEqProfile(it) },
                    onSetPreamp = { viewModel.setPreamp(it) },
                    onSetBassBoost = { viewModel.setBassBoost(it) },
                    onSetVirtualizer = { viewModel.setVirtualizer(it) },
                    onSetLoudnessNorm = { viewModel.setLoudnessNormalization(it) },
                    onSetGapless = { viewModel.setGaplessPlayback(it) },
                    onSetCrossfade = { viewModel.setCrossfadeSeconds(it) },
                    onResetFlat = { viewModel.resetEqToFlat() },
                    onSaveCustomPreset = { viewModel.saveCustomEqPreset(it) }
                )
            }

            // Full-Screen Settings Overlay
            AnimatedVisibility(
                visible = showSettings,
                enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut()
            ) {
                SettingsScreen(
                    settings = settings,
                    onClose = { showSettings = false },
                    onSetThemeMode = { viewModel.setThemeMode(it) },
                    onSetDynamicColor = { viewModel.setDynamicColor(it) },
                    onSetDeckStyle = { viewModel.setDeckStyle(it) },
                    onSetGlassBlur = { viewModel.setGlassBlur(it) },
                    onSetVisualizer = { viewModel.setVisualizer(it) },
                    onOpenEqualizer = {
                        showSettings = false
                        showEqualizer = true
                    },
                    onClearHistory = { viewModel.clearPlayHistory() },
                    onClearLyricsCache = { viewModel.clearLyricsCache() }
                )
            }
        }

        // Global Track Options Bottom Sheet
        optionsTrack?.let { track ->
            TrackOptionsSheet(
                track = track,
                isFavorite = favoriteIds.contains(track.id) || track.isFavorite,
                isDownloaded = offlineIds.contains(track.id) || track.source == TrackSource.DOWNLOADED,
                onDismiss = { optionsTrack = null },
                onPlayNext = {
                    viewModel.playerController.playNext(track)
                    viewModel.showMessage("Queued \"${track.title}\" to play next")
                },
                onAddToQueue = {
                    viewModel.playerController.addToQueue(track)
                    viewModel.showMessage("Added \"${track.title}\" to Up Next")
                },
                onToggleFavorite = { viewModel.toggleFavorite(track) },
                onAddToPlaylist = { playlistTargetTrack = track },
                onDownload = { viewModel.downloadTrack(track) }
            )
        }

        // Add to Playlist Dialog
        playlistTargetTrack?.let { track ->
            AddToPlaylistDialog(
                track = track,
                playlists = playlists,
                onDismiss = { playlistTargetTrack = null },
                onSelectPlaylist = { plId -> viewModel.addTrackToPlaylist(plId, track) },
                onCreateNew = { showCreatePlaylistDialog = true }
            )
        }

        // Create New Playlist Dialog
        if (showCreatePlaylistDialog) {
            CreatePlaylistDialog(
                onDismiss = { showCreatePlaylistDialog = false },
                onCreate = { name, desc -> viewModel.createPlaylist(name, desc) }
            )
        }
    }
}
