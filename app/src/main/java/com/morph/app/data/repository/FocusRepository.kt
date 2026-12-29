package com.morph.app.data.repository

import com.morph.app.data.local.FocusSessionDao
import com.morph.app.data.local.FocusSessionEntity
import kotlinx.coroutines.flow.Flow

class FocusRepository(
    private val dao: FocusSessionDao
) {
    val recentSessions: Flow<List<FocusSessionEntity>> = dao.observeRecentSessions()

    fun sessionsSince(startOfDayMillis: Long): Flow<List<FocusSessionEntity>> =
        dao.observeSessionsSince(startOfDayMillis)

    suspend fun recordSession(mode: String, durationMinutes: Int): Long {
        return dao.insertSession(
            FocusSessionEntity(
                mode = mode,
                durationMinutes = durationMinutes,
                completedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun upsertSession(session: FocusSessionEntity): Long = dao.insertSession(session)

    suspend fun deleteSession(id: Long) = dao.deleteSessionById(id)

    suspend fun clearAll() = dao.deleteAllSessions()
}
