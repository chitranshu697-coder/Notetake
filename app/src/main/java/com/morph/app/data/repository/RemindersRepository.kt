package com.morph.app.data.repository

import com.morph.app.data.local.MorphIdGenerator
import com.morph.app.data.local.ReminderDao
import com.morph.app.data.local.ReminderEntity
import kotlinx.coroutines.flow.Flow

class RemindersRepository(
    private val dao: ReminderDao,
    private val onLocalChange: () -> Unit = {},
    private val onRemoteDelete: (Long) -> Unit = {}
) {
    val allReminders: Flow<List<ReminderEntity>> = dao.observeAllReminders()
    val pendingCount: Flow<Int> = dao.observePendingCount()

    suspend fun getPendingReminders(): List<ReminderEntity> = dao.getPendingReminders()

    suspend fun getReminderById(id: Long): ReminderEntity? = dao.getReminderById(id)

    suspend fun saveReminder(reminder: ReminderEntity, notifySync: Boolean = true): Long {
        val withId = if (reminder.id == 0L) reminder.copy(id = MorphIdGenerator.nextId()) else reminder
        val id = dao.upsertReminder(withId)
        if (notifySync) onLocalChange()
        return id
    }

    suspend fun setCompleted(id: Long, completed: Boolean) {
        dao.setCompleted(id, completed)
        onLocalChange()
    }

    suspend fun deleteReminder(id: Long) {
        dao.deleteReminderById(id)
        onRemoteDelete(id)
    }

    suspend fun clearAll() = dao.deleteAllReminders()
}
