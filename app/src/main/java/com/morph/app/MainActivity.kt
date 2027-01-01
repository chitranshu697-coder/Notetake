package com.morph.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.morph.app.data.remote.SupabaseClient
import com.morph.app.service.NewYearNotifier
import com.morph.app.service.RemoteAnnouncementClient
import com.morph.app.service.RemoteAnnouncementWorker
import com.morph.app.ui.audio.LiquidSoundPlayer
import com.morph.app.ui.navigation.MorphAppShell
import com.morph.app.ui.theme.MorphTheme
import com.morph.app.ui.theme.MorphThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) {
                lifecycleScope.launch(Dispatchers.IO) {
                    RemoteAnnouncementClient.checkAndNotify(applicationContext, force = true)
                }
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as MorphApp
        LiquidSoundPlayer.preload()
        ensureNotificationPermission()
        NewYearNotifier.maybeNotify(this)
        RemoteAnnouncementWorker.schedule(this)
        lifecycleScope.launch(Dispatchers.IO) {
            RemoteAnnouncementClient.checkAndNotify(applicationContext, force = true)
        }
        handleAuthDeepLink(intent)
        startForegroundLiveSync(app)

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

    override fun onStart() {
        super.onStart()
        lifecycleScope.launch(Dispatchers.IO) {
            RemoteAnnouncementClient.checkAndNotify(applicationContext)
        }
    }

    override fun onPause() {
        super.onPause()
        val app = application as MorphApp
        app.syncManager.flushNow()
    }

    private fun ensureNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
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

    /**
     * Syncs immediately every time MORPH enters the foreground and polls every
     * 4 seconds while visible so edits from another device show up rapidly.
     * Uses ZERO network/battery while the app is minimized or the screen is off.
     */
    private fun startForegroundLiveSync(app: MorphApp) {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                while (isActive) {
                    if (app.supabaseSessionStore.currentSession() != null) {
                        runCatching { app.syncManager.syncAll() }
                    }
                    delay(LIVE_SYNC_INTERVAL_MS)
                }
            }
        }
    }

    companion object {
        private const val LIVE_SYNC_INTERVAL_MS = 4_000L
    }
}
