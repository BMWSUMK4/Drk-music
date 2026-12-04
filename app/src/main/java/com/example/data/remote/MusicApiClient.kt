package com.example.data.remote

import android.icu.text.Transliterator
import android.os.Build
import com.example.data.model.LyricLine
import com.example.data.model.LyricsData
import com.example.data.model.RadioStation
import com.example.data.model.Track
import com.example.data.model.TrackSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

class MusicApiClient {

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(18, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val audiusHosts = listOf(
        "https://api.audius.co",
        "https://discoveryprovider.audius.co",
        "https://discoveryprovider2.audius.co"
    )

    private val radioHosts = listOf(
        "https://de1.api.radio-browser.info",
        "https://at1.api.radio-browser.info",
        "https://nl1.api.radio-browser.info"
    )

    suspend fun fetchTrendingTracks(genre: String? = null, limit: Int = 30): List<Track> = withContext(Dispatchers.IO) {
        val genreParam = if (!genre.isNullOrBlank() && genre != "All") {
            "&genre=${encode(genre)}"
        } else ""

        for (host in audiusHosts) {
            val url = "$host/v1/tracks/trending?app_name=Levyra&limit=$limit$genreParam"
            val body = getJsonString(url) ?: continue
            val parsed = parseAudiusTracks(body, host)
            if (parsed.isNotEmpty()) return@withContext parsed
        }

        // Fallback to iTunes real charts/search if Audius is momentarily unreachable
        val fallbackTerm = genre?.takeIf { it != "All" } ?: "top hits electronic indie"
        searchItunesTracks(fallbackTerm, limit)
    }

    suspend fun searchOnlineTracks(query: String, limit: Int = 25): List<Track> = withContext(Dispatchers.IO) {
        if (query.isBlank()) return@withContext emptyList()
        val results = mutableListOf<Track>()

        // 1. Audius full-length open streaming tracks
        for (host in audiusHosts) {
            val url = "$host/v1/tracks/search?query=${encode(query)}&app_name=Levyra&limit=$limit"
            val body = getJsonString(url) ?: continue
            val audius = parseAudiusTracks(body, host)
            if (audius.isNotEmpty()) {
                results.addAll(audius)
                break
            }
        }

        // 2. iTunes catalog for mainstream discovery & metadata
        val itunes = searchItunesTracks(query, 15)
        val existingKeys = results.map { "${it.title.lowercase()}|${it.artist.lowercase()}" }.toMutableSet()
        for (item in itunes) {
            val key = "${item.title.lowercase()}|${item.artist.lowercase()}"
            if (existingKeys.add(key)) {
                results.add(item)
            }
        }
        results
    }

    suspend fun searchMoodOrGenre(moodOrGenre: String, limit: Int = 20): List<Track> = withContext(Dispatchers.IO) {
        val trending = fetchTrendingTracks(genre = moodOrGenre, limit = limit)
        if (trending.size >= 6) return@withContext trending
        searchOnlineTracks(moodOrGenre, limit)
    }

    private fun parseAudiusTracks(json: String, host: String): List<Track> {
        return runCatching {
            val root = JSONObject(json)
            val data = root.optJSONArray("data") ?: return emptyList()
            val list = ArrayList<Track>(data.length())
            for (i in 0 until data.length()) {
                val obj = data.optJSONObject(i) ?: continue
                val id = obj.optString("id").takeIf { it.isNotBlank() } ?: continue
                val title = obj.optString("title").takeIf { it.isNotBlank() } ?: continue
                val user = obj.optJSONObject("user")
                val artist = user?.optString("name")?.takeIf { it.isNotBlank() }
                    ?: user?.optString("handle")?.takeIf { it.isNotBlank() }
                    ?: "Independent Artist"
                val artworkObj = obj.optJSONObject("artwork")
                val artwork = artworkObj?.optString("480x480")?.takeIf { it.startsWith("http") }
                    ?: artworkObj?.optString("1000x1000")?.takeIf { it.startsWith("http") }
                    ?: artworkObj?.optString("150x150")?.takeIf { it.startsWith("http") }
                val durationSec = obj.optLong("duration", 0L)
                val genre = obj.optString("genre").ifBlank { "Electronic" }
                val mood = obj.optString("mood").ifBlank { genre }
                val isStreamable = obj.optBoolean("is_streamable", true)
                if (!isStreamable) continue

                list.add(
                    Track(
                        id = "audius_$id",
                        title = title,
                        artist = artist,
                        album = obj.optString("mood").ifBlank { genre },
                        durationMs = durationSec * 1000L,
                        artworkUrl = artwork,
                        streamUrl = "$host/v1/tracks/$id/stream?app_name=Levyra",
                        source = TrackSource.ONLINE,
                        genre = genre,
                        mood = mood,
                        bitrateKbps = 320
                    )
                )
            }
            list
        }.getOrDefault(emptyList())
    }

    private fun searchItunesTracks(query: String, limit: Int): List<Track> {
        val url = "https://itunes.apple.com/search?media=music&entity=song&limit=$limit&term=${encode(query)}"
        val json = getJsonString(url) ?: return emptyList()
        return runCatching {
            val root = JSONObject(json)
            val arr = root.optJSONArray("results") ?: return emptyList()
            val list = ArrayList<Track>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val previewUrl = obj.optString("previewUrl").takeIf { it.startsWith("http") } ?: continue
                val trackId = obj.optLong("trackId", 0L)
                val title = obj.optString("trackName").takeIf { it.isNotBlank() } ?: continue
                val artist = obj.optString("artistName").ifBlank { "Unknown Artist" }
                val album = obj.optString("collectionName").ifBlank { "Single" }
                val art100 = obj.optString("artworkUrl100")
                val artHighRes = art100.replace("100x100bb", "600x600bb").takeIf { it.startsWith("http") }
                val durationMs = obj.optLong("trackTimeMillis", 30_000L).coerceAtMost(30_000L)
                val genre = obj.optString("primaryGenreName").ifBlank { "Pop" }

                list.add(
                    Track(
                        id = "itunes_$trackId",
                        title = title,
                        artist = artist,
                        album = album,
                        durationMs = durationMs,
                        artworkUrl = artHighRes,
                        streamUrl = previewUrl,
                        source = TrackSource.ONLINE,
                        genre = genre,
                        mood = genre,
                        bitrateKbps = 256
                    )
                )
            }
            list
        }.getOrDefault(emptyList())
    }

