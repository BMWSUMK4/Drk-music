package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.LevyraRepository
import com.example.data.local.AutoEqCatalog
import com.example.data.local.LevyraDatabase
import com.example.data.local.LocalAudioScanner
import com.example.data.local.SettingsStore
import com.example.data.model.AppSettings
import com.example.data.model.AutoEqProfile
import com.example.data.model.ListeningInsights
import com.example.data.model.LyricsData
import com.example.data.model.PlayerDeckStyle
import com.example.data.model.Playlist
import com.example.data.model.RadioStation
import com.example.data.model.Track
import com.example.data.remote.MusicApiClient
import com.example.player.LevyraPlayerController
import com.example.player.PlaybackUiState
import com.example.ui.theme.AppThemeMode
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DiscoveryUiState(
    val selectedGenre: String = "All",
    val trendingTracks: List<Track> = emptyList(),
    val isLoadingTrending: Boolean = false,
    val searchQuery: String = "",
    val onlineSearchResults: List<Track> = emptyList(),
    val isSearching: Boolean = false,
    val radioStations: List<RadioStation> = emptyList(),
    val isLoadingRadio: Boolean = false,
    val selectedRadioTag: String = "All",
    val selectedRadioCountry: String = "All",
    val radioQuery: String = "",
    val recognizedPhrase: String = "",
    val recognitionMatches: List<Track> = emptyList(),
    val isRecognizing: Boolean = false
)

data class LyricsUiState(
    val isLoading: Boolean = false,
    val lyrics: LyricsData? = null,
    val error: String? = null
)

class LevyraViewModel(application: Application) : AndroidViewModel(application) {

    private val database = LevyraDatabase.getInstance(application)
    private val settingsStore = SettingsStore(application)
    private val apiClient = MusicApiClient()
    private val localScanner = LocalAudioScanner(application)

    val repository = LevyraRepository(
        context = application,
        dao = database.levyraDao(),
        settingsStore = settingsStore,
        apiClient = apiClient,
        localScanner = localScanner
    )

    val playerController = LevyraPlayerController(application) { track, listenedMs ->
        viewModelScope.launch {
            repository.recordTrackPlay(track, listenedMs)
        }
    }

    val playbackState: StateFlow<PlaybackUiState> = playerController.state

