package com.morph.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.morph.app.ui.navigation.MorphAppShell
import com.morph.app.ui.theme.MorphTheme
import com.morph.app.ui.theme.MorphThemeMode
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as MorphApp
        setContent {
            val themeMode by app.themePreferences.themeMode.collectAsStateWithLifecycle(
                initialValue = MorphThemeMode.SYSTEM
            )
            val scope = rememberCoroutineScope()

            MorphTheme(themeMode = themeMode) {
                MorphAppShell(
                    themeMode = themeMode,
                    onThemeModeChange = { nextMode ->
                        scope.launch {
                            app.themePreferences.setThemeMode(nextMode)
                        }
                    }
                )
            }
        }
    }
}
