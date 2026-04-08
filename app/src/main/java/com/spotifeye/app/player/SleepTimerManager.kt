package com.spotifeye.app.player

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.spotifeye.app.data.storage.SleepTimerStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SleepTimerManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val store: SleepTimerStore
) {
    private val _endTimeMs = MutableStateFlow<Long?>(null)
    val endTimeMs: StateFlow<Long?> = _endTimeMs.asStateFlow()

    init {
        // Restore any persisted timer (drop it if it has already expired —
        // either the alarm fired and cleared things up, or the device was off
        // when it should have).
        val saved = store.loadEndTime()
        when {
            saved == null -> {}
            saved > System.currentTimeMillis() -> _endTimeMs.value = saved
            else -> store.clear()
        }
    }

    fun setTimer(durationMs: Long) {
        val endTime = System.currentTimeMillis() + durationMs
        Log.d(TAG, "setTimer: durationMs=$durationMs, endTime=$endTime")
        cancelAlarm()
        store.saveEndTime(endTime)
        _endTimeMs.value = endTime
        scheduleAlarm(endTime)
    }

    fun cancelTimer() {
        cancelAlarm()
        store.clear()
        _endTimeMs.value = null
    }

    /** Called by [SleepTimerReceiver] after the alarm has fired. */
    fun clearAfterFire() {
        store.clear()
        _endTimeMs.value = null
    }

    private fun scheduleAlarm(endTimeMs: Long) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pi = pendingIntent()
        val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            alarmManager.canScheduleExactAlarms()
        Log.d(TAG, "scheduleAlarm: endTime=$endTimeMs, canScheduleExact=$canExact")
        try {
            // setExactAndAllowWhileIdle requires SCHEDULE_EXACT_ALARM on API 31+.
            // If the user hasn't granted it we silently fall back to an inexact
            // alarm — still wakes the device, just not to the millisecond.
            if (canExact) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, endTimeMs, pi)
                Log.d(TAG, "Scheduled exact alarm")
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, endTimeMs, pi)
                Log.d(TAG, "Scheduled inexact alarm (no SCHEDULE_EXACT_ALARM permission)")
            }
        } catch (e: SecurityException) {
            Log.w(TAG, "Exact alarm denied, falling back to inexact: ${e.message}")
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, endTimeMs, pi)
        }
    }

    private fun cancelAlarm() {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarmManager.cancel(pendingIntent())
    }

    private fun pendingIntent(): PendingIntent {
        val intent = Intent(context, SleepTimerReceiver::class.java).apply {
            action = ACTION_FIRE
        }
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        return PendingIntent.getBroadcast(context, REQUEST_CODE, intent, flags)
    }

    companion object {
        private const val TAG = "SleepTimerManager"
        private const val REQUEST_CODE = 9001
        const val ACTION_FIRE = "com.spotifeye.app.SLEEP_TIMER_FIRE"
    }
}
