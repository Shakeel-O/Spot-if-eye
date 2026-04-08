package com.spotifeye.app.ui.search

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.spotifeye.app.data.model.SpotifyTrack
import com.spotifeye.app.ui.theme.*

@Composable
fun SearchSection(
    query: String,
    onQueryChange: (String) -> Unit,
    results: List<SpotifyTrack>,
    isLoading: Boolean,
    selectedTrackId: String?,
    noResultsQuery: String?,
    recentlyPlayed: List<SpotifyTrack>,
    onTrackClick: (SpotifyTrack, List<SpotifyTrack>) -> Unit,
    modifier: Modifier = Modifier
) {
    val showRecentlyPlayed = query.isEmpty() && recentlyPlayed.isNotEmpty()
    Column(modifier = modifier) {
        // Search bar
        TextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            placeholder = {
                Text("Search tracks...", color = TextMuted)
            },
            leadingIcon = {
                Icon(
                    Icons.Default.Search,
                    contentDescription = "Search",
                    tint = TextSecondary
                )
            },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(
                            Icons.Default.Clear,
                            contentDescription = "Clear",
                            tint = TextSecondary
                        )
                    }
                }
            },
            colors = TextFieldDefaults.colors(
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary,
                cursorColor = SpotifyGreen,
                focusedContainerColor = SurfaceElevated,
                unfocusedContainerColor = Surface,
                focusedIndicatorColor = SpotifyGreen,
                unfocusedIndicatorColor = DividerColor
            ),
            shape = RoundedCornerShape(12.dp),
            singleLine = true
        )

        Column(modifier = Modifier.fillMaxSize()) {
            androidx.compose.animation.AnimatedVisibility(
                visible = isLoading,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(top = 32.dp),
                    contentAlignment = Alignment.TopCenter
                ) {
                    CircularProgressIndicator(
                        color = SpotifyGreen,
                        modifier = Modifier.size(32.dp),
                        strokeWidth = 3.dp
                    )
                }
            }

            androidx.compose.animation.AnimatedVisibility(
                visible = !isLoading && noResultsQuery != null,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(top = 32.dp),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Text(
                        text = "No results for \"$noResultsQuery\"",
                        color = TextSecondary,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            androidx.compose.animation.AnimatedVisibility(
                visible = !isLoading && results.isNotEmpty(),
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(vertical = 4.dp)
                ) {
                    items(results, key = { it.id }) { track ->
                        TrackItem(
                            track = track,
                            isSelected = track.id == selectedTrackId,
                            onClick = { onTrackClick(track, results) }
                        )
                    }
                }
            }

            androidx.compose.animation.AnimatedVisibility(
                visible = showRecentlyPlayed,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(vertical = 4.dp)
                ) {
                    item(key = "recently_played_header") {
                        Text(
                            text = "Recently played",
                            color = TextSecondary,
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(
                                start = 16.dp,
                                end = 16.dp,
                                top = 8.dp,
                                bottom = 4.dp
                            )
                        )
                    }
                    items(recentlyPlayed, key = { it.id }) { track ->
                        TrackItem(
                            track = track,
                            isSelected = track.id == selectedTrackId,
                            onClick = { onTrackClick(track, recentlyPlayed) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TrackItem(
    track: SpotifyTrack,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (isSelected) SelectedTrackBg else Background)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AsyncImage(
            model = track.smallAlbumArtUrl,
            contentDescription = "${track.album.name} cover",
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(8.dp)),
            contentScale = ContentScale.Crop
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 12.dp)
        ) {
            Text(
                text = track.name,
                color = if (isSelected) SpotifyGreen else TextPrimary,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${track.artistNames} \u2022 ${track.album.name}",
                color = TextSecondary,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Text(
            text = formatDuration(track.durationMs),
            color = TextMuted,
            style = MaterialTheme.typography.bodySmall
        )
    }
}

fun formatDuration(ms: Long): String {
    val totalSeconds = ms / 1000
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "$minutes:${seconds.toString().padStart(2, '0')}"
}
