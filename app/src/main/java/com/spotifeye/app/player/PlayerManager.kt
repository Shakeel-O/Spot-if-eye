package com.spotifeye.app.player

import android.content.Context
import android.media.MediaPlayer
import android.util.Log
import com.spotifeye.app.BuildConfig
import com.spotifeye.app.data.api.SpotifyApi
import com.spotifeye.app.data.model.SpotifyTrack
import com.spotify.android.appremote.api.ConnectionParams
import com.spotify.android.appremote.api.Connector
import com.spotify.android.appremote.api.SpotifyAppRemote
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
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

    private var sdkConnected = false
    private var seekInFlight = false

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
            if (!seekInFlight) {
                _state.update {
                    it.copy(
                        isPlaying = !playerState.isPaused,
                        positionMs = playerState.playbackPosition,
                        durationMs = playerState.track?.duration ?: it.durationMs
                    )
                }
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

        if (sdkConnected) {
            playWithSdk(track)
        } else {
            scope.launch { playWithWebApiOrFallback(track) }
        }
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
        _state.update { it.copy(positionMs = positionMs) }
        seekInFlight = true

        when (_state.value.playbackMode) {
            PlaybackMode.SPOTIFY_SDK -> {
                spotifyAppRemote?.playerApi?.seekTo(positionMs)?.setResultCallback {
                    seekInFlight = false
                }
            }
            PlaybackMode.WEB_API -> {
                scope.launch {
                    try {
                        spotifyApi.seekToPosition(positionMs)
                    } catch (_: Exception) {}
                    seekInFlight = false
                }
            }
            PlaybackMode.PREVIEW -> {
                mediaPlayer?.seekTo(positionMs.toInt())
                seekInFlight = false
            }
            PlaybackMode.UNAVAILABLE -> {
                seekInFlight = false
            }
        }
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
        when (_state.value.playbackMode) {
            PlaybackMode.SPOTIFY_SDK -> {
                // SDK doesn't expose volume control; fall through to Web API
                scope.launch {
                    try {
                        spotifyApi.setVolume((volume * 100).toInt().coerceIn(0, 100))
                    } catch (_: Exception) {}
                }
            }
            PlaybackMode.WEB_API -> {
                scope.launch {
                    try {
                        spotifyApi.setVolume((volume * 100).toInt().coerceIn(0, 100))
                    } catch (_: Exception) {}
                }
            }
            PlaybackMode.PREVIEW -> {
                mediaPlayer?.setVolume(volume, volume)
            }
            PlaybackMode.UNAVAILABLE -> {}
        }
    }

    private fun startSdkPositionTracking() {
        stopPositionTracking()
        positionJob = scope.launch {
            while (isActive) {
                spotifyAppRemote?.playerApi?.playerState?.setResultCallback { playerState ->
                    if (!seekInFlight) {
                        _state.update {
                            it.copy(
                                positionMs = playerState.playbackPosition,
                                isPlaying = !playerState.isPaused
                            )
                        }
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
                            if (!seekInFlight) {
                                _state.update {
                                    it.copy(
                                        positionMs = state.progressMs ?: it.positionMs,
                                        isPlaying = state.isPlaying ?: it.isPlaying
                                    )
                                }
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
                        if (mp.isPlaying && !seekInFlight) {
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
