package com.morph.app

import android.app.Application
import com.morph.app.data.local.MorphDatabase
import com.morph.app.data.local.ThemePreferences
import com.morph.app.data.remote.SupabaseClient
import com.morph.app.data.remote.SupabaseSessionStore
import com.morph.app.data.repository.CalendarRepository
import com.morph.app.data.repository.FocusRepository
import com.morph.app.data.repository.NotesRepository
import com.morph.app.data.repository.RemindersRepository

/**
 * Root Application class for MORPH.
 * Lazily initializes Room, DataStore preferences, Supabase client/session,
 * and repositories so they stay alive across Activity recreation and screens.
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
}
