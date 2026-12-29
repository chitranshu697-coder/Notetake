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
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.morph.app.ui.components.MorphGlassBackground
import com.morph.app.ui.components.MorphGlassCard
import com.morph.app.ui.components.MorphGlassIconButton
import com.morph.app.ui.components.MorphSectionBadge
import com.morph.app.ui.screens.home.HomeDashboardActions
import com.morph.app.ui.screens.home.HomeDashboardScreen
import com.morph.app.ui.theme.MorphThemeMode
import com.morph.app.ui.theme.MorphThemeTokens

@Composable
fun MorphAppShell(
    themeMode: MorphThemeMode,
    onThemeModeChange: (MorphThemeMode) -> Unit
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = currentRoute != MorphDestination.REMINDERS.route

    fun navigateToTab(destination: MorphDestination) {
        navController.navigate(destination.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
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
                        actions = HomeDashboardActions(
                            onOpenNotes = { navigateToTab(MorphDestination.NOTES) },
                            onOpenFocus = { navigateToTab(MorphDestination.FOCUS) },
                            onOpenCalendar = { navigateToTab(MorphDestination.CALENDAR) },
                            onOpenReminders = {
                                navController.navigate(MorphDestination.REMINDERS.route)
                            }
                        )
                    )
                }
                composable(MorphDestination.NOTES.route) {
                    ModulePreviewScreen(
                        badge = "Phase 4",
                        title = "Notes",
                        subtitle = "Distraction-free writing, rich text formatting, folders, tags, and local Room persistence."
                    )
                }
                composable(MorphDestination.FOCUS.route) {
                    ModulePreviewScreen(
                        badge = "Phase 5",
                        title = "Focus",
                        subtitle = "Pomodoro timer with animated monochrome rings, custom intervals, and foreground service."
                    )
                }
                composable(MorphDestination.CALENDAR.route) {
                    ModulePreviewScreen(
                        badge = "Phase 6",
                        title = "Calendar",
                        subtitle = "Month, week, and daily agenda views with smooth date transitions and local events."
                    )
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
