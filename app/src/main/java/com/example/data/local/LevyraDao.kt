package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

data class PlaylistWithCountRow(
    val id: Long,
    val name: String,
    val description: String,
    val artworkUrl: String?,
    val createdAt: Long,
    val trackCount: Int
)

data class ArtistStatRow(
    val artist: String,
    val playCount: Int,
    val totalListenMs: Long
)

data class GenreStatRow(
    val genre: String,
    val playCount: Int
)

@Dao
interface LevyraDao {

    // Tracks
    @Query("SELECT * FROM tracks ORDER BY addedAt DESC")
    fun observeAllTracks(): Flow<List<TrackEntity>>

    @Query("SELECT * FROM tracks WHERE isFavorite = 1 ORDER BY addedAt DESC")
    fun observeFavorites(): Flow<List<TrackEntity>>

    @Query("SELECT * FROM tracks WHERE source = 'LOCAL' ORDER BY title ASC")
    fun observeLocalTracks(): Flow<List<TrackEntity>>

    @Query("SELECT * FROM tracks WHERE source = 'DOWNLOADED' OR localFilePath IS NOT NULL ORDER BY addedAt DESC")
    fun observeOfflineTracks(): Flow<List<TrackEntity>>

    @Query("SELECT * FROM tracks WHERE id = :trackId LIMIT 1")
    suspend fun getTrackById(trackId: String): TrackEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTrack(track: TrackEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTracksIgnore(tracks: List<TrackEntity>)

    @Query("UPDATE tracks SET isFavorite = :favorite WHERE id = :trackId")
    suspend fun updateFavorite(trackId: String, favorite: Boolean)

    @Query("UPDATE tracks SET localFilePath = :localPath, source = 'DOWNLOADED' WHERE id = :trackId")
    suspend fun markTrackDownloaded(trackId: String, localPath: String)

    @Query("UPDATE tracks SET playCount = playCount + 1 WHERE id = :trackId")
    suspend fun incrementPlayCount(trackId: String)

    @Query("DELETE FROM tracks WHERE id = :trackId")
    suspend fun deleteTrack(trackId: String)

    @Query("SELECT * FROM tracks WHERE playCount > 0 ORDER BY playCount DESC LIMIT 10")
    fun observeTopPlayedTracks(): Flow<List<TrackEntity>>

    // Playlists
    @Query(
        """
        SELECT p.id, p.name, p.description, p.artworkUrl, p.createdAt,
               COUNT(pt.trackId) AS trackCount
        FROM playlists p
        LEFT JOIN playlist_tracks pt ON p.id = pt.playlistId
        GROUP BY p.id
        ORDER BY p.createdAt DESC
        """
    )
    fun observePlaylists(): Flow<List<PlaylistWithCountRow>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylist(playlist: PlaylistEntity): Long

    @Update
    suspend fun updatePlaylist(playlist: PlaylistEntity)

    @Query("DELETE FROM playlists WHERE id = :playlistId")
    suspend fun deletePlaylist(playlistId: Long)

    @Query("DELETE FROM playlist_tracks WHERE playlistId = :playlistId")
    suspend fun clearPlaylistTracks(playlistId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addTrackToPlaylist(crossRef: PlaylistTrackEntity)

    @Query("DELETE FROM playlist_tracks WHERE playlistId = :playlistId AND trackId = :trackId")
    suspend fun removeTrackFromPlaylist(playlistId: Long, trackId: String)

    @Query("SELECT COALESCE(MAX(position), -1) + 1 FROM playlist_tracks WHERE playlistId = :playlistId")
    suspend fun nextPlaylistPosition(playlistId: Long): Int

    @Query(
        """
        SELECT t.* FROM tracks t
        INNER JOIN playlist_tracks pt ON t.id = pt.trackId
        WHERE pt.playlistId = :playlistId
        ORDER BY pt.position ASC
        """
    )
    fun observePlaylistTracks(playlistId: Long): Flow<List<TrackEntity>>

    // Play History & Insights
    @Insert
    suspend fun insertPlayHistory(entry: PlayHistoryEntity)

    @Query("SELECT * FROM play_history ORDER BY playedAt DESC LIMIT 30")
    fun observeRecentHistory(): Flow<List<PlayHistoryEntity>>

    @Query(
        """
        SELECT t.* FROM tracks t
        INNER JOIN play_history h ON t.id = h.trackId
        GROUP BY t.id
        ORDER BY MAX(h.playedAt) DESC
        LIMIT 20
        """
    )
    fun observeRecentlyPlayedTracks(): Flow<List<TrackEntity>>

    @Query("SELECT COUNT(*) FROM play_history")
    fun observeTotalPlays(): Flow<Int>

    @Query("SELECT COALESCE(SUM(listenedMs), 0) FROM play_history")
    fun observeTotalListenMs(): Flow<Long>

    @Query(
        """
        SELECT artist, COUNT(*) AS playCount, COALESCE(SUM(listenedMs), 0) AS totalListenMs
        FROM play_history
        GROUP BY artist
        ORDER BY playCount DESC
        LIMIT 8
        """
    )
    fun observeTopArtists(): Flow<List<ArtistStatRow>>

    @Query(
        """
        SELECT genre, COUNT(*) AS playCount
        FROM play_history
        WHERE genre != ''
        GROUP BY genre
        ORDER BY playCount DESC
        LIMIT 6
        """
    )
    fun observeTopGenres(): Flow<List<GenreStatRow>>

    @Query("DELETE FROM play_history")
    suspend fun clearPlayHistory()

    // Cached Lyrics
    @Query("SELECT * FROM cached_lyrics WHERE trackId = :trackId LIMIT 1")
    suspend fun getCachedLyrics(trackId: String): CachedLyricsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCachedLyrics(lyrics: CachedLyricsEntity)

    @Query("DELETE FROM cached_lyrics")
    suspend fun clearLyricsCache()

    // Custom EQ Presets
    @Query("SELECT * FROM custom_eq_presets ORDER BY id DESC")
    fun observeCustomEqPresets(): Flow<List<CustomEqPresetEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomEqPreset(preset: CustomEqPresetEntity)

    @Query("DELETE FROM custom_eq_presets WHERE id = :id")
    suspend fun deleteCustomEqPreset(id: Long)
}
