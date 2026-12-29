package com.morph.app.ui.screens.focus

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.morph.app.data.local.FocusSessionEntity
import com.morph.app.service.PomodoroMode
import com.morph.app.ui.components.MorphGlassCard
import com.morph.app.ui.components.MorphGlassIconButton
import com.morph.app.ui.components.MorphPillButton
import com.morph.app.ui.components.MorphSectionBadge
import com.morph.app.ui.theme.MorphThemeTokens
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun FocusScreen(
    viewModel: FocusViewModel
) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = MorphThemeTokens.colors
    val timer = state.timer

    var notificationsGranted by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        notificationsGranted = granted
    }

    val animatedProgress by animateFloatAsState(
        targetValue = timer.progress,
        animationSpec = tween(durationMillis = 450, easing = FastOutSlowInEasing),
        label = "pomodoro_ring_progress"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(top = 18.dp, bottom = 124.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Focus",
                    style = MaterialTheme.typography.displayMedium,
                    color = colors.textPrimary
                )
                Text(
                    text = if (timer.isRunning) "Session in progress" else "Ready when you are",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary
                )
            }
            MorphSectionBadge(text = "Cycle ${(timer.cycleCompletedFocusCount % 4)} / 4")
        }

        // Android 13+ notification permission prompt card
        if (!notificationsGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            MorphGlassCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            tint = colors.textPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Enable alerts for background timer updates",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary
                        )
                    }
                    MorphPillButton(
                        label = "Allow",
                        primary = true,
                        onClick = {
                            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    )
                }
            }
        }

        // Mode Switcher Pills
        MorphGlassCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            contentPadding = PaddingValues(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PomodoroMode.entries.forEach { mode ->
                    MorphPillButton(
                        label = "${mode.label} · ${timer.durationFor(mode)}m",
                        primary = timer.mode == mode,
                        onClick = { viewModel.switchMode(context, mode) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Main Animated Countdown Ring Card
        MorphGlassCard(
            modifier = Modifier.fillMaxWidth(),
            elevated = true,
            contentPadding = PaddingValues(vertical = 32.dp, horizontal = 20.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier.size(230.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val trackStroke = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round)
                        val innerStroke = Stroke(width = 1.dp.toPx())

                        // Subtle inner glass hairline ring
                        drawCircle(
                            color = colors.glassBorderEnd,
                            radius = (size.minDimension / 2f) - 22.dp.toPx(),
                            style = innerStroke
                        )

                        // Track ring
                        drawArc(
                            color = colors.divider,
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = trackStroke
                        )

                        // Active sweep arc
                        drawArc(
                            color = colors.accentSolid,
                            startAngle = -90f,
                            sweepAngle = 360f * animatedProgress,
                            useCenter = false,
                            style = trackStroke
                        )
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = timer.mode.label.uppercase(Locale.getDefault()),
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textTertiary,
                            letterSpacing = 2.sp
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = timer.formattedTime(),
                            style = MaterialTheme.typography.displayLarge.copy(
                                fontSize = 54.sp,
                                fontWeight = FontWeight.Light,
                                fontFeatureSettings = "tnum"
                            ),
                            color = colors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "${timer.durationFor(timer.mode)} min session",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textSecondary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(26.dp))

                // Controls Row: Reset · Start/Pause · Skip
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    MorphGlassIconButton(
                        icon = Icons.Rounded.Refresh,
                        contentDescription = "Reset timer",
                        size = 48.dp,
                        onClick = { viewModel.reset(context) }
                    )
                    MorphPillButton(
                        label = if (timer.isRunning) "Pause" else "Start",
                        icon = if (timer.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        primary = true,
                        onClick = { viewModel.toggleStartPause(context) }
                    )
                    MorphGlassIconButton(
                        icon = Icons.Rounded.SkipNext,
                        contentDescription = "Skip session",
                        size = 48.dp,
                        onClick = { viewModel.skip(context) }
                    )
                }
            }
        }

        // Daily Stats Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            FocusStatCard(
                label = "Sessions Today",
                value = state.todayCompletedFocusCount.toString(),
                modifier = Modifier.weight(1f)
            )
            FocusStatCard(
                label = "Focus Minutes",
                value = "${state.todayFocusMinutes}m",
                modifier = Modifier.weight(1f)
            )
        }

        // Custom Durations Card
        MorphGlassCard(modifier = Modifier.fillMaxWidth()) {
            MorphSectionBadge(text = "Custom Durations")
            Spacer(modifier = Modifier.height(12.dp))
            PomodoroMode.entries.forEachIndexed { idx, mode ->
                DurationStepperRow(
                    label = when (mode) {
                        PomodoroMode.FOCUS -> "Focus session"
                        PomodoroMode.SHORT_BREAK -> "Short break"
                        PomodoroMode.LONG_BREAK -> "Long break"
                    },
                    minutes = timer.durationFor(mode),
                    onDecrease = { viewModel.adjustDuration(context, mode, -1) },
                    onIncrease = { viewModel.adjustDuration(context, mode, 1) }
                )
                if (idx < PomodoroMode.entries.lastIndex) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp)
                            .height(0.75.dp)
                            .background(colors.divider)
                    )
                }
            }
        }

        // Session History
        MorphGlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                MorphSectionBadge(text = "Session History")
                Text(
                    text = "${state.recentHistory.size} logged",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textTertiary
                )
            }
            Spacer(modifier = Modifier.height(12.dp))

            if (state.recentHistory.isEmpty()) {
                Text(
                    text = "Complete a focus session or break to see your history saved here.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.recentHistory.take(10).forEach { session ->
                        SessionHistoryRow(
                            session = session,
                            onDelete = { viewModel.deleteHistoryItem(session.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FocusStatCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val colors = MorphThemeTokens.colors
    MorphGlassCard(
        modifier = modifier,
        shape = RoundedCornerShape(22.dp),
        contentPadding = PaddingValues(16.dp)
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineLarge,
            color = colors.textPrimary
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = colors.textTertiary
        )
    }
}

@Composable
private fun DurationStepperRow(
    label: String,
    minutes: Int,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit
) {
    val colors = MorphThemeTokens.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = colors.textPrimary
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StepperButton(Icons.Rounded.Remove, "Decrease", onDecrease)
            Text(
                text = "${minutes}m",
                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                color = colors.textPrimary
            )
            StepperButton(Icons.Rounded.Add, "Increase", onIncrease)
        }
    }
}

@Composable
private fun StepperButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit
) {
    val colors = MorphThemeTokens.colors
    Box(
        modifier = Modifier
            .size(30.dp)
            .clip(CircleShape)
            .background(colors.badgeSurface)
            .border(0.75.dp, colors.glassBorderEnd, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = colors.textPrimary,
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
private fun SessionHistoryRow(
    session: FocusSessionEntity,
    onDelete: () -> Unit
) {
    val colors = MorphThemeTokens.colors
    val modeLabel = PomodoroMode.entries.firstOrNull { it.name == session.mode }?.label ?: session.mode
    val timeText = remember(session.completedAt) {
        SimpleDateFormat("d MMM, HH:mm", Locale.getDefault()).format(Date(session.completedAt))
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(colors.badgeSurface.copy(alpha = 0.5f))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = "$modeLabel · ${session.durationMinutes} min",
                style = MaterialTheme.typography.labelLarge,
                color = colors.textPrimary
            )
            Text(
                text = timeText,
                style = MaterialTheme.typography.labelSmall,
                color = colors.textTertiary
            )
        }
        Icon(
            imageVector = Icons.Rounded.DeleteOutline,
            contentDescription = "Delete session",
            tint = colors.textTertiary,
            modifier = Modifier
                .size(18.dp)
                .clip(CircleShape)
                .clickable(onClick = onDelete)
        )
    }
}
