package com.morph.app.ui.screens.calendar

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.morph.app.data.local.CalendarEventEntity
import com.morph.app.ui.components.MorphGlassCard
import com.morph.app.ui.components.MorphGlassIconButton
import com.morph.app.ui.components.MorphModalCard
import com.morph.app.ui.components.MorphPillButton
import com.morph.app.ui.components.MorphSectionBadge
import com.morph.app.ui.theme.MorphThemeTokens
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.TemporalAdjusters
import java.util.Locale

@Composable
fun CalendarScreen(
    viewModel: CalendarViewModel
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = MorphThemeTokens.colors
    val today = remember { LocalDate.now() }

    var showDialog by remember { mutableStateOf(false) }
    var editingEvent by remember { mutableStateOf<CalendarEventEntity?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .then(if (showDialog) Modifier.blur(14.dp) else Modifier)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(top = 18.dp, bottom = 148.dp),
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
                        text = "Calendar",
                        style = MaterialTheme.typography.displayMedium,
                        color = colors.textPrimary
                    )
                    Text(
                        text = state.selectedDate.format(
                            DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.getDefault())
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary
                    )
                }
                MorphPillButton(
                    label = "Today",
                    primary = state.selectedDate != today,
                    onClick = viewModel::jumpToToday
                )
            }

            // View Mode Switcher
            MorphGlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                contentPadding = PaddingValues(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CalendarViewMode.entries.forEach { mode ->
                        MorphPillButton(
                            label = mode.label,
                            primary = state.viewMode == mode,
                            onClick = { viewModel.setViewMode(mode) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Calendar Glass Card
            MorphGlassCard(
                modifier = Modifier.fillMaxWidth(),
                elevated = true
            ) {
                // Period header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MorphGlassIconButton(
                        icon = Icons.Rounded.ChevronLeft,
                        contentDescription = "Previous",
                        size = 36.dp,
                        onClick = viewModel::previousPeriod
                    )
                    Text(
                        text = state.visibleMonth.month.getDisplayName(TextStyle.FULL, Locale.getDefault()) +
                            " ${state.visibleMonth.year}",
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.textPrimary
                    )
                    MorphGlassIconButton(
                        icon = Icons.Rounded.ChevronRight,
                        contentDescription = "Next",
                        size = 36.dp,
                        onClick = viewModel::nextPeriod
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Weekday Labels
                Row(modifier = Modifier.fillMaxWidth()) {
                    listOf("M", "T", "W", "T", "F", "S", "S").forEach { label ->
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textTertiary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                AnimatedContent(
                    targetState = Triple(state.viewMode, state.visibleMonth, state.selectedDate),
                    transitionSpec = {
                        fadeIn(tween(180)) togetherWith fadeOut(tween(150))
                    },
                    label = "calendar_grid_transition"
                ) { (mode, month, selected) ->
                    if (mode == CalendarViewMode.MONTH) {
                        MonthGrid(
                            month = month,
                            today = today,
                            selectedDate = selected,
                            eventEpochDays = state.eventEpochDays,
                            onSelectDate = viewModel::selectDate
                        )
                    } else {
                        WeekStrip(
                            anchorDate = selected,
                            today = today,
                            selectedDate = selected,
                            eventEpochDays = state.eventEpochDays,
                            onSelectDate = viewModel::selectDate
                        )
                    }
                }
            }

            // Daily Agenda Section
            MorphGlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MorphSectionBadge(text = "Agenda")
                    Text(
                        text = "${state.eventsForSelectedDate.size} events",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textTertiary
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))

                if (state.eventsForSelectedDate.isEmpty()) {
                    Text(
                        text = "No events scheduled for this day. Tap + Event to plan your time.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        state.eventsForSelectedDate.forEach { event ->
                            AgendaEventRow(
                                event = event,
                                onEdit = {
                                    editingEvent = event
                                    showDialog = true
                                },
                                onDelete = { viewModel.deleteEvent(event.id) }
                            )
                        }
                    }
                }
            }

            // Upcoming Events Section
            if (state.upcomingEvents.isNotEmpty()) {
                MorphGlassCard(modifier = Modifier.fillMaxWidth()) {
                    MorphSectionBadge(text = "Upcoming")
                    Spacer(modifier = Modifier.height(12.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        state.upcomingEvents.forEach { event ->
                            val dateLabel = LocalDate.ofEpochDay(event.dateEpochDay)
                                .format(DateTimeFormatter.ofPattern("d MMM", Locale.getDefault()))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(colors.badgeSurface.copy(alpha = 0.45f))
                                    .clickable {
                                        viewModel.selectDate(LocalDate.ofEpochDay(event.dateEpochDay))
                                    }
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = event.title,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "$dateLabel · %02d:%02d".format(event.startHour, event.startMinute),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textTertiary
                                )
                            }
                        }
                    }
                }
            }
        }

        // Floating Add Event Button above bottom nav capsule
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 22.dp, bottom = 98.dp)
        ) {
            MorphPillButton(
                label = "Event",
                icon = Icons.Rounded.Add,
                primary = true,
                onClick = {
                    editingEvent = null
                    showDialog = true
                }
            )
        }
    }

    if (showDialog) {
        EventEditorDialog(
            initialDate = editingEvent?.let { LocalDate.ofEpochDay(it.dateEpochDay) } ?: state.selectedDate,
            existingEvent = editingEvent,
            onDismiss = { showDialog = false },
            onSave = { event ->
                viewModel.saveEvent(event)
                showDialog = false
            }
        )
    }
}

