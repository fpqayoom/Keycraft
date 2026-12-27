package com.keycraft.keyboard

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class ExpansionAction(val title: String) {
    TEXT("Insert text"),
    SELECT_ALL("Select all"),
    COPY("Copy selection"),
    PASTE("Paste"),
    TAB("Insert tab");

    companion object {
        fun from(value: String): ExpansionAction =
            entries.firstOrNull { it.name == value } ?: TEXT
    }
}

data class TextExpansion(
    val id: String = UUID.randomUUID().toString(),
    val shortcut: String,
    val replacement: String,
    val action: ExpansionAction = ExpansionAction.TEXT,
    val enabled: Boolean = true
)

object TextExpansionStore {
    private const val PREFS = "keycraft_text_expansions"
    private const val KEY_ENTRIES = "entries"
    private const val KEY_ENABLED = "enabled"
    private const val MAX_ENTRIES = 200
    private const val MAX_OUTPUT = 4000

    fun isEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean(KEY_ENABLED, true)

    fun setEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_ENABLED, enabled).apply()
    }

    fun entries(context: Context): List<TextExpansion> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_ENTRIES, "[]") ?: "[]"
        return runCatching {
            val array = JSONArray(raw)
            (0 until array.length()).mapNotNull { index ->
                val item = array.optJSONObject(index) ?: return@mapNotNull null
                val shortcut = item.optString("shortcut").trim().lowercase()
                if (!isValidShortcut(shortcut)) return@mapNotNull null
                TextExpansion(
                    id = item.optString("id").ifBlank { UUID.randomUUID().toString() },
                    shortcut = shortcut,
                    replacement = item.optString("replacement").take(MAX_OUTPUT),
                    action = ExpansionAction.from(item.optString("action")),
                    enabled = item.optBoolean("enabled", true)
                )
            }.take(MAX_ENTRIES)
        }.getOrDefault(emptyList())
    }

    fun find(context: Context, typed: String): TextExpansion? {
        if (!isEnabled(context)) return null
        val key = typed.trim().lowercase()
        if (!isValidShortcut(key)) return null
        return entries(context).firstOrNull { it.enabled && it.shortcut == key }
    }

    fun save(context: Context, entry: TextExpansion): Boolean {
        val shortcut = entry.shortcut.trim().lowercase()
        val replacement = entry.replacement.take(MAX_OUTPUT)
        if (!isValidShortcut(shortcut)) return false
        if (entry.action == ExpansionAction.TEXT && replacement.isBlank()) return false
        val current = entries(context).toMutableList()
        val existingIndex = current.indexOfFirst { it.id == entry.id || it.shortcut == shortcut }
        val clean = entry.copy(shortcut = shortcut, replacement = replacement)
        if (existingIndex >= 0) current[existingIndex] = clean
        else if (current.size < MAX_ENTRIES) current.add(0, clean)
        else return false
        persist(context, current)
        return true
    }

    fun toggle(context: Context, id: String) {
        persist(context, entries(context).map {
            if (it.id == id) it.copy(enabled = !it.enabled) else it
        })
    }

    fun delete(context: Context, id: String) {
        persist(context, entries(context).filterNot { it.id == id })
    }

    fun exportJson(context: Context): String {
        val array = JSONArray()
        entries(context).forEach { entry ->
            array.put(
                JSONObject()
                    .put("id", entry.id)
                    .put("shortcut", entry.shortcut)
                    .put("replacement", entry.replacement)
                    .put("action", entry.action.name)
                    .put("enabled", entry.enabled)
            )
        }
        return JSONObject()
            .put("format", "KEYCRAFT_EXPANSIONS")
            .put("version", 1)
            .put("enabled", isEnabled(context))
            .put("entries", array)
            .toString(2)
    }

    fun importJson(context: Context, raw: String): Int {
        return runCatching {
            val root = JSONObject(raw)
            if (root.optString("format") != "KEYCRAFT_EXPANSIONS" ||
                root.optInt("version") != 1) return 0
            val source = root.optJSONArray("entries") ?: return 0
            val imported = mutableListOf<TextExpansion>()
            for (index in 0 until source.length()) {
                val item = source.optJSONObject(index) ?: continue
                val shortcut = item.optString("shortcut").trim().lowercase()
                if (!isValidShortcut(shortcut)) continue
                val action = ExpansionAction.from(item.optString("action"))
                val replacement = item.optString("replacement").take(MAX_OUTPUT)
                if (action == ExpansionAction.TEXT && replacement.isBlank()) continue
                imported.add(
                    TextExpansion(
                        id = item.optString("id").ifBlank { UUID.randomUUID().toString() },
                        shortcut = shortcut,
                        replacement = replacement,
                        action = action,
                        enabled = item.optBoolean("enabled", true)
                    )
                )
            }
            val merged = (entries(context) + imported)
                .distinctBy { it.shortcut }
                .take(MAX_ENTRIES)
            persist(context, merged)
            setEnabled(context, root.optBoolean("enabled", true))
            imported.size
        }.getOrDefault(0)
    }

    private fun isValidShortcut(value: String): Boolean =
        value.matches(Regex(";[a-z0-9_]{1,20}"))

    private fun persist(context: Context, values: List<TextExpansion>) {
        val array = JSONArray()
        values.take(MAX_ENTRIES).forEach { entry ->
            array.put(
                JSONObject()
                    .put("id", entry.id)
                    .put("shortcut", entry.shortcut)
                    .put("replacement", entry.replacement)
                    .put("action", entry.action.name)
                    .put("enabled", entry.enabled)
            )
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_ENTRIES, array.toString()).apply()
    }
}
