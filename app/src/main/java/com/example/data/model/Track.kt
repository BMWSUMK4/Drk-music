package com.example.data.model

import com.example.ui.theme.AppThemeMode

enum class TrackSource(val badge: String) {
    LOCAL("LOCAL"),
    ONLINE("STREAM"),
    DOWNLOADED("OFFLINE"),
    RADIO("LIVE")
}

enum class PlayerDeckStyle(val label: String, val subtitle: String) {
    TURNTABLE("Vinyl Turntable", "Interactive spinning platter with tonearm"),
    GLASSMORPHIC("Glass Studio", "Full-bleed ambient artwork & frosted controls"),
    MINIMAL("Minimal Deck", "Editorial typography & clean focus")
}

enum class RepeatModeOption(val label: String) {
    OFF("Off"),
    ALL("Repeat All"),
    ONE("Repeat One")
}

data class Track(
    val id: String,
    val title: String,
    val artist: String,
    val album: String = "",
    val durationMs: Long = 0L,
    val artworkUrl: String? = null,
    val streamUrl: String,
    val localFilePath: String? = null,
    val source: TrackSource = TrackSource.ONLINE,
    val genre: String = "Electronic",
    val mood: String = "Chill",
    val playCount: Int = 0,
    val isFavorite: Boolean = false,
    val addedAt: Long = System.currentTimeMillis(),
    val country: String? = null,
    val bitrateKbps: Int? = null
) {
    val effectiveUri: String
        get() = localFilePath?.takeIf { it.isNotBlank() } ?: streamUrl

    val isLiveStream: Boolean
        get() = source == TrackSource.RADIO
}

data class Playlist(
    val id: Long = 0L,
    val name: String,
    val description: String = "",
    val artworkUrl: String? = null,
    val trackCount: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

data class RadioStation(
    val id: String,
    val name: String,
    val streamUrl: String,
    val faviconUrl: String?,
    val country: String,
    val tags: List<String>,
    val bitrate: Int,
    val votes: Int,
    val codec: String
) {
    fun toTrack(): Track = Track(
        id = "radio_$id",
        title = name.ifBlank { "Live Radio" },
        artist = listOfNotNull(
            country.takeIf { it.isNotBlank() },
            tags.firstOrNull()?.replaceFirstChar { it.uppercase() }
        ).joinToString(" · ").ifBlank { "Global Radio" },
        album = "Live Broadcast",
        durationMs = 0L,
        artworkUrl = faviconUrl?.takeIf { it.startsWith("http") },
        streamUrl = streamUrl,
        source = TrackSource.RADIO,
        genre = tags.firstOrNull()?.replaceFirstChar { it.uppercase() } ?: "Radio",
        country = country,
        bitrateKbps = bitrate.takeIf { it > 0 }
    )
}

data class LyricLine(
    val timeMs: Long,
    val text: String,
    val romanizedText: String? = null
)

data class LyricsData(
    val trackId: String,
    val syncedLines: List<LyricLine>,
    val plainLyrics: String?,
    val provider: String,
    val instrumental: Boolean = false
)

data class AutoEqProfile(
    val id: String,
    val name: String,
    val brand: String,
    val type: String, // Over-Ear, In-Ear, On-Ear, Preset
    val bandsDb: List<Float>, // 10 bands: 31, 62, 125, 250, 500, 1k, 2k, 4k, 8k, 16k Hz
    val preampDb: Float = 0f
)

data class ArtistStat(
    val artist: String,
    val playCount: Int,
    val totalListenMs: Long
)

data class GenreStat(
    val genre: String,
    val playCount: Int
)

data class ListeningInsights(
    val totalPlays: Int = 0,
    val totalListenMs: Long = 0L,
    val uniqueTracks: Int = 0,
    val uniqueArtists: Int = 0,
    val topTracks: List<Track> = emptyList(),
    val topArtists: List<ArtistStat> = emptyList(),
    val topGenres: List<GenreStat> = emptyList()
)

data class AudioDspSettings(
    val eqEnabled: Boolean = false,
    val bandsDb: List<Float> = List(10) { 0f },
    val preampDb: Float = 0f,
    val bassBoostStrength: Int = 0, // 0..1000
    val virtualizerStrength: Int = 0, // 0..1000
    val loudnessNormalization: Boolean = true,
    val activeProfileId: String = "preset_flat",
    val activeProfileName: String = "Flat Studio",
    val gaplessPlayback: Boolean = true,
    val crossfadeSeconds: Int = 3
)

data class AppSettings(
    val themeMode: AppThemeMode = AppThemeMode.DARK,
    val dynamicColor: Boolean = false,
    val deckStyle: PlayerDeckStyle = PlayerDeckStyle.TURNTABLE,
    val glassBlurEnabled: Boolean = true,
    val visualizerEnabled: Boolean = true,
    val lyricsOffsetMs: Long = 0L,
    val romanizeLyrics: Boolean = false,
    val dsp: AudioDspSettings = AudioDspSettings()
)
