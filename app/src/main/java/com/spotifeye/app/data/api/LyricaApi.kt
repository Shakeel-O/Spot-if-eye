package com.spotifeye.app.data.api

import com.spotifeye.app.data.model.LyricaResponse
import retrofit2.http.GET
import retrofit2.http.Query

interface LyricaApi {

    @GET("lyrics/")
    suspend fun getLyrics(
        @Query("artist") artist: String,
        @Query("song") song: String,
        @Query("timestamps") timestamps: Boolean = true
    ): LyricaResponse
}
