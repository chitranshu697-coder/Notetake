package com.morph.app.ui.screens.notes

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FormatListNumbered
import androidx.compose.material.icons.rounded.Highlight
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.morph.app.data.local.NoteEntity
import com.morph.app.ui.components.MorphGlassCard
import com.morph.app.ui.components.MorphGlassIconButton
import com.morph.app.ui.components.MorphSectionBadge
import com.morph.app.ui.theme.MorphThemeTokens
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Distraction-free monochrome Liquid Glass note editor.
 * Auto-saves changes smoothly to Room after 450ms of inactivity and immediately on Back.
 */
@Composable
fun NoteEditorScreen(
    noteId: Long,
    viewModel: NotesViewModel,
    onBack: () -> Unit
) {
    val colors = MorphThemeTokens.colors
    val scope = rememberCoroutineScope()

    var currentId by remember { mutableLongStateOf(if (noteId > 0) noteId else 0L) }
    var title by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }
    var folder by remember { mutableStateOf("General") }
    var tags by remember { mutableStateOf("") }
    var tintKey by remember { mutableStateOf("glass") }
    var isPinned by remember { mutableStateOf(false) }
    var isFavorite by remember { mutableStateOf(false) }
    var isArchived by remember { mutableStateOf(false) }
    var createdAt by remember { mutableLongStateOf(System.currentTimeMillis()) }

    var loaded by remember { mutableStateOf(noteId <= 0L) }
    var saveStatus by remember { mutableStateOf("Ready") }
    var checklistMode by remember { mutableStateOf(false) }

    LaunchedEffect(noteId) {
        if (noteId > 0L) {
            val existing = viewModel.getNoteById(noteId)
            if (existing != null) {
                currentId = existing.id
                title = existing.title
                content = existing.content
                folder = existing.folder
                tags = existing.tags
                tintKey = existing.tintKey
                isPinned = existing.isPinned
                isFavorite = existing.isFavorite
                isArchived = existing.isArchived
                createdAt = existing.createdAt
            }
            loaded = true
            saveStatus = "Saved"
        }
    }

    suspend fun persistNow() {
        val hasContent = title.isNotBlank() || content.isNotBlank() || tags.isNotBlank()
        if (!hasContent && currentId == 0L) {
            saveStatus = "Ready"
            return
        }
        saveStatus = "Saving..."
        val savedId = viewModel.saveNote(
            NoteEntity(
                id = currentId,
                title = title.trim(),
                content = content,
                folder = folder,
                tags = tags.trim(),
                tintKey = tintKey,
                isPinned = isPinned,
                isFavorite = isFavorite,
                isArchived = isArchived,
                createdAt = createdAt,
                updatedAt = System.currentTimeMillis()
            )
        )
        if (currentId == 0L) currentId = savedId
        saveStatus = "Saved"
    }

    // Auto-save whenever content or metadata changes
    LaunchedEffect(loaded, title, content, folder, tags, tintKey, isPinned, isFavorite, isArchived) {
        if (!loaded) return@LaunchedEffect
        val hasContent = title.isNotBlank() || content.isNotBlank() || tags.isNotBlank()
        if (!hasContent && currentId == 0L) return@LaunchedEffect
        saveStatus = "Editing..."
        delay(450L)
        persistNow()
    }

    fun appendSnippet(snippet: String) {
        content = if (content.isEmpty() || content.endsWith("\n")) {
            content + snippet
        } else {
            "$content\n$snippet"
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .imePadding()
    ) {
        // Top Glass Toolbar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MorphGlassIconButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Save and go back",
                    onClick = {
                        scope.launch {
                            persistNow()
                            onBack()
                        }
                    }
                )
                MorphSectionBadge(text = saveStatus)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                MorphGlassIconButton(
                    icon = Icons.Rounded.PushPin,
                    contentDescription = "Pin note",
                    size = 38.dp,
                    onClick = { isPinned = !isPinned }
                )
                MorphGlassIconButton(
                    icon = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = "Favorite note",
                    size = 38.dp,
                    onClick = { isFavorite = !isFavorite }
                )
                MorphGlassIconButton(
                    icon = if (isArchived) Icons.Rounded.Unarchive else Icons.Rounded.Archive,
                    contentDescription = "Archive note",
                    size = 38.dp,
                    onClick = { isArchived = !isArchived }
                )
                if (currentId > 0L) {
                    MorphGlassIconButton(
                        icon = Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete note",
                        size = 38.dp,
                        onClick = {
                            viewModel.deleteNoteById(currentId)
                            onBack()
                        }
                    )
                }
            }
        }

        // Writing Canvas
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Title Field
            Box(modifier = Modifier.fillMaxWidth()) {
                if (title.isEmpty()) {
                    Text(
                        text = "Title",
                        style = MaterialTheme.typography.headlineLarge,
                        color = colors.textTertiary
                    )
                }
                BasicTextField(
                    value = title,
                    onValueChange = { title = it },
                    textStyle = MaterialTheme.typography.headlineLarge.copy(color = colors.textPrimary),
                    cursorBrush = SolidColor(colors.accentSolid),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Folder & Tint Selector
            MorphGlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DefaultFolders.forEach { option ->
                        val active = option == folder
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (active) colors.accentSolid else colors.badgeSurface)
                                .clickable { folder = option }
                                .padding(horizontal = 11.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = option,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium
                                ),
                                color = if (active) colors.onAccentSolid else colors.textSecondary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        NoteTintOptions.forEach { opt ->
                            val selected = tintKey == opt.key
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(noteTintColor(opt.key, colors.isDark))
                                    .border(
                                        width = if (selected) 2.dp else 0.75.dp,
                                        color = if (selected) colors.accentSolid else colors.glassBorderEnd,
                                        shape = CircleShape
                                    )
                                    .clickable { tintKey = opt.key }
                            )
                        }
                    }

                    // Tags compact input
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 12.dp)
                    ) {
                        if (tags.isEmpty()) {
                            Text(
                                text = "Tags (comma-separated)",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.textTertiary
                            )
                        }
                        BasicTextField(
                            value = tags,
                            onValueChange = { tags = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.labelMedium.copy(color = colors.textSecondary),
                            cursorBrush = SolidColor(colors.accentSolid),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // Body Editor OR Interactive Checklist Preview
            if (checklistMode) {
                ChecklistPreview(
                    content = content,
                    onContentChange = { content = it }
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(360.dp)
                ) {
                    if (content.isEmpty()) {
                        Text(
                            text = "Start writing... Use the toolbar below for headings, bullets, checklists, or ==highlights==.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = colors.textTertiary
                        )
                    }
                    BasicTextField(
                        value = content,
                        onValueChange = { content = it },
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.textPrimary),
                        cursorBrush = SolidColor(colors.accentSolid),
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }

        // Bottom Rich Formatting Glass Toolbar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(colors.navBarSurface)
                .border(
                    width = 1.dp,
                    brush = Brush.linearGradient(listOf(colors.glassBorderStart, colors.navBarBorder)),
                    shape = RoundedCornerShape(24.dp)
                )
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FormatTextChip("H1") { appendSnippet("# ") }
            FormatTextChip("H2") { appendSnippet("## ") }
            FormatIconChip(Icons.AutoMirrored.Rounded.FormatListBulleted, "Bullet") { appendSnippet("• ") }
            FormatIconChip(Icons.Rounded.FormatListNumbered, "Numbered") { appendSnippet("1. ") }
            FormatIconChip(Icons.Rounded.CheckBoxOutlineBlank, "Checklist") { appendSnippet("☐ ") }
            FormatIconChip(Icons.Rounded.Highlight, "Highlight") { appendSnippet("==highlight==") }
            FormatTextChip(if (checklistMode) "Edit" else "Check Mode") {
                checklistMode = !checklistMode
            }
        }
    }
}

@Composable
private fun ChecklistPreview(
    content: String,
    onContentChange: (String) -> Unit
) {
    val colors = MorphThemeTokens.colors
    val lines = content.split("\n")

    MorphGlassCard(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "Interactive Checklist",
            style = MaterialTheme.typography.labelMedium,
            color = colors.textTertiary
        )
        Spacer(modifier = Modifier.height(10.dp))
        lines.forEachIndexed { index, line ->
            when {
                line.startsWith("☐ ") || line.startsWith("☑ ") -> {
                    val checked = line.startsWith("☑ ")
                    val label = line.drop(2)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                val updated = lines.toMutableList()
                                updated[index] = if (checked) "☐ $label" else "☑ $label"
                                onContentChange(updated.joinToString("\n"))
                            }
                            .padding(vertical = 8.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = if (checked) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank,
                            contentDescription = "Toggle item",
                            tint = if (checked) colors.textPrimary else colors.textTertiary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (checked) colors.textTertiary else colors.textPrimary
                        )
                    }
                }
                line.isNotBlank() -> {
                    Text(
                        text = line.replace("==", ""),
                        style = when {
                            line.startsWith("## ") -> MaterialTheme.typography.titleMedium
                            line.startsWith("# ") -> MaterialTheme.typography.headlineMedium
                            else -> MaterialTheme.typography.bodyLarge
                        },
                        color = colors.textPrimary,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun FormatTextChip(label: String, onClick: () -> Unit) {
    val colors = MorphThemeTokens.colors
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(colors.badgeSurface)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = colors.textPrimary
        )
    }
}

@Composable
private fun FormatIconChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit
) {
    val colors = MorphThemeTokens.colors
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(colors.badgeSurface)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = colors.textPrimary,
            modifier = Modifier.size(18.dp)
        )
    }
}
