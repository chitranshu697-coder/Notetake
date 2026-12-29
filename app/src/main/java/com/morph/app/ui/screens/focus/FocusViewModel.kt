package com.morph.app.ui.screens.focus

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.morph.app.data.local.FocusSessionEntity
import com.morph.app.data.repository.FocusRepository
import com.morph.app.service.PomodoroMode
import com.morph.app.service.PomodoroService
import com.morph.app.service.PomodoroStateHolder
import com.morph.app.service.PomodoroTimerState
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId

data class FocusUiState(
    val timer: PomodoroTimerState = PomodoroTimerState(),
    val todayCompletedFocusCount: Int = 0,
    val todayFocusMinutes: Int = 0,
    val recentHistory: List<FocusSessionEntity> = emptyList()
)

class FocusViewModel(
    private val repository: FocusRepository
) : ViewModel() {

    private val startOfTodayMillis: Long = LocalDate.now()
        .atStartOfDay(ZoneId.systemDefault())
        .toInstant()
        .toEpochMilli()

    val uiState: StateFlow<FocusUiState> = combine(
        PomodoroStateHolder.state,
        repository.sessionsSince(startOfTodayMillis),
        repository.recentSessions
    ) { timer, todaySessions, recent ->
        val focusOnly = todaySessions.filter { it.mode == PomodoroMode.FOCUS.name }
        FocusUiState(
            timer = timer,
            todayCompletedFocusCount = focusOnly.size,
            todayFocusMinutes = focusOnly.sumOf { it.durationMinutes },
            recentHistory = recent
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = FocusUiState()
    )

    fun toggleStartPause(context: Context) {
        val action = if (uiState.value.timer.isRunning) {
            PomodoroService.ACTION_PAUSE
        } else {
            PomodoroService.ACTION_START
        }
        PomodoroService.sendCommand(context, action)
    }

    fun reset(context: Context) {
        PomodoroService.sendCommand(context, PomodoroService.ACTION_RESET)
    }

    fun skip(context: Context) {
        PomodoroService.sendCommand(context, PomodoroService.ACTION_SKIP)
    }

    fun switchMode(context: Context, mode: PomodoroMode) {
        PomodoroService.sendCommand(context, PomodoroService.ACTION_SWITCH_MODE, mode = mode)
    }

    fun adjustDuration(context: Context, mode: PomodoroMode, deltaMinutes: Int) {
        val current = uiState.value.timer.durationFor(mode)
        val updated = (current + deltaMinutes).coerceIn(1, 120)
        PomodoroService.sendCommand(
            context,
            PomodoroService.ACTION_SET_CUSTOM_DURATION,
            mode = mode,
            minutes = updated
        )
    }

    fun deleteHistoryItem(id: Long) {
        viewModelScope.launch { repository.deleteSession(id) }
    }

    class Factory(private val repository: FocusRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(FocusViewModel::class.java)) {
                return FocusViewModel(repository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
