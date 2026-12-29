package com.morph.app.ui.screens.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.morph.app.data.local.CalendarEventEntity
import com.morph.app.data.repository.CalendarRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

enum class CalendarViewMode(val label: String) {
    MONTH("Month"),
    WEEK("Week")
}

val CalendarShadeOptions = listOf(
    "white" to "White",
    "silver" to "Silver",
    "slate" to "Slate",
    "graphite" to "Graphite",
    "charcoal" to "Ink"
)

data class CalendarUiState(
    val selectedDate: LocalDate = LocalDate.now(),
    val visibleMonth: YearMonth = YearMonth.now(),
    val viewMode: CalendarViewMode = CalendarViewMode.MONTH,
    val eventsForSelectedDate: List<CalendarEventEntity> = emptyList(),
    val upcomingEvents: List<CalendarEventEntity> = emptyList(),
    val eventEpochDays: Set<Long> = emptySet(),
    val allEvents: List<CalendarEventEntity> = emptyList()
)

class CalendarViewModel(
    private val repository: CalendarRepository
) : ViewModel() {

    private val selectedDate = MutableStateFlow(LocalDate.now())
    private val visibleMonth = MutableStateFlow(YearMonth.now())
    private val viewMode = MutableStateFlow(CalendarViewMode.MONTH)

    val uiState: StateFlow<CalendarUiState> = combine(
        repository.allEvents,
        selectedDate,
        visibleMonth,
        viewMode
    ) { events, selected, month, mode ->
        val todayEpoch = LocalDate.now().toEpochDay()
        val selectedEpoch = selected.toEpochDay()
        CalendarUiState(
            selectedDate = selected,
            visibleMonth = month,
            viewMode = mode,
            eventsForSelectedDate = events.filter { it.dateEpochDay == selectedEpoch },
            upcomingEvents = events.filter { it.dateEpochDay >= todayEpoch }.take(5),
            eventEpochDays = events.map { it.dateEpochDay }.toSet(),
            allEvents = events
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CalendarUiState()
    )

    fun selectDate(date: LocalDate) {
        selectedDate.value = date
        visibleMonth.value = YearMonth.from(date)
    }

    fun setViewMode(mode: CalendarViewMode) {
        viewMode.value = mode
    }

    fun previousPeriod() {
        if (viewMode.value == CalendarViewMode.MONTH) {
            visibleMonth.value = visibleMonth.value.minusMonths(1)
        } else {
            val next = selectedDate.value.minusWeeks(1)
            selectedDate.value = next
            visibleMonth.value = YearMonth.from(next)
        }
    }

    fun nextPeriod() {
        if (viewMode.value == CalendarViewMode.MONTH) {
            visibleMonth.value = visibleMonth.value.plusMonths(1)
        } else {
            val next = selectedDate.value.plusWeeks(1)
            selectedDate.value = next
            visibleMonth.value = YearMonth.from(next)
        }
    }

    fun jumpToToday() {
        val today = LocalDate.now()
        selectedDate.value = today
        visibleMonth.value = YearMonth.from(today)
    }

    fun saveEvent(event: CalendarEventEntity) {
        viewModelScope.launch { repository.saveEvent(event) }
    }

    fun deleteEvent(id: Long) {
        viewModelScope.launch { repository.deleteEvent(id) }
    }

    class Factory(private val repository: CalendarRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(CalendarViewModel::class.java)) {
                return CalendarViewModel(repository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
