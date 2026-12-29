package com.morph.app.data.remote

import android.content.Context
import com.morph.app.data.repository.CalendarRepository
import com.morph.app.data.repository.FocusRepository
import com.morph.app.data.repository.NotesRepository
import com.morph.app.data.repository.RemindersRepository
import com.morph.app.service.ReminderScheduler
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class FullSyncSummary(
    val notesPulled: Int,
    val notesPushed: Int,
    val focusPulled: Int,
    val focusPushed: Int,
    val eventsPulled: Int,
    val eventsPushed: Int,
    val remindersPulled: Int,
    val remindersPushed: Int,
    val syncedAtMillis: Long = System.currentTimeMillis()
) {
    val totalUploaded: Int get() = notesPushed + focusPushed + eventsPushed + remindersPushed
    val totalUpdated: Int get() = notesPulled + focusPulled + eventsPulled + remindersPulled
}

/**
 * Orchestrates two-way offline-first sync between Room and Supabase across all
 * four MORPH modules: Notes, Focus Sessions, Calendar Events, and Reminders.
 */
class MorphSyncManager(
    private val context: Context,
    private val supabaseClient: SupabaseClient,
    private val sessionStore: SupabaseSessionStore,
    private val notesRepository: NotesRepository,
    private val focusRepository: FocusRepository,
    private val calendarRepository: CalendarRepository,
    private val remindersRepository: RemindersRepository
) {
    private val syncMutex = Mutex()

    suspend fun syncAll(): Result<FullSyncSummary> = syncMutex.withLock {
        val initialSession = sessionStore.currentSession()
            ?: return@withLock Result.failure(IllegalStateException("Not signed in."))

        var activeSession = initialSession

        // Helper that retries once after refreshing an expired access token
        suspend fun <T> withTokenRefresh(block: suspend (SupabaseSession) -> Result<T>): Result<T> {
            val first = block(activeSession)
            val err = first.exceptionOrNull()
            if (err is SupabaseClient.HttpStatusException && err.statusCode == 401) {
                val refreshed = supabaseClient.refreshSession(activeSession.refreshToken)
                if (refreshed is AuthResult.Success) {
                    activeSession = refreshed.session
                    sessionStore.save(activeSession)
                    return block(activeSession)
                }
            }
            return first
        }

        // 1. Notes (newer updatedAt wins)
        val localNotes = notesRepository.activeNotes.first() + notesRepository.archivedNotes.first()
        val notesPush = withTokenRefresh { supabaseClient.upsertNotes(it, localNotes) }
        if (notesPush.isFailure) return@withLock Result.failure(notesPush.exceptionOrNull()!!)
        val notesFetch = withTokenRefresh { supabaseClient.fetchNotes(it) }
        if (notesFetch.isFailure) return@withLock Result.failure(notesFetch.exceptionOrNull()!!)
        val localNotesById = localNotes.associateBy { it.id }
        var notesPulled = 0
        notesFetch.getOrDefault(emptyList()).forEach { remote ->
            val local = localNotesById[remote.id]
            if (local == null || remote.updatedAt > local.updatedAt) {
                notesRepository.saveNote(remote)
                notesPulled++
            }
        }

        // 2. Focus Sessions (union by id)
        val localFocus = focusRepository.recentSessions.first()
        val focusPush = withTokenRefresh { supabaseClient.upsertFocusSessions(it, localFocus) }
        if (focusPush.isFailure) return@withLock Result.failure(focusPush.exceptionOrNull()!!)
        val focusFetch = withTokenRefresh { supabaseClient.fetchFocusSessions(it) }
        if (focusFetch.isFailure) return@withLock Result.failure(focusFetch.exceptionOrNull()!!)
        val localFocusIds = localFocus.map { it.id }.toSet()
        var focusPulled = 0
        focusFetch.getOrDefault(emptyList()).forEach { remote ->
            if (remote.id !in localFocusIds) {
                focusRepository.upsertSession(remote)
                focusPulled++
            }
        }

        // 3. Calendar Events (union / upsert by id)
        val localEvents = calendarRepository.allEvents.first()
        val eventsPush = withTokenRefresh { supabaseClient.upsertCalendarEvents(it, localEvents) }
        if (eventsPush.isFailure) return@withLock Result.failure(eventsPush.exceptionOrNull()!!)
        val eventsFetch = withTokenRefresh { supabaseClient.fetchCalendarEvents(it) }
        if (eventsFetch.isFailure) return@withLock Result.failure(eventsFetch.exceptionOrNull()!!)
        val localEventIds = localEvents.map { it.id }.toSet()
        var eventsPulled = 0
        eventsFetch.getOrDefault(emptyList()).forEach { remote ->
            if (remote.id !in localEventIds) {
                calendarRepository.saveEvent(remote)
                eventsPulled++
            }
        }

        // 4. Reminders (upsert + schedule Android alarms on this device!)
        val localReminders = remindersRepository.allReminders.first()
        val remindersPush = withTokenRefresh { supabaseClient.upsertReminders(it, localReminders) }
        if (remindersPush.isFailure) return@withLock Result.failure(remindersPush.exceptionOrNull()!!)
        val remindersFetch = withTokenRefresh { supabaseClient.fetchReminders(it) }
        if (remindersFetch.isFailure) return@withLock Result.failure(remindersFetch.exceptionOrNull()!!)
        val localRemindersById = localReminders.associateBy { it.id }
        var remindersPulled = 0
        remindersFetch.getOrDefault(emptyList()).forEach { remote ->
            val local = localRemindersById[remote.id]
            if (local == null || local.isCompleted != remote.isCompleted || local.dueAtMillis != remote.dueAtMillis) {
                remindersRepository.saveReminder(remote)
                if (remote.isCompleted) {
                    ReminderScheduler.cancel(context, remote.id)
                } else {
                    ReminderScheduler.schedule(context, remote)
                }
                remindersPulled++
            }
        }

        Result.success(
            FullSyncSummary(
                notesPulled = notesPulled,
                notesPushed = localNotes.size,
                focusPulled = focusPulled,
                focusPushed = localFocus.size,
                eventsPulled = eventsPulled,
                eventsPushed = localEvents.size,
                remindersPulled = remindersPulled,
                remindersPushed = localReminders.size
            )
        )
    }
}
