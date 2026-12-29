package com.morph.app.data.repository

import com.morph.app.data.local.ReminderDao
import com.morph.app.data.local.ReminderEntity
import kotlinx.coroutines.flow.Flow

class RemindersRepository(
    private val dao: ReminderDao
) {
    val allReminders: Flow<List<ReminderEntity>> = dao.observeAllReminders()
    val pendingCount: Flow<Int> = dao.observePendingCount()

    suspend fun getPendingReminders(): List<ReminderEntity> = dao.getPendingReminders()

    suspend fun getReminderById(id: Long): ReminderEntity? = dao.getReminderById(id)

    suspend fun saveReminder(reminder: ReminderEntity): Long = dao.upsertReminder(reminder)

    suspend fun setCompleted(id: Long, completed: Boolean) = dao.setCompleted(id, completed)

    suspend fun deleteReminder(id: Long) = dao.deleteReminderById(id)

    suspend fun clearAll() = dao.deleteAllReminders()
}
