package com.morph.app.ui.screens.reminders

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.morph.app.data.local.ReminderEntity
import com.morph.app.ui.components.MorphGlassCard
import com.morph.app.ui.components.MorphGlassIconButton
import com.morph.app.ui.components.MorphModalCard
import com.morph.app.ui.components.MorphPillButton
import com.morph.app.ui.components.MorphSectionBadge
import com.morph.app.ui.theme.MorphThemeTokens
import java.text.SimpleDateFormat
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.util.Date
import java.util.Locale

@Composable
fun RemindersScreen(
    viewModel: RemindersViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = MorphThemeTokens.colors

    var showDialog by remember { mutableStateOf(false) }
    var editingReminder by remember { mutableStateOf<ReminderEntity?>(null) }

    var notificationsGranted by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        notificationsGranted = granted
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .then(if (showDialog) Modifier.blur(14.dp) else Modifier)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 20.dp)
        ) {
            Spacer(modifier = Modifier.height(14.dp))

            // Top Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MorphGlassIconButton(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        onClick = onBack
                    )
                    Column {
                        Text(
                            text = "Reminders",
                            style = MaterialTheme.typography.headlineLarge,
                            color = colors.textPrimary
                        )
                        Text(
                            text = "${state.pendingCount} pending · ${state.completedCount} done",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textSecondary
                        )
                    }
                }
                MorphSectionBadge(text = state.filter.label)
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Notification permission banner (Android 13+)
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
                                text = "Allow notifications so reminders alert you on time",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary
                            )
                        }
                        MorphPillButton(
                            label = "Allow",
                            primary = true,
                            onClick = {
                                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            // Filter Pills
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ReminderFilter.entries.forEach { f ->
                    MorphPillButton(
                        label = f.label,
                        primary = state.filter == f,
                        onClick = { viewModel.setFilter(f) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (state.reminders.isEmpty()) {
                MorphGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    elevated = true
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            tint = colors.textSecondary,
                            modifier = Modifier.size(28.dp)
                        )
                        Text(
                            text = "No reminders here",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary
                        )
                        Text(
                            text = "Tap + Reminder to schedule an alert that fires even when MORPH is closed.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 120.dp)
                ) {
                    items(items = state.reminders, key = { it.id }) { reminder ->
                        ReminderGlassCard(
                            reminder = reminder,
                            onToggle = { viewModel.toggleCompleted(context, reminder) },
                            onEdit = {
                                editingReminder = reminder
                                showDialog = true
                            },
                            onDelete = { viewModel.deleteReminder(context, reminder.id) },
                            modifier = Modifier.animateItem()
                        )
                    }
                }
            }
        }

        // Floating Add Reminder Button
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 22.dp, bottom = 24.dp)
        ) {
            MorphPillButton(
                label = "Reminder",
                icon = Icons.Rounded.Add,
                primary = true,
                onClick = {
                    editingReminder = null
                    showDialog = true
                }
            )
        }
    }

    if (showDialog) {
        ReminderEditorDialog(
            existing = editingReminder,
            onDismiss = { showDialog = false },
            onSave = { reminder ->
                viewModel.saveReminder(context, reminder)
                showDialog = false
            }
        )
    }
}

@Composable
private fun ReminderGlassCard(
    reminder: ReminderEntity,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MorphThemeTokens.colors
    val dueText = remember(reminder.dueAtMillis) {
        SimpleDateFormat("EEE, d MMM · HH:mm", Locale.getDefault()).format(Date(reminder.dueAtMillis))
    }

    MorphGlassCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        elevated = !reminder.isCompleted && reminder.priority == "HIGH",
        contentPadding = PaddingValues(14.dp),
        onClick = onEdit
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = if (reminder.isCompleted) {
                    Icons.Rounded.CheckCircle
                } else {
                    Icons.Rounded.RadioButtonUnchecked
                },
                contentDescription = "Toggle completion",
                tint = if (reminder.isCompleted) colors.textSecondary else colors.textPrimary,
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onToggle)
            )

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = reminder.title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        textDecoration = if (reminder.isCompleted) TextDecoration.LineThrough else null
                    ),
                    color = if (reminder.isCompleted) colors.textTertiary else colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = dueText,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary
                )
                if (reminder.notes.isNotBlank()) {
                    Text(
                        text = reminder.notes,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textTertiary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MiniTag(reminder.priority.lowercase().replaceFirstChar { it.uppercase() })
                    MiniTag(reminder.category)
                    if (reminder.recurrence != "NONE") {
                        MiniTag(reminder.recurrence.lowercase().replaceFirstChar { it.uppercase() })
                    }
                }
            }

            Icon(
                imageVector = Icons.Rounded.DeleteOutline,
                contentDescription = "Delete reminder",
                tint = colors.textTertiary,
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onDelete)
            )
        }
    }
}

@Composable
private fun MiniTag(text: String) {
    val colors = MorphThemeTokens.colors
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(colors.badgeSurface)
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = colors.textSecondary
        )
    }
}

