package com.keycraft.keyboard

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

enum class ClipboardPasteMode { SUGGESTION_BAR, DIRECT_INPUT }

data class ClipboardEntry(
    val id: Long,
    val text: String,
    val pinned: Boolean,
    val copiedAt: Long,
    val label: String = "",
    val isSnippet: Boolean = false
)

object ClipboardHistoryStore {
    private const val PREFS = "keycraft_clipboard_history"
    private const val KEY = "entries"
    private const val MODE = "paste_mode"
    private const val MAX_ITEMS = 100
    private const val MAX_TEXT = 10000
    private const val MAX_LABEL = 60

    fun pasteMode(context: Context): ClipboardPasteMode {
        val saved = runCatching {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getString(MODE, ClipboardPasteMode.DIRECT_INPUT.name)
        }.getOrNull()
        return runCatching { ClipboardPasteMode.valueOf(saved ?: "") }
            .getOrDefault(ClipboardPasteMode.SUGGESTION_BAR)
    }

    fun setPasteMode(context: Context, mode: ClipboardPasteMode) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(MODE, mode.name).apply()
    }

    @Synchronized
    fun items(context: Context): List<ClipboardEntry> {
        val raw = runCatching {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, "[]") ?: "[]"
        }.getOrElse { return emptyList() }
        return runCatching {
            val array = JSONArray(raw)
            (0 until array.length()).mapNotNull { index ->
                val obj = array.optJSONObject(index) ?: return@mapNotNull null
                val text = obj.optString("text").take(MAX_TEXT)
                if (text.isBlank()) null else ClipboardEntry(
                    id = obj.optLong("id"),
                    text = text,
                    pinned = obj.optBoolean("pinned"),
                    copiedAt = obj.optLong("copiedAt"),
                    label = obj.optString("label").take(MAX_LABEL),
                    isSnippet = obj.optBoolean("isSnippet")
                )
            }.sortedWith(
                compareByDescending<ClipboardEntry> { it.pinned }
                    .thenByDescending { it.isSnippet }
                    .thenByDescending { it.copiedAt }
            )
        }.getOrDefault(emptyList())
    }

    @Synchronized
    fun add(context: Context, text: String) {
        if (!storedHistoryIsValid(context)) return
        val clean = text.trim().take(MAX_TEXT)
        if (clean.isBlank()) return
        val existing = items(context).filterNot { !it.isSnippet && it.text == clean }
        val now = System.currentTimeMillis()
        val id = nextId(existing, now)
        save(context, (listOf(ClipboardEntry(id, clean, false, now)) + existing).take(MAX_ITEMS))
    }

    @Synchronized
    fun addSnippet(context: Context, label: String, text: String): Boolean {
        if (!storedHistoryIsValid(context)) return false
        val cleanLabel = label.trim().take(MAX_LABEL)
        val cleanText = text.trim().take(MAX_TEXT)
        if (cleanLabel.isBlank() || cleanText.isBlank()) return false
        val now = System.currentTimeMillis()
        val current = items(context)
        val id = nextId(current, now)
        val updated = listOf(
            ClipboardEntry(id, cleanText, true, now, cleanLabel, true)
        ) + current.filterNot { it.isSnippet && it.label.equals(cleanLabel, true) }
        save(context, updated.take(MAX_ITEMS))
        return true
    }

    @Synchronized
    fun togglePin(context: Context, id: Long) {
        if (!storedHistoryIsValid(context)) return
        save(context, items(context).map {
            if (it.id == id) it.copy(pinned = !it.pinned) else it
        })
    }

    @Synchronized
    fun delete(context: Context, id: Long) {
        if (!storedHistoryIsValid(context)) return
        save(context, items(context).filterNot { it.id == id })
    }

    @Synchronized
    fun clearUnpinned(context: Context) {
        if (!storedHistoryIsValid(context)) return
        save(context, items(context).filter { it.pinned || it.isSnippet })
    }

    @Synchronized
    fun clearAll(context: Context) {
        save(context, emptyList())
    }

    private fun nextId(entries: List<ClipboardEntry>, now: Long): Long {
        var candidate = now
        while (entries.any { it.id == candidate }) candidate++
        return candidate
    }

    private fun storedHistoryIsValid(context: Context): Boolean = runCatching {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY, "[]") ?: "[]"
        val array = JSONArray(raw)
        if (array.length() > MAX_ITEMS) return false
        for (i in 0 until array.length()) {
            val item = array.optJSONObject(i) ?: return false
            val text = item.optString("text")
            val label = item.optString("label")
            if (text.isBlank() || text.length > MAX_TEXT || label.length > MAX_LABEL) return false
        }
        true
    }.getOrDefault(false)

    private fun save(context: Context, entries: List<ClipboardEntry>) {
        val array = JSONArray()
        entries.forEach { entry ->
            array.put(
                JSONObject()
                    .put("id", entry.id)
                    .put("text", entry.text)
                    .put("pinned", entry.pinned)
                    .put("copiedAt", entry.copiedAt)
                    .put("label", entry.label)
                    .put("isSnippet", entry.isSnippet)
            )
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY, array.toString()).apply()
    }
}
