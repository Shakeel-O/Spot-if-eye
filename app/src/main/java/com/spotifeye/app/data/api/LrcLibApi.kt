package com.spotifeye.app.data.api

import com.spotifeye.app.data.model.LrcLibResponse
import retrofit2.http.GET
import retrofit2.http.Query

interface LrcLibApi {

    @GET("api/get")
    suspend fun getLyrics(
        @Query("track_name") trackName: String,
        @Query("artist_name") artistName: String
    ): LrcLibResponse
}
