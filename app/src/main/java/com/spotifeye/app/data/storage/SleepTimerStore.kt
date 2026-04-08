package com.spotifeye.app.data.storage

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SleepTimerStore @Inject constructor(
    @ApplicationContext context: Context
) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadEndTime(): Long? {
        val v = prefs.getLong(KEY_END_TIME, -1L)
        return if (v > 0) v else null
    }

    fun saveEndTime(endTimeMs: Long) {
        prefs.edit().putLong(KEY_END_TIME, endTimeMs).apply()
    }

    fun clear() {
        prefs.edit().remove(KEY_END_TIME).apply()
    }

    companion object {
        private const val PREFS_NAME = "sleep_timer_prefs"
        private const val KEY_END_TIME = "end_time_ms"
    }
}
