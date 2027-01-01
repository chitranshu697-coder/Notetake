package com.morph.app.ui.screens.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import android.content.Intent
import android.net.Uri
import com.morph.app.service.NewYearNotifier
import com.morph.app.service.RemoteAnnouncementClient
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.morph.app.ui.components.MorphGlassCard
import com.morph.app.ui.components.MorphGlassIconButton
import com.morph.app.ui.components.MorphPillButton
import com.morph.app.ui.components.MorphSectionBadge
import com.morph.app.ui.theme.MorphThemeMode
import com.morph.app.ui.theme.MorphThemeTokens
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.TemporalAdjusters
import java.util.Locale

data class HomeDashboardActions(
    val onOpenNotes: () -> Unit,
    val onCreateNote: () -> Unit,
    val onOpenNote: (Long) -> Unit,
    val onOpenFocus: () -> Unit,
    val onOpenCalendar: () -> Unit,
    val onOpenReminders: () -> Unit,
    val onOpenAccount: () -> Unit
)

/**
 * Phase 3/4 Main Dashboard:
 * Monochrome Liquid Glass home hub displaying time-of-day greeting, live date,
 * daily productivity summary ring, quick-action grid, and live overview cards.
 */
@Composable
fun HomeDashboardScreen(
    themeMode: MorphThemeMode,
    onThemeModeChange: (MorphThemeMode) -> Unit,
    actions: HomeDashboardActions,
    notesCount: Int = 0,
    latestNoteTitle: String? = null,
    latestNoteId: Long? = null,
    focusMinutes: Int = 0,
    completedFocusSessions: Int = 0,
    isTimerRunning: Boolean = false,
    timerFormatted: String = "25:00",
    pendingRemindersCount: Int = 0,
    completedRemindersCount: Int = 0
) {
    val colors = MorphThemeTokens.colors
    val today = remember { LocalDate.now() }
    val greeting = remember { resolveGreeting(LocalTime.now()) }
    val formattedDate = remember(today) {
        today.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.getDefault()))
    }

    var contentVisible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { contentVisible = true }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(top = 18.dp, bottom = 124.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header: Greeting + Date + Reminders bell + Theme cycle
        DashboardEntrance(visible = contentVisible, delayMs = 0) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = formattedDate.uppercase(Locale.getDefault()),
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textTertiary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = greeting,
                        style = MaterialTheme.typography.displayMedium,
                        color = colors.textPrimary
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MorphGlassIconButton(
                        icon = Icons.Rounded.Contrast,
                        contentDescription = "Switch theme mode",
                        onClick = {
                            val next = when (themeMode) {
                                MorphThemeMode.SYSTEM -> MorphThemeMode.DARK
                                MorphThemeMode.DARK -> MorphThemeMode.LIGHT
                                MorphThemeMode.LIGHT -> MorphThemeMode.SYSTEM
                            }
                            onThemeModeChange(next)
                        }
                    )
                    MorphGlassIconButton(
                        icon = Icons.Rounded.Notifications,
                        contentDescription = "Open reminders",
                        onClick = actions.onOpenReminders
                    )
                    MorphGlassIconButton(
                        icon = Icons.Rounded.Person,
                        contentDescription = "Open account",
                        onClick = actions.onOpenAccount
                    )
                }
            }
        }

        // Optional Remote Update Banner (shown only when app_config.latest_version > current)
        val context = LocalContext.current
        var updateDismissed by remember { mutableStateOf(false) }
        val availableUpdate = remember(updateDismissed) {
            if (updateDismissed) null else RemoteAnnouncementClient.getAvailableUpdate(context)
        }
        if (availableUpdate != null) {
            DashboardEntrance(visible = contentVisible, delayMs = 20) {
                MorphGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    elevated = true
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MorphSectionBadge(text = "Update · v${availableUpdate.latestVersion}")
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Dismiss update banner",
                            tint = colors.textTertiary,
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .clickable { updateDismissed = true }
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "A newer MORPH is ready.",
                        style = MaterialTheme.typography.headlineSmall,
                        color = colors.textPrimary
                    )
                    if (availableUpdate.updateNotes.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = availableUpdate.updateNotes,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    MorphPillButton(
                        label = "Get Update",
                        primary = true,
                        onClick = {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(availableUpdate.updateUrl))
                            runCatching { context.startActivity(intent) }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // Optional New Year 2027 Greeting Card (Dec 31, 2026 – Jan 7, 2027)
        var newYearDismissed by remember { mutableStateOf(false) }
        val showNewYear = remember(today, newYearDismissed) {
            !newYearDismissed && NewYearNotifier.shouldShowCard(today)
        }
        if (showNewYear) {
            val isEve = remember(today) { NewYearNotifier.isNewYearEve(today) }
            DashboardEntrance(visible = contentVisible, delayMs = 30) {
                MorphGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    elevated = true
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MorphSectionBadge(text = if (isEve) "2027 · Almost Here" else "2027 · A New Chapter")
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Dismiss",
                            tint = colors.textTertiary,
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .clickable { newYearDismissed = true }
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = if (isEve) "One last calm minute." else "Happy New Year, 2027.",
                        style = MaterialTheme.typography.headlineMedium,
                        color = colors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (isEve) {
                            "Write one quiet intention tonight. Let 2027 be the year small shifts compound."
                        } else {
                            "Every quiet note, every focused minute, every promise kept starts right here."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MorphPillButton(
                            label = "Write 2027 Note",
                            primary = true,
                            onClick = actions.onCreateNote,
                            modifier = Modifier.weight(1f)
                        )
                        MorphPillButton(
                            label = "25m Focus",
                            primary = false,
                            onClick = actions.onOpenFocus,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Daily Productivity Summary Card
        DashboardEntrance(visible = contentVisible, delayMs = 60) {
            DailySummaryCard(
                completedTasks = completedFocusSessions,
                totalTasks = completedFocusSessions.coerceAtLeast(4),
                focusMinutes = focusMinutes,
                notesCount = notesCount,
                remindersCount = pendingRemindersCount,
                onClick = actions.onOpenFocus
            )
        }

        // Quick Actions 2x2 Grid
        DashboardEntrance(visible = contentVisible, delayMs = 110) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Quick Actions",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textSecondary,
                    modifier = Modifier.padding(start = 4.dp)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    QuickActionTile(
                        icon = Icons.Rounded.Add,
                        label = "New Note",
                        subtitle = "Notes",
                        onClick = actions.onCreateNote,
                        modifier = Modifier.weight(1f)
                    )
                    QuickActionTile(
                        icon = Icons.Rounded.PlayArrow,
                        label = "Start Focus",
                        subtitle = "25 min",
                        onClick = actions.onOpenFocus,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    QuickActionTile(
                        icon = Icons.Rounded.NotificationsNone,
                        label = "Add Reminder",
                        subtitle = "Alerts",
                        onClick = actions.onOpenReminders,
                        modifier = Modifier.weight(1f)
                    )
                    QuickActionTile(
                        icon = Icons.Rounded.Event,
                        label = "Add Event",
                        subtitle = "Calendar",
                        onClick = actions.onOpenCalendar,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Live Calendar Week Overview Strip
        DashboardEntrance(visible = contentVisible, delayMs = 160) {
            CalendarWeekOverviewCard(
                today = today,
                onClick = actions.onOpenCalendar
            )
        }

        // Focus Session Status Card
        DashboardEntrance(visible = contentVisible, delayMs = 200) {
            OverviewModuleCard(
                badge = "Focus Status",
                icon = Icons.Rounded.Timer,
                title = if (isTimerRunning) "Running · $timerFormatted" else "Ready for a deep session",
                description = "$timerFormatted · $completedFocusSessions completed · ${focusMinutes}m today",
                actionLabel = if (isTimerRunning) "View" else "Open",
                onClick = actions.onOpenFocus
            )
        }

        // Today's Tasks & Upcoming Reminders Row
        DashboardEntrance(visible = contentVisible, delayMs = 240) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CompactOverviewCard(
                    icon = Icons.Rounded.CheckCircleOutline,
                    title = "Done Tasks",
                    value = completedRemindersCount.toString(),
                    caption = if (completedRemindersCount > 0) "Completed" else "All clear",
                    onClick = actions.onOpenReminders,
                    modifier = Modifier.weight(1f)
                )
                CompactOverviewCard(
                    icon = Icons.Rounded.Notifications,
                    title = "Reminders",
                    value = pendingRemindersCount.toString(),
                    caption = if (pendingRemindersCount > 0) "Upcoming" else "None upcoming",
                    onClick = actions.onOpenReminders,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Quick-Access Notes Card
        DashboardEntrance(visible = contentVisible, delayMs = 280) {
            OverviewModuleCard(
                badge = "Quick Notes",
                icon = Icons.Rounded.Description,
                title = latestNoteTitle?.ifBlank { "Untitled note" } ?: "No notes saved yet",
                description = if (notesCount > 0) {
                    "$notesCount saved locally · Tap to continue writing"
                } else {
                    "Tap to write your first note with auto-save."
                },
                actionLabel = if (notesCount > 0) "Open" else "Write",
                onClick = {
                    if (latestNoteId != null) actions.onOpenNote(latestNoteId)
                    else actions.onCreateNote()
                }
            )
        }

        // Appearance Switcher Footer
        DashboardEntrance(visible = contentVisible, delayMs = 320) {
            MorphGlassCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Appearance",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary
                    )
                    Text(
                        text = if (themeMode == MorphThemeMode.SYSTEM) "Follows phone" else themeMode.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textTertiary
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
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
        }
    }
}

@Composable
private fun DashboardEntrance(
    visible: Boolean,
    delayMs: Int,
    content: @Composable () -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(
            animationSpec = tween(durationMillis = 360, delayMillis = delayMs, easing = FastOutSlowInEasing)
        ) + slideInVertically(
            initialOffsetY = { it / 6 },
            animationSpec = tween(durationMillis = 420, delayMillis = delayMs, easing = FastOutSlowInEasing)
        )
    ) {
        content()
    }
}

@Composable
private fun DailySummaryCard(
    completedTasks: Int,
    totalTasks: Int,
    focusMinutes: Int,
    notesCount: Int,
    remindersCount: Int,
    onClick: () -> Unit
) {
    val colors = MorphThemeTokens.colors
    val targetProgress = if (totalTasks > 0) completedTasks.toFloat() / totalTasks else 0f
    val animatedProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = tween(durationMillis = 600, easing = FastOutSlowInEasing),
        label = "daily_progress_ring"
    )

    MorphGlassCard(
        modifier = Modifier.fillMaxWidth(),
        elevated = true,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Box(
                modifier = Modifier.size(74.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val stroke = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
                    drawArc(
                        color = colors.divider,
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = stroke
                    )
                    if (animatedProgress > 0f) {
                        drawArc(
                            color = colors.accentSolid,
                            startAngle = -90f,
                            sweepAngle = 360f * animatedProgress,
                            useCenter = false,
                            style = stroke
                        )
                    }
                }
                Text(
                    text = "${(animatedProgress * 100).toInt()}%",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textPrimary
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                MorphSectionBadge(text = "Daily Summary")
                Text(
                    text = "A calm slate for today",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    MetricChip(label = "Focus", value = "${focusMinutes}m")
                    MetricChip(label = "Notes", value = notesCount.toString())
                    MetricChip(label = "Alerts", value = remindersCount.toString())
                }
            }
        }
    }
}

@Composable
private fun MetricChip(label: String, value: String) {
    val colors = MorphThemeTokens.colors
    Column {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = colors.textPrimary
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = colors.textTertiary
        )
    }
}

@Composable
private fun QuickActionTile(
    icon: ImageVector,
    label: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MorphThemeTokens.colors
    MorphGlassCard(
        modifier = modifier,
        shape = RoundedCornerShape(22.dp),
        contentPadding = PaddingValues(16.dp),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(colors.badgeSurface)
                    .border(
                        width = 0.75.dp,
                        color = colors.glassBorderEnd,
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = colors.textPrimary,
                    modifier = Modifier.size(19.dp)
                )
            }
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.textPrimary
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textTertiary
                )
            }
        }
    }
}

@Composable
private fun CalendarWeekOverviewCard(
    today: LocalDate,
    onClick: () -> Unit
) {
    val colors = MorphThemeTokens.colors
    val startOfWeek = remember(today) {
        today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    }
    val weekDays = remember(startOfWeek) {
        (0L..6L).map { startOfWeek.plusDays(it) }
    }

    MorphGlassCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.CalendarMonth,
                    contentDescription = null,
                    tint = colors.textSecondary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = today.month.getDisplayName(TextStyle.FULL, Locale.getDefault()) +
                        " ${today.year}",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary
                )
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = "Open calendar",
                tint = colors.textTertiary,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            weekDays.forEach { date ->
                val isToday = date == today
                val interactionSource = remember { MutableInteractionSource() }
                val isPressed by interactionSource.collectIsPressedAsState()
                val scale by animateFloatAsState(
                    targetValue = if (isPressed) 0.90f else 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    ),
                    label = "day_scale"
                )

                Column(
                    modifier = Modifier
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                        }
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isToday) colors.accentSolid else colors.badgeSurface.copy(alpha = 0.45f))
                        .then(
                            if (!isToday) {
                                Modifier.border(
                                    width = 0.75.dp,
                                    color = colors.glassBorderEnd,
                                    shape = RoundedCornerShape(14.dp)
                                )
                            } else {
                                Modifier
                            }
                        )
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            onClick = onClick
                        )
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = date.dayOfWeek
                            .getDisplayName(TextStyle.SHORT, Locale.getDefault())
                            .take(1),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isToday) colors.onAccentSolid.copy(alpha = 0.75f) else colors.textTertiary
                    )
                    Text(
                        text = date.dayOfMonth.toString(),
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isToday) colors.onAccentSolid else colors.textPrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun OverviewModuleCard(
    badge: String,
    icon: ImageVector,
    title: String,
    description: String,
    actionLabel: String,
    onClick: () -> Unit
) {
    val colors = MorphThemeTokens.colors
    MorphGlassCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            MorphSectionBadge(text = badge)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary
                )
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = colors.textTertiary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.badgeSurface)
                    .border(
                        width = 0.75.dp,
                        brush = Brush.linearGradient(listOf(colors.glassBorderStart, colors.glassBorderEnd)),
                        shape = RoundedCornerShape(14.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = colors.textPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary
                )
            }
        }
    }
}

@Composable
private fun CompactOverviewCard(
    icon: ImageVector,
    title: String,
    value: String,
    caption: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MorphThemeTokens.colors
    MorphGlassCard(
        modifier = modifier,
        shape = RoundedCornerShape(22.dp),
        contentPadding = PaddingValues(16.dp),
        onClick = onClick
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = colors.textSecondary,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.headlineLarge,
            color = colors.textPrimary
        )
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = colors.textPrimary
        )
        Text(
            text = caption,
            style = MaterialTheme.typography.labelSmall,
            color = colors.textTertiary
        )
    }
}

private fun resolveGreeting(time: LocalTime): String = when (time.hour) {
    in 5..11 -> "Good morning"
    in 12..16 -> "Good afternoon"
    in 17..20 -> "Good evening"
    else -> "Good night"
}
