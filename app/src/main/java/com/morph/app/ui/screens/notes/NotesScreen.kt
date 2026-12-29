package com.morph.app.ui.screens.notes

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.morph.app.data.local.NoteEntity
import com.morph.app.ui.components.MorphGlassCard
import com.morph.app.ui.components.MorphPillButton
import com.morph.app.ui.components.MorphSectionBadge
import com.morph.app.ui.theme.MorphThemeTokens
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun NotesScreen(
    viewModel: NotesViewModel,
    onCreateNote: () -> Unit,
    onOpenNote: (Long) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = MorphThemeTokens.colors

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 20.dp)
        ) {
            Spacer(modifier = Modifier.height(18.dp))

            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Notes",
                        style = MaterialTheme.typography.displayMedium,
                        color = colors.textPrimary
                    )
                    Text(
                        text = "${state.totalActiveCount} saved locally",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary
                    )
                }
                MorphSectionBadge(text = state.selectedFilter.label)
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Glass Search Bar
            GlassSearchField(
                value = state.searchQuery,
                onValueChange = viewModel::onSearchQueryChange,
                placeholder = "Search notes, tags, or folders..."
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Filter Pills
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                NotesFilter.entries.forEach { filter ->
                    MorphPillButton(
                        label = filter.label,
                        primary = state.selectedFilter == filter,
                        onClick = { viewModel.onSelectFilter(filter) }
                    )
                }
            }

            // Folder Pills (hidden in Archived view)
            if (state.selectedFilter != NotesFilter.ARCHIVED) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    state.availableFolders.forEach { folder ->
                        val selected = state.selectedFolder == folder
                        FolderChip(
                            label = folder,
                            selected = selected,
                            onClick = { viewModel.onSelectFolder(folder) }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (state.notes.isEmpty()) {
                EmptyNotesState(
                    filter = state.selectedFilter,
                    hasSearch = state.searchQuery.isNotBlank(),
                    onCreateNote = onCreateNote
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 176.dp)
                ) {
                    items(items = state.notes, key = { it.id }) { note ->
                        NoteGlassCard(
                            note = note,
                            onOpen = { onOpenNote(note.id) },
                            onTogglePin = { viewModel.togglePinned(note) },
                            onToggleFavorite = { viewModel.toggleFavorite(note) },
                            onToggleArchive = { viewModel.toggleArchived(note) },
                            onDelete = { viewModel.deleteNote(note) },
                            modifier = Modifier.animateItem()
                        )
                    }
                }
            }
        }

        // Floating New Note Button above bottom nav capsule
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 22.dp, bottom = 98.dp)
        ) {
            MorphPillButton(
                label = "New Note",
                icon = Icons.Rounded.Add,
                primary = true,
                onClick = onCreateNote
            )
        }
    }
}

@Composable
private fun GlassSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String
) {
    val colors = MorphThemeTokens.colors
    val shape = RoundedCornerShape(18.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.glassSurface)
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(listOf(colors.glassBorderStart, colors.glassBorderEnd)),
                shape = shape
            )
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.Search,
            contentDescription = "Search",
            tint = colors.textTertiary,
            modifier = Modifier.size(19.dp)
        )
        Box(modifier = Modifier.weight(1f)) {
            if (value.isEmpty()) {
                Text(
                    text = placeholder,
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.textTertiary
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.textPrimary),
                cursorBrush = SolidColor(colors.accentSolid),
                modifier = Modifier.fillMaxWidth()
            )
        }
        AnimatedVisibility(visible = value.isNotEmpty(), enter = fadeIn(), exit = fadeOut()) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Clear search",
                tint = colors.textSecondary,
                modifier = Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .clickable { onValueChange("") }
            )
        }
    }
}

@Composable
private fun FolderChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = MorphThemeTokens.colors
    val shape = RoundedCornerShape(999.dp)
    Box(
        modifier = Modifier
            .clip(shape)
            .background(if (selected) colors.glassSurfaceElevated else colors.badgeSurface.copy(alpha = 0.5f))
            .border(
                width = if (selected) 1.dp else 0.75.dp,
                color = if (selected) colors.glassBorderStart else colors.glassBorderEnd,
                shape = shape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = if (selected) colors.textPrimary else colors.textTertiary
        )
    }
}

