package com.morph.app.data.repository

import com.morph.app.data.local.MorphIdGenerator
import com.morph.app.data.local.NoteDao
import com.morph.app.data.local.NoteEntity
import kotlinx.coroutines.flow.Flow

class NotesRepository(
    private val noteDao: NoteDao,
    private val onLocalChange: () -> Unit = {},
    private val onRemoteDelete: (Long) -> Unit = {}
) {
    val activeNotes: Flow<List<NoteEntity>> = noteDao.observeActiveNotes()
    val archivedNotes: Flow<List<NoteEntity>> = noteDao.observeArchivedNotes()
    val activeNoteCount: Flow<Int> = noteDao.observeActiveNoteCount()

    suspend fun getNoteById(id: Long): NoteEntity? = noteDao.getNoteById(id)

    suspend fun saveNote(note: NoteEntity, notifySync: Boolean = true): Long {
        val withId = if (note.id == 0L) note.copy(id = MorphIdGenerator.nextId()) else note
        val id = noteDao.upsertNote(withId)
        if (notifySync) onLocalChange()
        return id
    }

    suspend fun deleteNote(note: NoteEntity) {
        noteDao.deleteNote(note)
        onRemoteDelete(note.id)
    }

    suspend fun deleteNoteById(id: Long) {
        noteDao.deleteNoteById(id)
        onRemoteDelete(id)
    }

    suspend fun setPinned(id: Long, pinned: Boolean) {
        noteDao.setPinned(id, pinned)
        onLocalChange()
    }

    suspend fun setFavorite(id: Long, favorite: Boolean) {
        noteDao.setFavorite(id, favorite)
        onLocalChange()
    }

    suspend fun setArchived(id: Long, archived: Boolean) {
        noteDao.setArchived(id, archived)
        onLocalChange()
    }

    suspend fun clearAll() = noteDao.deleteAllNotes()
}
