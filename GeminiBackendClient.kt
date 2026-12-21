package com.zuri.ai.ai

import com.zuri.ai.BuildConfig
import com.zuri.ai.memory.MemoryRecord
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class ZuriReply(
    val text: String,
    val actions: JSONArray
)

/**
 * Calls your secure ZURI AI backend (/api/chat, /api/tts) instead of embedding
 * provider API keys inside the distributed APK.
 */
class GeminiBackendClient {
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .build()

    private val jsonType = "application/json; charset=utf-8".toMediaType()

    suspend fun sendMessage(
        message: String,
        memories: List<MemoryRecord>,
        language: String = "auto",
        batterySummary: String = ""
    ): Result<ZuriReply> = withContext(Dispatchers.IO) {
        runCatching {
            val backendUrl = BuildConfig.ZURI_BACKEND_URL.trim().trimEnd('/')
            require(backendUrl.startsWith("https://")) {
                "ZURI_BACKEND_URL सेट नहीं है। local.properties में अपने HTTPS backend का URL डालें।"
            }
            val memArr = JSONArray().apply {
                memories.take(30).forEach { m ->
                    put(JSONObject().apply {
                        put("key", m.key)
                        put("value", m.value)
                        put("category", m.category)
                    })
                }
            }

            val payload = JSONObject().apply {
                put("message", message)
                put("memories", memArr)
                put("profile", JSONObject().apply {
                    put("language", language)
                })
                put("deviceContext", JSONObject().apply {
                    put("batterySummary", batterySummary)
                })
            }

            val req = Request.Builder()
                .url("$backendUrl/api/chat")
                .post(payload.toString().toRequestBody(jsonType))
                .build()

            client.newCall(req).execute().use { res ->
                val body = res.body?.string().orEmpty()
                if (!res.isSuccessful) {
                    error("ZURI backend error (${res.code}): $body")
                }
                val json = JSONObject(body)
                ZuriReply(
                    text = json.optString("reply", ""),
                    actions = json.optJSONArray("proposedActions") ?: JSONArray()
                )
            }
        }
    }
}
