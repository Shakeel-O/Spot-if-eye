package com.spotifeye.app.data.model

import com.google.gson.annotations.SerializedName

data class SearchResponse(
    val tracks: TrackPaging?
)

data class TrackPaging(
    val items: List<SpotifyTrack>,
    val total: Int,
    val limit: Int,
    val offset: Int
)

data class SpotifyTrack(
    val id: String,
    val name: String,
    val uri: String,
    @SerializedName("duration_ms") val durationMs: Long,
    @SerializedName("preview_url") val previewUrl: String?,
    val artists: List<SpotifyArtist>,
    val album: SpotifyAlbum,
    @SerializedName("external_urls") val externalUrls: ExternalUrls
) {
    val artistNames: String get() = artists.joinToString(", ") { it.name }
    val albumArtUrl: String? get() = album.images.firstOrNull()?.url
    val smallAlbumArtUrl: String?
        get() = album.images.find { it.height in 60..320 }?.url ?: album.images.lastOrNull()?.url
}

data class SpotifyArtist(
    val id: String,
    val name: String
)

data class SpotifyAlbum(
    val id: String,
    val name: String,
    val images: List<SpotifyImage>
)

data class SpotifyImage(
    val url: String,
    val height: Int?,
    val width: Int?
)

data class ExternalUrls(
    val spotify: String?
)

data class PlaybackState(
    @SerializedName("progress_ms") val progressMs: Long?,
    @SerializedName("is_playing") val isPlaying: Boolean?,
    val item: PlaybackItem?
)

data class PlaybackItem(
    val id: String?,
    @SerializedName("duration_ms") val durationMs: Long?
)
