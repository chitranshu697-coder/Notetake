package com.morph.app.ui.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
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
import com.morph.app.ui.screens.account.AccountScreen
import com.morph.app.ui.screens.account.AccountViewModel
import com.morph.app.ui.screens.calendar.CalendarScreen
import com.morph.app.ui.screens.calendar.CalendarViewModel
import com.morph.app.ui.screens.focus.FocusScreen
import com.morph.app.ui.screens.focus.FocusViewModel
import com.morph.app.ui.screens.home.HomeDashboardActions
import com.morph.app.ui.screens.home.HomeDashboardScreen
import com.morph.app.ui.screens.notes.NoteEditorScreen
import com.morph.app.ui.screens.notes.NotesScreen
import com.morph.app.ui.screens.notes.NotesViewModel
import com.morph.app.ui.screens.reminders.RemindersScreen
import com.morph.app.ui.screens.reminders.RemindersViewModel
import com.morph.app.ui.theme.MorphThemeMode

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
    val remindersViewModel: RemindersViewModel = viewModel(
        factory = RemindersViewModel.Factory(app.remindersRepository)
    )
    val accountViewModel: AccountViewModel = viewModel(
        factory = AccountViewModel.Factory(
            app.supabaseClient,
            app.supabaseSessionStore,
            app.notesRepository
        )
    )

    val notesCount by notesViewModel.activeNoteCount.collectAsStateWithLifecycle()
    val recentNotes by notesViewModel.recentNotes.collectAsStateWithLifecycle()
    val latestNote = recentNotes.firstOrNull()
    val focusState by focusViewModel.uiState.collectAsStateWithLifecycle()
    val remindersState by remindersViewModel.uiState.collectAsStateWithLifecycle()

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = currentRoute != MorphDestination.REMINDERS.route &&
        currentRoute != MorphDestination.ACCOUNT.route &&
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
                        pendingRemindersCount = remindersState.pendingCount,
                        completedRemindersCount = remindersState.completedCount,
                        actions = HomeDashboardActions(
                            onOpenNotes = { navigateToTab(MorphDestination.NOTES) },
                            onCreateNote = { openNoteEditor(-1L) },
                            onOpenNote = { id -> openNoteEditor(id) },
                            onOpenFocus = { navigateToTab(MorphDestination.FOCUS) },
                            onOpenCalendar = { navigateToTab(MorphDestination.CALENDAR) },
                            onOpenReminders = {
                                navController.navigate(MorphDestination.REMINDERS.route)
                            },
                            onOpenAccount = {
                                navController.navigate(MorphDestination.ACCOUNT.route)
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
                    RemindersScreen(
                        viewModel = remindersViewModel,
                        onBack = { navController.popBackStack() }
                    )
                }
                composable(MorphDestination.ACCOUNT.route) {
                    AccountScreen(
                        viewModel = accountViewModel,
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
