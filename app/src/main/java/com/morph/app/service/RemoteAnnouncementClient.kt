package com.morph.app.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.morph.app.BuildConfig
import com.morph.app.MainActivity
import org.json.JSONArray
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.time.Instant
import java.util.Locale
import java.util.TimeZone

data class AppUpdateInfo(
    val latestVersion: String,
    val updateUrl: String,
    val updateNotes: String
)

data class RemoteAnnouncement(
    val id: String,
    val title: String,
    val body: String,
    val category: String,
    val targetCountry: String?,
    val targetTimezone: String?,
    val expiresAt: String?
)

/**
 * Lightweight zero-dependency client that checks:
 * 1) `app_config` for newer MORPH versions (drives the subtle in-app Update banner).
 * 2) `announcements` for active custom/prebuilt messages filtered by device country/timezone.
 *
 * Uses zero GPS permissions and tracks seen IDs locally so no message ever repeats.
 */
object RemoteAnnouncementClient {
    private const val PREFS_NAME = "morph_remote_announcements"
    private const val KEY_SEEN_IDS = "seen_announcement_ids"
    private const val KEY_LATEST_VERSION = "latest_version"
    private const val KEY_UPDATE_URL = "update_url"
    private const val KEY_UPDATE_NOTES = "update_notes"
    private const val KEY_LAST_CHECK_MS = "last_check_ms"
    private const val CHANNEL_ID = "morph_moments_channel"
    private const val DEFAULT_UPDATE_URL = "https://morphnotetaker.vercel.app/#download"

    fun checkAndNotify(context: Context, force: Boolean = false) {
        val baseUrl = BuildConfig.SUPABASE_URL.trimEnd('/')
        val apiKey = BuildConfig.SUPABASE_PUBLISHABLE_KEY
        if (baseUrl.isBlank() || apiKey.isBlank()) return

        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val nowMs = System.currentTimeMillis()
        if (!force && nowMs - prefs.getLong(KEY_LAST_CHECK_MS, 0L) < 10_000L) return
        prefs.edit().putLong(KEY_LAST_CHECK_MS, nowMs).apply()

        runCatching { fetchAndCacheAppConfig(context, baseUrl, apiKey) }
        runCatching { fetchAndShowAnnouncements(context, baseUrl, apiKey) }
    }

    fun getAvailableUpdate(context: Context): AppUpdateInfo? {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val latest = prefs.getString(KEY_LATEST_VERSION, null) ?: return null
        if (!isNewerVersion(latest, BuildConfig.VERSION_NAME)) return null
        val url = prefs.getString(KEY_UPDATE_URL, DEFAULT_UPDATE_URL) ?: DEFAULT_UPDATE_URL
        val notes = prefs.getString(KEY_UPDATE_NOTES, "") ?: ""
        return AppUpdateInfo(latestVersion = latest, updateUrl = url, updateNotes = notes)
    }

    internal fun isNewerVersion(remote: String, current: String): Boolean {
        val rParts = remote.trim().removePrefix("v").split(".").map { it.toIntOrNull() ?: 0 }
        val cParts = current.trim().removePrefix("v").split(".").map { it.toIntOrNull() ?: 0 }
        val maxLen = maxOf(rParts.size, cParts.size)
        for (i in 0 until maxLen) {
            val r = rParts.getOrElse(i) { 0 }
            val c = cParts.getOrElse(i) { 0 }
            if (r > c) return true
            if (r < c) return false
        }
        return false
    }

    private fun normalizeTimezone(tz: String): String {
        val clean = tz.trim()
        return if (clean.equals("Asia/Calcutta", ignoreCase = true)) "Asia/Kolkata" else clean
    }

    internal fun matchesTarget(
        targetCountry: String?,
        targetTimezone: String?,
        deviceCountry: String,
        deviceTimezone: String
    ): Boolean {
        val normalizedDeviceTz = normalizeTimezone(deviceTimezone)
        val effectiveCountry = if (normalizedDeviceTz.equals("Asia/Kolkata", ignoreCase = true) && deviceCountry.isBlank()) {
            "IN"
        } else {
            deviceCountry.trim()
        }
        val countryOk = targetCountry.isNullOrBlank() ||
            targetCountry.trim().equals(effectiveCountry, ignoreCase = true) ||
            (targetCountry.trim().equals("IN", ignoreCase = true) && normalizedDeviceTz.equals("Asia/Kolkata", ignoreCase = true))
        val tzOk = targetTimezone.isNullOrBlank() ||
            normalizeTimezone(targetTimezone).equals(normalizedDeviceTz, ignoreCase = true)
        return countryOk && tzOk
    }

