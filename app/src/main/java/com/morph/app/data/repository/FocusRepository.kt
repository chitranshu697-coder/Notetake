package com.morph.app.data.repository

import com.morph.app.data.local.FocusSessionDao
import com.morph.app.data.local.FocusSessionEntity
import com.morph.app.data.local.MorphIdGenerator
import kotlinx.coroutines.flow.Flow

class FocusRepository(
    private val dao: FocusSessionDao,
    private val onLocalChange: () -> Unit = {},
    private val onRemoteDelete: (Long) -> Unit = {}
) {
    val recentSessions: Flow<List<FocusSessionEntity>> = dao.observeRecentSessions()

    fun sessionsSince(startOfDayMillis: Long): Flow<List<FocusSessionEntity>> =
        dao.observeSessionsSince(startOfDayMillis)

    suspend fun recordSession(mode: String, durationMinutes: Int): Long {
        val id = dao.insertSession(
            FocusSessionEntity(
                id = MorphIdGenerator.nextId(),
                mode = mode,
                durationMinutes = durationMinutes,
                completedAt = System.currentTimeMillis()
            )
        )
        onLocalChange()
        return id
    }

    suspend fun upsertSession(session: FocusSessionEntity): Long = dao.insertSession(session)

    suspend fun deleteSession(id: Long) {
        dao.deleteSessionById(id)
        onRemoteDelete(id)
    }

    suspend fun clearAll() = dao.deleteAllSessions()
}
