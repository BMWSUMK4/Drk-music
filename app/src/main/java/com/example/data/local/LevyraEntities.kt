package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.model.Track
import com.example.data.model.TrackSource

@Entity(tableName = "tracks")
data class TrackEntity(
    @PrimaryKey val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
    val artworkUrl: String?,
    val streamUrl: String,
    val localFilePath: String?,
    val source: String,
    val genre: String,
    val mood: String,
    val playCount: Int,
    val isFavorite: Boolean,
    val addedAt: Long,
    val country: String?,
    val bitrateKbps: Int?
) {
    fun toDomain(): Track = Track(
        id = id,
        title = title,
        artist = artist,
        album = album,
        durationMs = durationMs,
        artworkUrl = artworkUrl,
        streamUrl = streamUrl,
        localFilePath = localFilePath,
        source = runCatching { TrackSource.valueOf(source) }.getOrDefault(TrackSource.ONLINE),
        genre = genre,
        mood = mood,
        playCount = playCount,
        isFavorite = isFavorite,
        addedAt = addedAt,
        country = country,
        bitrateKbps = bitrateKbps
    )

    companion object {
        fun fromDomain(track: Track): TrackEntity = TrackEntity(
            id = track.id,
            title = track.title,
            artist = track.artist,
            album = track.album,
            durationMs = track.durationMs,
            artworkUrl = track.artworkUrl,
            streamUrl = track.streamUrl,
            localFilePath = track.localFilePath,
            source = track.source.name,
            genre = track.genre,
            mood = track.mood,
            playCount = track.playCount,
            isFavorite = track.isFavorite,
            addedAt = track.addedAt,
            country = track.country,
            bitrateKbps = track.bitrateKbps
        )
    }
}

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val description: String = "",
    val artworkUrl: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "playlist_tracks",
    primaryKeys = ["playlistId", "trackId"]
)
data class PlaylistTrackEntity(
    val playlistId: Long,
    val trackId: String,
    val position: Int,
    val addedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "play_history")
data class PlayHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val trackId: String,
    val title: String,
    val artist: String,
    val genre: String,
    val listenedMs: Long,
    val playedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "cached_lyrics")
data class CachedLyricsEntity(
    @PrimaryKey val trackId: String,
    val syncedLrc: String?,
    val plainLyrics: String?,
    val provider: String,
    val instrumental: Boolean,
    val cachedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "custom_eq_presets")
data class CustomEqPresetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val bandsCsv: String,
    val preampDb: Float,
    val bassBoost: Int,
    val virtualizer: Int
)
