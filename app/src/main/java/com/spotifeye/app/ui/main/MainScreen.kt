package com.spotifeye.app.ui.main

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.spotifeye.app.data.model.LyricsState
import com.spotifeye.app.data.model.SpotifyTrack
import com.spotifeye.app.player.PlayerUiState
import com.spotifeye.app.ui.lyrics.LyricsSection
import com.spotifeye.app.ui.player.PlayerSection
import com.spotifeye.app.ui.search.SearchSection
import com.spotifeye.app.ui.theme.*

@Composable
fun MainScreen(
    viewModel: MainViewModel = hiltViewModel()
) {
    val query by viewModel.query.collectAsStateWithLifecycle()
    val searchResults by viewModel.searchResults.collectAsStateWithLifecycle()
    val isSearching by viewModel.isSearching.collectAsStateWithLifecycle()
    val noResultsQuery by viewModel.noResultsQuery.collectAsStateWithLifecycle()
    val recentlyPlayed by viewModel.recentlyPlayed.collectAsStateWithLifecycle()
    val playerState by viewModel.playerState.collectAsStateWithLifecycle()
    val lyricsState by viewModel.lyricsState.collectAsStateWithLifecycle()
    val volume by viewModel.volume.collectAsStateWithLifecycle()
    val sleepTimerEndTimeMs by viewModel.sleepTimerEndTimeMs.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.connectPlayer()
    }

    val configuration = LocalConfiguration.current
    val isWide = configuration.screenWidthDp >= 600

    if (isWide) {
        WideLayout(
            query = query,
            onQueryChange = viewModel::onQueryChange,
            searchResults = searchResults,
            isSearching = isSearching,
            selectedTrackId = playerState.currentTrack?.id,
            noResultsQuery = noResultsQuery,
            recentlyPlayed = recentlyPlayed,
            onTrackClick = { track, source -> viewModel.onTrackSelected(track, source) },
            playerState = playerState,
            lyricsState = lyricsState,
            volume = volume,
            onTogglePlayPause = viewModel::togglePlayPause,
            onSeek = viewModel::seekTo,
            onSkipNext = viewModel::skipNext,
            onSkipPrevious = viewModel::skipPrevious,
            onVolumeChange = viewModel::onVolumeChange,
            sleepTimerEndTimeMs = sleepTimerEndTimeMs,
            onSetSleepTimer = viewModel::setSleepTimer,
            onCancelSleepTimer = viewModel::cancelSleepTimer
        )
    } else {
        CompactLayout(
            query = query,
            onQueryChange = viewModel::onQueryChange,
            searchResults = searchResults,
            isSearching = isSearching,
            selectedTrackId = playerState.currentTrack?.id,
            noResultsQuery = noResultsQuery,
            recentlyPlayed = recentlyPlayed,
            onTrackClick = { track, source -> viewModel.onTrackSelected(track, source) },
            playerState = playerState,
            lyricsState = lyricsState,
            volume = volume,
            onTogglePlayPause = viewModel::togglePlayPause,
            onSeek = viewModel::seekTo,
            onSkipNext = viewModel::skipNext,
            onSkipPrevious = viewModel::skipPrevious,
            onVolumeChange = viewModel::onVolumeChange,
            sleepTimerEndTimeMs = sleepTimerEndTimeMs,
            onSetSleepTimer = viewModel::setSleepTimer,
            onCancelSleepTimer = viewModel::cancelSleepTimer
        )
    }
}

