package com.spotifeye.app.data.repository

import com.spotifeye.app.data.api.SpotifyApi
import com.spotifeye.app.data.model.SpotifyTrack
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SearchRepository @Inject constructor(
    private val spotifyApi: SpotifyApi
) {
    suspend fun searchTracks(query: String): Result<List<SpotifyTrack>> {
        return try {
            val response = spotifyApi.search(query)
            Result.success(response.tracks?.items ?: emptyList())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
