package com.morph.app.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.morph.app.MainActivity
import com.morph.app.MorphApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class PomodoroMode(val label: String, val defaultMinutes: Int) {
    FOCUS("Focus", 25),
    SHORT_BREAK("Short", 5),
    LONG_BREAK("Long", 15)
}

data class PomodoroTimerState(
    val mode: PomodoroMode = PomodoroMode.FOCUS,
    val focusMinutes: Int = PomodoroMode.FOCUS.defaultMinutes,
    val shortBreakMinutes: Int = PomodoroMode.SHORT_BREAK.defaultMinutes,
    val longBreakMinutes: Int = PomodoroMode.LONG_BREAK.defaultMinutes,
    val totalSeconds: Int = PomodoroMode.FOCUS.defaultMinutes * 60,
    val remainingSeconds: Int = PomodoroMode.FOCUS.defaultMinutes * 60,
    val isRunning: Boolean = false,
    val cycleCompletedFocusCount: Int = 0
) {
    val progress: Float
        get() = if (totalSeconds <= 0) 0f else (1f - remainingSeconds.toFloat() / totalSeconds).coerceIn(0f, 1f)

    fun durationFor(mode: PomodoroMode): Int = when (mode) {
        PomodoroMode.FOCUS -> focusMinutes
        PomodoroMode.SHORT_BREAK -> shortBreakMinutes
        PomodoroMode.LONG_BREAK -> longBreakMinutes
    }

    fun formattedTime(): String {
        val m = remainingSeconds / 60
        val s = remainingSeconds % 60
        return "%02d:%02d".format(m, s)
    }
}

/**
 * Singleton state holder shared safely between [PomodoroService] and Compose UI.
 */
object PomodoroStateHolder {
    private val _state = MutableStateFlow(PomodoroTimerState())
    val state: StateFlow<PomodoroTimerState> = _state.asStateFlow()

    internal fun update(transform: (PomodoroTimerState) -> PomodoroTimerState) {
        _state.update(transform)
    }
}

/**
 * Foreground Service keeping the Pomodoro countdown accurate when the app is
 * backgrounded or the phone screen is off.
 */
