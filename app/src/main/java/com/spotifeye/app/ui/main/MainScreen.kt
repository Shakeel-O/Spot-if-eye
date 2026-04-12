package com.spotifeye.app.ui.main

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.spotifeye.app.ui.settings.SettingsScreen
import com.spotifeye.app.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    viewModel: MainViewModel = hiltViewModel()
) {
    var showSettings by rememberSaveable { mutableStateOf(false) }

    if (showSettings) {
        SettingsScreen(onBack = { showSettings = false })
        return
    }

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

    Scaffold(
        containerColor = Background,
        topBar = {
            TopAppBar(
                title = { Text("Spot-if-eye", color = TextPrimary) },
                actions = {
                    IconButton(onClick = { showSettings = true }) {
                        Icon(
                            Icons.Default.Settings,
                            contentDescription = "Settings",
                            tint = TextPrimary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Background,
                    titleContentColor = TextPrimary,
                    actionIconContentColor = TextPrimary
                )
            )
        }
    ) { padding ->
        Box(modifier = Modifier.padding(padding)) {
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