@Composable
private fun NoteGlassCard(
    note: NoteEntity,
    onOpen: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleFavorite: () -> Unit,
    onToggleArchive: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MorphThemeTokens.colors
    val tags = note.tags
        .split(",")
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .take(3)
    val swatchColor = noteTintColor(note.tintKey, colors.isDark)

    MorphGlassCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        elevated = note.isPinned,
        contentPadding = PaddingValues(16.dp),
        onClick = onOpen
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
                Box(
                    modifier = Modifier
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(swatchColor)
                        .border(0.5.dp, colors.glassBorderStart, CircleShape)
                )
                Text(
                    text = note.folder,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textTertiary
                )
                if (note.isPinned) {
                    Text(
                        text = "· Pinned",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary
                    )
                }
            }
            Text(
                text = formatNoteTimestamp(note.updatedAt),
                style = MaterialTheme.typography.labelSmall,
                color = colors.textTertiary
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = note.title.ifBlank { "Untitled note" },
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        if (note.content.isNotBlank()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = note.content.replace("==", ""),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (tags.isNotEmpty()) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                tags.forEach { tag ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(colors.badgeSurface)
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = "#$tag",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textSecondary
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            MiniCardAction(
                icon = Icons.Rounded.PushPin,
                contentDescription = "Pin note",
                active = note.isPinned,
                onClick = onTogglePin
            )
            MiniCardAction(
                icon = if (note.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                contentDescription = "Favorite note",
                active = note.isFavorite,
                onClick = onToggleFavorite
            )
            MiniCardAction(
                icon = if (note.isArchived) Icons.Rounded.Unarchive else Icons.Rounded.Archive,
                contentDescription = "Archive note",
                active = note.isArchived,
                onClick = onToggleArchive
            )
            MiniCardAction(
                icon = Icons.Rounded.DeleteOutline,
                contentDescription = "Delete note",
                active = false,
                onClick = onDelete
            )
        }
    }
}

@Composable
private fun MiniCardAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    active: Boolean,
    onClick: () -> Unit
) {
    val colors = MorphThemeTokens.colors
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(if (active) colors.badgeSurface else Color.Transparent)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (active) colors.textPrimary else colors.textTertiary,
            modifier = Modifier.size(17.dp)
        )
    }
}

@Composable
private fun EmptyNotesState(
    filter: NotesFilter,
    hasSearch: Boolean,
    onCreateNote: () -> Unit
) {
    val colors = MorphThemeTokens.colors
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
                imageVector = Icons.Rounded.Description,
                contentDescription = null,
                tint = colors.textSecondary,
                modifier = Modifier.size(30.dp)
            )
            Text(
                text = when {
                    hasSearch -> "No matching notes"
                    filter == NotesFilter.ARCHIVED -> "Archive is empty"
                    filter == NotesFilter.PINNED -> "No pinned notes yet"
                    filter == NotesFilter.FAVORITES -> "No favorite notes yet"
                    else -> "Your canvas is ready"
                },
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary
            )
            Text(
                text = when {
                    hasSearch -> "Try a different keyword or clear the search bar."
                    filter == NotesFilter.ALL -> "Create your first note — everything auto-saves directly on your device."
                    else -> "Items you mark as ${filter.label.lowercase()} will appear here."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary
            )
            if (filter == NotesFilter.ALL && !hasSearch) {
                Spacer(modifier = Modifier.height(4.dp))
                MorphPillButton(
                    label = "Create Note",
                    icon = Icons.Rounded.Add,
                    primary = true,
                    onClick = onCreateNote
                )
            }
        }
    }
}

fun noteTintColor(tintKey: String, isDark: Boolean): Color = when (tintKey) {
    "frost" -> if (isDark) Color(0xFFE4E4E7) else Color(0xFFD4D4D8)
    "silver" -> if (isDark) Color(0xFFA1A1AA) else Color(0xFF9CA3AF)
    "graphite" -> if (isDark) Color(0xFF52525B) else Color(0xFF52525B)
    "obsidian" -> if (isDark) Color(0xFF27272A) else Color(0xFF18181B)
    else -> if (isDark) Color(0xFFFFFFFF).copy(alpha = 0.65f) else Color(0xFFFFFFFF)
}

private fun formatNoteTimestamp(millis: Long): String {
    val formatter = SimpleDateFormat("d MMM, HH:mm", Locale.getDefault())
    return formatter.format(Date(millis))
}
