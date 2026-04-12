package com.spotifeye.app.ui.main

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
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
    val playerState by viewModel.playerState.collectAsStateWithLifecycle()
    val lyricsState by viewModel.lyricsState.collectAsStateWithLifecycle()
    val volume by viewModel.volume.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.connectPlayer()
    }

    val configuration = LocalConfiguration.current
    val isWide = configuration.screenWidthDp >= 600

    Box(modifier = Modifier.fillMaxSize()) {
        if (isWide) {
            WideLayout(
                query = query,
                onQueryChange = viewModel::onQueryChange,
                searchResults = searchResults,
                isSearching = isSearching,
                selectedTrackId = playerState.currentTrack?.id,
                noResultsQuery = noResultsQuery,
                onTrackClick = viewModel::onTrackSelected,
                playerState = playerState,
                lyricsState = lyricsState,
                volume = volume,
                onTogglePlayPause = viewModel::togglePlayPause,
                onSeek = viewModel::seekTo,
                onSkipNext = viewModel::skipNext,
                onSkipPrevious = viewModel::skipPrevious,
                onVolumeChange = viewModel::onVolumeChange
            )
        } else {
            CompactLayout(
                query = query,
                onQueryChange = viewModel::onQueryChange,
                searchResults = searchResults,
                isSearching = isSearching,
                selectedTrackId = playerState.currentTrack?.id,
                noResultsQuery = noResultsQuery,
                onTrackClick = viewModel::onTrackSelected,
                playerState = playerState,
                lyricsState = lyricsState,
                volume = volume,
                onTogglePlayPause = viewModel::togglePlayPause,
                onSeek = viewModel::seekTo,
                onSkipNext = viewModel::skipNext,
                onSkipPrevious = viewModel::skipPrevious,
                onVolumeChange = viewModel::onVolumeChange
            )
        }

        // Gear icon: top-right overlay, same position in both compact and wide layouts.
        IconButton(
            onClick = viewModel::openSettings,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(4.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Settings,
                contentDescription = "Settings",
                tint = TextSecondary
            )
        }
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
    onTrackClick: (SpotifyTrack) -> Unit,
    playerState: PlayerUiState,
    lyricsState: LyricsState,
    volume: Float,
    onTogglePlayPause: () -> Unit,
    onSeek: (Long) -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onVolumeChange: (Float) -> Unit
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
    onTrackClick: (SpotifyTrack) -> Unit,
    playerState: PlayerUiState,
    lyricsState: LyricsState,
    volume: Float,
    onTogglePlayPause: () -> Unit,
    onSeek: (Long) -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onVolumeChange: (Float) -> Unit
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
