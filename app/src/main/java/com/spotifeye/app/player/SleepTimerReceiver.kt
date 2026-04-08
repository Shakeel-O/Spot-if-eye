package com.spotifeye.app.player

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.spotifeye.app.data.api.SpotifyApi
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Fired by [SleepTimerManager]'s AlarmManager schedule when the sleep timer
 * expires. Pauses playback regardless of whether our process is still alive.
 *
 * We deliberately don't use `@AndroidEntryPoint` here: that pattern requires
 * calling `super.onReceive()`, but `BroadcastReceiver.onReceive` is abstract,
 * so the Kotlin compiler rejects the call. Pulling dependencies via
 * [EntryPointAccessors] sidesteps the issue and works the same way.
 */
class SleepTimerReceiver : BroadcastReceiver() {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface Deps {
        fun playerManager(): PlayerManager
        fun spotifyApi(): SpotifyApi
        fun sleepTimerManager(): SleepTimerManager
    }

    override fun onReceive(context: Context, intent: Intent) {
        Log.d(TAG, "onReceive: action=${intent.action}")
        if (intent.action != SleepTimerManager.ACTION_FIRE) return

        val deps = EntryPointAccessors.fromApplication(
            context.applicationContext,
            Deps::class.java
        )
        val playerManager = deps.playerManager()
        val spotifyApi = deps.spotifyApi()
        val sleepTimerManager = deps.sleepTimerManager()

        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                // Pause via the Spotify Web API. This works regardless of
                // whether our process is alive, because SDK playback runs in
                // the Spotify app, not ours.
                runCatching { spotifyApi.pausePlayback() }
                    .onSuccess { Log.d(TAG, "Web API pause: ${it.code()}") }
                    .onFailure { Log.w(TAG, "Web API pause failed: ${it.message}") }

                // Force-pause locally too. We deliberately don't gate on
                // isPlaying — local state can be stale and we want pause to
                // be a hard guarantee when the timer fires.
                withContext(Dispatchers.Main) {
                    playerManager.forcePause()
                }

                sleepTimerManager.clearAfterFire()
                Log.d(TAG, "Timer fire complete")
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        private const val TAG = "SleepTimerReceiver"
    }
}
