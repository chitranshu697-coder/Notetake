package com.morph.app.ui.screens.account

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.morph.app.data.remote.AuthResult
import com.morph.app.data.remote.SupabaseClient
import com.morph.app.data.remote.SupabaseSession
import com.morph.app.data.remote.SupabaseSessionStore
import com.morph.app.data.repository.NotesRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AccountUiState(
    val session: SupabaseSession? = null,
    val isLoading: Boolean = false,
    val statusMessage: String? = null,
    val errorMessage: String? = null,
    val isConfigured: Boolean = true
)

class AccountViewModel(
    private val supabaseClient: SupabaseClient,
    private val sessionStore: SupabaseSessionStore,
    private val notesRepository: NotesRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AccountUiState(isConfigured = supabaseClient.isConfigured))
    val uiState: StateFlow<AccountUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            sessionStore.session.collect { savedSession ->
                _uiState.update { it.copy(session = savedSession) }
            }
        }
    }

    fun signIn(email: String, password: String) {
        if (!validate(email, password)) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, statusMessage = null) }
            when (val result = supabaseClient.signIn(email, password)) {
                is AuthResult.Success -> {
                    sessionStore.save(result.session)
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            session = result.session,
                            statusMessage = "Signed in as ${result.session.email}"
                        )
                    }
                }
                is AuthResult.ConfirmationRequired -> {
                    _uiState.update { it.copy(isLoading = false, statusMessage = result.message) }
                }
                is AuthResult.Error -> {
                    _uiState.update { it.copy(isLoading = false, errorMessage = result.message) }
                }
            }
        }
    }

    fun signUp(email: String, password: String) {
        if (!validate(email, password)) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, statusMessage = null) }
            when (val result = supabaseClient.signUp(email, password)) {
                is AuthResult.Success -> {
                    sessionStore.save(result.session)
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            session = result.session,
                            statusMessage = "Account created and signed in!"
                        )
                    }
                }
                is AuthResult.ConfirmationRequired -> {
                    _uiState.update { it.copy(isLoading = false, statusMessage = result.message) }
                }
                is AuthResult.Error -> {
                    _uiState.update { it.copy(isLoading = false, errorMessage = result.message) }
                }
            }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            val current = _uiState.value.session
            _uiState.update { it.copy(isLoading = true, errorMessage = null, statusMessage = null) }
            if (current != null) {
                supabaseClient.signOut(current.accessToken)
            }
            sessionStore.clear()
            _uiState.update {
                it.copy(isLoading = false, session = null, statusMessage = "Signed out. Local notes are still safe on this phone.")
            }
        }
    }

    fun syncNotesNow() {
        val current = _uiState.value.session ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, statusMessage = "Syncing notes...") }

            val active = notesRepository.activeNotes.first()
            val archived = notesRepository.archivedNotes.first()
            val localNotes = active + archived

            val pushResult = supabaseClient.upsertNotes(current, localNotes)
            if (pushResult.isFailure) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = pushResult.exceptionOrNull()?.message ?: "Upload failed."
                    )
                }
                return@launch
            }

            val pullResult = supabaseClient.fetchNotes(current)
            if (pullResult.isFailure) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = pullResult.exceptionOrNull()?.message ?: "Download failed."
                    )
                }
                return@launch
            }

            val remoteNotes = pullResult.getOrDefault(emptyList())
            val localById = localNotes.associateBy { it.id }
            var pulledCount = 0
            remoteNotes.forEach { remote ->
                val local = localById[remote.id]
                if (local == null || remote.updatedAt > local.updatedAt) {
                    notesRepository.saveNote(remote)
                    pulledCount++
                }
            }

            _uiState.update {
                it.copy(
                    isLoading = false,
                    statusMessage = "Synced! Uploaded ${localNotes.size} · updated $pulledCount from cloud."
                )
            }
        }
    }

    private fun validate(email: String, password: String): Boolean {
        if (!email.contains("@") || email.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Please enter a valid email address.") }
            return false
        }
        if (password.length < 6) {
            _uiState.update { it.copy(errorMessage = "Password must be at least 6 characters.") }
            return false
        }
        return true
    }

    class Factory(
        private val supabaseClient: SupabaseClient,
        private val sessionStore: SupabaseSessionStore,
        private val notesRepository: NotesRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(AccountViewModel::class.java)) {
                return AccountViewModel(supabaseClient, sessionStore, notesRepository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
