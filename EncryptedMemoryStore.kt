package com.zuri.ai.memory

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import org.json.JSONArray
import org.json.JSONObject

data class MemoryRecord(
    val id: String,
    val key: String,
    val value: String,
    val category: String,
    val isSensitive: Boolean,
    val updatedAt: Long = System.currentTimeMillis()
)

class EncryptedMemoryStore(context: Context) {
    private val masterKey = MasterKey.Builder(context)
        .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
        .build()

    private val prefs = EncryptedSharedPreferences.create(
        context,
        "zuri_encrypted_memory",
        masterKey,
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )

    fun loadMemories(): List<MemoryRecord> {
        val raw = prefs.getString(KEY_MEMORIES, "[]") ?: "[]"
        val arr = JSONArray(raw)
        return buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                add(
                    MemoryRecord(
                        id = obj.getString("id"),
                        key = obj.getString("key"),
                        value = obj.getString("value"),
                        category = obj.optString("category", "fact"),
                        isSensitive = obj.optBoolean("isSensitive", false),
                        updatedAt = obj.optLong("updatedAt", 0L)
                    )
                )
            }
        }
    }

    fun upsertMemory(record: MemoryRecord) {
        val current = loadMemories().filterNot { it.id == record.id }.toMutableList()
        current.add(0, record)
        persist(current)
    }

    fun deleteMemory(id: String) {
        persist(loadMemories().filterNot { it.id == id })
    }

    private fun persist(items: List<MemoryRecord>) {
        val arr = JSONArray()
        items.forEach { r ->
            arr.put(
                JSONObject().apply {
                    put("id", r.id)
                    put("key", r.key)
                    put("value", r.value)
                    put("category", r.category)
                    put("isSensitive", r.isSensitive)
                    put("updatedAt", r.updatedAt)
                }
            )
        }
        prefs.edit().putString(KEY_MEMORIES, arr.toString()).apply()
    }

    companion object {
        private const val KEY_MEMORIES = "memories_json"
    }
}