    // Live Radio via Radio-Browser Open API
    suspend fun fetchTopRadioStations(limit: Int = 30): List<RadioStation> = withContext(Dispatchers.IO) {
        for (host in radioHosts) {
            val url = "$host/json/stations/topvote/$limit?hidebroken=true"
            val body = getJsonString(url) ?: continue
            val stations = parseRadioStations(body)
            if (stations.isNotEmpty()) return@withContext stations
        }
        emptyList()
    }

    suspend fun searchRadioStations(
        query: String = "",
        country: String? = null,
        tag: String? = null,
        limit: Int = 30
    ): List<RadioStation> = withContext(Dispatchers.IO) {
        val params = buildString {
            append("hidebroken=true&order=votes&reverse=true&limit=$limit")
            if (query.isNotBlank()) append("&name=${encode(query)}")
            if (!country.isNullOrBlank() && country != "All") append("&country=${encode(country)}")
            if (!tag.isNullOrBlank() && tag != "All") append("&tag=${encode(tag.lowercase())}")
        }
        for (host in radioHosts) {
            val url = "$host/json/stations/search?$params"
            val body = getJsonString(url) ?: continue
            val stations = parseRadioStations(body)
            if (stations.isNotEmpty()) return@withContext stations
        }
        emptyList()
    }

