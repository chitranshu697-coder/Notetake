package com.morph.app.data.remote

import android.content.Context
import com.morph.app.data.repository.CalendarRepository
import com.morph.app.data.repository.FocusRepository
import com.morph.app.data.repository.NotesRepository
import com.morph.app.data.repository.RemindersRepository
import com.morph.app.service.ReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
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
 *
 * Supports:
 * - Instant debounced sync whenever local data changes (`scheduleSync`)
 * - Remote deletes so deleted items stay gone across devices
 * - Automatic access token refresh on HTTP 401
 * - Complete local wipe on sign-out / fresh login for strict account isolation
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
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var debouncedSyncJob: Job? = null

    /**
     * Triggers a quiet background sync ~150ms after the latest local edit so
     * changes reach Supabase (and other devices) nearly instantaneously.
     */
    fun scheduleSync(delayMs: Long = 150L) {
        debouncedSyncJob?.cancel()
        debouncedSyncJob = scope.launch {
            if (delayMs > 0L) delay(delayMs)
            if (sessionStore.currentSession() != null) {
                runCatching { syncAll() }
            }
        }
    }

    /**
     * Cancels any pending debounce timer and immediately starts uploading local
     * changes to Supabase. Called on app pause/background and note editor exit
     * so data is safely backed up even if the user closes or uninstalls the app.
     */
    fun flushNow() {
        debouncedSyncJob?.cancel()
        debouncedSyncJob = scope.launch {
            if (sessionStore.currentSession() != null) {
                runCatching { syncAll() }
            }
        }
    }

    fun deleteNoteRemote(localId: Long) {
        scope.launch {
            runWithSession { supabaseClient.deleteNote(it, localId) }
        }
    }

    fun deleteFocusRemote(localId: Long) {
        scope.launch {
            runWithSession { supabaseClient.deleteFocusSession(it, localId) }
        }
    }

    fun deleteEventRemote(localId: Long) {
        scope.launch {
            runWithSession { supabaseClient.deleteCalendarEvent(it, localId) }
        }
    }

    fun deleteReminderRemote(localId: Long) {
        scope.launch {
            runWithSession { supabaseClient.deleteReminder(it, localId) }
        }
    }

    private suspend fun <T> runWithSession(block: suspend (SupabaseSession) -> Result<T>): Result<T>? {
        val initial = sessionStore.currentSession() ?: return null
        val first = block(initial)
        val err = first.exceptionOrNull()
        if (err is SupabaseClient.HttpStatusException && err.statusCode == 401) {
            val refreshed = supabaseClient.refreshSession(initial.refreshToken)
            if (refreshed is AuthResult.Success) {
                sessionStore.save(refreshed.session)
                return block(refreshed.session)
            }
        }
        return first
    }

    /**
     * Cancels all scheduled reminder alarms and clears every local Room table
     * so switching accounts never mixes one user's data with another's.
     */
    suspend fun clearLocalData() = syncMutex.withLock {
        debouncedSyncJob?.cancel()
        val existingReminders = remindersRepository.allReminders.first()
        existingReminders.forEach { reminder ->
            ReminderScheduler.cancel(context, reminder.id)
        }
        notesRepository.clearAll()
        focusRepository.clearAll()
        calendarRepository.clearAll()
        remindersRepository.clearAll()
    }

    /**
     * Replaces local Room data exclusively with the currently signed-in user's
     * cloud data from Supabase. Used whenever a different account logs in.
     */
    suspend fun pullAllFresh(): Result<FullSyncSummary> = syncMutex.withLock {
        val initialSession = sessionStore.currentSession()
            ?: return@withLock Result.failure(IllegalStateException("Not signed in."))

        var activeSession = initialSession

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

        val notesFetch = withTokenRefresh { supabaseClient.fetchNotes(it) }
        if (notesFetch.isFailure) return@withLock Result.failure(notesFetch.exceptionOrNull()!!)

        val focusFetch = withTokenRefresh { supabaseClient.fetchFocusSessions(it) }
        if (focusFetch.isFailure) return@withLock Result.failure(focusFetch.exceptionOrNull()!!)

        val eventsFetch = withTokenRefresh { supabaseClient.fetchCalendarEvents(it) }
        if (eventsFetch.isFailure) return@withLock Result.failure(eventsFetch.exceptionOrNull()!!)

        val remindersFetch = withTokenRefresh { supabaseClient.fetchReminders(it) }
        if (remindersFetch.isFailure) return@withLock Result.failure(remindersFetch.exceptionOrNull()!!)

        remindersRepository.allReminders.first().forEach { ReminderScheduler.cancel(context, it.id) }
        notesRepository.clearAll()
        focusRepository.clearAll()
        calendarRepository.clearAll()
        remindersRepository.clearAll()

        val remoteNotes = notesFetch.getOrDefault(emptyList())
        remoteNotes.forEach { notesRepository.saveNote(it, notifySync = false) }

        val remoteFocus = focusFetch.getOrDefault(emptyList())
        remoteFocus.forEach { focusRepository.upsertSession(it) }

        val remoteEvents = eventsFetch.getOrDefault(emptyList())
        remoteEvents.forEach { calendarRepository.saveEvent(it, notifySync = false) }

        val remoteReminders = remindersFetch.getOrDefault(emptyList())
        remoteReminders.forEach { reminder ->
            remindersRepository.saveReminder(reminder, notifySync = false)
            if (!reminder.isCompleted) {
                ReminderScheduler.schedule(context, reminder)
            }
        }

        Result.success(
            FullSyncSummary(
                notesPulled = remoteNotes.size,
                notesPushed = 0,
                focusPulled = remoteFocus.size,
                focusPushed = 0,
                eventsPulled = remoteEvents.size,
                eventsPushed = 0,
                remindersPulled = remoteReminders.size,
                remindersPushed = 0
            )
        )
    }

    suspend fun syncAll(): Result<FullSyncSummary> = syncMutex.withLock {
        val initialSession = sessionStore.currentSession()
            ?: return@withLock Result.failure(IllegalStateException("Not signed in."))

        var activeSession = initialSession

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
                notesRepository.saveNote(remote, notifySync = false)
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
                calendarRepository.saveEvent(remote, notifySync = false)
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
                remindersRepository.saveReminder(remote, notifySync = false)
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
