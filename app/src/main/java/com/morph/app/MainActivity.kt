package com.morph.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.morph.app.data.remote.SupabaseClient
import com.morph.app.ui.navigation.MorphAppShell
import com.morph.app.ui.theme.MorphTheme
import com.morph.app.ui.theme.MorphThemeMode
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as MorphApp
        handleAuthDeepLink(intent)
        triggerBackgroundAutoSync(app)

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

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleAuthDeepLink(intent)
    }

    private fun handleAuthDeepLink(intent: Intent?) {
        val data = intent?.data ?: return
        if (data.scheme != "morph" || data.host != "auth") return
        val session = SupabaseClient.parseSessionFromFragment(data.fragment) ?: return
        val app = application as MorphApp
        lifecycleScope.launch {
            app.supabaseSessionStore.save(session)
            app.syncManager.pullAllFresh()
        }
    }

    private fun triggerBackgroundAutoSync(app: MorphApp) {
        lifecycleScope.launch {
            if (app.supabaseSessionStore.currentSession() != null) {
                app.syncManager.syncAll()
            }
        }
    }
}
