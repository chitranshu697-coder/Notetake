package com.morph.app.ui.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.Notifications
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
import com.morph.app.ui.components.MorphPillButton
import com.morph.app.ui.components.MorphSectionBadge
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
                    PhaseTwoHomePreview(
                        themeMode = themeMode,
                        onThemeModeChange = onThemeModeChange,
                        onOpenReminders = {
                            navController.navigate(MorphDestination.REMINDERS.route)
                        }
                    )
                }
                composable(MorphDestination.NOTES.route) {
                    PhaseTwoModulePreview(
                        badge = "Phase 4",
                        title = "Notes",
                        subtitle = "Distraction-free writing, rich text formatting, folders, tags, and local Room persistence."
                    )
                }
                composable(MorphDestination.FOCUS.route) {
                    PhaseTwoModulePreview(
                        badge = "Phase 5",
                        title = "Focus",
                        subtitle = "Pomodoro timer with animated monochrome rings, custom intervals, and foreground service."
                    )
                }
                composable(MorphDestination.CALENDAR.route) {
                    PhaseTwoModulePreview(
                        badge = "Phase 6",
                        title = "Calendar",
                        subtitle = "Month, week, and daily agenda views with smooth date transitions and local events."
                    )
                }
                composable(MorphDestination.REMINDERS.route) {
                    PhaseTwoModulePreview(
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
                    onSelect = { destination ->
                        navController.navigate(destination.route) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }
        }
    }
}

@Composable
private fun PhaseTwoHomePreview(
    themeMode: MorphThemeMode,
    onThemeModeChange: (MorphThemeMode) -> Unit,
    onOpenReminders: () -> Unit
) {
    val colors = MorphThemeTokens.colors

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(top = 18.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "MORPH",
                    style = MaterialTheme.typography.displayMedium,
                    color = colors.textPrimary
                )
                Text(
                    text = "Phase 2 · Liquid Glass Foundation",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary
                )
            }
            MorphGlassIconButton(
                icon = Icons.Rounded.Notifications,
                contentDescription = "Open Reminders",
                onClick = onOpenReminders
            )
        }

        MorphGlassCard(
            modifier = Modifier.fillMaxWidth(),
            elevated = true
        ) {
            MorphSectionBadge(text = "Appearance")
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "Monochrome Glass",
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Defaults to your phone's System Dark/Light setting. Tap any mode below to preview.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary
            )
            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MorphThemeMode.entries.forEach { mode ->
                    MorphPillButton(
                        label = mode.label,
                        primary = themeMode == mode,
                        onClick = { onThemeModeChange(mode) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        MorphGlassCard(
            modifier = Modifier.fillMaxWidth(),
            onClick = onOpenReminders
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                MorphSectionBadge(text = "Interactive Surface")
                Text(
                    text = "Tap me",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textTertiary
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Spring Micro-Interactions",
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Cards respond smoothly to touch and open the Reminders screen.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary
            )
        }

        MorphGlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MorphGlassIconButton(
                    icon = Icons.Rounded.Contrast,
                    contentDescription = "Cycle theme",
                    onClick = {
                        val next = when (themeMode) {
                            MorphThemeMode.SYSTEM -> MorphThemeMode.DARK
                            MorphThemeMode.DARK -> MorphThemeMode.LIGHT
                            MorphThemeMode.LIGHT -> MorphThemeMode.SYSTEM
                        }
                        onThemeModeChange(next)
                    }
                )
                Column {
                    Text(
                        text = "Next: Phase 3 Dashboard",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary
                    )
                    Text(
                        text = "Greeting, date, quick actions, and live overview cards.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun PhaseTwoModulePreview(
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
