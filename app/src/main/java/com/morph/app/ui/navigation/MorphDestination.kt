package com.morph.app.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.ui.graphics.vector.ImageVector

enum class MorphDestination(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val showInBottomBar: Boolean = true
) {
    HOME(
        route = "home",
        label = "Home",
        icon = Icons.Rounded.Home
    ),
    NOTES(
        route = "notes",
        label = "Notes",
        icon = Icons.Rounded.Description
    ),
    FOCUS(
        route = "focus",
        label = "Focus",
        icon = Icons.Rounded.Timer
    ),
    CALENDAR(
        route = "calendar",
        label = "Calendar",
        icon = Icons.Rounded.CalendarMonth
    ),
    REMINDERS(
        route = "reminders",
        label = "Reminders",
        icon = Icons.Rounded.Notifications,
        showInBottomBar = false
    ),
    ACCOUNT(
        route = "account",
        label = "Account",
        icon = Icons.Rounded.Person,
        showInBottomBar = false
    );

    companion object {
        val primaryTabs: List<MorphDestination> = entries.filter { it.showInBottomBar }
    }
}
