package com.example.data.sync

import com.example.data.local.MoshiProvider
import com.example.model.SyncPayload
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

class FirebaseRtdbSyncClient {

    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    fun buildEndpointUrl(rawUrl: String): String {
        var trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return ""
        if (!trimmed.startsWith("http://") && !trimmed.startsWith("https://")) {
            trimmed = "https://$trimmed"
        }
        trimmed = trimmed.trimEnd('/')
        if (trimmed.endsWith(".json")) {
            return trimmed
        }
        return "$trimmed/medprep_neetpg.json"
    }

    suspend fun testConnection(rawUrl: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val endpoint = buildEndpointUrl(rawUrl)
            require(endpoint.isNotBlank()) { "Please enter a Firebase Realtime Database URL." }
            val request = Request.Builder().url(endpoint).get().build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw IllegalStateException("HTTP ${response.code}: ${response.message}. Verify RTDB rules allow read/write.")
                }
            }
        }
    }

    suspend fun pullPayload(rawUrl: String): Result<SyncPayload> = withContext(Dispatchers.IO) {
        runCatching {
            val endpoint = buildEndpointUrl(rawUrl)
            require(endpoint.isNotBlank()) { "Cloud Sync URL is not configured." }
            val request = Request.Builder().url(endpoint).get().build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw IllegalStateException("Sync pull failed (HTTP ${response.code}).")
                }
                val bodyStr = response.body?.string()?.trim().orEmpty()
                if (bodyStr.isEmpty() || bodyStr == "null") {
                    SyncPayload()
                } else {
                    MoshiProvider.syncPayloadAdapter.fromJson(bodyStr) ?: SyncPayload()
                }
            }
        }
    }

    suspend fun pushPayload(rawUrl: String, payload: SyncPayload): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val endpoint = buildEndpointUrl(rawUrl)
            require(endpoint.isNotBlank()) { "Cloud Sync URL is not configured." }
            val json = MoshiProvider.syncPayloadAdapter.toJson(payload)
            val request = Request.Builder()
                .url(endpoint)
                .put(json.toRequestBody(jsonMediaType))
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw IllegalStateException("Sync push failed (HTTP ${response.code}).")
                }
            }
        }
    }
}
