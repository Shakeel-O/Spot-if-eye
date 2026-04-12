package com.spotifeye.app.ui.main

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.spotifeye.app.data.model.LyricsState
import com.spotifeye.app.data.model.SpotifyTrack
import com.spotifeye.app.data.repository.LyricsRepository
import com.spotifeye.app.data.repository.SearchRepository
import com.spotifeye.app.player.PlayerManager
import com.spotifeye.app.player.PlayerUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@OptIn(FlowPreview::class)
@HiltViewModel
class MainViewModel @Inject constructor(
    private val searchRepository: SearchRepository,
    private val lyricsRepository: LyricsRepository,
    val playerManager: PlayerManager
) : ViewModel() {

    // Search state
    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    private val _searchResults = MutableStateFlow<List<SpotifyTrack>>(emptyList())
    val searchResults: StateFlow<List<SpotifyTrack>> = _searchResults.asStateFlow()

    private val _isSearching = MutableStateFlow(false)
    val isSearching: StateFlow<Boolean> = _isSearching.asStateFlow()

    private val _noResultsQuery = MutableStateFlow<String?>(null)
    val noResultsQuery: StateFlow<String?> = _noResultsQuery.asStateFlow()

    // Player state
    val playerState: StateFlow<PlayerUiState> = playerManager.state

    // Lyrics state
    private val _lyricsState = MutableStateFlow<LyricsState>(LyricsState.Idle)
    val lyricsState: StateFlow<LyricsState> = _lyricsState.asStateFlow()

    // Volume
    private val _volume = MutableStateFlow(1f)
    val volume: StateFlow<Float> = _volume.asStateFlow()

    // Settings overlay visibility
    private val _showSettings = MutableStateFlow(false)
    val showSettings: StateFlow<Boolean> = _showSettings.asStateFlow()

    fun openSettings() { _showSettings.value = true }
    fun closeSettings() { _showSettings.value = false }

    init {
        // Debounced search
        _query
            .debounce(400)
            .distinctUntilChanged()
            .onEach { query ->
                if (query.isBlank()) {
                    _searchResults.value = emptyList()
                    _noResultsQuery.value = null
                    _isSearching.value = false
                    return@onEach
                }
                performSearch(query)
            }
            .launchIn(viewModelScope)
    }

    fun onQueryChange(newQuery: String) {
        _query.value = newQuery
        if (newQuery.isBlank()) {
            _searchResults.value = emptyList()
            _noResultsQuery.value = null
            _isSearching.value = false
        } else {
            _isSearching.value = true
        }
    }

    private suspend fun performSearch(query: String) {
        _isSearching.value = true
        _noResultsQuery.value = null

        searchRepository.searchTracks(query).fold(
            onSuccess = { tracks ->
                _searchResults.value = tracks
                _noResultsQuery.value = if (tracks.isEmpty()) query else null
                _isSearching.value = false
            },
            onFailure = {
                _searchResults.value = emptyList()
                _noResultsQuery.value = query
                _isSearching.value = false
            }
        )
    }

    fun onTrackSelected(track: SpotifyTrack) {
        playerManager.play(track)
        fetchLyrics(track)
    }

    private fun fetchLyrics(track: SpotifyTrack) {
        _lyricsState.value = LyricsState.Loading
        viewModelScope.launch {
            val artistName = track.artists.firstOrNull()?.name ?: return@launch
            _lyricsState.value = lyricsRepository.fetchLyrics(
                trackName = track.name,
                artistName = artistName
            )
        }
    }

    fun togglePlayPause() = playerManager.togglePlayPause()
    fun seekTo(positionMs: Long) = playerManager.seekTo(positionMs)
    fun skipNext() = playerManager.skipNext()
    fun skipPrevious() = playerManager.skipPrevious()

    fun onVolumeChange(newVolume: Float) {
        _volume.value = newVolume
        playerManager.setVolume(newVolume)
    }

    fun connectPlayer() = playerManager.connectSpotify()

    override fun onCleared() {
        super.onCleared()
        playerManager.disconnect()
    }
}
