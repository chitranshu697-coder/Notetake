package com.morph.app.ui.screens.reminders

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.morph.app.data.local.ReminderEntity
import com.morph.app.data.repository.RemindersRepository
import com.morph.app.service.ReminderScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class ReminderFilter(val label: String) {
    ALL("All"),
    PENDING("Pending"),
    COMPLETED("Completed"),
    HIGH("High")
}

val ReminderPriorities = listOf("LOW", "MEDIUM", "HIGH")
val ReminderCategories = listOf("Personal", "Work", "Health", "Study", "Errands")
val ReminderRecurrences = listOf("NONE", "DAILY", "WEEKLY")

data class RemindersUiState(
    val reminders: List<ReminderEntity> = emptyList(),
    val filter: ReminderFilter = ReminderFilter.ALL,
    val pendingCount: Int = 0,
    val completedCount: Int = 0
)

class RemindersViewModel(
    private val repository: RemindersRepository
) : ViewModel() {

    private val filter = MutableStateFlow(ReminderFilter.ALL)

    val pendingCount: StateFlow<Int> = repository.pendingCount
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    val uiState: StateFlow<RemindersUiState> = combine(
        repository.allReminders,
        filter
    ) { all, activeFilter ->
        val filtered = when (activeFilter) {
            ReminderFilter.ALL -> all
            ReminderFilter.PENDING -> all.filter { !it.isCompleted }
            ReminderFilter.COMPLETED -> all.filter { it.isCompleted }
            ReminderFilter.HIGH -> all.filter { it.priority == "HIGH" && !it.isCompleted }
        }
        RemindersUiState(
            reminders = filtered,
            filter = activeFilter,
            pendingCount = all.count { !it.isCompleted },
            completedCount = all.count { it.isCompleted }
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = RemindersUiState()
    )

    fun setFilter(next: ReminderFilter) {
        filter.value = next
    }

    fun saveReminder(context: Context, reminder: ReminderEntity) {
        viewModelScope.launch {
            val savedId = repository.saveReminder(reminder)
            val persisted = reminder.copy(id = savedId)
            if (persisted.isCompleted) {
                ReminderScheduler.cancel(context, savedId)
            } else {
                ReminderScheduler.schedule(context, persisted)
            }
        }
    }

    fun toggleCompleted(context: Context, reminder: ReminderEntity) {
        viewModelScope.launch {
            val nextCompleted = !reminder.isCompleted
            repository.setCompleted(reminder.id, nextCompleted)
            if (nextCompleted) {
                ReminderScheduler.cancel(context, reminder.id)
            } else {
                ReminderScheduler.schedule(context, reminder.copy(isCompleted = false))
            }
        }
    }

    fun deleteReminder(context: Context, id: Long) {
        viewModelScope.launch {
            ReminderScheduler.cancel(context, id)
            repository.deleteReminder(id)
        }
    }

    class Factory(private val repository: RemindersRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(RemindersViewModel::class.java)) {
                return RemindersViewModel(repository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
