package com.spotifeye.app.player

import android.content.Context
import android.media.MediaPlayer
import android.util.Log
import com.spotifeye.app.BuildConfig
import com.spotifeye.app.data.api.SpotifyApi
import com.spotifeye.app.data.model.PlaybackState
import com.spotifeye.app.data.model.SpotifyTrack
import com.spotify.protocol.types.PlayerState
import com.spotify.android.appremote.api.ConnectionParams
import com.spotify.android.appremote.api.Connector
import com.spotify.android.appremote.api.SpotifyAppRemote
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject
import javax.inject.Singleton

enum class PlaybackMode {
    SPOTIFY_SDK,
    WEB_API,
    PREVIEW,
    UNAVAILABLE
}

data class PlayerUiState(
    val currentTrack: SpotifyTrack? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0,
    val durationMs: Long = 0,
    val playbackMode: PlaybackMode = PlaybackMode.UNAVAILABLE,
    val isConnecting: Boolean = true
)

@Singleton
class PlayerManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val spotifyApi: SpotifyApi
) {
    private var spotifyAppRemote: SpotifyAppRemote? = null
    private var mediaPlayer: MediaPlayer? = null
    private var positionJob: Job? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private val _state = MutableStateFlow(PlayerUiState())
    val state: StateFlow<PlayerUiState> = _state.asStateFlow()

    /** Emitted when the currently playing track finishes naturally (not via skip). */
    private val _trackEnded = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val trackEnded: SharedFlow<Unit> = _trackEnded.asSharedFlow()

    private var sdkConnected = false

    // End-of-track detection state. We track what we last asked the remote
    // playback (SDK or Web API) to play, and whether the remote has caught
    // up. Once it has, an end is detected when either the remote moves off
    // that track OR the position pegs at the end while paused.
    private var requestedTrackUri: String? = null
    private var requestedTrackId: String? = null
    private var remoteInSync = false
    private var alreadyEndedForRequestedTrack = false

    fun connectSpotify() {
        val params = ConnectionParams.Builder(BuildConfig.SPOTIFY_CLIENT_ID)
            .setRedirectUri(BuildConfig.SPOTIFY_REDIRECT_URI)
            .showAuthView(true)
            .build()

        SpotifyAppRemote.connect(context, params, object : Connector.ConnectionListener {
            override fun onConnected(appRemote: SpotifyAppRemote) {
                Log.d(TAG, "SpotifyAppRemote connected")
                spotifyAppRemote = appRemote
                sdkConnected = true
                _state.update { it.copy(playbackMode = PlaybackMode.SPOTIFY_SDK, isConnecting = false) }
                subscribeToPlayerState()
            }

            override fun onFailure(throwable: Throwable) {
                Log.w(TAG, "SpotifyAppRemote connection failed: ${throwable.message}")
                sdkConnected = false
                _state.update { it.copy(playbackMode = PlaybackMode.WEB_API, isConnecting = false) }
            }
        })
    }

    private fun subscribeToPlayerState() {
        spotifyAppRemote?.playerApi?.subscribeToPlayerState()?.setEventCallback { playerState ->
            checkSdkEnd(playerState)
            _state.update {
                it.copy(
                    isPlaying = !playerState.isPaused,
                    positionMs = playerState.playbackPosition,
                    durationMs = playerState.track?.duration ?: it.durationMs
                )
            }
        }
    }

    fun play(track: SpotifyTrack) {
        _state.update {
            it.copy(
                currentTrack = track,
                durationMs = track.durationMs,
                positionMs = 0,
                isPlaying = true
            )
        }

        // Reset end-of-track tracking — we're starting a fresh request and
        // need to wait for the remote player to catch up before we can
        // detect the next end.
        requestedTrackUri = track.uri
        requestedTrackId = track.id
        remoteInSync = false
        alreadyEndedForRequestedTrack = false
        Log.d(TAG, "play(): track=${track.name}, uri=${track.uri}")

        if (sdkConnected) {
            playWithSdk(track)
        } else {
            scope.launch { playWithWebApiOrFallback(track) }
        }
    }

    private fun checkSdkEnd(playerState: PlayerState) {
        val expected = requestedTrackUri ?: return
        val sdkUri = playerState.track?.uri

        if (!remoteInSync) {
            if (sdkUri == expected) {
                remoteInSync = true
                Log.d(TAG, "SDK in sync with $expected")
            }
            return
        }
        if (alreadyEndedForRequestedTrack) return

        val track = playerState.track
        val uriChanged = sdkUri == null || sdkUri != expected
        // Spotify often just pauses at the end without changing the track —
        // detect that by position pegging at duration while paused.
        val positionAtEnd = track != null && playerState.isPaused &&
            playerState.playbackPosition > 1000 &&
            playerState.playbackPosition >= track.duration - 1500
        if (uriChanged || positionAtEnd) {
            emitTrackEnded("sdk uriChanged=$uriChanged positionAtEnd=$positionAtEnd")
        }
    }

    private fun checkWebApiEnd(state: PlaybackState) {
        val expected = requestedTrackId ?: return
        val itemId = state.item?.id

        if (!remoteInSync) {
            if (itemId == expected) {
                remoteInSync = true
                Log.d(TAG, "Web API in sync with $expected")
            }
            return
        }
        if (alreadyEndedForRequestedTrack) return

        val itemDur = state.item?.durationMs ?: 0L
        val pos = state.progressMs ?: 0L
        val idChanged = itemId == null || itemId != expected
        val positionAtEnd = state.isPlaying == false && itemDur > 0 &&
            pos > 1000 && pos >= itemDur - 1500
        if (idChanged || positionAtEnd) {
            emitTrackEnded("webapi idChanged=$idChanged positionAtEnd=$positionAtEnd")
        }
    }

    private fun emitTrackEnded(reason: String) {
        Log.d(TAG, "trackEnded: $reason")
        alreadyEndedForRequestedTrack = true
        requestedTrackUri = null
        requestedTrackId = null
        remoteInSync = false
        _trackEnded.tryEmit(Unit)
    }

    /**
     * Unconditionally pause the current playback regardless of what state we
     * think we're in. Used by the sleep timer where we want pause-on-fire to
     * work even if our local state has gone stale.
     */
    fun forcePause() {
        val mode = _state.value.playbackMode
        Log.d(TAG, "forcePause(): mode=$mode")
        when (mode) {
            PlaybackMode.SPOTIFY_SDK -> {
                spotifyAppRemote?.playerApi?.pause()
            }
            PlaybackMode.WEB_API -> {
                scope.launch {
                    runCatching { spotifyApi.pausePlayback() }
                        .onFailure { Log.w(TAG, "forcePause web api: ${it.message}") }
                }
            }
            PlaybackMode.PREVIEW -> {
                mediaPlayer?.let { mp ->
                    try { if (mp.isPlaying) mp.pause() } catch (_: IllegalStateException) {}
                }
            }
            PlaybackMode.UNAVAILABLE -> {}
        }
        _state.update { it.copy(isPlaying = false) }
    }

    private fun playWithSdk(track: SpotifyTrack) {
        releaseMediaPlayer()
        spotifyAppRemote?.playerApi?.play(track.uri)
        _state.update { it.copy(playbackMode = PlaybackMode.SPOTIFY_SDK) }
        startSdkPositionTracking()
    }

    private suspend fun playWithWebApiOrFallback(track: SpotifyTrack) {
        releaseMediaPlayer()
        try {
            val body = mapOf("uris" to listOf(track.uri))
            val response = spotifyApi.startPlayback(body)
            if (response.isSuccessful || response.code() == 204) {
                Log.d(TAG, "Web API playback started")
                _state.update { it.copy(playbackMode = PlaybackMode.WEB_API) }
                startWebApiPositionTracking()
                return
            }
            Log.w(TAG, "Web API play failed: ${response.code()}")
        } catch (e: Exception) {
            Log.w(TAG, "Web API play error: ${e.message}")
        }

        // Fallback to preview
        playWithPreview(track)
    }

    private fun playWithPreview(track: SpotifyTrack) {
        val previewUrl = track.previewUrl
        if (previewUrl == null) {
            Log.w(TAG, "No preview URL available")
            _state.update { it.copy(playbackMode = PlaybackMode.UNAVAILABLE, isPlaying = false) }
            return
        }

        _state.update { it.copy(playbackMode = PlaybackMode.PREVIEW) }

        mediaPlayer = MediaPlayer().apply {
            setOnPreparedListener { mp ->
                mp.start()
                _state.update {
                    it.copy(
                        durationMs = mp.duration.toLong(),
                        isPlaying = true
                    )
                }
                startPreviewPositionTracking()
            }
            setOnCompletionListener {
                _state.update { it.copy(isPlaying = false, positionMs = 0) }
                stopPositionTracking()
                emitTrackEnded("preview onCompletion")
            }
            setOnErrorListener { _, what, extra ->
                Log.w(TAG, "MediaPlayer error: what=$what extra=$extra")
                _state.update { it.copy(playbackMode = PlaybackMode.UNAVAILABLE, isPlaying = false) }
                true
            }
            try {
                setDataSource(previewUrl)
                prepareAsync()
            } catch (e: Exception) {
                Log.w(TAG, "MediaPlayer setDataSource failed: ${e.message}")
                _state.update { it.copy(playbackMode = PlaybackMode.UNAVAILABLE, isPlaying = false) }
            }
        }
    }

    fun togglePlayPause() {
        val current = _state.value
        if (current.currentTrack == null) return

        when (current.playbackMode) {
            PlaybackMode.SPOTIFY_SDK -> {
                if (current.isPlaying) {
                    spotifyAppRemote?.playerApi?.pause()
                } else {
                    spotifyAppRemote?.playerApi?.resume()
                }
            }
            PlaybackMode.WEB_API -> {
                scope.launch {
                    try {
                        if (current.isPlaying) {
                            spotifyApi.pausePlayback()
                            _state.update { it.copy(isPlaying = false) }
                            stopPositionTracking()
                        } else {
                            spotifyApi.startPlayback(emptyMap())
                            _state.update { it.copy(isPlaying = true) }
                            startWebApiPositionTracking()
                        }
                    } catch (_: Exception) {}
                }
            }
            PlaybackMode.PREVIEW -> {
                mediaPlayer?.let { mp ->
                    if (mp.isPlaying) {
                        mp.pause()
                        _state.update { it.copy(isPlaying = false) }
                        stopPositionTracking()
                    } else {
                        mp.start()
                        _state.update { it.copy(isPlaying = true) }
                        startPreviewPositionTracking()
                    }
                }
            }
            PlaybackMode.UNAVAILABLE -> {}
        }
    }

    fun seekTo(positionMs: Long) {
        val current = _state.value
        when (current.playbackMode) {
            PlaybackMode.SPOTIFY_SDK -> spotifyAppRemote?.playerApi?.seekTo(positionMs)
            PlaybackMode.WEB_API -> {
                scope.launch {
                    try {
                        // Web API seek requires a separate endpoint, using position_ms as query
                        // For simplicity, just update local state
                    } catch (_: Exception) {}
                }
            }
            PlaybackMode.PREVIEW -> mediaPlayer?.seekTo(positionMs.toInt())
            PlaybackMode.UNAVAILABLE -> {}
        }
        _state.update { it.copy(positionMs = positionMs) }
    }

    fun skipNext() {
        if (sdkConnected) {
            spotifyAppRemote?.playerApi?.skipNext()
        }
    }

    fun skipPrevious() {
        if (sdkConnected) {
            spotifyAppRemote?.playerApi?.skipPrevious()
        }
    }

    fun setVolume(volume: Float) {
        mediaPlayer?.setVolume(volume, volume)
    }

    private fun startSdkPositionTracking() {
        stopPositionTracking()
        positionJob = scope.launch {
            while (isActive) {
                spotifyAppRemote?.playerApi?.playerState?.setResultCallback { playerState ->
                    checkSdkEnd(playerState)
                    _state.update {
                        it.copy(
                            positionMs = playerState.playbackPosition,
                            isPlaying = !playerState.isPaused
                        )
                    }
                }
                delay(1000)
            }
        }
    }

    private fun startWebApiPositionTracking() {
        stopPositionTracking()
        positionJob = scope.launch {
            while (isActive) {
                try {
                    val response = spotifyApi.getCurrentPlayback()
                    if (response.isSuccessful) {
                        response.body()?.let { state ->
                            checkWebApiEnd(state)
                            _state.update {
                                it.copy(
                                    positionMs = state.progressMs ?: it.positionMs,
                                    isPlaying = state.isPlaying ?: it.isPlaying
                                )
                            }
                        }
                    }
                } catch (_: Exception) {}
                delay(1000)
            }
        }
    }

    private fun startPreviewPositionTracking() {
        stopPositionTracking()
        positionJob = scope.launch {
            while (isActive) {
                mediaPlayer?.let { mp ->
                    try {
                        if (mp.isPlaying) {
                            _state.update { it.copy(positionMs = mp.currentPosition.toLong()) }
                        }
                    } catch (_: IllegalStateException) {}
                }
                delay(1000)
            }
        }
    }

    private fun stopPositionTracking() {
        positionJob?.cancel()
        positionJob = null
    }

    private fun releaseMediaPlayer() {
        stopPositionTracking()
        mediaPlayer?.apply {
            try {
                if (isPlaying) stop()
                release()
            } catch (_: IllegalStateException) {}
        }
        mediaPlayer = null
    }

    fun disconnect() {
        releaseMediaPlayer()
        spotifyAppRemote?.let { SpotifyAppRemote.disconnect(it) }
        spotifyAppRemote = null
        sdkConnected = false
        scope.cancel()
    }

    companion object {
        private const val TAG = "PlayerManager"
    }
}