@Composable
private fun MonthGrid(
    month: YearMonth,
    today: LocalDate,
    selectedDate: LocalDate,
    eventEpochDays: Set<Long>,
    onSelectDate: (LocalDate) -> Unit
) {
    val firstDayOfMonth = month.atDay(1)
    val leadingBlanks = (firstDayOfMonth.dayOfWeek.value - 1) // Monday = 0
    val daysInMonth = month.lengthOfMonth()
    val totalCells = ((leadingBlanks + daysInMonth + 6) / 7) * 7

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        for (row in 0 until totalCells / 7) {
            Row(modifier = Modifier.fillMaxWidth()) {
                for (col in 0..6) {
                    val cellIndex = row * 7 + col
                    val dayNumber = cellIndex - leadingBlanks + 1
                    if (dayNumber in 1..daysInMonth) {
                        val date = month.atDay(dayNumber)
                        CalendarDayCell(
                            date = date,
                            isToday = date == today,
                            isSelected = date == selectedDate,
                            hasEvent = eventEpochDays.contains(date.toEpochDay()),
                            onClick = { onSelectDate(date) },
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun WeekStrip(
    anchorDate: LocalDate,
    today: LocalDate,
    selectedDate: LocalDate,
    eventEpochDays: Set<Long>,
    onSelectDate: (LocalDate) -> Unit
) {
    val startOfWeek = anchorDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    Row(modifier = Modifier.fillMaxWidth()) {
        for (i in 0..6) {
            val date = startOfWeek.plusDays(i.toLong())
            CalendarDayCell(
                date = date,
                isToday = date == today,
                isSelected = date == selectedDate,
                hasEvent = eventEpochDays.contains(date.toEpochDay()),
                onClick = { onSelectDate(date) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun CalendarDayCell(
    date: LocalDate,
    isToday: Boolean,
    isSelected: Boolean,
    hasEvent: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MorphThemeTokens.colors
    Box(
        modifier = modifier
            .aspectRatio(1f)
            .padding(2.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(
                when {
                    isSelected -> colors.accentSolid
                    else -> Color.Transparent
                }
            )
            .then(
                if (isToday && !isSelected) {
                    Modifier.border(1.dp, colors.glassBorderStart, RoundedCornerShape(14.dp))
                } else {
                    Modifier
                }
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = date.dayOfMonth.toString(),
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (isSelected || isToday) FontWeight.SemiBold else FontWeight.Medium
                ),
                color = when {
                    isSelected -> colors.onAccentSolid
                    else -> colors.textPrimary
                }
            )
            if (hasEvent) {
                Spacer(modifier = Modifier.height(3.dp))
                Box(
                    modifier = Modifier
                        .size(4.dp)
                        .clip(CircleShape)
                        .background(if (isSelected) colors.onAccentSolid else colors.textSecondary)
                )
            }
        }
    }
}

@Composable
private fun AgendaEventRow(
    event: CalendarEventEntity,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = MorphThemeTokens.colors
    val shadeColor = calendarShadeColor(event.shadeKey, colors.isDark)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(colors.badgeSurface.copy(alpha = 0.55f))
            .clickable(onClick = onEdit)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .width(4.dp)
                .height(38.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(shadeColor)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = event.title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "%02d:%02d – %02d:%02d".format(
                    event.startHour, event.startMinute, event.endHour, event.endMinute
                ),
                style = MaterialTheme.typography.labelSmall,
                color = colors.textTertiary
            )
            if (event.description.isNotBlank()) {
                Text(
                    text = event.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Icon(
            imageVector = Icons.Rounded.DeleteOutline,
            contentDescription = "Delete event",
            tint = colors.textTertiary,
            modifier = Modifier
                .size(19.dp)
                .clip(CircleShape)
                .clickable(onClick = onDelete)
        )
    }
}

@Composable
private fun EventEditorDialog(
    initialDate: LocalDate,
    existingEvent: CalendarEventEntity?,
    onDismiss: () -> Unit,
    onSave: (CalendarEventEntity) -> Unit
) {
    val colors = MorphThemeTokens.colors
    var title by remember { mutableStateOf(existingEvent?.title ?: "") }
    var description by remember { mutableStateOf(existingEvent?.description ?: "") }
    var startHour by remember { mutableIntStateOf(existingEvent?.startHour ?: 9) }
    var endHour by remember { mutableIntStateOf(existingEvent?.endHour ?: 10) }
    var shadeKey by remember { mutableStateOf(existingEvent?.shadeKey ?: "silver") }
    var errorText by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        MorphModalCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            contentPadding = PaddingValues(22.dp)
        ) {
            Text(
                text = if (existingEvent == null) "New Event" else "Edit Event",
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary
            )
            Text(
                text = initialDate.format(DateTimeFormatter.ofPattern("EEEE, d MMM yyyy", Locale.getDefault())),
                style = MaterialTheme.typography.labelMedium,
                color = colors.textTertiary
            )

            Spacer(modifier = Modifier.height(14.dp))

            DialogInputField(
                value = title,
                onValueChange = { title = it; errorText = null },
                placeholder = "Event title"
            )
            Spacer(modifier = Modifier.height(10.dp))
            DialogInputField(
                value = description,
                onValueChange = { description = it },
                placeholder = "Description (optional)",
                singleLine = false
            )

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                HourStepper(
                    label = "Start",
                    hour = startHour,
                    onChange = { newStart ->
                        startHour = newStart.coerceIn(0, 23)
                        if (endHour <= startHour) endHour = (startHour + 1).coerceAtMost(23)
                    }
                )
                HourStepper(
                    label = "End",
                    hour = endHour,
                    onChange = { newEnd ->
                        endHour = newEnd.coerceIn(startHour, 23)
                    }
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Shade",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary
                )
                CalendarShadeOptions.forEach { (key, _) ->
                    val selected = shadeKey == key
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(calendarShadeColor(key, colors.isDark))
                            .border(
                                width = if (selected) 2.dp else 0.75.dp,
                                color = if (selected) colors.accentSolid else colors.glassBorderEnd,
                                shape = CircleShape
                            )
                            .clickable { shadeKey = key }
                    )
                }
            }

            if (errorText != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = errorText!!,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textPrimary
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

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
                            errorText = "Please enter an event title."
                            return@MorphPillButton
                        }
                        onSave(
                            CalendarEventEntity(
                                id = existingEvent?.id ?: 0L,
                                title = title.trim(),
                                description = description.trim(),
                                dateEpochDay = initialDate.toEpochDay(),
                                startHour = startHour,
                                startMinute = existingEvent?.startMinute ?: 0,
                                endHour = endHour,
                                endMinute = existingEvent?.endMinute ?: 0,
                                shadeKey = shadeKey,
                                createdAt = existingEvent?.createdAt ?: System.currentTimeMillis()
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
private fun DialogInputField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    singleLine: Boolean = true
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
            Text(
                text = placeholder,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textTertiary
            )
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = singleLine,
            textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.textPrimary),
            cursorBrush = SolidColor(colors.accentSolid),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun HourStepper(
    label: String,
    hour: Int,
    onChange: (Int) -> Unit
) {
    val colors = MorphThemeTokens.colors
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(colors.badgeSurface)
                    .clickable { onChange(hour - 1) },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Remove, "Earlier", tint = colors.textPrimary, modifier = Modifier.size(15.dp))
            }
            Text(
                text = "%02d:00".format(hour),
                style = MaterialTheme.typography.labelLarge,
                color = colors.textPrimary
            )
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(colors.badgeSurface)
                    .clickable { onChange(hour + 1) },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Add, "Later", tint = colors.textPrimary, modifier = Modifier.size(15.dp))
            }
        }
    }
}

private fun calendarShadeColor(key: String, isDark: Boolean): Color = when (key) {
    "white" -> if (isDark) Color(0xFFFAFAFA) else Color(0xFF0A0A0B)
    "silver" -> Color(0xFFA1A1AA)
    "slate" -> Color(0xFF71717A)
    "graphite" -> Color(0xFF52525B)
    "charcoal" -> Color(0xFF27272A)
    else -> Color(0xFFA1A1AA)
}