    private fun fetchAndCacheAppConfig(context: Context, baseUrl: String, apiKey: String) {
        val body = httpGet(
            "$baseUrl/rest/v1/app_config?id=eq.1&select=latest_version,update_url,update_notes",
            apiKey
        ) ?: return
        val rows = JSONArray(body)
        if (rows.length() == 0) return
        val row = rows.getJSONObject(0)
        val latest = row.optString("latest_version", "").trim()
        if (latest.isBlank()) return
        val updateUrl = row.optString("update_url", DEFAULT_UPDATE_URL).ifBlank { DEFAULT_UPDATE_URL }
        val updateNotes = row.optString("update_notes", "")

        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_LATEST_VERSION, latest)
            .putString(KEY_UPDATE_URL, updateUrl)
            .putString(KEY_UPDATE_NOTES, updateNotes)
            .apply()
    }

    private fun fetchAndShowAnnouncements(context: Context, baseUrl: String, apiKey: String) {
        // Never mark announcements as seen if notifications are blocked at OS level
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return

        val body = httpGet(
            "$baseUrl/rest/v1/announcements?is_active=eq.true&order=created_at.desc&limit=10" +
                "&select=id,title,body,category,target_country,target_timezone,expires_at",
            apiKey
        ) ?: return

        val rows = JSONArray(body)
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val seen = prefs.getStringSet(KEY_SEEN_IDS, emptySet())?.toMutableSet() ?: mutableSetOf()
        val deviceCountry = Locale.getDefault().country
        val deviceTimezone = TimeZone.getDefault().id
        val now = Instant.now()

        for (i in 0 until rows.length()) {
            val row = rows.getJSONObject(i)
            val id = row.optString("id", "").trim()
            if (id.isBlank() || seen.contains(id)) continue

            val expiresAtRaw = row.optString("expires_at", "").takeIf { it.isNotBlank() && it != "null" }
            if (expiresAtRaw != null) {
                val expired = runCatching { Instant.parse(expiresAtRaw).isBefore(now) }.getOrDefault(false)
                if (expired) continue
            }

            val announcement = RemoteAnnouncement(
                id = id,
                title = row.optString("title", "MORPH"),
                body = row.optString("body", ""),
                category = row.optString("category", "custom"),
                targetCountry = row.optString("target_country", "").takeIf { it.isNotBlank() && it != "null" },
                targetTimezone = row.optString("target_timezone", "").takeIf { it.isNotBlank() && it != "null" },
                expiresAt = expiresAtRaw
            )

            if (announcement.body.isBlank()) continue
            if (!matchesTarget(announcement.targetCountry, announcement.targetTimezone, deviceCountry, deviceTimezone)) {
                continue
            }

            val posted = postNotification(context, announcement)
            if (posted) {
                seen.add(id)
                // Keep at most one notification per check so users are never spammed
                break
            }
        }

        prefs.edit().putStringSet(KEY_SEEN_IDS, seen).apply()
    }

    private fun postNotification(context: Context, announcement: RemoteAnnouncement): Boolean {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (manager.getNotificationChannel(CHANNEL_ID) == null) {
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    "MORPH Moments",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Occasional motivating milestones and updates from MORPH"
                }
            )
        }

        val notificationId = (announcement.id.hashCode() and 0x7FFFFFFF).coerceAtLeast(3000)
        val openAppIntent = PendingIntent.getActivity(
            context,
            notificationId,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(announcement.title)
            .setContentText(announcement.body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(announcement.body))
            .setContentIntent(openAppIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()

        return runCatching {
            manager.notify(notificationId, notification)
            true
        }.getOrDefault(false)
    }

    private fun httpGet(urlString: String, apiKey: String): String? {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8_000
                readTimeout = 8_000
                setRequestProperty("apikey", apiKey)
                setRequestProperty("Accept", "application/json")
            }
            if (conn.responseCode !in 200..299) return null
            BufferedReader(InputStreamReader(conn.inputStream)).use { it.readText() }
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }
}
