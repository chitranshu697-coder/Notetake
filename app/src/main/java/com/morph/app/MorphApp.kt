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
 * Lazily initializes Room, DataStore preferences, Supabase client/session,
 * cross-device sync manager, and repositories.
 */
class MorphApp : Application() {
    val database: MorphDatabase by lazy { MorphDatabase.getInstance(this) }
    val themePreferences: ThemePreferences by lazy { ThemePreferences(this) }
    val supabaseSessionStore: SupabaseSessionStore by lazy { SupabaseSessionStore(this) }
    val supabaseClient: SupabaseClient by lazy { SupabaseClient() }
    val notesRepository: NotesRepository by lazy { NotesRepository(database.noteDao()) }
    val focusRepository: FocusRepository by lazy { FocusRepository(database.focusSessionDao()) }
    val calendarRepository: CalendarRepository by lazy { CalendarRepository(database.calendarEventDao()) }
    val remindersRepository: RemindersRepository by lazy { RemindersRepository(database.reminderDao()) }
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
