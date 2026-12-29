package com.morph.app.data.repository

import com.morph.app.data.local.CalendarEventDao
import com.morph.app.data.local.CalendarEventEntity
import kotlinx.coroutines.flow.Flow

class CalendarRepository(
    private val dao: CalendarEventDao
) {
    val allEvents: Flow<List<CalendarEventEntity>> = dao.observeAllEvents()

    suspend fun saveEvent(event: CalendarEventEntity): Long = dao.upsertEvent(event)

    suspend fun deleteEvent(id: Long) = dao.deleteEventById(id)

    suspend fun clearAll() = dao.deleteAllEvents()
}
