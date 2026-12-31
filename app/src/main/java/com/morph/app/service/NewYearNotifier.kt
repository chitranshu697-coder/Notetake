package com.morph.app.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.morph.app.MainActivity
import java.time.LocalDate

/**
 * Sends a single calm, motivating New Year 2027 notification once per device.
 * Uses a local SharedPreferences guard so it never repeats.
 */
object NewYearNotifier {
    private const val PREFS_NAME = "morph_moments"
    private const val KEY_NEW_YEAR_2027_SENT = "new_year_2027_sent"
    private const val CHANNEL_ID = "morph_moments_channel"
    private const val NOTIFICATION_ID = 2027

    fun shouldShowCard(today: LocalDate = LocalDate.now()): Boolean {
        return (today.year == 2026 && today.monthValue == 12 && today.dayOfMonth == 31) ||
            (today.year == 2027 && today.monthValue == 1 && today.dayOfMonth <= 7)
    }

    fun isNewYearEve(today: LocalDate = LocalDate.now()): Boolean {
        return today.year == 2026 && today.monthValue == 12 && today.dayOfMonth == 31
    }

    fun maybeNotify(context: Context) {
        val today = LocalDate.now()
        if (!shouldShowCard(today)) return

        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (prefs.getBoolean(KEY_NEW_YEAR_2027_SENT, false)) return

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (manager.getNotificationChannel(CHANNEL_ID) == null) {
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    "MORPH Moments",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Occasional motivating milestones from MORPH"
                }
            )
        }

        val openAppIntent = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val isEve = isNewYearEve(today)
        val title = if (isEve) "2027 is almost here" else "Happy New Year 2027"
        val body = if (isEve) {
            "Take a calm minute tonight. Write one intention inside MORPH to start 2027 with clarity."
        } else {
            "A new year, one small shift at a time. Open MORPH to write your first note or start a focus session."
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(openAppIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()

        runCatching {
            manager.notify(NOTIFICATION_ID, notification)
            prefs.edit().putBoolean(KEY_NEW_YEAR_2027_SENT, true).apply()
        }
    }
}
