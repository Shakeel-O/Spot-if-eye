package com.spotifeye.app.ui.main

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.spotifeye.app.data.model.LyricsState
import com.spotifeye.app.data.model.SpotifyTrack
import com.spotifeye.app.data.repository.LyricsRepository
import com.spotifeye.app.data.repository.SearchRepository
import com.spotifeye.app.data.storage.RecentlyPlayedStore
import com.spotifeye.app.player.PlayerManager
import com.spotifeye.app.player.PlayerUiState
import com.spotifeye.app.player.SleepTimerManager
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
    private val recentlyPlayedStore: RecentlyPlayedStore,
    private val sleepTimerManager: SleepTimerManager,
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

    // Playback queue (captured from the list the current track was picked from)
    private var playbackQueue: List<SpotifyTrack> = emptyList()
    private var currentIndex: Int = -1

    // Recently played tracks, persisted across app restarts
    private val _recentlyPlayed = MutableStateFlow<List<SpotifyTrack>>(emptyList())
    val recentlyPlayed: StateFlow<List<SpotifyTrack>> = _recentlyPlayed.asStateFlow()

    // Sleep timer end time (epoch ms), null when no timer active
    val sleepTimerEndTimeMs: StateFlow<Long?> = sleepTimerManager.endTimeMs

    init {
        _recentlyPlayed.value = recentlyPlayedStore.load()

        // Auto-advance to the next queued track when the current one ends.
        playerManager.trackEnded
            .onEach { autoAdvance() }
            .launchIn(viewModelScope)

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

    private fun autoAdvance() {
        val nextIdx = currentIndex + 1
        if (nextIdx in playbackQueue.indices) {
            currentIndex = nextIdx
            playTrack(playbackQueue[nextIdx])
        }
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

    fun onTrackSelected(track: SpotifyTrack, source: List<SpotifyTrack> = emptyList()) {
        // Capture the source list as the playback queue so skip next/previous
        // can walk through it. If no source is provided, fall back to the
        // current search results.
        val queue = source.ifEmpty { _searchResults.value }
        val index = queue.indexOfFirst { it.id == track.id }
        if (index >= 0) {
            playbackQueue = queue
            currentIndex = index
        } else {
            playbackQueue = listOf(track)
            currentIndex = 0
        }
        addToRecentlyPlayed(track)
        playTrack(track)
    }

    private fun addToRecentlyPlayed(track: SpotifyTrack) {
        val updated = (listOf(track) + _recentlyPlayed.value.filterNot { it.id == track.id })
            .take(RecentlyPlayedStore.MAX_SIZE)
        _recentlyPlayed.value = updated
        recentlyPlayedStore.save(updated)
    }

    private fun playTrack(track: SpotifyTrack) {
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

    fun skipNext() {
        if (currentIndex < 0 || currentIndex >= playbackQueue.size - 1) return
        currentIndex += 1
        playTrack(playbackQueue[currentIndex])
    }

    fun skipPrevious() {
        if (currentIndex <= 0) return
        currentIndex -= 1
        playTrack(playbackQueue[currentIndex])
    }

    fun onVolumeChange(newVolume: Float) {
        _volume.value = newVolume
        playerManager.setVolume(newVolume)
    }

    fun setSleepTimer(durationMs: Long) = sleepTimerManager.setTimer(durationMs)
    fun cancelSleepTimer() = sleepTimerManager.cancelTimer()

    fun connectPlayer() = playerManager.connectSpotify()

    override fun onCleared() {
        super.onCleared()
        playerManager.disconnect()
    }
}
