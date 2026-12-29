package com.morph.app.service

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.morph.app.MainActivity
import com.morph.app.MorphApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Receives scheduled reminder alarms and BOOT_COMPLETED broadcasts so
 * notifications work reliably even when MORPH is closed or after a phone restart.
 */
class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as MorphApp

        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED -> {
                val pendingResult = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        app.remindersRepository.getPendingReminders().forEach { reminder ->
                            ReminderScheduler.schedule(context, reminder)
                        }
                    } finally {
                        pendingResult.finish()
                    }
                }
            }

            ACTION_FIRE_REMINDER -> {
                val id = intent.getLongExtra(ReminderScheduler.EXTRA_REMINDER_ID, 0L)
                val title = intent.getStringExtra(ReminderScheduler.EXTRA_TITLE) ?: "Reminder"
                val notes = intent.getStringExtra(ReminderScheduler.EXTRA_NOTES).orEmpty()
                val priority = intent.getStringExtra(ReminderScheduler.EXTRA_PRIORITY) ?: "MEDIUM"
                val recurrence = intent.getStringExtra(ReminderScheduler.EXTRA_RECURRENCE) ?: "NONE"

                postReminderNotification(context, id, title, notes, priority)

                if (recurrence == "DAILY" || recurrence == "WEEKLY") {
                    val pendingResult = goAsync()
                    CoroutineScope(Dispatchers.IO).launch {
                        try {
                            val existing = app.remindersRepository.getReminderById(id)
                            if (existing != null && !existing.isCompleted) {
                                val deltaMs = if (recurrence == "DAILY") ONE_DAY_MS else ONE_WEEK_MS
                                val nextDue = existing.dueAtMillis + deltaMs
                                val updated = existing.copy(dueAtMillis = nextDue)
                                app.remindersRepository.saveReminder(updated)
                                ReminderScheduler.schedule(context, updated)
                            }
                        } finally {
                            pendingResult.finish()
                        }
                    }
                }
            }
        }
    }

    private fun postReminderNotification(
        context: Context,
        id: Long,
        title: String,
        notes: String,
        priority: String
    ) {
        ReminderScheduler.ensureChannel(context)
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val openAppIntent = PendingIntent.getActivity(
            context,
            id.toInt(),
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notifPriority = when (priority) {
            "HIGH" -> NotificationCompat.PRIORITY_MAX
            "LOW" -> NotificationCompat.PRIORITY_DEFAULT
            else -> NotificationCompat.PRIORITY_HIGH
        }

        val notification = NotificationCompat.Builder(context, ReminderScheduler.CHANNEL_REMINDERS)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(title)
            .setContentText(notes.ifBlank { "Scheduled reminder" })
            .setContentIntent(openAppIntent)
            .setAutoCancel(true)
            .setPriority(notifPriority)
            .build()

        manager.notify(7000 + id.toInt(), notification)
    }

    companion object {
        const val ACTION_FIRE_REMINDER = "com.morph.app.action.FIRE_REMINDER"
        private const val ONE_DAY_MS = 24L * 60L * 60L * 1000L
        private const val ONE_WEEK_MS = 7L * ONE_DAY_MS
    }
}
