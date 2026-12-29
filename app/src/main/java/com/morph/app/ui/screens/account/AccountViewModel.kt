package com.morph.app.ui.screens.account

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.morph.app.data.remote.AuthResult
import com.morph.app.data.remote.FullSyncSummary
import com.morph.app.data.remote.MorphSyncManager
import com.morph.app.data.remote.SupabaseClient
import com.morph.app.data.remote.SupabaseSession
import com.morph.app.data.remote.SupabaseSessionStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AccountUiState(
    val session: SupabaseSession? = null,
    val isLoading: Boolean = false,
    val statusMessage: String? = null,
    val errorMessage: String? = null,
    val lastSummary: FullSyncSummary? = null,
    val isConfigured: Boolean = true
)

class AccountViewModel(
    private val supabaseClient: SupabaseClient,
    private val sessionStore: SupabaseSessionStore,
    private val syncManager: MorphSyncManager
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
                            isLoading = true,
                            session = result.session,
                            statusMessage = "Loading ${result.session.email}'s cloud data..."
                        )
                    }
                    pullFreshAfterLogin()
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
                            isLoading = true,
                            session = result.session,
                            statusMessage = "Account created! Setting up your clean workspace..."
                        )
                    }
                    pullFreshAfterLogin()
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
            _uiState.update {
                it.copy(isLoading = true, errorMessage = null, statusMessage = "Saving to cloud and signing out...")
            }
            if (current != null) {
                // Best-effort sync before wiping local device data
                runCatching { syncManager.syncAll() }
                supabaseClient.signOut(current.accessToken)
            }
            // Clear local Room tables & cancel alarms so the next account starts completely clean
            syncManager.clearLocalData()
            sessionStore.clear()
            _uiState.update {
                it.copy(
                    isLoading = false,
                    session = null,
                    lastSummary = null,
                    statusMessage = "Signed out and cleared local data from this phone. Sign back in anytime to restore it."
                )
            }
        }
    }

    fun syncAllNow() {
        if (_uiState.value.session == null) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(isLoading = true, errorMessage = null, statusMessage = "Syncing Notes, Focus, Calendar & Reminders...")
            }
            val result = syncManager.syncAll()
            result.onSuccess { summary ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        lastSummary = summary,
                        statusMessage = "Synced! Notes (${summary.notesPushed}↑/${summary.notesPulled}↓) · " +
                            "Focus (${summary.focusPushed}↑/${summary.focusPulled}↓) · " +
                            "Events (${summary.eventsPushed}↑/${summary.eventsPulled}↓) · " +
                            "Reminders (${summary.remindersPushed}↑/${summary.remindersPulled}↓)"
                    )
                }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = error.message ?: "Sync failed. Check your connection."
                    )
                }
            }
        }
    }

    private suspend fun pullFreshAfterLogin() {
        val result = syncManager.pullAllFresh()
        result.onSuccess { summary ->
            _uiState.update {
                it.copy(
                    isLoading = false,
                    lastSummary = summary,
                    statusMessage = "Signed in! Loaded ${summary.notesPulled} notes, " +
                        "${summary.focusPulled} focus logs, ${summary.eventsPulled} events, " +
                        "${summary.remindersPulled} reminders."
                )
            }
        }.onFailure { error ->
            _uiState.update {
                it.copy(
                    isLoading = false,
                    errorMessage = error.message ?: "Signed in, but could not load cloud data yet."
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
        private val syncManager: MorphSyncManager
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(AccountViewModel::class.java)) {
                return AccountViewModel(supabaseClient, sessionStore, syncManager) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