    val settings: StateFlow<AppSettings> = repository.settings.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        AppSettings()
    )

    val allLibraryTracks: StateFlow<List<Track>> = repository.allLibraryTracks.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList()
    )

    val favoriteTracks: StateFlow<List<Track>> = repository.favoriteTracks.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList()
    )

    val localTracks: StateFlow<List<Track>> = repository.localTracks.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList()
    )

    val offlineTracks: StateFlow<List<Track>> = repository.offlineTracks.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList()
    )

    val recentlyPlayed: StateFlow<List<Track>> = repository.recentlyPlayedTracks.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList()
    )

    val playlists: StateFlow<List<Playlist>> = repository.playlists.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList()
    )

    val customEqPresets: StateFlow<List<AutoEqProfile>> = repository.customEqPresets.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList()
    )

    val insights: StateFlow<ListeningInsights> = repository.listeningInsights.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), ListeningInsights()
    )

    private val _discovery = MutableStateFlow(DiscoveryUiState())
    val discovery: StateFlow<DiscoveryUiState> = _discovery.asStateFlow()

    private val _lyricsState = MutableStateFlow(LyricsUiState())
    val lyricsState: StateFlow<LyricsUiState> = _lyricsState.asStateFlow()

    private val _downloadProgress = MutableStateFlow<Map<String, Float>>(emptyMap())
    val downloadProgress: StateFlow<Map<String, Float>> = _downloadProgress.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _mixLabTracks = MutableStateFlow<List<Track>>(emptyList())
    val mixLabTracks: StateFlow<List<Track>> = _mixLabTracks.asStateFlow()

    private val _isBuildingMix = MutableStateFlow(false)
    val isBuildingMix: StateFlow<Boolean> = _isBuildingMix.asStateFlow()

    private var searchJob: Job? = null
    private var radioSearchJob: Job? = null
    private var lyricsJob: Job? = null
    private var lastLyricsTrackId: String? = null

    init {
        loadTrending("All")
        loadTopRadio()

        // Sync DSP settings into AudioDspEngine whenever DataStore updates
        viewModelScope.launch {
            repository.settings.collectLatest { appSettings ->
                playerController.applyDspSettings(appSettings.dsp)
            }
        }

        // Automatically fetch synchronized lyrics whenever current track changes
        viewModelScope.launch {
            playbackState.collectLatest { state ->
                val track = state.currentTrack
                if (track != null && !track.isLiveStream && track.id != lastLyricsTrackId) {
                    lastLyricsTrackId = track.id
                    fetchLyrics(track)
                } else if (track == null || track.isLiveStream) {
                    lastLyricsTrackId = null
                    _lyricsState.value = LyricsUiState(
                        isLoading = false,
                        lyrics = null,
                        error = if (track?.isLiveStream == true) "Live radio broadcast" else null
                    )
                }
            }
        }
    }

    fun showMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    fun consumeMessage() {
        _snackbarMessage.value = null
    }

    // Discovery & Charts
    fun loadTrending(genre: String) {
        viewModelScope.launch {
            _discovery.update { it.copy(selectedGenre = genre, isLoadingTrending = true) }
            val tracks = repository.fetchTrendingTracks(if (genre == "All") null else genre, 30)
            _discovery.update {
                it.copy(
                    trendingTracks = tracks,
                    isLoadingTrending = false
                )
            }
        }
    }

    fun onSearchQueryChange(query: String) {
        _discovery.update { it.copy(searchQuery = query) }
        searchJob?.cancel()
        if (query.isBlank()) {
            _discovery.update { it.copy(onlineSearchResults = emptyList(), isSearching = false) }
            return
        }
        searchJob = viewModelScope.launch {
            _discovery.update { it.copy(isSearching = true) }
            delay(300L)
            val results = repository.searchOnlineTracks(query.trim())
            _discovery.update { it.copy(onlineSearchResults = results, isSearching = false) }
        }
    }

    // Live Radio
    fun loadTopRadio() {
        viewModelScope.launch {
            _discovery.update { it.copy(isLoadingRadio = true) }
            val stations = repository.fetchTopRadioStations()
            _discovery.update { it.copy(radioStations = stations, isLoadingRadio = false) }
        }
    }

    fun filterRadio(query: String = _discovery.value.radioQuery, country: String = _discovery.value.selectedRadioCountry, tag: String = _discovery.value.selectedRadioTag) {
        _discovery.update {
            it.copy(
                radioQuery = query,
                selectedRadioCountry = country,
                selectedRadioTag = tag,
                isLoadingRadio = true
            )
        }
        radioSearchJob?.cancel()
        radioSearchJob = viewModelScope.launch {
            if (query.isNotBlank()) delay(300L)
            val stations = if (query.isBlank() && country == "All" && tag == "All") {
                repository.fetchTopRadioStations()
            } else {
                repository.searchRadioStations(
                    query = query,
                    country = country.takeIf { it != "All" },
                    tag = tag.takeIf { it != "All" }
                )
            }
            _discovery.update { it.copy(radioStations = stations, isLoadingRadio = false) }
        }
    }

    fun playRadioStation(station: RadioStation) {
        val track = station.toTrack()
        playerController.playQueue(listOf(track), 0)
        showMessage("Tuning into ${station.name}")
    }

    // Song Recognition (Real speech/lyric capture -> LRCLIB + Audius/iTunes matching)
    fun setRecognizingState(active: Boolean) {
        _discovery.update { it.copy(isRecognizing = active) }
    }

    fun matchRecognizedPhrase(phrase: String) {
        val cleaned = phrase.trim()
        if (cleaned.isBlank()) return
        viewModelScope.launch {
            _discovery.update { it.copy(recognizedPhrase = cleaned, isRecognizing = true) }
            val matches = repository.findTracksBySpokenLyrics(cleaned)
            _discovery.update {
                it.copy(
                    recognitionMatches = matches,
                    isRecognizing = false
                )
            }
            if (matches.isEmpty()) {
                showMessage("No matching songs found for \"$cleaned\"")
            }
        }
    }

    // Playback helpers
    fun playTrackList(tracks: List<Track>, startIndex: Int) {
        val favIds = favoriteTracks.value.map { it.id }.toSet()
        val offlineMap = offlineTracks.value.associateBy { it.id }
        val hydrated = tracks.map { t ->
            val offline = offlineMap[t.id]
            t.copy(
                isFavorite = favIds.contains(t.id) || t.isFavorite,
                localFilePath = offline?.localFilePath ?: t.localFilePath,
                source = offline?.source ?: t.source
            )
        }
        playerController.playQueue(hydrated, startIndex)
    }

    fun toggleFavorite(track: Track) {
        viewModelScope.launch {
            val nowFav = repository.toggleFavorite(track)
            playerController.updateTrackInQueue(track.copy(isFavorite = nowFav))
            showMessage(if (nowFav) "Saved to Favorites" else "Removed from Favorites")
        }
    }

    fun downloadTrack(track: Track) {
        if (track.isLiveStream) {
            showMessage("Live radio streams cannot be downloaded")
            return
        }
        if (_downloadProgress.value.containsKey(track.id)) return
        viewModelScope.launch {
            _downloadProgress.update { it + (track.id to 0.05f) }
            val downloaded = repository.downloadTrackForOffline(track) { progress ->
                _downloadProgress.update { it + (track.id to progress) }
            }
            _downloadProgress.update { it - track.id }
            if (downloaded != null) {
                playerController.updateTrackInQueue(downloaded)
                showMessage("Downloaded \"${track.title}\" for offline playback")
            } else {
                showMessage("Download failed — check network connection")
            }
        }
    }

    // Local Library
    fun scanDeviceLibrary() {
        viewModelScope.launch {
            val found = repository.scanDeviceMusic()
            showMessage(
                if (found.isNotEmpty()) "Indexed ${found.size} local audio tracks"
                else "No local audio files found in MediaStore. Try Import Audio Files."
            )
        }
    }

    fun importAudioFiles(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val imported = repository.importLocalAudioUris(uris)
            showMessage(
                if (imported.isNotEmpty()) "Imported ${imported.size} local track(s) into unified library"
                else "Could not read selected audio files"
            )
        }
    }

    // Playlists
    fun observePlaylistTracks(playlistId: Long): Flow<List<Track>> = repository.observePlaylistTracks(playlistId)

    fun createPlaylist(name: String, description: String = "") {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.createPlaylist(name, description)
            showMessage("Created playlist \"$name\"")
        }
    }

    fun deletePlaylist(playlistId: Long) {
        viewModelScope.launch {
            repository.deletePlaylist(playlistId)
            showMessage("Playlist deleted")
        }
    }

    fun addTrackToPlaylist(playlistId: Long, track: Track) {
        viewModelScope.launch {
            repository.addTrackToPlaylist(playlistId, track)
            showMessage("Added \"${track.title}\" to playlist")
        }
    }

    fun removeTrackFromPlaylist(playlistId: Long, trackId: String) {
        viewModelScope.launch {
            repository.removeTrackFromPlaylist(playlistId, trackId)
        }
    }

    fun saveCurrentQueueAsPlaylist(name: String) {
        val queue = playbackState.value.queue
        if (queue.isEmpty() || name.isBlank()) return
        viewModelScope.launch {
            repository.saveQueueAsPlaylist(name, queue)
            showMessage("Saved ${queue.size} tracks to \"$name\"")
        }
    }

    // Lyrics
    fun fetchLyrics(track: Track) {
        lyricsJob?.cancel()
        lyricsJob = viewModelScope.launch {
            _lyricsState.value = LyricsUiState(isLoading = true)
            val data = repository.getLyricsForTrack(track)
            _lyricsState.value = LyricsUiState(
                isLoading = false,
                lyrics = data,
                error = if (data == null) "No lyrics found on LRCLIB for this track." else null
            )
        }
    }

    fun importCustomLrc(trackId: String, rawLrc: String) {
        if (rawLrc.isBlank()) return
        viewModelScope.launch {
            val saved = repository.saveCustomLrcForTrack(trackId, rawLrc)
            _lyricsState.value = LyricsUiState(isLoading = false, lyrics = saved)
            showMessage("Saved custom LRC lyrics")
        }
    }

    // Smart Mix Builder (Mix Lab)
    fun buildSmartMix(selectedMoods: Set<String>, includeLocal: Boolean, includeOnline: Boolean) {
        viewModelScope.launch {
            _isBuildingMix.value = true
            val mixed = mutableListOf<Track>()

            if (includeLocal) {
                val localPool = allLibraryTracks.value.shuffled()
                mixed.addAll(localPool.take(10))
            }

            if (includeOnline) {
                val seeds = selectedMoods.ifEmpty { setOf("Electronic", "Chill") }
                for (seed in seeds.take(3)) {
                    val fetched = repository.searchMoodTracks(seed)
                    mixed.addAll(fetched.take(6))
                }
            }

            val finalMix = mixed.distinctBy { it.id }.shuffled().take(24)
            _mixLabTracks.value = finalMix
            _isBuildingMix.value = false

            if (finalMix.isNotEmpty()) {
                playTrackList(finalMix, 0)
                showMessage("Mix Lab ready · ${finalMix.size} unified tracks queued")
            } else {
                showMessage("Could not build mix — try enabling Online or importing local audio")
            }
        }
    }

    // Audio DSP / Equalizer / AutoEQ
    fun setEqEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.updateDsp { it.copy(eqEnabled = enabled) } }
    }

    fun updateEqBand(index: Int, valueDb: Float) {
        viewModelScope.launch {
            repository.updateDsp { dsp ->
                val mutable = dsp.bandsDb.toMutableList()
                if (index in mutable.indices) {
                    mutable[index] = valueDb.coerceIn(-12f, 12f)
                }
                dsp.copy(
                    eqEnabled = true,
                    bandsDb = mutable,
                    activeProfileId = "custom_manual",
                    activeProfileName = "Custom Curve"
                )
            }
        }
    }

    fun applyAutoEqProfile(profile: AutoEqProfile) {
        viewModelScope.launch {
            repository.updateDsp { dsp ->
                dsp.copy(
                    eqEnabled = true,
                    bandsDb = profile.bandsDb,
                    preampDb = profile.preampDb,
                    activeProfileId = profile.id,
                    activeProfileName = profile.name
                )
            }
            showMessage("Applied ${profile.name} profile")
        }
    }

    fun setPreamp(preampDb: Float) {
        viewModelScope.launch {
            repository.updateDsp { it.copy(preampDb = preampDb.coerceIn(-12f, 12f)) }
        }
    }

    fun setBassBoost(strength: Int) {
        viewModelScope.launch {
            repository.updateDsp { it.copy(eqEnabled = true, bassBoostStrength = strength.coerceIn(0, 1000)) }
        }
    }

    fun setVirtualizer(strength: Int) {
        viewModelScope.launch {
            repository.updateDsp { it.copy(eqEnabled = true, virtualizerStrength = strength.coerceIn(0, 1000)) }
        }
    }

    fun setLoudnessNormalization(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateDsp { it.copy(loudnessNormalization = enabled) }
        }
    }

    fun setGaplessPlayback(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateDsp { it.copy(gaplessPlayback = enabled) }
        }
    }

    fun setCrossfadeSeconds(seconds: Int) {
        viewModelScope.launch {
            repository.updateDsp { it.copy(crossfadeSeconds = seconds.coerceIn(0, 12)) }
        }
    }

    fun resetEqToFlat() {
        applyAutoEqProfile(AutoEqCatalog.builtInPresets.first())
    }

    fun saveCustomEqPreset(name: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.saveCustomEqPreset(name, settings.value.dsp)
            showMessage("Saved EQ preset \"$name\"")
        }
    }

    // Appearance & Preferences
    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch { repository.setThemeMode(mode) }
    }

    fun setDynamicColor(enabled: Boolean) {
        viewModelScope.launch { repository.setDynamicColor(enabled) }
    }

    fun setDeckStyle(style: PlayerDeckStyle) {
        viewModelScope.launch { repository.setDeckStyle(style) }
    }

    fun setGlassBlur(enabled: Boolean) {
        viewModelScope.launch { repository.setGlassBlur(enabled) }
    }

    fun setVisualizer(enabled: Boolean) {
        viewModelScope.launch { repository.setVisualizer(enabled) }
    }

    fun adjustLyricsOffset(deltaMs: Long) {
        viewModelScope.launch {
            repository.setLyricsOffset(settings.value.lyricsOffsetMs + deltaMs)
        }
    }

    fun resetLyricsOffset() {
        viewModelScope.launch { repository.setLyricsOffset(0L) }
    }

    fun setRomanizeLyrics(enabled: Boolean) {
        viewModelScope.launch { repository.setRomanizeLyrics(enabled) }
    }

    fun clearPlayHistory() {
        viewModelScope.launch {
            repository.clearPlayHistory()
            showMessage("Listening history cleared")
        }
    }

    fun clearLyricsCache() {
        viewModelScope.launch {
            repository.clearLyricsCache()
            showMessage("Lyrics cache cleared")
        }
    }

    override fun onCleared() {
        super.onCleared()
        playerController.release()
    }
}
