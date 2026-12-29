package com.morph.app.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.morph.app.ui.theme.MorphThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.morphDataStore: DataStore<Preferences> by preferencesDataStore(name = "morph_prefs")

/**
 * Persists user preferences (such as System / Dark / Light glass theme mode)
 * locally with Jetpack DataStore so choices survive app restarts.
 */
class ThemePreferences(private val context: Context) {

    private val themeModeKey = stringPreferencesKey("theme_mode")

    val themeMode: Flow<MorphThemeMode> = context.morphDataStore.data.map { prefs ->
        val raw = prefs[themeModeKey]
        MorphThemeMode.entries.firstOrNull { it.name == raw } ?: MorphThemeMode.SYSTEM
    }

    suspend fun setThemeMode(mode: MorphThemeMode) {
        context.morphDataStore.edit { prefs ->
            prefs[themeModeKey] = mode.name
        }
    }
}