class PomodoroService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var timerJob: Job? = null
    private var deadlineElapsedMs: Long = 0L

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        ensureChannels()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> startTimer()
            ACTION_PAUSE -> pauseTimer()
            ACTION_RESET -> resetTimer()
            ACTION_SKIP -> advanceToNextSession(recordCompleted = false)
            ACTION_SWITCH_MODE -> {
                val modeName = intent.getStringExtra(EXTRA_MODE)
                val target = PomodoroMode.entries.firstOrNull { it.name == modeName }
                if (target != null) switchMode(target)
            }
            ACTION_SET_CUSTOM_DURATION -> {
                val modeName = intent.getStringExtra(EXTRA_MODE)
                val minutes = intent.getIntExtra(EXTRA_MINUTES, 25).coerceIn(1, 120)
                val target = PomodoroMode.entries.firstOrNull { it.name == modeName }
                if (target != null) setCustomDuration(target, minutes)
            }
        }
        return START_NOT_STICKY
    }

    private fun startTimer() {
        val current = PomodoroStateHolder.state.value
        if (current.isRunning) return

        val remainingMs = current.remainingSeconds.coerceAtLeast(1) * 1000L
        deadlineElapsedMs = SystemClock.elapsedRealtime() + remainingMs

        PomodoroStateHolder.update { it.copy(isRunning = true) }
        startInForeground()

        timerJob?.cancel()
        timerJob = serviceScope.launch {
            while (true) {
                val leftMs = deadlineElapsedMs - SystemClock.elapsedRealtime()
                if (leftMs <= 0L) {
                    PomodoroStateHolder.update { it.copy(remainingSeconds = 0, isRunning = false) }
                    onSessionFinished()
                    break
                }
                val leftSeconds = ((leftMs + 999L) / 1000L).toInt()
                val prev = PomodoroStateHolder.state.value.remainingSeconds
                if (leftSeconds != prev) {
                    PomodoroStateHolder.update { it.copy(remainingSeconds = leftSeconds) }
                    updateOngoingNotification()
                }
                delay(250L)
            }
        }
    }

    private fun pauseTimer() {
        timerJob?.cancel()
        timerJob = null
        PomodoroStateHolder.update { it.copy(isRunning = false) }
        stopForeground(STOP_FOREGROUND_DETACH)
        updateOngoingNotification()
    }

    private fun resetTimer() {
        timerJob?.cancel()
        timerJob = null
        PomodoroStateHolder.update { state ->
            val seconds = state.durationFor(state.mode) * 60
            state.copy(
                totalSeconds = seconds,
                remainingSeconds = seconds,
                isRunning = false
            )
        }
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun switchMode(target: PomodoroMode) {
        timerJob?.cancel()
        timerJob = null
        PomodoroStateHolder.update { state ->
            val seconds = state.durationFor(target) * 60
            state.copy(
                mode = target,
                totalSeconds = seconds,
                remainingSeconds = seconds,
                isRunning = false
            )
        }
        stopForeground(STOP_FOREGROUND_REMOVE)
    }

    private fun setCustomDuration(target: PomodoroMode, minutes: Int) {
        PomodoroStateHolder.update { state ->
            val updated = when (target) {
                PomodoroMode.FOCUS -> state.copy(focusMinutes = minutes)
                PomodoroMode.SHORT_BREAK -> state.copy(shortBreakMinutes = minutes)
                PomodoroMode.LONG_BREAK -> state.copy(longBreakMinutes = minutes)
            }
            if (!updated.isRunning && updated.mode == target) {
                val seconds = minutes * 60
                updated.copy(totalSeconds = seconds, remainingSeconds = seconds)
            } else {
                updated
            }
        }
    }

    private fun onSessionFinished() {
        val finished = PomodoroStateHolder.state.value
        val finishedMinutes = finished.durationFor(finished.mode)
        postCompletionNotification(finished.mode)

        serviceScope.launch(Dispatchers.IO) {
            val app = application as MorphApp
            app.focusRepository.recordSession(finished.mode.name, finishedMinutes)
        }

        advanceToNextSession(recordCompleted = true)
    }

    private fun advanceToNextSession(recordCompleted: Boolean) {
        timerJob?.cancel()
        timerJob = null

        PomodoroStateHolder.update { state ->
            val newFocusCount = if (recordCompleted && state.mode == PomodoroMode.FOCUS) {
                state.cycleCompletedFocusCount + 1
            } else {
                state.cycleCompletedFocusCount
            }

            val nextMode = when (state.mode) {
                PomodoroMode.FOCUS -> {
                    if (newFocusCount > 0 && newFocusCount % 4 == 0) PomodoroMode.LONG_BREAK
                    else PomodoroMode.SHORT_BREAK
                }
                PomodoroMode.SHORT_BREAK, PomodoroMode.LONG_BREAK -> PomodoroMode.FOCUS
            }

            val nextSeconds = state.durationFor(nextMode) * 60
            state.copy(
                mode = nextMode,
                totalSeconds = nextSeconds,
                remainingSeconds = nextSeconds,
                isRunning = false,
                cycleCompletedFocusCount = newFocusCount
            )
        }
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun startInForeground() {
        val notification = buildOngoingNotification(PomodoroStateHolder.state.value)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceCompat.startForeground(
                this,
                NOTIFICATION_ID_ONGOING,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID_ONGOING, notification)
        }
    }

    private fun updateOngoingNotification() {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(
            NOTIFICATION_ID_ONGOING,
            buildOngoingNotification(PomodoroStateHolder.state.value)
        )
    }

    private fun buildOngoingNotification(state: PomodoroTimerState): Notification {
        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val toggleAction = if (state.isRunning) {
            NotificationCompat.Action.Builder(
                android.R.drawable.ic_media_pause,
                "Pause",
                servicePendingIntent(ACTION_PAUSE, 1)
            ).build()
        } else {
            NotificationCompat.Action.Builder(
                android.R.drawable.ic_media_play,
                "Resume",
                servicePendingIntent(ACTION_START, 2)
            ).build()
        }

        val resetAction = NotificationCompat.Action.Builder(
            android.R.drawable.ic_menu_revert,
            "Reset",
            servicePendingIntent(ACTION_RESET, 3)
        ).build()

        return NotificationCompat.Builder(this, CHANNEL_ONGOING)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("MORPH · ${state.mode.label}")
            .setContentText(if (state.isRunning) "${state.formattedTime()} remaining" else "${state.formattedTime()} · Paused")
            .setContentIntent(openAppIntent)
            .setOngoing(state.isRunning)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .addAction(toggleAction)
            .addAction(resetAction)
            .build()
    }

    private fun postCompletionNotification(finishedMode: PomodoroMode) {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val openAppIntent = PendingIntent.getActivity(
            this,
            4,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val message = when (finishedMode) {
            PomodoroMode.FOCUS -> "Focus session complete. Time for a break."
            PomodoroMode.SHORT_BREAK -> "Short break finished. Ready to focus again?"
            PomodoroMode.LONG_BREAK -> "Long break finished. Welcome back to deep work."
        }
        val notification = NotificationCompat.Builder(this, CHANNEL_ALERTS)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("MORPH · Session Complete")
            .setContentText(message)
            .setContentIntent(openAppIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()
        manager.notify(NOTIFICATION_ID_COMPLETE, notification)
    }

    private fun servicePendingIntent(action: String, requestCode: Int): PendingIntent {
        val intent = Intent(this, PomodoroService::class.java).apply { this.action = action }
        return PendingIntent.getService(
            this,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun ensureChannels() {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (manager.getNotificationChannel(CHANNEL_ONGOING) == null) {
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ONGOING,
                    "Focus Timer",
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "Ongoing Pomodoro countdown status"
                }
            )
        }
        if (manager.getNotificationChannel(CHANNEL_ALERTS) == null) {
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ALERTS,
                    "Focus Session Alerts",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Alerts when a focus session or break finishes"
                }
            )
        }
    }

    override fun onDestroy() {
        timerJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val CHANNEL_ONGOING = "morph_focus_ongoing"
        const val CHANNEL_ALERTS = "morph_focus_alerts"
        private const val NOTIFICATION_ID_ONGOING = 5001
        private const val NOTIFICATION_ID_COMPLETE = 5002

        const val ACTION_START = "com.morph.app.action.POMODORO_START"
        const val ACTION_PAUSE = "com.morph.app.action.POMODORO_PAUSE"
        const val ACTION_RESET = "com.morph.app.action.POMODORO_RESET"
        const val ACTION_SKIP = "com.morph.app.action.POMODORO_SKIP"
        const val ACTION_SWITCH_MODE = "com.morph.app.action.POMODORO_SWITCH_MODE"
        const val ACTION_SET_CUSTOM_DURATION = "com.morph.app.action.POMODORO_SET_CUSTOM"

        const val EXTRA_MODE = "extra_mode"
        const val EXTRA_MINUTES = "extra_minutes"

        fun sendCommand(context: Context, action: String, mode: PomodoroMode? = null, minutes: Int? = null) {
            val intent = Intent(context, PomodoroService::class.java).apply {
                this.action = action
                if (mode != null) putExtra(EXTRA_MODE, mode.name)
                if (minutes != null) putExtra(EXTRA_MINUTES, minutes)
            }
            if (action == ACTION_START && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }
    }
}
