package com.morph.app

import android.app.Application
import com.morph.app.data.local.MorphDatabase
import com.morph.app.data.local.ThemePreferences
import com.morph.app.data.remote.MorphSyncManager
import com.morph.app.data.remote.SupabaseClient
import com.morph.app.data.remote.SupabaseSessionStore
import com.morph.app.data.repository.CalendarRepository
import com.morph.app.data.repository.FocusRepository
import com.morph.app.data.repository.NotesRepository
import com.morph.app.data.repository.RemindersRepository

/**
 * Root Application class for MORPH.
 * Wires live debounced Supabase sync and remote delete callbacks into every
 * repository so changes sync actively and automatically across all devices.
 */
class MorphApp : Application() {
    val database: MorphDatabase by lazy { MorphDatabase.getInstance(this) }
    val themePreferences: ThemePreferences by lazy { ThemePreferences(this) }
    val supabaseSessionStore: SupabaseSessionStore by lazy { SupabaseSessionStore(this) }
    val supabaseClient: SupabaseClient by lazy { SupabaseClient() }

    val notesRepository: NotesRepository by lazy {
        NotesRepository(
            noteDao = database.noteDao(),
            onLocalChange = { syncManager.scheduleSync() },
            onRemoteDelete = { id -> syncManager.deleteNoteRemote(id) }
        )
    }

    val focusRepository: FocusRepository by lazy {
        FocusRepository(
            dao = database.focusSessionDao(),
            onLocalChange = { syncManager.scheduleSync() },
            onRemoteDelete = { id -> syncManager.deleteFocusRemote(id) }
        )
    }

    val calendarRepository: CalendarRepository by lazy {
        CalendarRepository(
            dao = database.calendarEventDao(),
            onLocalChange = { syncManager.scheduleSync() },
            onRemoteDelete = { id -> syncManager.deleteEventRemote(id) }
        )
    }

    val remindersRepository: RemindersRepository by lazy {
        RemindersRepository(
            dao = database.reminderDao(),
            onLocalChange = { syncManager.scheduleSync() },
            onRemoteDelete = { id -> syncManager.deleteReminderRemote(id) }
        )
    }

    val syncManager: MorphSyncManager by lazy {
        MorphSyncManager(
            context = this,
            supabaseClient = supabaseClient,
            sessionStore = supabaseSessionStore,
            notesRepository = notesRepository,
            focusRepository = focusRepository,
            calendarRepository = calendarRepository,
            remindersRepository = remindersRepository
        )
    }
}
