package com.morph.app.ui.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.morph.app.MorphApp
import com.morph.app.ui.components.MorphGlassBackground
import com.morph.app.ui.components.MorphGlassCard
import com.morph.app.ui.components.MorphGlassIconButton
import com.morph.app.ui.components.MorphSectionBadge
import com.morph.app.ui.screens.calendar.CalendarScreen
import com.morph.app.ui.screens.calendar.CalendarViewModel
import com.morph.app.ui.screens.focus.FocusScreen
import com.morph.app.ui.screens.focus.FocusViewModel
import com.morph.app.ui.screens.home.HomeDashboardActions
import com.morph.app.ui.screens.home.HomeDashboardScreen
import com.morph.app.ui.screens.notes.NoteEditorScreen
import com.morph.app.ui.screens.notes.NotesScreen
import com.morph.app.ui.screens.notes.NotesViewModel
import com.morph.app.ui.theme.MorphThemeMode
import com.morph.app.ui.theme.MorphThemeTokens

private const val NOTE_EDITOR_ROUTE = "note_editor/{noteId}"

@Composable
fun MorphAppShell(
    themeMode: MorphThemeMode,
    onThemeModeChange: (MorphThemeMode) -> Unit
) {
    val context = LocalContext.current
    val app = context.applicationContext as MorphApp
    val notesViewModel: NotesViewModel = viewModel(
        factory = NotesViewModel.Factory(app.notesRepository)
    )
    val focusViewModel: FocusViewModel = viewModel(
        factory = FocusViewModel.Factory(app.focusRepository)
    )
    val calendarViewModel: CalendarViewModel = viewModel(
        factory = CalendarViewModel.Factory(app.calendarRepository)
    )
    val notesCount by notesViewModel.activeNoteCount.collectAsStateWithLifecycle()
    val recentNotes by notesViewModel.recentNotes.collectAsStateWithLifecycle()
    val latestNote = recentNotes.firstOrNull()
    val focusState by focusViewModel.uiState.collectAsStateWithLifecycle()

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = currentRoute != MorphDestination.REMINDERS.route &&
        currentRoute?.startsWith("note_editor") != true

    fun navigateToTab(destination: MorphDestination) {
        navController.navigate(destination.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun openNoteEditor(noteId: Long = -1L) {
        navController.navigate("note_editor/$noteId")
    }

    MorphGlassBackground {
        Box(modifier = Modifier.fillMaxSize()) {
            NavHost(
                navController = navController,
                startDestination = MorphDestination.HOME.route,
                modifier = Modifier.fillMaxSize(),
                enterTransition = {
                    fadeIn(animationSpec = tween(220)) +
                        scaleIn(initialScale = 0.985f, animationSpec = tween(240))
                },
                exitTransition = {
                    fadeOut(animationSpec = tween(180)) +
                        scaleOut(targetScale = 0.985f, animationSpec = tween(180))
                },
                popEnterTransition = {
                    fadeIn(animationSpec = tween(220)) +
                        scaleIn(initialScale = 0.985f, animationSpec = tween(240))
                },
                popExitTransition = {
                    fadeOut(animationSpec = tween(180)) +
                        scaleOut(targetScale = 0.985f, animationSpec = tween(180))
                }
            ) {
                composable(MorphDestination.HOME.route) {
                    HomeDashboardScreen(
                        themeMode = themeMode,
                        onThemeModeChange = onThemeModeChange,
                        notesCount = notesCount,
                        latestNoteTitle = latestNote?.title,
                        latestNoteId = latestNote?.id,
                        focusMinutes = focusState.todayFocusMinutes,
                        completedFocusSessions = focusState.todayCompletedFocusCount,
                        isTimerRunning = focusState.timer.isRunning,
                        timerFormatted = focusState.timer.formattedTime(),
                        actions = HomeDashboardActions(
                            onOpenNotes = { navigateToTab(MorphDestination.NOTES) },
                            onCreateNote = { openNoteEditor(-1L) },
                            onOpenNote = { id -> openNoteEditor(id) },
                            onOpenFocus = { navigateToTab(MorphDestination.FOCUS) },
                            onOpenCalendar = { navigateToTab(MorphDestination.CALENDAR) },
                            onOpenReminders = {
                                navController.navigate(MorphDestination.REMINDERS.route)
                            }
                        )
                    )
                }
                composable(MorphDestination.NOTES.route) {
                    NotesScreen(
                        viewModel = notesViewModel,
                        onCreateNote = { openNoteEditor(-1L) },
                        onOpenNote = { id -> openNoteEditor(id) }
                    )
                }
                composable(
                    route = NOTE_EDITOR_ROUTE,
                    arguments = listOf(
                        navArgument("noteId") { type = NavType.LongType; defaultValue = -1L }
                    )
                ) { entry ->
                    val noteId = entry.arguments?.getLong("noteId") ?: -1L
                    NoteEditorScreen(
                        noteId = noteId,
                        viewModel = notesViewModel,
                        onBack = { navController.popBackStack() }
                    )
                }
                composable(MorphDestination.FOCUS.route) {
                    FocusScreen(viewModel = focusViewModel)
                }
                composable(MorphDestination.CALENDAR.route) {
                    CalendarScreen(viewModel = calendarViewModel)
                }
                composable(MorphDestination.REMINDERS.route) {
                    ModulePreviewScreen(
                        badge = "Phase 7",
                        title = "Reminders",
                        subtitle = "Reliable local alerts, priorities, recurring schedules, and Android notification channels.",
                        onBack = { navController.popBackStack() }
                    )
                }
            }

            if (showBottomBar) {
                MorphFloatingBottomBar(
                    currentRoute = currentRoute,
                    onSelect = ::navigateToTab,
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }
        }
    }
}

@Composable
private fun ModulePreviewScreen(
    badge: String,
    title: String,
    subtitle: String,
    onBack: (() -> Unit)? = null
) {
    val colors = MorphThemeTokens.colors

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(top = 18.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (onBack != null) {
            MorphGlassIconButton(
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Back",
                onClick = onBack
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.displayMedium,
            color = colors.textPrimary
        )
        MorphGlassCard(
            modifier = Modifier.fillMaxWidth(),
            elevated = true
        ) {
            MorphSectionBadge(text = badge)
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyLarge,
                color = colors.textSecondary
            )
        }
    }
}
