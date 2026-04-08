package com.spotifeye.app.ui.player

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import coil.compose.AsyncImage
import com.spotifeye.app.data.model.SpotifyTrack
import com.spotifeye.app.player.PlaybackMode
import com.spotifeye.app.ui.search.formatDuration
import com.spotifeye.app.ui.theme.*

@Composable
fun PlayerSection(
    currentTrack: SpotifyTrack?,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    playbackMode: PlaybackMode,
    volume: Float,
    onTogglePlayPause: () -> Unit,
    onSeek: (Long) -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onVolumeChange: (Float) -> Unit,
    sleepTimerEndTimeMs: Long?,
    onSetSleepTimer: (Long) -> Unit,
    onCancelSleepTimer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    Column(
        modifier = modifier
            .animateContentSize()
            .padding(horizontal = 16.dp)
    ) {
        if (currentTrack == null) {
            Box(
                modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Select a track to play",
                    color = TextMuted,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            return@Column
        }

        // Album art
        AsyncImage(
            model = currentTrack.albumArtUrl,
            contentDescription = "${currentTrack.album.name} cover",
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(12.dp)),
            contentScale = ContentScale.Crop
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Track info
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = currentTrack.name,
                    color = TextPrimary,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = currentTrack.artistNames,
                    color = TextSecondary,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Open in Spotify
            IconButton(
                onClick = {
                    val intent = Intent(
                        Intent.ACTION_VIEW,
                        Uri.parse("https://open.spotify.com/track/${currentTrack.id}")
                    )
                    context.startActivity(intent)
                }
            ) {
                Icon(
                    Icons.Default.OpenInNew,
                    contentDescription = "Open in Spotify",
                    tint = SpotifyGreen
                )
            }
        }

        // Preview chip
        if (playbackMode == PlaybackMode.PREVIEW) {
            Spacer(modifier = Modifier.height(4.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = SurfaceElevated
            ) {
                Text(
                    text = "Preview only",
                    color = TextMuted,
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        } else if (playbackMode == PlaybackMode.UNAVAILABLE) {
            Spacer(modifier = Modifier.height(4.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = SurfaceElevated
            ) {
                Text(
                    text = "Playback unavailable",
                    color = TextMuted,
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Progress bar
        Column {
            var isSeeking by remember { mutableStateOf(false) }
            var seekPosition by remember { mutableFloatStateOf(0f) }

            Slider(
                value = if (isSeeking) seekPosition else positionMs.toFloat(),
                onValueChange = { value ->
                    isSeeking = true
                    seekPosition = value
                },
                onValueChangeFinished = {
                    onSeek(seekPosition.toLong())
                    isSeeking = false
                },
                valueRange = 0f..durationMs.toFloat().coerceAtLeast(1f),
                colors = SliderDefaults.colors(
                    thumbColor = SpotifyGreen,
                    activeTrackColor = SpotifyGreen,
                    inactiveTrackColor = DividerColor
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = formatDuration(if (isSeeking) seekPosition.toLong() else positionMs),
                    color = TextMuted,
                    style = MaterialTheme.typography.labelSmall
                )
                Text(
                    text = formatDuration(durationMs),
                    color = TextMuted,
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Volume slider (left side)
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Default.VolumeDown,
                    contentDescription = "Volume",
                    tint = TextSecondary,
                    modifier = Modifier.size(18.dp)
                )
                Slider(
                    value = volume,
                    onValueChange = onVolumeChange,
                    colors = SliderDefaults.colors(
                        thumbColor = TextSecondary,
                        activeTrackColor = TextSecondary,
                        inactiveTrackColor = DividerColor
                    ),
                    modifier = Modifier.weight(1f)
                )
            }

            // Playback controls
            IconButton(onClick = onSkipPrevious) {
                Icon(
                    Icons.Default.SkipPrevious,
                    contentDescription = "Previous",
                    tint = TextPrimary,
                    modifier = Modifier.size(32.dp)
                )
            }

            IconButton(
                onClick = onTogglePlayPause,
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(SpotifyGreen)
            ) {
                Icon(
                    if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = if (isPlaying) "Pause" else "Play",
                    tint = Background,
                    modifier = Modifier.size(32.dp)
                )
            }

            IconButton(onClick = onSkipNext) {
                Icon(
                    Icons.Default.SkipNext,
                    contentDescription = "Next",
                    tint = TextPrimary,
                    modifier = Modifier.size(32.dp)
                )
            }

            // Sleep timer (right side, mirrors the volume slider on the left)
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterEnd
            ) {
                SleepTimerControl(
                    endTimeMs = sleepTimerEndTimeMs,
                    onSetTimer = onSetSleepTimer,
                    onCancelTimer = onCancelSleepTimer
                )
            }
        }
    }
}

@Composable
private fun SleepTimerControl(
    endTimeMs: Long?,
    onSetTimer: (Long) -> Unit,
    onCancelTimer: () -> Unit
) {
    var showDialog by remember { mutableStateOf(false) }

    // Tick every second so the countdown updates while a timer is active.
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(endTimeMs) {
        if (endTimeMs == null) return@LaunchedEffect
        while (true) {
            nowMs = System.currentTimeMillis()
            if (nowMs >= endTimeMs) break
            delay(1000)
        }
    }

    val remainingMs = endTimeMs?.let { (it - nowMs).coerceAtLeast(0L) }

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        IconButton(onClick = { showDialog = true }) {
            Icon(
                Icons.Default.Bedtime,
                contentDescription = "Sleep timer",
                tint = if (remainingMs != null && remainingMs > 0) SpotifyGreen else TextSecondary,
                modifier = Modifier.size(22.dp)
            )
        }
        if (remainingMs != null && remainingMs > 0) {
            Text(
                text = formatCountdown(remainingMs),
                color = SpotifyGreen,
                style = MaterialTheme.typography.labelSmall
            )
        }
    }

    if (showDialog) {
        SleepTimerDialog(
            isActive = remainingMs != null && remainingMs > 0,
            onPick = { minutes ->
                onSetTimer(minutes * 60_000L)
                showDialog = false
            },
            onCancelTimer = {
                onCancelTimer()
                showDialog = false
            },
            onDismiss = { showDialog = false }
        )
    }
}

@Composable
private fun SleepTimerDialog(
    isActive: Boolean,
    onPick: (Int) -> Unit,
    onCancelTimer: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Sleep timer", color = TextPrimary) },
        text = {
            Column {
                listOf(5, 15, 30, 45, 60).forEach { minutes ->
                    TextButton(
                        onClick = { onPick(minutes) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (minutes == 60) "1 hour" else "$minutes minutes",
                            color = TextPrimary,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        },
        confirmButton = {
            if (isActive) {
                TextButton(onClick = onCancelTimer) {
                    Text("Cancel timer", color = SpotifyGreen)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = TextSecondary)
            }
        },
        containerColor = SurfaceElevated
    )
}

private fun formatCountdown(ms: Long): String {
    val totalSeconds = ms / 1000
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "$minutes:${seconds.toString().padStart(2, '0')}"
}
