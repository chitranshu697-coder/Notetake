package com.morph.app.data.repository

import com.morph.app.data.local.NoteDao
import com.morph.app.data.local.NoteEntity
import kotlinx.coroutines.flow.Flow

class NotesRepository(
    private val noteDao: NoteDao
) {
    val activeNotes: Flow<List<NoteEntity>> = noteDao.observeActiveNotes()
    val archivedNotes: Flow<List<NoteEntity>> = noteDao.observeArchivedNotes()
    val activeNoteCount: Flow<Int> = noteDao.observeActiveNoteCount()

    suspend fun getNoteById(id: Long): NoteEntity? = noteDao.getNoteById(id)

    suspend fun saveNote(note: NoteEntity): Long = noteDao.upsertNote(note)

    suspend fun deleteNote(note: NoteEntity) = noteDao.deleteNote(note)

    suspend fun deleteNoteById(id: Long) = noteDao.deleteNoteById(id)

    suspend fun setPinned(id: Long, pinned: Boolean) = noteDao.setPinned(id, pinned)

    suspend fun setFavorite(id: Long, favorite: Boolean) = noteDao.setFavorite(id, favorite)

    suspend fun setArchived(id: Long, archived: Boolean) = noteDao.setArchived(id, archived)

    suspend fun clearAll() = noteDao.deleteAllNotes()
}
