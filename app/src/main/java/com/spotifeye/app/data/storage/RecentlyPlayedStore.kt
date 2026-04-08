package com.spotifeye.app.data.storage

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.spotifeye.app.data.model.SpotifyTrack
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RecentlyPlayedStore @Inject constructor(
    @ApplicationContext context: Context
) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val gson = Gson()
    private val listType = object : TypeToken<List<SpotifyTrack>>() {}.type

    fun load(): List<SpotifyTrack> {
        val json = prefs.getString(KEY_TRACKS, null) ?: return emptyList()
        return try {
            gson.fromJson<List<SpotifyTrack>>(json, listType) ?: emptyList()
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun save(tracks: List<SpotifyTrack>) {
        prefs.edit().putString(KEY_TRACKS, gson.toJson(tracks)).apply()
    }

    companion object {
        private const val PREFS_NAME = "recently_played_prefs"
        private const val KEY_TRACKS = "tracks"
        const val MAX_SIZE = 20
    }
}
