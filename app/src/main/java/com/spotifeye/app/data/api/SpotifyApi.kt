package com.spotifeye.app.data.api

import com.spotifeye.app.data.model.PlaybackState
import com.spotifeye.app.data.model.SearchResponse
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PUT
import retrofit2.http.Query

interface SpotifyApi {

    @GET("v1/search")
    suspend fun search(
        @Query("q") query: String,
        @Query("type") type: String = "track",
        @Query("limit") limit: Int = 10
    ): SearchResponse

    @PUT("v1/me/player/play")
    suspend fun startPlayback(
        @Body body: Map<String, @JvmSuppressWildcards Any>
    ): Response<Unit>

    @PUT("v1/me/player/pause")
    suspend fun pausePlayback(): Response<Unit>

    @PUT("v1/me/player/volume")
    suspend fun setVolume(
        @Query("volume_percent") volumePercent: Int
    ): Response<Unit>

    @PUT("v1/me/player/seek")
    suspend fun seekToPosition(
        @Query("position_ms") positionMs: Long
    ): Response<Unit>

    @GET("v1/me/player/currently-playing")
    suspend fun getCurrentPlayback(): Response<PlaybackState>
}
