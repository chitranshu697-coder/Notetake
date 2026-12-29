package com.morph.app.ui.screens.notes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.morph.app.data.local.NoteEntity
import com.morph.app.data.repository.NotesRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class NotesFilter(val label: String) {
    ALL("All"),
    PINNED("Pinned"),
    FAVORITES("Favorites"),
    ARCHIVED("Archived")
}

val DefaultFolders = listOf("General", "Personal", "Work", "Ideas", "Study")

data class NoteTintOption(
    val key: String,
    val label: String
)

val NoteTintOptions = listOf(
    NoteTintOption("glass", "Glass"),
    NoteTintOption("frost", "Frost"),
    NoteTintOption("silver", "Silver"),
    NoteTintOption("graphite", "Graphite"),
    NoteTintOption("obsidian", "Ink")
)

data class NotesUiState(
    val notes: List<NoteEntity> = emptyList(),
    val searchQuery: String = "",
    val selectedFilter: NotesFilter = NotesFilter.ALL,
    val selectedFolder: String? = null,
    val availableFolders: List<String> = DefaultFolders,
    val totalActiveCount: Int = 0
)

class NotesViewModel(
    private val repository: NotesRepository
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val selectedFilter = MutableStateFlow(NotesFilter.ALL)
    private val selectedFolder = MutableStateFlow<String?>(null)

    val activeNoteCount: StateFlow<Int> = repository.activeNoteCount
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    val recentNotes: StateFlow<List<NoteEntity>> = repository.activeNotes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val uiState: StateFlow<NotesUiState> = combine(
        repository.activeNotes,
        repository.archivedNotes,
        searchQuery,
        selectedFilter,
        selectedFolder
    ) { active, archived, query, filter, folder ->
        val baseList = when (filter) {
            NotesFilter.ARCHIVED -> archived
            NotesFilter.PINNED -> active.filter { it.isPinned }
            NotesFilter.FAVORITES -> active.filter { it.isFavorite }
            NotesFilter.ALL -> active
        }

        val folderFiltered = if (folder != null && filter != NotesFilter.ARCHIVED) {
            baseList.filter { it.folder.equals(folder, ignoreCase = true) }
        } else {
            baseList
        }

        val trimmed = query.trim().lowercase()
        val finalNotes = if (trimmed.isEmpty()) {
            folderFiltered
        } else {
            folderFiltered.filter { note ->
                note.title.lowercase().contains(trimmed) ||
                    note.content.lowercase().contains(trimmed) ||
                    note.tags.lowercase().contains(trimmed) ||
                    note.folder.lowercase().contains(trimmed)
            }
        }

        val folders = (DefaultFolders + active.map { it.folder })
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()

        NotesUiState(
            notes = finalNotes,
            searchQuery = query,
            selectedFilter = filter,
            selectedFolder = folder,
            availableFolders = folders,
            totalActiveCount = active.size
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = NotesUiState()
    )

    fun onSearchQueryChange(value: String) {
        searchQuery.value = value
    }

    fun onSelectFilter(filter: NotesFilter) {
        selectedFilter.value = filter
        if (filter == NotesFilter.ARCHIVED) {
            selectedFolder.value = null
        }
    }

    fun onSelectFolder(folder: String?) {
        selectedFolder.value = if (selectedFolder.value == folder) null else folder
    }

    suspend fun getNoteById(id: Long): NoteEntity? = repository.getNoteById(id)

    suspend fun saveNote(note: NoteEntity): Long = repository.saveNote(
        note.copy(updatedAt = System.currentTimeMillis())
    )

    fun deleteNote(note: NoteEntity) {
        viewModelScope.launch { repository.deleteNote(note) }
    }

    fun deleteNoteById(id: Long) {
        viewModelScope.launch { repository.deleteNoteById(id) }
    }

    fun togglePinned(note: NoteEntity) {
        viewModelScope.launch { repository.setPinned(note.id, !note.isPinned) }
    }

    fun toggleFavorite(note: NoteEntity) {
        viewModelScope.launch { repository.setFavorite(note.id, !note.isFavorite) }
    }

    fun toggleArchived(note: NoteEntity) {
        viewModelScope.launch { repository.setArchived(note.id, !note.isArchived) }
    }

    class Factory(private val repository: NotesRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(NotesViewModel::class.java)) {
                return NotesViewModel(repository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
