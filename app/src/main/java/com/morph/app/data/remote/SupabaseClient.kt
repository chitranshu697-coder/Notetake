package com.morph.app.data.remote

import com.morph.app.BuildConfig
import com.morph.app.data.local.NoteEntity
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

sealed class SyncResult {
    data class Success(val pushedCount: Int, val pulledCount: Int) : SyncResult()
    data class Error(val message: String) : SyncResult()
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
                AuthResult.ConfirmationRequired("Account created! Check your email to confirm, then sign in.")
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

    suspend fun upsertNotes(
        session: SupabaseSession,
        localNotes: List<NoteEntity>
    ): Result<Int> = withContext(Dispatchers.IO) {
        if (!isConfigured) return@withContext Result.failure(IllegalStateException("Supabase is not configured."))
        if (localNotes.isEmpty()) return@withContext Result.success(0)

        val payload = JSONArray()
        localNotes.forEach { note ->
            val obj = JSONObject()
                .put("id", "${session.userId}_${note.id}")
                .put("user_id", session.userId)
                .put("title", note.title)
                .put("content", note.content)
                .put("folder", note.folder)
                .put("tags", note.tags)
                .put("tint_key", note.tintKey)
                .put("is_pinned", note.isPinned)
                .put("is_favorite", note.isFavorite)
                .put("is_archived", note.isArchived)
                .put("created_at", note.createdAt)
                .put("updated_at", note.updatedAt)
            payload.put(obj)
        }

        val (code, text) = request(
            method = "POST",
            path = "/rest/v1/notes",
            bearerToken = session.accessToken,
            jsonBody = payload.toString(),
            extraHeaders = mapOf("Prefer" to "resolution=merge-duplicates,return=minimal")
        )
        if (code in 200..299) {
            Result.success(localNotes.size)
        } else {
            Result.failure(IllegalStateException(extractError(text, "Upload failed ($code).")))
        }
    }

    suspend fun fetchNotes(session: SupabaseSession): Result<List<NoteEntity>> = withContext(Dispatchers.IO) {
        if (!isConfigured) return@withContext Result.failure(IllegalStateException("Supabase is not configured."))
        val (code, text) = request(
            method = "GET",
            path = "/rest/v1/notes?select=*&order=updated_at.desc",
            bearerToken = session.accessToken
        )
        if (code !in 200..299) {
            return@withContext Result.failure(IllegalStateException(extractError(text, "Fetch failed ($code).")))
        }

        val arr = JSONArray(text)
        val notes = mutableListOf<NoteEntity>()
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            val remoteId = obj.optString("id")
            val localId = remoteId.substringAfterLast("_").toLongOrNull() ?: 0L
            notes.add(
                NoteEntity(
                    id = localId,
                    title = obj.optString("title"),
                    content = obj.optString("content"),
                    folder = obj.optString("folder", "General"),
                    tags = obj.optString("tags"),
                    tintKey = obj.optString("tint_key", "glass"),
                    isPinned = obj.optBoolean("is_pinned", false),
                    isFavorite = obj.optBoolean("is_favorite", false),
                    isArchived = obj.optBoolean("is_archived", false),
                    createdAt = obj.optLong("created_at", System.currentTimeMillis()),
                    updatedAt = obj.optLong("updated_at", System.currentTimeMillis())
                )
            )
        }
        Result.success(notes)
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
