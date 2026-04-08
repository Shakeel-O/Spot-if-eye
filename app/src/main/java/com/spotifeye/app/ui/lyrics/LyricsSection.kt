package com.spotifeye.app.ui.lyrics

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spotifeye.app.data.model.LyricsSource
import com.spotifeye.app.data.model.LyricsState
import com.spotifeye.app.data.model.SyncedLyricLine
import com.spotifeye.app.ui.components.ShimmerLyricsLoader
import com.spotifeye.app.ui.theme.*

@Composable
fun LyricsSection(
    lyricsState: LyricsState,
    currentPositionMs: Long,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    Box(modifier = modifier) {
        when (lyricsState) {
            is LyricsState.Idle -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Lyrics will appear here",
                        color = TextMuted,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            is LyricsState.Loading -> {
                ShimmerLyricsLoader(modifier = Modifier.fillMaxSize())
            }

            is LyricsState.Synced -> {
                Column(modifier = Modifier.fillMaxSize()) {
                    SourceLabel(
                        source = lyricsState.source,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                    )
                    SyncedLyricsView(
                        lines = lyricsState.lines,
                        rawSynced = lyricsState.rawSynced,
                        currentPositionMs = currentPositionMs,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Copy button
                CopyButton(
                    modifier = Modifier.align(Alignment.TopEnd),
                    onClick = {
                        val plainText = SyncedLyricLine.stripTimestamps(lyricsState.rawSynced)
                        copyToClipboard(context, plainText)
                    }
                )
            }

            is LyricsState.Plain -> {
                Column(modifier = Modifier.fillMaxSize()) {
                    SourceLabel(
                        source = lyricsState.source,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp, bottom = 8.dp)
                    )
                    Text(
                        text = lyricsState.text,
                        color = TextSecondary,
                        style = MaterialTheme.typography.bodyMedium,
                        lineHeight = 24.sp,
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp)
                    )
                }

                CopyButton(
                    modifier = Modifier.align(Alignment.TopEnd),
                    onClick = { copyToClipboard(context, lyricsState.text) }
                )
            }

            is LyricsState.NotFound -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No lyrics available",
                        color = TextMuted,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            is LyricsState.Error -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = lyricsState.message,
                        color = TextMuted,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }
    }
}

@Composable
private fun SyncedLyricsView(
    lines: List<SyncedLyricLine>,
    rawSynced: String,
    currentPositionMs: Long,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()

    val currentIndex = remember(currentPositionMs, lines) {
        var index = -1
        for (i in lines.indices) {
            val line = lines[i]
            val isInRange = if (line.endTimeMs != null) {
                // Use explicit end time if available
                currentPositionMs >= line.timeMs && currentPositionMs < line.endTimeMs
            } else {
                // Fallback to start time comparison
                line.timeMs <= currentPositionMs
            }

            if (isInRange) {
                index = i
                if (line.endTimeMs != null) {
                    // If we have end time and we're in range, this is definitely the current line
                    break
                }
            } else if (line.timeMs > currentPositionMs) {
                // We've passed the current position
                break
            }
        }
        index.coerceAtLeast(0)
    }

    LaunchedEffect(currentIndex) {
        if (lines.isNotEmpty()) {
            val targetIndex = (currentIndex - 2).coerceAtLeast(0)
            listState.animateScrollToItem(targetIndex)
        }
    }

    LazyColumn(
        state = listState,
        modifier = modifier.padding(horizontal = 16.dp),
        contentPadding = PaddingValues(vertical = 48.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        itemsIndexed(lines) { index, line ->
            val isCurrent = index == currentIndex
            Text(
                text = line.text,
                color = if (isCurrent) SpotifyGreen else TextMuted,
                fontSize = if (isCurrent) 20.sp else 16.sp,
                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize()
            )
        }
    }
}

@Composable
private fun SourceLabel(
    source: LyricsSource,
    modifier: Modifier = Modifier
) {
    val sourceText = when (source) {
        LyricsSource.LRCLIB -> "Lyrics from LRCLIB"
        LyricsSource.LYRICA -> "Lyrics from Lyrica"
    }

    Text(
        text = sourceText,
        color = TextMuted,
        fontSize = 12.sp,
        textAlign = TextAlign.Center,
        modifier = modifier
    )
}

@Composable
private fun CopyButton(
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    IconButton(
        onClick = onClick,
        modifier = modifier.padding(8.dp)
    ) {
        Icon(
            Icons.Default.ContentCopy,
            contentDescription = "Copy lyrics",
            tint = TextSecondary,
            modifier = Modifier.size(20.dp)
        )
    }
}

private fun copyToClipboard(context: Context, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    val clip = ClipData.newPlainText("lyrics", text)
    clipboard.setPrimaryClip(clip)
}
