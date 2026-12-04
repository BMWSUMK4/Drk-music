package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.model.RadioStation
import com.example.data.model.Track
import com.example.ui.DiscoveryUiState
import com.example.ui.components.SectionHeader
import com.example.ui.components.TrackArtwork
import com.example.ui.components.TrackRowItem
import com.example.ui.theme.AcousticCyan
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.SignalRose
import com.example.ui.theme.VinylAmber

enum class ExploreSection(val label: String) {
    SEARCH("Discover"),
    RADIO("Live Radio"),
    RECOGNIZE("Song Finder")
}

private val radioTags = listOf("All", "lofi", "jazz", "electronic", "pop", "rock", "classical", "ambient", "hiphop", "chill")
private val radioCountries = listOf("All", "United States", "United Kingdom", "Japan", "Germany", "France", "India", "Canada", "Brazil")

@Composable
fun ExploreScreen(
    initialSection: ExploreSection = ExploreSection.SEARCH,
    discovery: DiscoveryUiState,
    localLibraryTracks: List<Track>,
    currentTrackId: String?,
    downloadProgress: Map<String, Float>,
    onSearchQueryChange: (String) -> Unit,
    onPlayTracks: (List<Track>, Int) -> Unit,
    onTrackMoreClick: (Track) -> Unit,
    onFilterRadio: (String, String, String) -> Unit,
    onPlayRadio: (RadioStation) -> Unit,
    onSetRecognizing: (Boolean) -> Unit,
    onMatchRecognizedPhrase: (String) -> Unit,
    contentPadding: PaddingValues
) {
    var activeSection by remember(initialSection) { mutableStateOf(initialSection) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = contentPadding.calculateTopPadding())
            .testTag("explore_screen")
    ) {
        // Section Switcher
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            ExploreSection.entries.forEachIndexed { idx, section ->
                SegmentedButton(
                    selected = activeSection == section,
                    onClick = { activeSection = section },
                    shape = SegmentedButtonDefaults.itemShape(idx, ExploreSection.entries.size),
                    modifier = Modifier.testTag("explore_tab_${section.name.lowercase()}")
                ) {
                    Text(section.label, style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        when (activeSection) {
            ExploreSection.SEARCH -> UnifiedDiscoverySearchPane(
                discovery = discovery,
                localLibraryTracks = localLibraryTracks,
                currentTrackId = currentTrackId,
                downloadProgress = downloadProgress,
                onSearchQueryChange = onSearchQueryChange,
                onPlayTracks = onPlayTracks,
                onTrackMoreClick = onTrackMoreClick,
                bottomPadding = contentPadding.calculateBottomPadding()
            )
            ExploreSection.RADIO -> LiveRadioPane(
                discovery = discovery,
                currentTrackId = currentTrackId,
                onFilterRadio = onFilterRadio,
                onPlayRadio = onPlayRadio,
                bottomPadding = contentPadding.calculateBottomPadding()
            )
            ExploreSection.RECOGNIZE -> SongFinderPane(
                discovery = discovery,
                currentTrackId = currentTrackId,
                downloadProgress = downloadProgress,
                onSetRecognizing = onSetRecognizing,
                onMatchRecognizedPhrase = onMatchRecognizedPhrase,
                onPlayTracks = onPlayTracks,
                onTrackMoreClick = onTrackMoreClick,
                bottomPadding = contentPadding.calculateBottomPadding()
            )
        }
    }
}

@Composable
private fun UnifiedDiscoverySearchPane(
    discovery: DiscoveryUiState,
    localLibraryTracks: List<Track>,
    currentTrackId: String?,
    downloadProgress: Map<String, Float>,
    onSearchQueryChange: (String) -> Unit,
    onPlayTracks: (List<Track>, Int) -> Unit,
    onTrackMoreClick: (Track) -> Unit,
    bottomPadding: androidx.compose.ui.unit.Dp
) {
    val localMatches = remember(discovery.searchQuery, localLibraryTracks) {
        if (discovery.searchQuery.isBlank()) emptyList()
        else {
            val q = discovery.searchQuery.trim().lowercase()
            localLibraryTracks.filter {
                it.title.lowercase().contains(q) ||
                    it.artist.lowercase().contains(q) ||
                    it.album.lowercase().contains(q)
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = bottomPadding + 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            OutlinedTextField(
                value = discovery.searchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = { Text("Search songs, artists, moods or local files...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "Search") },
                trailingIcon = {
                    if (discovery.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchQueryChange("") }) {
                            Icon(Icons.Filled.Clear, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ElectricViolet,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .testTag("explore_search_input")
            )
        }

        if (discovery.searchQuery.isBlank()) {
            item {
                SectionHeader(
                    title = "Moods & Editorial Collections",
                    subtitle = "Tap any vibe to explore playable tracks"
                )
            }
            item {
                val moods = listOf(
                    "Deep Focus" to ElectricViolet,
                    "Midnight Lo-Fi" to AcousticCyan,
                    "Workout Energy" to SignalRose,
                    "Synthwave Drive" to VinylAmber,
                    "Acoustic Chill" to Color(0xFF34D399),
                    "Late Night Jazz" to Color(0xFF60A5FA)
                )
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    moods.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            pair.forEach { (moodName, accent) ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(74.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(
                                            Brush.linearGradient(
                                                listOf(
                                                    accent.copy(alpha = 0.28f),
                                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                                )
                                            )
                                        )
                                        .border(
                                            1.dp,
                                            accent.copy(alpha = 0.45f),
                                            RoundedCornerShape(16.dp)
                                        )
                                        .clickable { onSearchQueryChange(moodName) }
                                        .padding(14.dp),
                                    contentAlignment = Alignment.BottomStart
                                ) {
                                    Text(
                                        text = moodName,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            if (localMatches.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = "In Your Local & Offline Library",
                        subtitle = "${localMatches.size} match(es)"
                    )
                }
                itemsIndexed(localMatches, key = { _, t -> "loc_search_${t.id}" }) { index, track ->
                    TrackRowItem(
                        track = track,
                        isPlayingCurrent = track.id == currentTrackId,
                        downloadProgress = downloadProgress[track.id],
                        onClick = { onPlayTracks(localMatches, index) },
                        onMoreClick = { onTrackMoreClick(track) },
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                }
            }

            item {
                SectionHeader(
                    title = "Online Streaming Results",
                    subtitle = "Audius full tracks & global catalog"
                )
            }

            if (discovery.isSearching) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = AcousticCyan)
                    }
                }
            } else if (discovery.onlineSearchResults.isEmpty()) {
                item {
                    Text(
                        text = "No online tracks found for \"${discovery.searchQuery}\".",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                    )
                }
            } else {
                itemsIndexed(discovery.onlineSearchResults, key = { _, t -> "search_${t.id}" }) { index, track ->
                    TrackRowItem(
                        track = track,
                        isPlayingCurrent = track.id == currentTrackId,
                        downloadProgress = downloadProgress[track.id],
                        onClick = { onPlayTracks(discovery.onlineSearchResults, index) },
                        onMoreClick = { onTrackMoreClick(track) },
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun LiveRadioPane(
    discovery: DiscoveryUiState,
    currentTrackId: String?,
    onFilterRadio: (String, String, String) -> Unit,
    onPlayRadio: (RadioStation) -> Unit,
    bottomPadding: androidx.compose.ui.unit.Dp
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = bottomPadding + 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .height(130.dp)
                    .clip(RoundedCornerShape(20.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_radio_banner_1796378090944),
                    contentDescription = "Live Global Radio Waves",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(listOf(Color(0x55000000), Color(0xDD0A0B0F)))
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(16.dp)
                ) {
                    Text("Live Global Radio", style = MaterialTheme.typography.headlineMedium, color = Color.White)
                    Text(
                        "Stream thousands of live stations by genre & country",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFD0D7EC)
                    )
                }
            }
        }

        item {
            OutlinedTextField(
                value = discovery.radioQuery,
                onValueChange = { onFilterRadio(it, discovery.selectedRadioCountry, discovery.selectedRadioTag) },
                placeholder = { Text("Search station name (e.g. Lofi, BBC, Groove)...") },
                leadingIcon = { Icon(Icons.Filled.Radio, contentDescription = null, tint = SignalRose) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .testTag("radio_search_input")
            )
        }

        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(radioTags) { tag ->
                    FilterChip(
                        selected = discovery.selectedRadioTag == tag,
                        onClick = { onFilterRadio(discovery.radioQuery, discovery.selectedRadioCountry, tag) },
                        label = { Text(tag.replaceFirstChar { it.uppercase() }) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SignalRose.copy(alpha = 0.2f),
                            selectedLabelColor = SignalRose
                        )
                    )
                }
            }
        }

        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(radioCountries) { country ->
                    FilterChip(
                        selected = discovery.selectedRadioCountry == country,
                        onClick = { onFilterRadio(discovery.radioQuery, country, discovery.selectedRadioTag) },
                        label = { Text(country) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AcousticCyan.copy(alpha = 0.2f),
                            selectedLabelColor = AcousticCyan
                        )
                    )
                }
            }
        }

        if (discovery.isLoadingRadio) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = SignalRose)
                }
            }
        } else {
            items(discovery.radioStations, key = { "rad_${it.id}" }) { station ->
                val isPlayingThis = currentTrackId == "radio_${station.id}"
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onPlayRadio(station) },
                    color = if (isPlayingThis) SignalRose.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainer
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TrackArtwork(
                            artworkUrl = station.faviconUrl,
                            contentDescription = station.name,
                            size = 48.dp,
                            shape = CircleShape
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = station.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = if (isPlayingThis) SignalRose else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = listOfNotNull(
                                    station.country.takeIf { it.isNotBlank() },
                                    station.tags.take(2).joinToString(" · ").takeIf { it.isNotBlank() }
                                ).joinToString(" · "),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "${station.bitrate}k",
                                style = MaterialTheme.typography.labelMedium,
                                color = AcousticCyan
                            )
                            Text(
                                text = station.codec,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SongFinderPane(
    discovery: DiscoveryUiState,
    currentTrackId: String?,
    downloadProgress: Map<String, Float>,
    onSetRecognizing: (Boolean) -> Unit,
    onMatchRecognizedPhrase: (String) -> Unit,
    onPlayTracks: (List<Track>, Int) -> Unit,
    onTrackMoreClick: (Track) -> Unit,
    bottomPadding: androidx.compose.ui.unit.Dp
) {
    val context = LocalContext.current
    var statusText by remember { mutableStateOf("Tap the acoustic pulse button and sing, speak, or hold up a song's lyrics") }
    var manualPhrase by remember { mutableStateOf("") }
    var isListeningMic by remember { mutableStateOf(false) }

    val speechRecognizer = remember {
        if (SpeechRecognizer.isRecognitionAvailable(context)) {
            SpeechRecognizer.createSpeechRecognizer(context)
        } else null
    }

    DisposableEffect(speechRecognizer) {
        speechRecognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                isListeningMic = true
                onSetRecognizing(true)
                statusText = "Listening via microphone... speak or sing lyrics clearly"
            }

            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {
                isListeningMic = false
                statusText = "Matching lyrics against LRCLIB & streaming catalog..."
            }

            override fun onError(error: Int) {
                isListeningMic = false
                onSetRecognizing(false)
                statusText = "Could not capture clear audio. Try again or enter a lyric line below."
            }

            override fun onResults(results: Bundle?) {
                isListeningMic = false
                val spoken = results
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                if (!spoken.isNullOrBlank()) {
                    manualPhrase = spoken
                    statusText = "Heard: \"$spoken\""
                    onMatchRecognizedPhrase(spoken)
                } else {
                    onSetRecognizing(false)
                    statusText = "Didn't catch any lyrics. Tap to retry."
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val partial = partialResults
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                if (!partial.isNullOrBlank()) {
                    statusText = "Hearing: \"$partial\"..."
                }
            }

            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        onDispose {
            runCatching { speechRecognizer?.destroy() }
        }
    }

    fun startMicRecognition() {
        val sr = speechRecognizer
        if (sr == null) {
            statusText = "Device speech recognizer unavailable — type a lyric phrase below to identify tracks."
            return
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
        }
        sr.startListening(intent)
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) startMicRecognition()
        else statusText = "Microphone permission denied. You can still type lyrics below to identify songs."
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = bottomPadding + 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "Acoustic Song Finder",
                    style = MaterialTheme.typography.headlineMedium
                )
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                Box(
                    modifier = Modifier.size(164.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (isListeningMic || discovery.isRecognizing) {
                        val pulseTransition = rememberInfiniteTransition(label = "song_finder_pulse")
                        val pulseScale by pulseTransition.animateFloat(
                            initialValue = 1f,
                            targetValue = 1.24f,
                            animationSpec = infiniteRepeatable(
                                animation = tween(900, easing = LinearEasing),
                                repeatMode = RepeatMode.Reverse
                            ),
                            label = "pulse_scale"
                        )
                        Box(
                            modifier = Modifier
                                .size(152.dp)
                                .scale(pulseScale)
                                .clip(CircleShape)
                                .background(ElectricViolet.copy(alpha = 0.22f))
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(116.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(listOf(ElectricViolet, AcousticCyan))
                            )
                            .clickable {
                                if (isListeningMic) {
                                    speechRecognizer?.stopListening()
                                    isListeningMic = false
                                    onSetRecognizing(false)
                                } else {
                                    val granted = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.RECORD_AUDIO
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (granted) startMicRecognition()
                                    else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            }
                            .testTag("song_finder_mic_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isListeningMic) Icons.Filled.GraphicEq else Icons.Filled.Mic,
                            contentDescription = "Listen to identify song",
                            tint = Color.White,
                            modifier = Modifier.size(46.dp)
                        )
                    }
                }

                // Direct Lyric Phrase Identifier
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = manualPhrase,
                        onValueChange = { manualPhrase = it },
                        placeholder = { Text("Or enter heard lyrics / chorus...") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = { onMatchRecognizedPhrase(manualPhrase) },
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricViolet),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.height(54.dp)
                    ) {
                        Text("Match")
                    }
                }
            }
        }

        if (discovery.recognitionMatches.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Matched Tracks",
                    subtitle = "Found via LRCLIB lyric matching"
                )
            }
            itemsIndexed(discovery.recognitionMatches, key = { _, t -> "rec_${t.id}" }) { index, track ->
                TrackRowItem(
                    track = track,
                    isPlayingCurrent = track.id == currentTrackId,
                    downloadProgress = downloadProgress[track.id],
                    onClick = { onPlayTracks(discovery.recognitionMatches, index) },
                    onMoreClick = { onTrackMoreClick(track) },
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
            }
        }
    }
}
