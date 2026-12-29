package com.morph.app.data.repository

import com.morph.app.data.local.CalendarEventDao
import com.morph.app.data.local.CalendarEventEntity
import com.morph.app.data.local.MorphIdGenerator
import kotlinx.coroutines.flow.Flow

class CalendarRepository(
    private val dao: CalendarEventDao,
    private val onLocalChange: () -> Unit = {},
    private val onRemoteDelete: (Long) -> Unit = {}
) {
    val allEvents: Flow<List<CalendarEventEntity>> = dao.observeAllEvents()

    suspend fun saveEvent(event: CalendarEventEntity, notifySync: Boolean = true): Long {
        val withId = if (event.id == 0L) event.copy(id = MorphIdGenerator.nextId()) else event
        val id = dao.upsertEvent(withId)
        if (notifySync) onLocalChange()
        return id
    }

    suspend fun deleteEvent(id: Long) {
        dao.deleteEventById(id)
        onRemoteDelete(id)
    }

    suspend fun clearAll() = dao.deleteAllEvents()
}
