package com.example.player

import android.content.Context
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import com.example.data.model.AudioDspSettings
import com.example.data.model.RepeatModeOption
import com.example.data.model.Track
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class PlaybackUiState(
    val currentTrack: Track? = null,
    val queue: List<Track> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatModeOption = RepeatModeOption.OFF,
    val playbackSpeed: Float = 1.0f,
    val sleepTimerRemainingMs: Long = 0L,
    val sleepAfterCurrentTrack: Boolean = false,
    val errorMessage: String? = null
)

@OptIn(UnstableApi::class)
class LevyraPlayerController(
    context: Context,
    private val onTrackPlayed: (Track, Long) -> Unit
) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val dspEngine = AudioDspEngine()

    private val _state = MutableStateFlow(PlaybackUiState())
    val state: StateFlow<PlaybackUiState> = _state.asStateFlow()

    private var currentDspSettings = AudioDspSettings()
    private var progressJob: Job? = null
    private var sleepTimerJob: Job? = null
    private var lastRecordedTrackId: String? = null
    private var currentTrackStartPosMs: Long = 0L

    private val httpDataSourceFactory = DefaultHttpDataSource.Factory()
        .setUserAgent("Levyra/1.0 (Android Music Player)")
        .setAllowCrossProtocolRedirects(true)
        .setConnectTimeoutMs(12_000)
        .setReadTimeoutMs(15_000)

    private val mediaSourceFactory = DefaultMediaSourceFactory(
        DefaultDataSource.Factory(appContext, httpDataSourceFactory)
    )

    private val player: ExoPlayer = ExoPlayer.Builder(appContext)
        .setMediaSourceFactory(mediaSourceFactory)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                .build(),
            true
        )
        .setHandleAudioBecomingNoisy(true)
        .build()

    init {
        player.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                _state.update { it.copy(isPlaying = isPlaying) }
                if (isPlaying) {
                    dspEngine.attachToAudioSession(player.audioSessionId, currentDspSettings)
                    startProgressTicker()
                } else {
                    stopProgressTicker()
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                val buffering = playbackState == Player.STATE_BUFFERING
                val duration = player.duration.takeIf { it > 0 && it != C.TIME_UNSET }
                    ?: _state.value.currentTrack?.durationMs ?: 0L
                _state.update { it.copy(isBuffering = buffering, durationMs = duration) }

                if (playbackState == Player.STATE_READY) {
                    dspEngine.attachToAudioSession(player.audioSessionId, currentDspSettings)
                    val track = _state.value.currentTrack
                    if (track != null && lastRecordedTrackId != track.id) {
                        lastRecordedTrackId = track.id
                        val listenEstimate = duration.takeIf { it > 0 } ?: 180_000L
                        onTrackPlayed(track, listenEstimate)
                    }
                } else if (playbackState == Player.STATE_ENDED) {
                    if (_state.value.sleepAfterCurrentTrack) {
                        _state.update { it.copy(sleepAfterCurrentTrack = false) }
                        player.pause()
                    }
                }
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                val idx = player.currentMediaItemIndex
                val queue = _state.value.queue
                val track = queue.getOrNull(idx)
                if (_state.value.sleepAfterCurrentTrack && reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO) {
                    player.pause()
                    _state.update {
                        it.copy(
                            currentIndex = idx,
                            currentTrack = track,
                            sleepAfterCurrentTrack = false,
                            positionMs = 0L,
                            durationMs = track?.durationMs ?: 0L
                        )
                    }
                    return
                }
                lastRecordedTrackId = null
                currentTrackStartPosMs = 0L
                _state.update {
                    it.copy(
                        currentIndex = idx,
                        currentTrack = track,
                        positionMs = 0L,
                        durationMs = player.duration.takeIf { d -> d > 0 && d != C.TIME_UNSET }
                            ?: track?.durationMs ?: 0L,
                        errorMessage = null
                    )
                }
            }

            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                dspEngine.attachToAudioSession(audioSessionId, currentDspSettings)
            }

            override fun onPlayerError(error: PlaybackException) {
                _state.update {
                    it.copy(
                        isPlaying = false,
                        isBuffering = false,
                        errorMessage = "Playback stream unavailable (${error.errorCodeName}). Try next track or station."
                    )
                }
            }
        })
    }

    fun playQueue(tracks: List<Track>, startIndex: Int = 0) {
        if (tracks.isEmpty()) return
        val safeIndex = startIndex.coerceIn(0, tracks.lastIndex)
        lastRecordedTrackId = null
        val mediaItems = tracks.map { it.toMediaItem() }
        player.setMediaItems(mediaItems, safeIndex, 0L)
        player.prepare()
        player.play()
        val active = tracks[safeIndex]
        _state.update {
            it.copy(
                queue = tracks,
                currentIndex = safeIndex,
                currentTrack = active,
                positionMs = 0L,
                durationMs = active.durationMs,
                errorMessage = null
            )
        }
    }

    fun playTrack(track: Track) {
        val currentQueue = _state.value.queue
        val existingIdx = currentQueue.indexOfFirst { it.id == track.id }
        if (existingIdx >= 0) {
            skipToQueueIndex(existingIdx)
        } else {
            playQueue(listOf(track), 0)
        }
    }

    fun playNext(track: Track) {
        val current = _state.value.queue.toMutableList()
        if (current.isEmpty()) {
            playQueue(listOf(track), 0)
            return
        }
        val insertIdx = (_state.value.currentIndex + 1).coerceIn(0, current.size)
        current.add(insertIdx, track)
        player.addMediaItem(insertIdx, track.toMediaItem())
        _state.update { it.copy(queue = current) }
    }

    fun addToQueue(track: Track) {
        val current = _state.value.queue.toMutableList()
        if (current.isEmpty()) {
            playQueue(listOf(track), 0)
            return
        }
        current.add(track)
        player.addMediaItem(track.toMediaItem())
        _state.update { it.copy(queue = current) }
    }

    fun removeFromQueue(index: Int) {
        val current = _state.value.queue.toMutableList()
        if (index !in current.indices) return
        current.removeAt(index)
        player.removeMediaItem(index)
        val newIdx = player.currentMediaItemIndex.takeIf { it in current.indices } ?: -1
        _state.update {
            it.copy(
                queue = current,
                currentIndex = newIdx,
                currentTrack = current.getOrNull(newIdx)
            )
        }
    }

    fun moveQueueItem(fromIndex: Int, toIndex: Int) {
        val current = _state.value.queue.toMutableList()
        if (fromIndex !in current.indices || toIndex !in current.indices || fromIndex == toIndex) return
        val item = current.removeAt(fromIndex)
        current.add(toIndex, item)
        player.moveMediaItem(fromIndex, toIndex)
        val newCurrentIdx = player.currentMediaItemIndex
        _state.update {
            it.copy(
                queue = current,
                currentIndex = newCurrentIdx,
                currentTrack = current.getOrNull(newCurrentIdx)
            )
        }
    }

    fun clearQueue() {
        player.stop()
        player.clearMediaItems()
        _state.update {
            it.copy(
                queue = emptyList(),
                currentIndex = -1,
                currentTrack = null,
                isPlaying = false,
                positionMs = 0L,
                durationMs = 0L
            )
        }
    }

    fun skipToQueueIndex(index: Int) {
        val queue = _state.value.queue
        if (index !in queue.indices) return
        lastRecordedTrackId = null
        player.seekTo(index, 0L)
        player.prepare()
        player.play()
        _state.update {
            it.copy(
                currentIndex = index,
                currentTrack = queue[index],
                positionMs = 0L,
                durationMs = queue[index].durationMs,
                errorMessage = null
            )
        }
    }

    fun togglePlayPause() {
        if (player.isPlaying) {
            player.pause()
        } else {
            if (player.playbackState == Player.STATE_IDLE && _state.value.queue.isNotEmpty()) {
                player.prepare()
            }
            player.play()
        }
    }

    fun seekTo(positionMs: Long) {
        val clamped = positionMs.coerceAtLeast(0L)
        player.seekTo(clamped)
        _state.update { it.copy(positionMs = clamped) }
    }

    fun skipNext() {
        if (player.hasNextMediaItem()) {
            player.seekToNextMediaItem()
            player.play()
        } else if (_state.value.queue.isNotEmpty()) {
            skipToQueueIndex(0)
        }
    }

    fun skipPrevious() {
        if (player.currentPosition > 3500L) {
            player.seekTo(0L)
            _state.update { it.copy(positionMs = 0L) }
        } else if (player.hasPreviousMediaItem()) {
            player.seekToPreviousMediaItem()
            player.play()
        } else {
            player.seekTo(0L)
        }
    }

    fun toggleShuffle() {
        val next = !player.shuffleModeEnabled
        player.shuffleModeEnabled = next
        _state.update { it.copy(shuffleEnabled = next) }
    }

    fun cycleRepeatMode() {
        val next = when (_state.value.repeatMode) {
            RepeatModeOption.OFF -> RepeatModeOption.ALL
            RepeatModeOption.ALL -> RepeatModeOption.ONE
            RepeatModeOption.ONE -> RepeatModeOption.OFF
        }
        player.repeatMode = when (next) {
            RepeatModeOption.OFF -> Player.REPEAT_MODE_OFF
            RepeatModeOption.ALL -> Player.REPEAT_MODE_ALL
            RepeatModeOption.ONE -> Player.REPEAT_MODE_ONE
        }
        _state.update { it.copy(repeatMode = next) }
    }

    fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.5f, 2.0f)
        player.playbackParameters = PlaybackParameters(clamped)
        _state.update { it.copy(playbackSpeed = clamped) }
    }

    fun updateTrackInQueue(updated: Track) {
        val newQueue = _state.value.queue.map { if (it.id == updated.id) updated else it }
        val newCurrent = if (_state.value.currentTrack?.id == updated.id) updated else _state.value.currentTrack
        _state.update { it.copy(queue = newQueue, currentTrack = newCurrent) }
    }

    fun applyDspSettings(settings: AudioDspSettings) {
        currentDspSettings = settings
        dspEngine.applySettings(settings)
    }

    fun startSleepTimer(minutes: Int) {
        sleepTimerJob?.cancel()
        if (minutes <= 0) {
            _state.update { it.copy(sleepTimerRemainingMs = 0L, sleepAfterCurrentTrack = false) }
            return
        }
        var remaining = minutes * 60_000L
        _state.update { it.copy(sleepTimerRemainingMs = remaining, sleepAfterCurrentTrack = false) }
        sleepTimerJob = scope.launch {
            while (remaining > 0 && isActive) {
                delay(1000L)
                remaining -= 1000L
                _state.update { it.copy(sleepTimerRemainingMs = remaining.coerceAtLeast(0L)) }
            }
            if (isActive) {
                player.pause()
                _state.update { it.copy(sleepTimerRemainingMs = 0L) }
            }
        }
    }

    fun setSleepAfterCurrentTrack() {
        sleepTimerJob?.cancel()
        _state.update { it.copy(sleepTimerRemainingMs = 0L, sleepAfterCurrentTrack = true) }
    }

    fun clearError() {
        _state.update { it.copy(errorMessage = null) }
    }

    private fun startProgressTicker() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (isActive && player.isPlaying) {
                val pos = player.currentPosition.coerceAtLeast(0L)
                val dur = player.duration.takeIf { it > 0 && it != C.TIME_UNSET }
                    ?: _state.value.currentTrack?.durationMs ?: 0L

                // Soft crossfade volume taper near end of track if crossfade > 0 and not live radio
                val cfSec = currentDspSettings.crossfadeSeconds
                val isLive = _state.value.currentTrack?.isLiveStream == true
                if (!isLive && cfSec > 0 && dur > cfSec * 2000L) {
                    val remaining = dur - pos
                    val fadeMs = cfSec * 1000L
                    val vol = when {
                        remaining in 1..fadeMs -> (remaining.toFloat() / fadeMs).coerceIn(0.15f, 1f)
                        pos < fadeMs / 2 -> (pos.toFloat() / (fadeMs / 2f)).coerceIn(0.4f, 1f)
                        else -> 1f
                    }
                    player.volume = vol
                } else if (player.volume != 1f) {
                    player.volume = 1f
                }

                _state.update { it.copy(positionMs = pos, durationMs = dur) }
                delay(200L)
            }
        }
    }

    private fun stopProgressTicker() {
        progressJob?.cancel()
        progressJob = null
    }

    fun release() {
        stopProgressTicker()
        sleepTimerJob?.cancel()
        dspEngine.release()
        player.release()
    }

    private fun Track.toMediaItem(): MediaItem {
        val metadata = MediaMetadata.Builder()
            .setTitle(title)
            .setArtist(artist)
            .setAlbumTitle(album)
            .apply {
                artworkUrl?.let { setArtworkUri(Uri.parse(it)) }
            }
            .build()
        return MediaItem.Builder()
            .setMediaId(id)
            .setUri(effectiveUri)
            .setMediaMetadata(metadata)
            .build()
    }
}
