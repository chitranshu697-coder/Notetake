package com.morph.app.data.remote

import com.morph.app.BuildConfig
import com.morph.app.data.local.CalendarEventEntity
import com.morph.app.data.local.FocusSessionEntity
import com.morph.app.data.local.NoteEntity
import com.morph.app.data.local.ReminderEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

sealed class AuthResult {
    data class Success(val session: SupabaseSession) : AuthResult()
    data class ConfirmationRequired(val message: String) : AuthResult()
    data class Error(val message: String) : AuthResult()
}

/**
 * Lightweight, zero-dependency Supabase REST & GoTrue Auth client using
 * Android's built-in HttpURLConnection and org.json.
 * Uses only public client configuration (SUPABASE_URL + SUPABASE_PUBLISHABLE_KEY).
 */
class SupabaseClient(
    private val baseUrl: String = BuildConfig.SUPABASE_URL.trimEnd('/'),
    private val publishableKey: String = BuildConfig.SUPABASE_PUBLISHABLE_KEY
) {
    val isConfigured: Boolean
        get() = baseUrl.isNotBlank() && publishableKey.isNotBlank()

    suspend fun signUp(email: String, password: String): AuthResult = withContext(Dispatchers.IO) {
        if (!isConfigured) return@withContext AuthResult.Error("Supabase is not configured.")
        val body = JSONObject()
            .put("email", email.trim())
            .put("password", password)

        val (code, text) = request(
            method = "POST",
            path = "/auth/v1/signup?redirect_to=morph%3A%2F%2Fauth%2Fcallback",
            jsonBody = body.toString()
        )
        if (code in 200..299) {
            val json = JSONObject(text)
            val session = parseSession(json)
            if (session != null) {
                AuthResult.Success(session)
            } else {
                AuthResult.ConfirmationRequired("Account created! Check your email to confirm, then MORPH will open automatically.")
            }
        } else {
            AuthResult.Error(extractError(text, "Could not create account ($code)."))
        }
    }

    suspend fun signIn(email: String, password: String): AuthResult = withContext(Dispatchers.IO) {
        if (!isConfigured) return@withContext AuthResult.Error("Supabase is not configured.")
        val body = JSONObject()
            .put("email", email.trim())
            .put("password", password)

        val (code, text) = request(
            method = "POST",
            path = "/auth/v1/token?grant_type=password",
            jsonBody = body.toString()
        )
        if (code in 200..299) {
            val session = parseSession(JSONObject(text))
            if (session != null) {
                AuthResult.Success(session)
            } else {
                AuthResult.Error("Sign-in succeeded, but no session token was returned.")
            }
        } else {
            AuthResult.Error(extractError(text, "Sign-in failed ($code)."))
        }
    }

    suspend fun refreshSession(refreshToken: String): AuthResult = withContext(Dispatchers.IO) {
        if (!isConfigured) return@withContext AuthResult.Error("Supabase is not configured.")
        val body = JSONObject().put("refresh_token", refreshToken)
        val (code, text) = request(
            method = "POST",
            path = "/auth/v1/token?grant_type=refresh_token",
            jsonBody = body.toString()
        )
        if (code in 200..299) {
            val session = parseSession(JSONObject(text))
            if (session != null) AuthResult.Success(session)
            else AuthResult.Error("Session expired. Please sign in again.")
        } else {
            AuthResult.Error(extractError(text, "Session expired. Please sign in again."))
        }
    }

    suspend fun signOut(accessToken: String): Unit = withContext(Dispatchers.IO) {
        if (!isConfigured) return@withContext
        runCatching {
            request(
                method = "POST",
                path = "/auth/v1/logout",
                bearerToken = accessToken
            )
        }
    }

    // --- Notes ---

    suspend fun upsertNotes(session: SupabaseSession, localNotes: List<NoteEntity>): Result<Int> =
        withContext(Dispatchers.IO) {
            if (!isConfigured) return@withContext Result.failure(IllegalStateException("Supabase is not configured."))
            if (localNotes.isEmpty()) return@withContext Result.success(0)

            val payload = JSONArray()
            localNotes.forEach { note ->
                payload.put(
                    JSONObject()
                        .put("id", "${session.userId}_${note.id}")
                        .put("user_id", session.userId)
                        .put("title", MorphCrypto.encrypt(note.title, session.userId))
                        .put("content", MorphCrypto.encrypt(note.content, session.userId))
                        .put("folder", MorphCrypto.encrypt(note.folder, session.userId))
                        .put("tags", MorphCrypto.encrypt(note.tags, session.userId))
                        .put("tint_key", note.tintKey)
                        .put("is_pinned", note.isPinned)
                        .put("is_favorite", note.isFavorite)
                        .put("is_archived", note.isArchived)
                        .put("created_at", note.createdAt)
                        .put("updated_at", note.updatedAt)
                )
            }
            upsertTable(session, "/rest/v1/notes", payload, localNotes.size)
        }

    suspend fun fetchNotes(session: SupabaseSession): Result<List<NoteEntity>> =
        withContext(Dispatchers.IO) {
            fetchArray(session, "/rest/v1/notes?select=*&order=updated_at.desc").map { arr ->
                buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.getJSONObject(i)
                        val localId = obj.optString("id").substringAfterLast("_").toLongOrNull() ?: 0L
                        add(
                            NoteEntity(
                                id = localId,
                                title = MorphCrypto.decrypt(obj.optString("title"), session.userId),
                                content = MorphCrypto.decrypt(obj.optString("content"), session.userId),
                                folder = MorphCrypto.decrypt(obj.optString("folder", "General"), session.userId),
                                tags = MorphCrypto.decrypt(obj.optString("tags"), session.userId),
                                tintKey = obj.optString("tint_key", "glass"),
                                isPinned = obj.optBoolean("is_pinned", false),
                                isFavorite = obj.optBoolean("is_favorite", false),
                                isArchived = obj.optBoolean("is_archived", false),
                                createdAt = obj.optLong("created_at", System.currentTimeMillis()),
                                updatedAt = obj.optLong("updated_at", System.currentTimeMillis())
                            )
                        )
                    }
                }
            }
        }

    // --- Focus Sessions ---

    suspend fun upsertFocusSessions(session: SupabaseSession, items: List<FocusSessionEntity>): Result<Int> =
        withContext(Dispatchers.IO) {
            if (items.isEmpty()) return@withContext Result.success(0)
            val payload = JSONArray()
            items.forEach { item ->
                payload.put(
                    JSONObject()
                        .put("id", "${session.userId}_${item.id}")
                        .put("user_id", session.userId)
                        .put("mode", item.mode)
                        .put("duration_minutes", item.durationMinutes)
                        .put("completed_at", item.completedAt)
                )
            }
            upsertTable(session, "/rest/v1/focus_sessions", payload, items.size)
        }

    suspend fun fetchFocusSessions(session: SupabaseSession): Result<List<FocusSessionEntity>> =
        withContext(Dispatchers.IO) {
            fetchArray(session, "/rest/v1/focus_sessions?select=*&order=completed_at.desc").map { arr ->
                buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.getJSONObject(i)
                        val localId = obj.optString("id").substringAfterLast("_").toLongOrNull() ?: 0L
                        add(
                            FocusSessionEntity(
                                id = localId,
                                mode = obj.optString("mode", "FOCUS"),
                                durationMinutes = obj.optInt("duration_minutes", 25),
                                completedAt = obj.optLong("completed_at", System.currentTimeMillis())
                            )
                        )
                    }
                }
            }
        }

    // --- Calendar Events ---

    suspend fun upsertCalendarEvents(session: SupabaseSession, items: List<CalendarEventEntity>): Result<Int> =
        withContext(Dispatchers.IO) {
            if (items.isEmpty()) return@withContext Result.success(0)
            val payload = JSONArray()
            items.forEach { item ->
                payload.put(
                    JSONObject()
                        .put("id", "${session.userId}_${item.id}")
                        .put("user_id", session.userId)
                        .put("title", MorphCrypto.encrypt(item.title, session.userId))
                        .put("description", MorphCrypto.encrypt(item.description, session.userId))
                        .put("date_epoch_day", item.dateEpochDay)
                        .put("start_hour", item.startHour)
                        .put("start_minute", item.startMinute)
                        .put("end_hour", item.endHour)
                        .put("end_minute", item.endMinute)
                        .put("shade_key", item.shadeKey)
                        .put("created_at", item.createdAt)
                )
            }
            upsertTable(session, "/rest/v1/calendar_events", payload, items.size)
        }

    suspend fun fetchCalendarEvents(session: SupabaseSession): Result<List<CalendarEventEntity>> =
        withContext(Dispatchers.IO) {
            fetchArray(session, "/rest/v1/calendar_events?select=*&order=date_epoch_day.asc").map { arr ->
                buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.getJSONObject(i)
                        val localId = obj.optString("id").substringAfterLast("_").toLongOrNull() ?: 0L
                        add(
                            CalendarEventEntity(
                                id = localId,
                                title = MorphCrypto.decrypt(obj.optString("title"), session.userId),
                                description = MorphCrypto.decrypt(obj.optString("description"), session.userId),
                                dateEpochDay = obj.optLong("date_epoch_day", 0L),
                                startHour = obj.optInt("start_hour", 9),
                                startMinute = obj.optInt("start_minute", 0),
                                endHour = obj.optInt("end_hour", 10),
                                endMinute = obj.optInt("end_minute", 0),
                                shadeKey = obj.optString("shade_key", "silver"),
                                createdAt = obj.optLong("created_at", System.currentTimeMillis())
                            )
                        )
                    }
                }
            }
        }

    // --- Reminders ---

    suspend fun upsertReminders(session: SupabaseSession, items: List<ReminderEntity>): Result<Int> =
        withContext(Dispatchers.IO) {
            if (items.isEmpty()) return@withContext Result.success(0)
            val payload = JSONArray()
            items.forEach { item ->
                payload.put(
                    JSONObject()
                        .put("id", "${session.userId}_${item.id}")
                        .put("user_id", session.userId)
                        .put("title", MorphCrypto.encrypt(item.title, session.userId))
                        .put("notes", MorphCrypto.encrypt(item.notes, session.userId))
                        .put("due_at_millis", item.dueAtMillis)
                        .put("priority", item.priority)
                        .put("category", MorphCrypto.encrypt(item.category, session.userId))
                        .put("recurrence", item.recurrence)
                        .put("is_completed", item.isCompleted)
                        .put("created_at", item.createdAt)
                )
            }
            upsertTable(session, "/rest/v1/reminders", payload, items.size)
        }

    suspend fun fetchReminders(session: SupabaseSession): Result<List<ReminderEntity>> =
        withContext(Dispatchers.IO) {
            fetchArray(session, "/rest/v1/reminders?select=*&order=due_at_millis.asc").map { arr ->
                buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.getJSONObject(i)
                        val localId = obj.optString("id").substringAfterLast("_").toLongOrNull() ?: 0L
                        add(
                            ReminderEntity(
                                id = localId,
                                title = MorphCrypto.decrypt(obj.optString("title"), session.userId),
                                notes = MorphCrypto.decrypt(obj.optString("notes"), session.userId),
                                dueAtMillis = obj.optLong("due_at_millis", System.currentTimeMillis()),
                                priority = obj.optString("priority", "MEDIUM"),
                                category = MorphCrypto.decrypt(obj.optString("category", "Personal"), session.userId),
                                recurrence = obj.optString("recurrence", "NONE"),
                                isCompleted = obj.optBoolean("is_completed", false),
                                createdAt = obj.optLong("created_at", System.currentTimeMillis())
                            )
                        )
                    }
                }
            }
        }

    // --- Remote Deletes ---

    suspend fun deleteNote(session: SupabaseSession, localId: Long): Result<Unit> =
        withContext(Dispatchers.IO) {
            deleteRow(session, "/rest/v1/notes?id=eq.${session.userId}_$localId")
        }

    suspend fun deleteFocusSession(session: SupabaseSession, localId: Long): Result<Unit> =
        withContext(Dispatchers.IO) {
            deleteRow(session, "/rest/v1/focus_sessions?id=eq.${session.userId}_$localId")
        }

    suspend fun deleteCalendarEvent(session: SupabaseSession, localId: Long): Result<Unit> =
        withContext(Dispatchers.IO) {
            deleteRow(session, "/rest/v1/calendar_events?id=eq.${session.userId}_$localId")
        }

    suspend fun deleteReminder(session: SupabaseSession, localId: Long): Result<Unit> =
        withContext(Dispatchers.IO) {
            deleteRow(session, "/rest/v1/reminders?id=eq.${session.userId}_$localId")
        }

    // --- Shared HTTP helpers ---

    private fun deleteRow(session: SupabaseSession, path: String): Result<Unit> {
        if (!isConfigured) return Result.failure(IllegalStateException("Supabase is not configured."))
        val (code, text) = request(
            method = "DELETE",
            path = path,
            bearerToken = session.accessToken
        )
        return if (code in 200..299) {
            Result.success(Unit)
        } else {
            Result.failure(HttpStatusException(code, extractError(text, "Delete failed ($code).")))
        }
    }

    private fun upsertTable(
        session: SupabaseSession,
        path: String,
        payload: JSONArray,
        count: Int
    ): Result<Int> {
        if (!isConfigured) return Result.failure(IllegalStateException("Supabase is not configured."))
        val (code, text) = request(
            method = "POST",
            path = path,
            bearerToken = session.accessToken,
            jsonBody = payload.toString(),
            extraHeaders = mapOf("Prefer" to "resolution=merge-duplicates,return=minimal")
        )
        return if (code in 200..299) {
            Result.success(count)
        } else {
            Result.failure(HttpStatusException(code, extractError(text, "Upload failed ($code).")))
        }
    }

    private fun fetchArray(session: SupabaseSession, path: String): Result<JSONArray> {
        if (!isConfigured) return Result.failure(IllegalStateException("Supabase is not configured."))
        val (code, text) = request(
            method = "GET",
            path = path,
            bearerToken = session.accessToken
        )
        return if (code in 200..299) {
            Result.success(JSONArray(text))
        } else {
            Result.failure(HttpStatusException(code, extractError(text, "Fetch failed ($code).")))
        }
    }

    private fun parseSession(json: JSONObject): SupabaseSession? {
        val access = json.optString("access_token")
        val refresh = json.optString("refresh_token")
        val user = json.optJSONObject("user") ?: return null
        val userId = user.optString("id")
        val email = user.optString("email")
        return if (access.isNotBlank() && refresh.isNotBlank() && userId.isNotBlank()) {
            SupabaseSession(access, refresh, userId, email)
        } else {
            null
        }
    }

    private fun extractError(body: String, fallback: String): String {
        return runCatching {
            val obj = JSONObject(body)
            obj.optString("msg")
                .ifBlank { obj.optString("error_description") }
                .ifBlank { obj.optString("message") }
                .ifBlank { fallback }
        }.getOrDefault(fallback)
    }

    private fun request(
        method: String,
        path: String,
        bearerToken: String? = null,
        jsonBody: String? = null,
        extraHeaders: Map<String, String> = emptyMap()
    ): Pair<Int, String> {
        val url = URL("$baseUrl$path")
        val connection = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 15_000
            readTimeout = 15_000
            setRequestProperty("apikey", publishableKey)
            setRequestProperty("Content-Type", "application/json")
            if (!bearerToken.isNullOrBlank()) {
                setRequestProperty("Authorization", "Bearer $bearerToken")
            }
            extraHeaders.forEach { (k, v) -> setRequestProperty(k, v) }
            if (jsonBody != null) {
                doOutput = true
            }
        }

        return try {
            if (jsonBody != null) {
                OutputStreamWriter(connection.outputStream, Charsets.UTF_8).use { writer ->
                    writer.write(jsonBody)
                }
            }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val text = stream?.let {
                BufferedReader(InputStreamReader(it, Charsets.UTF_8)).use { reader ->
                    reader.readText()
                }
            }.orEmpty()
            code to text
        } finally {
            connection.disconnect()
        }
    }

    class HttpStatusException(val statusCode: Int, message: String) : IllegalStateException(message)

    companion object {
        const val AUTH_REDIRECT_URL = "morph://auth/callback"

        /**
         * Parses a Supabase auth callback URI fragment (#access_token=...&refresh_token=...)
         * and extracts userId (sub) and email from the JWT payload so MORPH signs the user
         * in automatically when they tap the email confirmation link.
         */
        fun parseSessionFromFragment(fragment: String?): SupabaseSession? {
            if (fragment.isNullOrBlank()) return null
            val params = fragment.split("&").mapNotNull { pair ->
                val idx = pair.indexOf('=')
                if (idx <= 0) null
                else pair.substring(0, idx) to java.net.URLDecoder.decode(pair.substring(idx + 1), "UTF-8")
            }.toMap()

            val access = params["access_token"] ?: return null
            val refresh = params["refresh_token"] ?: return null
            val parts = access.split(".")
            if (parts.size < 2) return null

            return runCatching {
                val payloadBytes = android.util.Base64.decode(
                    parts[1],
                    android.util.Base64.URL_SAFE or android.util.Base64.NO_WRAP or android.util.Base64.NO_PADDING
                )
                val payload = JSONObject(String(payloadBytes, Charsets.UTF_8))
                val userId = payload.optString("sub")
                val email = payload.optString("email")
                if (userId.isNotBlank()) {
                    SupabaseSession(
                        accessToken = access,
                        refreshToken = refresh,
                        userId = userId,
                        email = email.ifBlank { "Signed in" }
                    )
                } else {
                    null
                }
            }.getOrNull()
        }
    }
}