@Composable
private fun CompactLayout(
    query: String,
    onQueryChange: (String) -> Unit,
    searchResults: List<SpotifyTrack>,
    isSearching: Boolean,
    selectedTrackId: String?,
    noResultsQuery: String?,
    recentlyPlayed: List<SpotifyTrack>,
    onTrackClick: (SpotifyTrack, List<SpotifyTrack>) -> Unit,
    playerState: PlayerUiState,
    lyricsState: LyricsState,
    volume: Float,
    onTogglePlayPause: () -> Unit,
    onSeek: (Long) -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onVolumeChange: (Float) -> Unit,
    sleepTimerEndTimeMs: Long?,
    onSetSleepTimer: (Long) -> Unit,
    onCancelSleepTimer: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
    ) {
        // Top half: Search
        SearchSection(
            query = query,
            onQueryChange = onQueryChange,
            results = searchResults,
            isLoading = isSearching,
            selectedTrackId = selectedTrackId,
            noResultsQuery = noResultsQuery,
            recentlyPlayed = recentlyPlayed,
            onTrackClick = onTrackClick,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        )

        HorizontalDivider(color = DividerColor, thickness = 1.dp)

        // Bottom half: Player + Lyrics (no verticalScroll — LyricsSection handles its own scrolling)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            PlayerSection(
                currentTrack = playerState.currentTrack,
                isPlaying = playerState.isPlaying,
                positionMs = playerState.positionMs,
                durationMs = playerState.durationMs,
                playbackMode = playerState.playbackMode,
                volume = volume,
                onTogglePlayPause = onTogglePlayPause,
                onSeek = onSeek,
                onSkipNext = onSkipNext,
                onSkipPrevious = onSkipPrevious,
                onVolumeChange = onVolumeChange,
                sleepTimerEndTimeMs = sleepTimerEndTimeMs,
                onSetSleepTimer = onSetSleepTimer,
                onCancelSleepTimer = onCancelSleepTimer,
                modifier = Modifier.fillMaxWidth()
            )

            HorizontalDivider(
                color = DividerColor,
                thickness = 1.dp,
                modifier = Modifier.padding(vertical = 4.dp)
            )

            LyricsSection(
                lyricsState = lyricsState,
                currentPositionMs = playerState.positionMs,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            )
        }
    }
}

@Composable
private fun WideLayout(
    query: String,
    onQueryChange: (String) -> Unit,
    searchResults: List<SpotifyTrack>,
    isSearching: Boolean,
    selectedTrackId: String?,
    noResultsQuery: String?,
    recentlyPlayed: List<SpotifyTrack>,
    onTrackClick: (SpotifyTrack, List<SpotifyTrack>) -> Unit,
    playerState: PlayerUiState,
    lyricsState: LyricsState,
    volume: Float,
    onTogglePlayPause: () -> Unit,
    onSeek: (Long) -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onVolumeChange: (Float) -> Unit,
    sleepTimerEndTimeMs: Long?,
    onSetSleepTimer: (Long) -> Unit,
    onCancelSleepTimer: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
    ) {
        // Left: Search
        SearchSection(
            query = query,
            onQueryChange = onQueryChange,
            results = searchResults,
            isLoading = isSearching,
            selectedTrackId = selectedTrackId,
            noResultsQuery = noResultsQuery,
            recentlyPlayed = recentlyPlayed,
            onTrackClick = onTrackClick,
            modifier = Modifier
                .fillMaxHeight()
                .weight(1f)
        )

        // Vertical divider
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .width(1.dp)
                .background(DividerColor)
        )

        // Right: Player + Lyrics (no verticalScroll — LyricsSection handles its own scrolling)
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .weight(1f)
        ) {
            PlayerSection(
                currentTrack = playerState.currentTrack,
                isPlaying = playerState.isPlaying,
                positionMs = playerState.positionMs,
                durationMs = playerState.durationMs,
                playbackMode = playerState.playbackMode,
                volume = volume,
                onTogglePlayPause = onTogglePlayPause,
                onSeek = onSeek,
                onSkipNext = onSkipNext,
                onSkipPrevious = onSkipPrevious,
                onVolumeChange = onVolumeChange,
                sleepTimerEndTimeMs = sleepTimerEndTimeMs,
                onSetSleepTimer = onSetSleepTimer,
                onCancelSleepTimer = onCancelSleepTimer,
                modifier = Modifier.fillMaxWidth()
            )

            HorizontalDivider(
                color = DividerColor,
                thickness = 1.dp,
                modifier = Modifier.padding(vertical = 4.dp)
            )

            LyricsSection(
                lyricsState = lyricsState,
                currentPositionMs = playerState.positionMs,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            )
        }
    }
}
