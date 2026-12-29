package com.morph.app.data.remote

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map

private val Context.authDataStore: DataStore<Preferences> by preferencesDataStore(name = "morph_auth")

data class SupabaseSession(
    val accessToken: String,
    val refreshToken: String,
    val userId: String,
    val email: String
)

class SupabaseSessionStore(private val context: Context) {

    private val accessTokenKey = stringPreferencesKey("access_token")
    private val refreshTokenKey = stringPreferencesKey("refresh_token")
    private val userIdKey = stringPreferencesKey("user_id")
    private val emailKey = stringPreferencesKey("email")

    val session: Flow<SupabaseSession?> = context.authDataStore.data.map { prefs ->
        val access = prefs[accessTokenKey]
        val refresh = prefs[refreshTokenKey]
        val userId = prefs[userIdKey]
        val email = prefs[emailKey]
        if (!access.isNullOrBlank() && !refresh.isNullOrBlank() && !userId.isNullOrBlank() && !email.isNullOrBlank()) {
            SupabaseSession(access, refresh, userId, email)
        } else {
            null
        }
    }

    suspend fun currentSession(): SupabaseSession? = session.firstOrNull()

    suspend fun save(session: SupabaseSession) {
        context.authDataStore.edit { prefs ->
            prefs[accessTokenKey] = session.accessToken
            prefs[refreshTokenKey] = session.refreshToken
            prefs[userIdKey] = session.userId
            prefs[emailKey] = session.email
        }
    }

    suspend fun clear() {
        context.authDataStore.edit { it.clear() }
    }
}
