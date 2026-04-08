package com.spotifeye.app.data.repository

import com.spotifeye.app.data.api.LrcLibApi
import com.spotifeye.app.data.api.LyricaApi
import com.spotifeye.app.data.model.LyricsSource
import com.spotifeye.app.data.model.LyricsState
import com.spotifeye.app.data.model.SyncedLyricLine
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LyricsRepository @Inject constructor(
    private val lrcLibApi: LrcLibApi,
    private val lyricaApi: LyricaApi
) {
    suspend fun fetchLyrics(trackName: String, artistName: String): LyricsState {
        // Try LRCLIB first
        val lrcLibResult = tryLrcLib(trackName, artistName)
        if (lrcLibResult !is LyricsState.NotFound) {
            return lrcLibResult
        }

        // If LRCLIB returns NotFound, try Lyrica as fallback
        return tryLyrica(trackName, artistName)
    }

    private suspend fun tryLrcLib(trackName: String, artistName: String): LyricsState {
        return try {
            val response = lrcLibApi.getLyrics(
                trackName = trackName,
                artistName = artistName
            )
            when {
                !response.syncedLyrics.isNullOrBlank() -> {
                    val lines = SyncedLyricLine.parse(response.syncedLyrics)
                    if (lines.isNotEmpty()) {
                        LyricsState.Synced(lines, response.syncedLyrics, LyricsSource.LRCLIB)
                    } else if (!response.plainLyrics.isNullOrBlank()) {
                        LyricsState.Plain(response.plainLyrics, LyricsSource.LRCLIB)
                    } else {
                        LyricsState.NotFound
                    }
                }
                !response.plainLyrics.isNullOrBlank() -> LyricsState.Plain(response.plainLyrics, LyricsSource.LRCLIB)
                else -> LyricsState.NotFound
            }
        } catch (e: Exception) {
            LyricsState.NotFound
        }
    }

    private suspend fun tryLyrica(trackName: String, artistName: String): LyricsState {
        return try {
            val response = lyricaApi.getLyrics(
                artist = artistName,
                song = trackName,
                timestamps = true
            )

            if (response.status == "error" || response.data == null) {
                return LyricsState.NotFound
            }

            val data = response.data
            when {
                data.hasTimestamps && !data.timed_lyrics.isNullOrEmpty() -> {
                    val lines = SyncedLyricLine.fromLyricaTimedLyrics(data.timed_lyrics)
                    val rawSynced = data.lyrics ?: ""
                    LyricsState.Synced(lines, rawSynced, LyricsSource.LYRICA)
                }
                !data.lyrics.isNullOrBlank() -> {
                    LyricsState.Plain(data.lyrics, LyricsSource.LYRICA)
                }
                else -> LyricsState.NotFound
            }
        } catch (e: Exception) {
            LyricsState.NotFound
        }
    }
}