@Composable
private fun ReminderEditorDialog(
    existing: ReminderEntity?,
    onDismiss: () -> Unit,
    onSave: (ReminderEntity) -> Unit
) {
    val colors = MorphThemeTokens.colors
    val initialDateTime = remember(existing) {
        if (existing != null) {
            Instant.ofEpochMilli(existing.dueAtMillis).atZone(ZoneId.systemDefault())
        } else {
            LocalDate.now().atTime(LocalTime.now().plusHours(1).withMinute(0)).atZone(ZoneId.systemDefault())
        }
    }

    var title by remember { mutableStateOf(existing?.title ?: "") }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }
    var dayOffset by remember {
        mutableIntStateOf(
            (initialDateTime.toLocalDate().toEpochDay() - LocalDate.now().toEpochDay()).toInt().coerceAtLeast(0)
        )
    }
    var hour by remember { mutableIntStateOf(initialDateTime.hour) }
    var minute by remember { mutableIntStateOf((initialDateTime.minute / 5) * 5) }
    var priority by remember { mutableStateOf(existing?.priority ?: "MEDIUM") }
    var category by remember { mutableStateOf(existing?.category ?: "Personal") }
    var recurrence by remember { mutableStateOf(existing?.recurrence ?: "NONE") }
    var errorText by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        MorphModalCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            contentPadding = PaddingValues(22.dp)
        ) {
            Text(
                text = if (existing == null) "New Reminder" else "Edit Reminder",
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary
            )
            Spacer(modifier = Modifier.height(12.dp))

            SimpleGlassInput(
                value = title,
                onValueChange = { title = it; errorText = null },
                placeholder = "Reminder title"
            )
            Spacer(modifier = Modifier.height(8.dp))
            SimpleGlassInput(
                value = notes,
                onValueChange = { notes = it },
                placeholder = "Notes (optional)"
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Quick date chips
            Text("When", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(0 to "Today", 1 to "Tmrw", 3 to "+3d", 7 to "+7d").forEach { (offset, label) ->
                    SelectorChip(label = label, selected = dayOffset == offset) { dayOffset = offset }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Time steppers
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                TimeStepper("Hour", "%02d".format(hour), { hour = (hour + 23) % 24 }, { hour = (hour + 1) % 24 })
                TimeStepper("Min", "%02d".format(minute), { minute = (minute + 55) % 60 }, { minute = (minute + 5) % 60 })
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text("Priority", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ReminderPriorities.forEach { p ->
                    SelectorChip(
                        label = p.lowercase().replaceFirstChar { it.uppercase() },
                        selected = priority == p
                    ) { priority = p }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text("Repeat", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ReminderRecurrences.forEach { r ->
                    SelectorChip(
                        label = r.lowercase().replaceFirstChar { it.uppercase() },
                        selected = recurrence == r
                    ) { recurrence = r }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text("Category", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ReminderCategories.forEach { c ->
                    SelectorChip(label = c, selected = category == c) { category = c }
                }
            }

            if (errorText != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(errorText!!, style = MaterialTheme.typography.labelSmall, color = colors.textPrimary)
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MorphPillButton(
                    label = "Cancel",
                    primary = false,
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                )
                MorphPillButton(
                    label = "Save",
                    primary = true,
                    onClick = {
                        if (title.isBlank()) {
                            errorText = "Please enter a reminder title."
                            return@MorphPillButton
                        }
                        val targetMillis = LocalDate.now()
                            .plusDays(dayOffset.toLong())
                            .atTime(hour, minute)
                            .atZone(ZoneId.systemDefault())
                            .toInstant()
                            .toEpochMilli()

                        onSave(
                            ReminderEntity(
                                id = existing?.id ?: 0L,
                                title = title.trim(),
                                notes = notes.trim(),
                                dueAtMillis = targetMillis,
                                priority = priority,
                                category = category,
                                recurrence = recurrence,
                                isCompleted = existing?.isCompleted ?: false,
                                createdAt = existing?.createdAt ?: System.currentTimeMillis()
                            )
                        )
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun SelectorChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val colors = MorphThemeTokens.colors
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(if (selected) colors.accentSolid else colors.badgeSurface)
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 6.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = if (selected) colors.onAccentSolid else colors.textSecondary
        )
    }
}

@Composable
private fun TimeStepper(
    label: String,
    value: String,
    onDec: () -> Unit,
    onInc: () -> Unit
) {
    val colors = MorphThemeTokens.colors
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
        Spacer(modifier = Modifier.height(4.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(colors.badgeSurface)
                    .clickable(onClick = onDec),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Remove, "Decrease", tint = colors.textPrimary, modifier = Modifier.size(15.dp))
            }
            Text(value, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(colors.badgeSurface)
                    .clickable(onClick = onInc),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Add, "Increase", tint = colors.textPrimary, modifier = Modifier.size(15.dp))
            }
        }
    }
}

@Composable
private fun SimpleGlassInput(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String
) {
    val colors = MorphThemeTokens.colors
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.modalInputSurface)
            .border(
                width = 0.75.dp,
                brush = Brush.linearGradient(listOf(colors.glassBorderStart.copy(alpha = 0.45f), colors.glassBorderEnd)),
                shape = shape
            )
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        if (value.isEmpty()) {
            Text(placeholder, style = MaterialTheme.typography.bodyMedium, color = colors.textTertiary)
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.textPrimary),
            cursorBrush = SolidColor(colors.accentSolid),
            modifier = Modifier.fillMaxWidth()
        )
    }
}