    private fun parseRadioStations(json: String): List<RadioStation> {
        return runCatching {
            val arr = JSONArray(json)
            val list = ArrayList<RadioStation>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val uuid = obj.optString("stationuuid").takeIf { it.isNotBlank() } ?: continue
                val name = obj.optString("name").trim().takeIf { it.isNotBlank() } ?: continue
                val streamUrl = obj.optString("url_resolved").ifBlank { obj.optString("url") }
                    .takeIf { it.startsWith("http") } ?: continue
                val tags = obj.optString("tags")
                    .split(",")
                    .map { it.trim() }
                    .filter { it.isNotBlank() }
                    .take(4)

                list.add(
                    RadioStation(
                        id = uuid,
                        name = name,
                        streamUrl = streamUrl,
                        faviconUrl = obj.optString("favicon").takeIf { it.startsWith("http") },
                        country = obj.optString("country").ifBlank { "Global" },
                        tags = tags,
                        bitrate = obj.optInt("bitrate", 128),
                        votes = obj.optInt("votes", 0),
                        codec = obj.optString("codec").ifBlank { "MP3" }
                    )
                )
            }
            list
        }.getOrDefault(emptyList())
    }

    // Synchronized Lyrics via LRCLIB Public API
    suspend fun fetchLyrics(track: Track): LyricsData? = withContext(Dispatchers.IO) {
        val cleanTitle = cleanTrackMetadata(track.title)
        val cleanArtist = cleanTrackMetadata(track.artist)
        val durationSec = (track.durationMs / 1000L).toInt()

        // Try exact get first
        val exactUrl = buildString {
            append("https://lrclib.net/api/get?track_name=${encode(cleanTitle)}&artist_name=${encode(cleanArtist)}")
            if (durationSec > 10) append("&duration=$durationSec")
        }
        val exactJson = getJsonString(exactUrl)
        if (exactJson != null) {
            parseLrcLibObject(track.id, JSONObject(exactJson))?.let { return@withContext it }
        }

        // Fallback to LRCLIB search
        val searchUrl = "https://lrclib.net/api/search?q=${encode("$cleanTitle $cleanArtist")}"
        val searchJson = getJsonString(searchUrl) ?: return@withContext null
        runCatching {
            val arr = JSONArray(searchJson)
            if (arr.length() == 0) return@withContext null
            // Prefer synced lyrics if present
            for (i in 0 until arr.length()) {
                val item = arr.optJSONObject(i) ?: continue
                if (!item.optString("syncedLyrics").isNullOrBlank()) {
                    return@withContext parseLrcLibObject(track.id, item)
                }
            }
            parseLrcLibObject(track.id, arr.getJSONObject(0))
        }.getOrNull()
    }

    suspend fun searchTracksByLyricsPhrase(phrase: String): List<Pair<String, String>> = withContext(Dispatchers.IO) {
        if (phrase.isBlank()) return@withContext emptyList()
        val url = "https://lrclib.net/api/search?q=${encode(phrase)}"
        val json = getJsonString(url) ?: return@withContext emptyList()
        runCatching {
            val arr = JSONArray(json)
            val pairs = mutableListOf<Pair<String, String>>()
            val seen = mutableSetOf<String>()
            for (i in 0 until minOf(arr.length(), 10)) {
                val obj = arr.optJSONObject(i) ?: continue
                val title = obj.optString("trackName").trim()
                val artist = obj.optString("artistName").trim()
                if (title.isNotBlank() && artist.isNotBlank() && seen.add("$title|$artist".lowercase())) {
                    pairs.add(title to artist)
                }
            }
            pairs
        }.getOrDefault(emptyList())
    }

    private fun parseLrcLibObject(trackId: String, obj: JSONObject): LyricsData? {
        val syncedRaw = obj.optString("syncedLyrics").takeIf { it.isNotBlank() && it != "null" }
        val plainRaw = obj.optString("plainLyrics").takeIf { it.isNotBlank() && it != "null" }
        val instrumental = obj.optBoolean("instrumental", false)
        if (syncedRaw == null && plainRaw == null && !instrumental) return null

        val syncedLines = syncedRaw?.let { parseLrcLines(it) } ?: emptyList()
        return LyricsData(
            trackId = trackId,
            syncedLines = syncedLines,
            plainLyrics = plainRaw,
            provider = "LRCLIB",
            instrumental = instrumental
        )
    }

    suspend fun downloadTrackOffline(
        track: Track,
        downloadsDir: File,
        onProgress: (Float) -> Unit
    ): File? = withContext(Dispatchers.IO) {
        if (track.isLiveStream) return@withContext null
        runCatching {
            if (!downloadsDir.exists()) downloadsDir.mkdirs()
            val safeName = "${track.artist} - ${track.title}"
                .replace(Regex("[^a-zA-Z0-9\\-_ ]"), "")
                .trim()
                .take(64)
                .ifBlank { track.id }
            val ext = if (track.streamUrl.contains(".m4a", ignoreCase = true)) "m4a" else "mp3"
            val target = File(downloadsDir, "$safeName.$ext")

            val request = Request.Builder()
                .url(track.streamUrl)
                .header("User-Agent", "Levyra/1.0 (Android)")
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@withContext null
                val body = response.body ?: return@withContext null
                val totalBytes = body.contentLength()
                body.byteStream().use { input ->
                    FileOutputStream(target).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        var bytesRead: Int
                        var copied = 0L
                        while (input.read(buffer).also { bytesRead = it } != -1) {
                            output.write(buffer, 0, bytesRead)
                            copied += bytesRead
                            if (totalBytes > 0) {
                                onProgress((copied.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f))
                            }
                        }
                    }
                }
            }
            onProgress(1f)
            target
        }.getOrNull()
    }

    private fun getJsonString(url: String): String? {
        return runCatching {
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "Levyra/1.0 (Android Music Player)")
                .header("Accept", "application/json")
                .build()
            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) response.body?.string() else null
            }
        }.getOrNull()
    }

    private fun encode(value: String): String = URLEncoder.encode(value, "UTF-8")

    private fun cleanTrackMetadata(raw: String): String {
        return raw
            .replace(Regex("\\(.*?\\)|\\[.*?]"), "")
            .replace(Regex("(?i)feat\\..*|ft\\..*"), "")
            .trim()
    }

    companion object {
        private val lrcRegex = Regex("\\[(\\d{1,2}):(\\d{2})(?:\\.(\\d{1,3}))?]\\s*(.*)")

        fun parseLrcLines(lrc: String): List<LyricLine> {
            val lines = mutableListOf<LyricLine>()
            for (rawLine in lrc.lines()) {
                val match = lrcRegex.find(rawLine.trim()) ?: continue
                val min = match.groupValues[1].toLongOrNull() ?: 0L
                val sec = match.groupValues[2].toLongOrNull() ?: 0L
                val fracRaw = match.groupValues[3]
                val msPart = when (fracRaw.length) {
                    1 -> (fracRaw.toLongOrNull() ?: 0L) * 100L
                    2 -> (fracRaw.toLongOrNull() ?: 0L) * 10L
                    3 -> fracRaw.toLongOrNull() ?: 0L
                    else -> 0L
                }
                val text = match.groupValues[4].trim()
                if (text.isNotEmpty()) {
                    val timeMs = (min * 60_000L) + (sec * 1_000L) + msPart
                    lines.add(
                        LyricLine(
                            timeMs = timeMs,
                            text = text,
                            romanizedText = romanizeIfNonLatin(text)
                        )
                    )
                }
            }
            return lines.sortedBy { it.timeMs }
        }

        fun romanizeIfNonLatin(text: String): String? {
            val hasNonAscii = text.any { it.code > 127 }
            if (!hasNonAscii) return null
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                return runCatching {
                    val transliterator = Transliterator.getInstance("Any-Latin; Latin-ASCII")
                    val result = transliterator.transliterate(text)
                    result.takeIf { it.isNotBlank() && it != text }
                }.getOrNull()
            }
            return null
        }
    }
}
