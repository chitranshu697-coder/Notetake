package com.morph.app

import android.app.Application
import com.morph.app.data.local.MorphDatabase
import com.morph.app.data.repository.CalendarRepository
import com.morph.app.data.repository.FocusRepository
import com.morph.app.data.repository.NotesRepository
import com.morph.app.data.repository.RemindersRepository

/**
 * Root Application class for MORPH.
 * Lazily initializes the Room database and repositories so they stay alive
 * across Activity recreation, services, receivers, and screens.
 */
class MorphApp : Application() {
    val database: MorphDatabase by lazy { MorphDatabase.getInstance(this) }
    val notesRepository: NotesRepository by lazy { NotesRepository(database.noteDao()) }
    val focusRepository: FocusRepository by lazy { FocusRepository(database.focusSessionDao()) }
    val calendarRepository: CalendarRepository by lazy { CalendarRepository(database.calendarEventDao()) }
    val remindersRepository: RemindersRepository by lazy { RemindersRepository(database.reminderDao()) }
}
