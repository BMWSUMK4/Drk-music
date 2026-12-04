package com.example.data

import android.content.Context
import android.net.Uri
import com.example.data.local.CachedLyricsEntity
import com.example.data.local.CustomEqPresetEntity
import com.example.data.local.LevyraDao
import com.example.data.local.LocalAudioScanner
import com.example.data.local.PlayHistoryEntity
import com.example.data.local.PlaylistEntity
import com.example.data.local.PlaylistTrackEntity
import com.example.data.local.SettingsStore
import com.example.data.local.TrackEntity
import com.example.data.model.AppSettings
import com.example.data.model.ArtistStat
import com.example.data.model.AudioDspSettings
import com.example.data.model.AutoEqProfile
import com.example.data.model.GenreStat
import com.example.data.model.ListeningInsights
import com.example.data.model.LyricsData
import com.example.data.model.PlayerDeckStyle
import com.example.data.model.Playlist
import com.example.data.model.RadioStation
import com.example.data.model.Track
import com.example.data.remote.MusicApiClient
import com.example.ui.theme.AppThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.io.File

class LevyraRepository(
    private val context: Context,
    private val dao: LevyraDao,
    private val settingsStore: SettingsStore,
    private val apiClient: MusicApiClient,
    private val localScanner: LocalAudioScanner
) {
    val settings: Flow<AppSettings> = settingsStore.settingsFlow

    val allLibraryTracks: Flow<List<Track>> = dao.observeAllTracks().map { list -> list.map { it.toDomain() } }
    val favoriteTracks: Flow<List<Track>> = dao.observeFavorites().map { list -> list.map { it.toDomain() } }
    val localTracks: Flow<List<Track>> = dao.observeLocalTracks().map { list -> list.map { it.toDomain() } }
    val offlineTracks: Flow<List<Track>> = dao.observeOfflineTracks().map { list -> list.map { it.toDomain() } }
    val recentlyPlayedTracks: Flow<List<Track>> = dao.observeRecentlyPlayedTracks().map { list -> list.map { it.toDomain() } }

    val playlists: Flow<List<Playlist>> = dao.observePlaylists().map { rows ->
        rows.map {
            Playlist(
                id = it.id,
                name = it.name,
                description = it.description,
                artworkUrl = it.artworkUrl,
                trackCount = it.trackCount,
                createdAt = it.createdAt
            )
        }
    }

    val customEqPresets: Flow<List<AutoEqProfile>> = dao.observeCustomEqPresets().map { list ->
        list.map {
            AutoEqProfile(
                id = "custom_${it.id}",
                name = it.name,
                brand = "Custom Preset",
                type = "User",
                bandsDb = it.bandsCsv.split(",").mapNotNull { v -> v.toFloatOrNull() }
                    .takeIf { b -> b.size == 10 } ?: List(10) { 0f },
                preampDb = it.preampDb
            )
        }
    }

    val listeningInsights: Flow<ListeningInsights> = combine(
        dao.observeTotalPlays(),
        dao.observeTotalListenMs(),
        dao.observeTopPlayedTracks(),
        dao.observeTopArtists(),
        dao.observeTopGenres()
    ) { totalPlays, totalMs, topTracks, topArtists, topGenres ->
        ListeningInsights(
            totalPlays = totalPlays,
            totalListenMs = totalMs,
            uniqueTracks = topTracks.size,
            uniqueArtists = topArtists.size,
            topTracks = topTracks.map { it.toDomain() },
            topArtists = topArtists.map { ArtistStat(it.artist, it.playCount, it.totalListenMs) },
            topGenres = topGenres.map { GenreStat(it.genre, it.playCount) }
        )
    }

    fun observePlaylistTracks(playlistId: Long): Flow<List<Track>> =
        dao.observePlaylistTracks(playlistId).map { list -> list.map { it.toDomain() } }

    // Discovery & Online Streaming
    suspend fun fetchTrendingTracks(genre: String? = null, limit: Int = 30): List<Track> =
        apiClient.fetchTrendingTracks(genre, limit)

    suspend fun searchOnlineTracks(query: String): List<Track> =
        apiClient.searchOnlineTracks(query)

    suspend fun searchMoodTracks(mood: String): List<Track> =
        apiClient.searchMoodOrGenre(mood)

    // Live Radio
    suspend fun fetchTopRadioStations(): List<RadioStation> = apiClient.fetchTopRadioStations()

    suspend fun searchRadioStations(query: String = "", country: String? = null, tag: String? = null): List<RadioStation> =
        apiClient.searchRadioStations(query, country, tag)

    // Song Recognition lyric search
    suspend fun findTracksBySpokenLyrics(phrase: String): List<Track> {
        val matches = apiClient.searchTracksByLyricsPhrase(phrase)
        val found = mutableListOf<Track>()
        for ((title, artist) in matches.take(4)) {
            val hits = apiClient.searchOnlineTracks("$title $artist", limit = 3)
            if (hits.isNotEmpty()) found.add(hits.first())
        }
        if (found.isEmpty()) {
            return apiClient.searchOnlineTracks(phrase, limit = 8)
        }
        return found.distinctBy { it.id }
    }

    // Lyrics (Cached locally in Room + LRCLIB)
    suspend fun getLyricsForTrack(track: Track): LyricsData? {
        val cached = dao.getCachedLyrics(track.id)
        if (cached != null) {
            return LyricsData(
                trackId = track.id,
                syncedLines = cached.syncedLrc?.let { MusicApiClient.parseLrcLines(it) } ?: emptyList(),
                plainLyrics = cached.plainLyrics,
                provider = "${cached.provider} (Cached)",
                instrumental = cached.instrumental
            )
        }
        val remote = apiClient.fetchLyrics(track) ?: return null
        val lrcToCache = if (remote.syncedLines.isNotEmpty()) {
            remote.syncedLines.joinToString("\n") { line ->
                val min = line.timeMs / 60_000L
                val sec = (line.timeMs % 60_000L) / 1000L
                val cs = (line.timeMs % 1000L) / 10L
                "[%02d:%02d.%02d] %s".format(min, sec, cs, line.text)
            }
        } else null
        dao.upsertCachedLyrics(
            CachedLyricsEntity(
                trackId = track.id,
                syncedLrc = lrcToCache,
                plainLyrics = remote.plainLyrics,
                provider = remote.provider,
                instrumental = remote.instrumental
            )
        )
        return remote
    }

    suspend fun saveCustomLrcForTrack(trackId: String, rawLrc: String): LyricsData {
        val parsed = MusicApiClient.parseLrcLines(rawLrc)
        dao.upsertCachedLyrics(
            CachedLyricsEntity(
                trackId = trackId,
                syncedLrc = if (parsed.isNotEmpty()) rawLrc else null,
                plainLyrics = if (parsed.isEmpty()) rawLrc else null,
                provider = "Custom LRC",
                instrumental = false
            )
        )
        return LyricsData(
            trackId = trackId,
            syncedLines = parsed,
            plainLyrics = if (parsed.isEmpty()) rawLrc else null,
            provider = "Custom LRC"
        )
    }

    // Local Library & Downloads
    suspend fun scanDeviceMusic(): List<Track> {
        val found = localScanner.scanDeviceMediaStore()
        if (found.isNotEmpty()) {
            dao.insertTracksIgnore(found.map { TrackEntity.fromDomain(it) })
        }
        return found
    }

    suspend fun importLocalAudioUris(uris: List<Uri>): List<Track> {
        val imported = localScanner.importAudioUris(uris)
        if (imported.isNotEmpty()) {
            dao.insertTracksIgnore(imported.map { TrackEntity.fromDomain(it) })
        }
        return imported
    }

    suspend fun downloadTrackForOffline(track: Track, onProgress: (Float) -> Unit): Track? {
        val downloadsDir = File(context.filesDir, "LevyraDownloads")
        val saved = apiClient.downloadTrackOffline(track, downloadsDir, onProgress) ?: return null
        val existing = dao.getTrackById(track.id)
        val offlineTrack = track.copy(
            localFilePath = saved.absolutePath,
            source = com.example.data.model.TrackSource.DOWNLOADED,
            isFavorite = existing?.isFavorite ?: track.isFavorite,
            playCount = existing?.playCount ?: track.playCount
        )
        dao.upsertTrack(TrackEntity.fromDomain(offlineTrack))
        return offlineTrack
    }

    // Favorites, Playlists & Listening History
    suspend fun toggleFavorite(track: Track): Boolean {
        val existing = dao.getTrackById(track.id)
        val newFav = !(existing?.isFavorite ?: track.isFavorite)
        if (existing == null) {
            dao.upsertTrack(TrackEntity.fromDomain(track.copy(isFavorite = newFav)))
        } else {
            dao.updateFavorite(track.id, newFav)
        }
        return newFav
    }

    suspend fun recordTrackPlay(track: Track, listenedMs: Long) {
        val existing = dao.getTrackById(track.id)
        if (existing == null) {
            dao.upsertTrack(TrackEntity.fromDomain(track.copy(playCount = 1)))
        } else {
            dao.incrementPlayCount(track.id)
        }
        dao.insertPlayHistory(
            PlayHistoryEntity(
                trackId = track.id,
                title = track.title,
                artist = track.artist,
                genre = track.genre,
                listenedMs = listenedMs.coerceIn(5_000L, 600_000L)
            )
        )
    }

    suspend fun createPlaylist(name: String, description: String = ""): Long {
        return dao.insertPlaylist(PlaylistEntity(name = name.trim(), description = description.trim()))
    }

    suspend fun deletePlaylist(playlistId: Long) {
        dao.clearPlaylistTracks(playlistId)
        dao.deletePlaylist(playlistId)
    }

    suspend fun addTrackToPlaylist(playlistId: Long, track: Track) {
        val existing = dao.getTrackById(track.id)
        if (existing == null) {
            dao.upsertTrack(TrackEntity.fromDomain(track))
        }
        val pos = dao.nextPlaylistPosition(playlistId)
        dao.addTrackToPlaylist(PlaylistTrackEntity(playlistId = playlistId, trackId = track.id, position = pos))
    }

    suspend fun removeTrackFromPlaylist(playlistId: Long, trackId: String) {
        dao.removeTrackFromPlaylist(playlistId, trackId)
    }

    suspend fun saveQueueAsPlaylist(name: String, tracks: List<Track>): Long {
        val id = createPlaylist(name, "Saved queue · ${tracks.size} tracks")
        tracks.forEach { addTrackToPlaylist(id, it) }
        return id
    }

    suspend fun saveCustomEqPreset(name: String, dsp: AudioDspSettings) {
        dao.insertCustomEqPreset(
            CustomEqPresetEntity(
                name = name.trim(),
                bandsCsv = dsp.bandsDb.joinToString(","),
                preampDb = dsp.preampDb,
                bassBoost = dsp.bassBoostStrength,
                virtualizer = dsp.virtualizerStrength
            )
        )
    }

    // Settings updates
    suspend fun setThemeMode(mode: AppThemeMode) = settingsStore.setThemeMode(mode)
    suspend fun setDynamicColor(enabled: Boolean) = settingsStore.setDynamicColor(enabled)
    suspend fun setDeckStyle(style: PlayerDeckStyle) = settingsStore.setDeckStyle(style)
    suspend fun setGlassBlur(enabled: Boolean) = settingsStore.setGlassBlur(enabled)
    suspend fun setVisualizer(enabled: Boolean) = settingsStore.setVisualizer(enabled)
    suspend fun setLyricsOffset(offsetMs: Long) = settingsStore.setLyricsOffset(offsetMs)
    suspend fun setRomanizeLyrics(enabled: Boolean) = settingsStore.setRomanizeLyrics(enabled)
    suspend fun updateDsp(transform: (AudioDspSettings) -> AudioDspSettings) = settingsStore.updateDsp(transform)

    suspend fun clearPlayHistory() = dao.clearPlayHistory()
    suspend fun clearLyricsCache() = dao.clearLyricsCache()
}
