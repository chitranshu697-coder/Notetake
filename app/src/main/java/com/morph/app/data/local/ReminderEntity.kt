package com.morph.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "reminders")
data class ReminderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val notes: String = "",
    val dueAtMillis: Long,
    val priority: String = "MEDIUM",
    val category: String = "Personal",
    val recurrence: String = "NONE",
    val isCompleted: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)
