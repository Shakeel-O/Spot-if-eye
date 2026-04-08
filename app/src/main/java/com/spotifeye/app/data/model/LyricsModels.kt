package com.spotifeye.app.data.model

data class LrcLibResponse(
    val id: Int,
    val trackName: String?,
    val artistName: String?,
    val albumName: String?,
    val duration: Double?,
    val instrumental: Boolean?,
    val plainLyrics: String?,
    val syncedLyrics: String?
)

data class LyricaResponse(
    val status: String,
    val data: LyricaData?,
    val error: LyricaError?
)

data class LyricaData(
    val title: String,
    val artist: String,
    val hasTimestamps: Boolean,
    val timed_lyrics: List<LyricaTimedLyric>?,
    val lyrics: String?
)

data class LyricaTimedLyric(
    val id: String,
    val start_time: Long,
    val end_time: Long,
    val text: String
)

data class LyricaError(
    val message: String
)

data class SyncedLyricLine(
    val timeMs: Long,
    val text: String,
    val endTimeMs: Long? = null
) {
    companion object {
        private val LRC_PATTERN = Regex("""\[(\d{2}):(\d{2})\.(\d{2,3})](.*)""")

        fun parse(syncedLyrics: String): List<SyncedLyricLine> {
            val lines = syncedLyrics.lines().mapNotNull { line ->
                LRC_PATTERN.matchEntire(line.trim())?.let { match ->
                    val minutes = match.groupValues[1].toLongOrNull() ?: return@let null
                    val seconds = match.groupValues[2].toLongOrNull() ?: return@let null
                    val csStr = match.groupValues[3]
                    val csValue = csStr.toLongOrNull() ?: return@let null
                    val centiseconds = if (csStr.length == 2) csValue * 10L else csValue
                    val timeMs = (minutes * 60L + seconds) * 1000L + centiseconds
                    val text = match.groupValues[4].trim()
                    SyncedLyricLine(timeMs, text)
                }
            }.filter { it.text.isNotEmpty() }

            // Calculate end times based on next line's start time
            return lines.mapIndexed { index, line ->
                val endTime = if (index < lines.size - 1) lines[index + 1].timeMs else null
                line.copy(endTimeMs = endTime)
            }
        }

        fun fromLyricaTimedLyrics(timedLyrics: List<LyricaTimedLyric>): List<SyncedLyricLine> {
            return timedLyrics.map { lyric ->
                SyncedLyricLine(
                    timeMs = lyric.start_time,
                    text = lyric.text,
                    endTimeMs = lyric.end_time
                )
            }
        }

        fun stripTimestamps(syncedLyrics: String): String {
            return syncedLyrics.lines()
                .map { it.replace(Regex("""\[\d{2}:\d{2}\.\d{2,3}]"""), "").trim() }
                .filter { it.isNotEmpty() }
                .joinToString("\n")
        }
    }
}

enum class LyricsSource {
    LRCLIB,
    LYRICA
}

sealed class LyricsState {
    data object Idle : LyricsState()
    data object Loading : LyricsState()
    data class Synced(val lines: List<SyncedLyricLine>, val rawSynced: String, val source: LyricsSource) : LyricsState()
    data class Plain(val text: String, val source: LyricsSource) : LyricsState()
    data object NotFound : LyricsState()
    data class Error(val message: String) : LyricsState()
}
