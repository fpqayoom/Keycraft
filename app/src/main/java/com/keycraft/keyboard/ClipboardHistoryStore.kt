package com.keycraft.keyboard

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class ClipboardEntry(
    val id: Long,
    val text: String,
    val pinned: Boolean,
    val copiedAt: Long
)

object ClipboardHistoryStore {
    private const val PREFS = "keycraft_clipboard_history"
    private const val KEY = "entries"
    private const val MAX_ITEMS = 30
    private const val MAX_TEXT = 2000

    @Synchronized
    fun items(context: Context): List<ClipboardEntry> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, "[]") ?: "[]"
        return runCatching {
            val array = JSONArray(raw)
            (0 until array.length()).mapNotNull { index ->
                val obj = array.optJSONObject(index) ?: return@mapNotNull null
                val text = obj.optString("text").take(MAX_TEXT)
                if (text.isBlank()) null else ClipboardEntry(
                    obj.optLong("id"), text, obj.optBoolean("pinned"), obj.optLong("copiedAt")
                )
            }.sortedWith(compareByDescending<ClipboardEntry> { it.pinned }.thenByDescending { it.copiedAt })
        }.getOrDefault(emptyList())
    }

    @Synchronized
    fun add(context: Context, text: String) {
        val clean = text.trim().take(MAX_TEXT)
        if (clean.isBlank()) return
        val existing = items(context).filterNot { it.text == clean }
        val entry = ClipboardEntry(System.currentTimeMillis(), clean, false, System.currentTimeMillis())
        save(context, (listOf(entry) + existing).take(MAX_ITEMS))
    }

    @Synchronized
    fun togglePin(context: Context, id: Long) {
        save(context, items(context).map { if (it.id == id) it.copy(pinned = !it.pinned) else it })
    }

    @Synchronized
    fun delete(context: Context, id: Long) {
        save(context, items(context).filterNot { it.id == id })
    }

    @Synchronized
    fun clearUnpinned(context: Context) {
        save(context, items(context).filter { it.pinned })
    }

    @Synchronized
    fun clearAll(context: Context) {
        save(context, emptyList())
    }

    private fun save(context: Context, entries: List<ClipboardEntry>) {
        val array = JSONArray()
        entries.forEach { entry ->
            array.put(JSONObject().put("id", entry.id).put("text", entry.text)
                .put("pinned", entry.pinned).put("copiedAt", entry.copiedAt))
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY, array.toString()).apply()
    }
}
