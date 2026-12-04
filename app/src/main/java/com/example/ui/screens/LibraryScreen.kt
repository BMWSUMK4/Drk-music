package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.Playlist
import com.example.data.model.Track
import com.example.ui.components.TrackRowItem
import com.example.ui.theme.AcousticCyan
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.SignalEmerald
import com.example.ui.theme.SignalRose
import kotlinx.coroutines.flow.Flow

enum class LibraryFilter(val label: String) {
    ALL("All Unified"),
    LOCAL("Local Files"),
    OFFLINE("Downloads"),
    FAVORITES("Favorites"),
    PLAYLISTS("Playlists"),
    ARTISTS("Artists")
}

@Composable
fun LibraryScreen(
    allTracks: List<Track>,
    localTracks: List<Track>,
    offlineTracks: List<Track>,
    favoriteTracks: List<Track>,
    playlists: List<Playlist>,
    currentTrackId: String?,
    downloadProgress: Map<String, Float>,
    observePlaylistTracks: (Long) -> Flow<List<Track>>,
    onPlayTracks: (List<Track>, Int) -> Unit,
    onTrackMoreClick: (Track) -> Unit,
    onImportAudioUris: (List<Uri>) -> Unit,
    onScanDeviceMusic: () -> Unit,
    onCreatePlaylistClick: () -> Unit,
    onDeletePlaylist: (Long) -> Unit,
    onRemoveFromPlaylist: (Long, String) -> Unit,
    contentPadding: PaddingValues
) {
    val context = LocalContext.current
    var selectedFilter by remember { mutableStateOf(LibraryFilter.ALL) }
    var openPlaylist by remember { mutableStateOf<Playlist?>(null) }

    // Zero-permission SAF multi-audio file picker
    val safPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) onImportAudioUris(uris)
    }

    // Android 13+ READ_MEDIA_AUDIO runtime permission for MediaStore device scan
    val audioPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) onScanDeviceMusic()
    }

    if (openPlaylist != null) {
        val activePlaylist = openPlaylist!!
        BackHandler { openPlaylist = null }
        val playlistTracks by remember(activePlaylist.id) {
            observePlaylistTracks(activePlaylist.id)
        }.collectAsStateWithLifecycle(initialValue = emptyList())

        PlaylistDetailPane(
            playlist = activePlaylist,
            tracks = playlistTracks,
            currentTrackId = currentTrackId,
            downloadProgress = downloadProgress,
            onBack = { openPlaylist = null },
            onPlayAll = { if (playlistTracks.isNotEmpty()) onPlayTracks(playlistTracks, 0) },
            onShuffleAll = { if (playlistTracks.isNotEmpty()) onPlayTracks(playlistTracks.shuffled(), 0) },
            onPlayTrack = { idx -> onPlayTracks(playlistTracks, idx) },
            onTrackMoreClick = onTrackMoreClick,
            onRemoveTrack = { trackId -> onRemoveFromPlaylist(activePlaylist.id, trackId) },
            onDeletePlaylist = {
                onDeletePlaylist(activePlaylist.id)
                openPlaylist = null
            },
            contentPadding = contentPadding
        )
        return
    }

    val displayedTracks = when (selectedFilter) {
        LibraryFilter.ALL -> allTracks
        LibraryFilter.LOCAL -> localTracks
        LibraryFilter.OFFLINE -> offlineTracks
        LibraryFilter.FAVORITES -> favoriteTracks
        else -> emptyList()
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("library_screen"),
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding() + 8.dp,
            bottom = contentPadding.calculateBottomPadding() + 16.dp
        ),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Unified Library", style = MaterialTheme.typography.headlineLarge)
                    Text(
                        "${allTracks.size} tracks · ${playlists.size} playlists · Local & Cloud",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onCreatePlaylistClick,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer)
                        .testTag("library_new_playlist_btn")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = "New Playlist",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // Local Import & Device Scan Controls
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilledTonalButton(
                    onClick = { safPickerLauncher.launch(arrayOf("audio/*")) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("import_audio_btn"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Filled.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Import Audio", maxLines = 1)
                }

                FilledTonalButton(
                    onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            val granted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.READ_MEDIA_AUDIO
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) onScanDeviceMusic()
                            else audioPermLauncher.launch(Manifest.permission.READ_MEDIA_AUDIO)
                        } else {
                            // Use zero-permission SAF picker on Android <= 12 per Play Policy
                            safPickerLauncher.launch(arrayOf("audio/*"))
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("scan_device_btn"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Scan Device", maxLines = 1)
                }
            }
        }

        // Filter Chips
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(LibraryFilter.entries) { filter ->
                    FilterChip(
                        selected = selectedFilter == filter,
                        onClick = { selectedFilter = filter },
                        label = { Text(filter.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.primary
                        )
                    )
                }
            }
        }

        when (selectedFilter) {
            LibraryFilter.PLAYLISTS -> {
                if (playlists.isEmpty()) {
                    item {
                        EmptyLibraryCard(
                            title = "No Unified Playlists Yet",
                            subtitle = "Create a playlist to combine local MP3/FLAC files and online streaming tracks side by side.",
                            actionLabel = "Create Playlist",
                            onAction = onCreatePlaylistClick
                        )
                    }
                } else {
                    items(playlists, key = { "pl_${it.id}" }) { playlist ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { openPlaylist = playlist },
                            color = MaterialTheme.colorScheme.surfaceContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(54.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            Brush.linearGradient(listOf(ElectricViolet, AcousticCyan))
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.QueueMusic,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(playlist.name, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = "${playlist.trackCount} tracks" +
                                            if (playlist.description.isNotBlank()) " · ${playlist.description}" else "",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(onClick = { onDeletePlaylist(playlist.id) }) {
                                    Icon(
                                        Icons.Filled.Delete,
                                        contentDescription = "Delete playlist",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            LibraryFilter.ARTISTS -> {
                val artistGroups = allTracks.groupBy { it.artist }.entries.sortedByDescending { it.value.size }
                if (artistGroups.isEmpty()) {
                    item {
                        EmptyLibraryCard(
                            title = "No Artists Indexed",
                            subtitle = "Save tracks from Explore or import local music to browse by artist.",
                            actionLabel = "Import Local Audio",
                            onAction = { safPickerLauncher.launch(arrayOf("audio/*")) }
                        )
                    }
                } else {
                    items(artistGroups, key = { "art_${it.key}" }) { (artist, tracks) ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onPlayTracks(tracks, 0) },
                            color = MaterialTheme.colorScheme.surfaceContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Filled.Person,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(artist, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "${tracks.size} track(s) in library",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Icon(
                                    Icons.Filled.PlayArrow,
                                    contentDescription = "Play artist",
                                    tint = AcousticCyan
                                )
                            }
                        }
                    }
                }
            }

            else -> {
                if (displayedTracks.isEmpty()) {
                    item {
                        EmptyLibraryCard(
                            title = when (selectedFilter) {
                                LibraryFilter.LOCAL -> "No Local Files Yet"
                                LibraryFilter.OFFLINE -> "No Portable Downloads Yet"
                                LibraryFilter.FAVORITES -> "No Favorite Tracks Yet"
                                else -> "Your Unified Library Awaits"
                            },
                            subtitle = "Import local device audio, download streams offline, or heart tracks in Explore — they all play seamlessly in one queue.",
                            actionLabel = "Import Audio Files",
                            onAction = { safPickerLauncher.launch(arrayOf("audio/*")) }
                        )
                    }
                } else {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { onPlayTracks(displayedTracks, 0) },
                                colors = ButtonDefaults.buttonColors(containerColor = ElectricViolet),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Play All")
                            }
                            FilledTonalButton(
                                onClick = { onPlayTracks(displayedTracks.shuffled(), 0) },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.Shuffle, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Shuffle")
                            }
                        }
                    }

                    itemsIndexed(displayedTracks, key = { _, t -> "lib_${selectedFilter.name}_${t.id}" }) { index, track ->
                        TrackRowItem(
                            track = track,
                            isPlayingCurrent = track.id == currentTrackId,
                            downloadProgress = downloadProgress[track.id],
                            onClick = { onPlayTracks(displayedTracks, index) },
                            onMoreClick = { onTrackMoreClick(track) },
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlaylistDetailPane(
    playlist: Playlist,
    tracks: List<Track>,
    currentTrackId: String?,
    downloadProgress: Map<String, Float>,
    onBack: () -> Unit,
    onPlayAll: () -> Unit,
    onShuffleAll: () -> Unit,
    onPlayTrack: (Int) -> Unit,
    onTrackMoreClick: (Track) -> Unit,
    onRemoveTrack: (String) -> Unit,
    onDeletePlaylist: () -> Unit,
    contentPadding: PaddingValues
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding() + 8.dp,
            bottom = contentPadding.calculateBottomPadding() + 16.dp
        ),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to Library")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(playlist.name, style = MaterialTheme.typography.headlineMedium)
                    Text(
                        "${tracks.size} unified tracks",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDeletePlaylist) {
                    Icon(Icons.Filled.Delete, contentDescription = "Delete playlist", tint = SignalRose)
                }
            }
        }

        if (tracks.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onPlayAll,
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricViolet),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Play All")
                    }
                    FilledTonalButton(
                        onClick = onShuffleAll,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.Shuffle, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Shuffle")
                    }
                }
            }

            itemsIndexed(tracks, key = { _, t -> "pl_tr_${t.id}" }) { index, track ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        TrackRowItem(
                            track = track,
                            isPlayingCurrent = track.id == currentTrackId,
                            downloadProgress = downloadProgress[track.id],
                            onClick = { onPlayTrack(index) },
                            onMoreClick = { onTrackMoreClick(track) }
                        )
                    }
                    IconButton(onClick = { onRemoveTrack(track.id) }) {
                        Icon(
                            Icons.Filled.Delete,
                            contentDescription = "Remove from playlist",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        } else {
            item {
                Text(
                    text = "This playlist is empty. Tap the menu (⋮) on any local or online track to add it here.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(24.dp),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun EmptyLibraryCard(
    title: String,
    subtitle: String,
    actionLabel: String,
    onAction: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(SignalEmerald.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.LibraryMusic,
                    contentDescription = null,
                    tint = SignalEmerald,
                    modifier = Modifier.size(28.dp)
                )
            }
            Text(title, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = onAction,
                colors = ButtonDefaults.buttonColors(containerColor = ElectricViolet),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(actionLabel)
            }
        }
    }
}
