package com.keycraft.keyboard

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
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
    val enabled: Boolean = true,
    val category: String = "General",
    val favorite: Boolean = false
)

object TextExpansionStore {
    private const val PREFS = "keycraft_text_expansions"
    private const val KEY_ENTRIES = "entries"
    private const val KEY_ENABLED = "enabled"
    private const val MAX_ENTRIES = 200
    private const val MAX_OUTPUT = 4000

    fun isEnabled(context: Context): Boolean = runCatching {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_ENABLED, true)
    }.getOrDefault(true)

    fun setEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_ENABLED, enabled).apply()
    }

    fun entries(context: Context): List<TextExpansion> {
        val raw = runCatching {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_ENTRIES, "[]") ?: "[]"
        }.getOrElse { return emptyList() }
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
                    enabled = item.optBoolean("enabled", true),
                    category = item.optString("category", "General").trim().take(24).ifBlank { "General" },
                    favorite = item.optBoolean("favorite", false)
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
        if (!storedEntriesAreValid(context)) return false
        val shortcut = entry.shortcut.trim().lowercase()
        val replacement = entry.replacement.take(MAX_OUTPUT)
        val category = entry.category.trim().take(24).ifBlank { "General" }
        if (!isValidShortcut(shortcut)) return false
        if (entry.action == ExpansionAction.TEXT && replacement.isBlank()) return false
        val current = entries(context).toMutableList()
        val existingIndex = current.indexOfFirst { it.id == entry.id || it.shortcut == shortcut }
        val clean = entry.copy(shortcut = shortcut, replacement = replacement, category = category)
        if (existingIndex >= 0) current[existingIndex] = clean
        else if (current.size < MAX_ENTRIES) current.add(0, clean)
        else return false
        persist(context, current)
        return true
    }

    fun toggle(context: Context, id: String) {
        if (!storedEntriesAreValid(context)) return
        persist(context, entries(context).map {
            if (it.id == id) it.copy(enabled = !it.enabled) else it
        })
    }

    fun toggleFavorite(context: Context, id: String) {
        if (!storedEntriesAreValid(context)) return
        persist(context, entries(context).map {
            if (it.id == id) it.copy(favorite = !it.favorite) else it
        })
    }

    fun delete(context: Context, id: String) {
        if (!storedEntriesAreValid(context)) return
        persist(context, entries(context).filterNot { it.id == id })
    }

    fun expandTemplate(context: Context, template: String): String {
        val now = Date()
        val date = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(now)
        val time = SimpleDateFormat("HH:mm", Locale.getDefault()).format(now)
        val dateTime = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(now)
        var result = template
            .replace("{date}", date)
            .replace("{time}", time)
            .replace("{datetime}", dateTime)
        if (result.contains("{clipboard}")) {
            val clipboard = runCatching {
                val manager = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                if (manager.hasPrimaryClip()) manager.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
                else ""
            }.getOrDefault("")
            result = result.replace("{clipboard}", clipboard.take(MAX_OUTPUT))
        }
        return result.take(MAX_OUTPUT)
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
                    .put("category", entry.category)
                    .put("favorite", entry.favorite)
            )
        }
        return JSONObject()
            .put("format", "KEYCRAFT_EXPANSIONS")
            .put("version", 2)
            .put("enabled", isEnabled(context))
            .put("entries", array)
            .toString(2)
    }

    fun importJson(context: Context, raw: String): Int {
        if (!storedEntriesAreValid(context)) return 0
        return runCatching {
            if (raw.length !in 2..512_000) return 0
            val root = JSONObject(raw)
            if (root.optString("format") != "KEYCRAFT_EXPANSIONS" ||
                root.optInt("version") !in 1..2) return 0
            val source = root.optJSONArray("entries") ?: return 0
            if (source.length() > MAX_ENTRIES) return 0

            val imported = mutableListOf<TextExpansion>()
            val seenShortcuts = mutableSetOf<String>()
            for (index in 0 until source.length()) {
                val item = source.optJSONObject(index) ?: return 0
                val shortcut = item.optString("shortcut").trim().lowercase()
                if (!isValidShortcut(shortcut) || !seenShortcuts.add(shortcut)) return 0
                val actionName = item.optString("action", "TEXT")
                val action = ExpansionAction.entries.firstOrNull { it.name == actionName } ?: return 0
                val replacement = item.optString("replacement").take(MAX_OUTPUT)
                if (action == ExpansionAction.TEXT && replacement.isBlank()) return 0
                val category = item.optString("category", "General").trim().take(24).ifBlank { "General" }
                imported.add(TextExpansion(
                    id = UUID.randomUUID().toString(),
                    shortcut = shortcut,
                    replacement = replacement,
                    action = action,
                    enabled = item.optBoolean("enabled", true),
                    category = category,
                    favorite = item.optBoolean("favorite", false)
                ))
            }

            val existing = entries(context)
            val existingShortcuts = existing.map { it.shortcut }.toSet()
            val additions = imported.filterNot { it.shortcut in existingShortcuts }
            val merged = (existing + additions).take(MAX_ENTRIES)
            val count = merged.size - existing.size
            if (count > 0) persist(context, merged)
            count
        }.getOrDefault(0)
    }

    private fun storedEntriesAreValid(context: Context): Boolean = runCatching {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_ENTRIES, "[]") ?: "[]"
        val array = JSONArray(raw)
        if (array.length() > MAX_ENTRIES) return false
        val shortcuts = mutableSetOf<String>()
        val ids = mutableSetOf<String>()
        for (i in 0 until array.length()) {
            val item = array.optJSONObject(i) ?: return false
            val id = item.optString("id")
            val shortcut = item.optString("shortcut").trim().lowercase()
            val action = item.optString("action", "TEXT")
            val replacement = item.optString("replacement")
            if (id.isBlank() || !ids.add(id) || !isValidShortcut(shortcut) ||
                !shortcuts.add(shortcut) || replacement.length > MAX_OUTPUT ||
                ExpansionAction.entries.none { it.name == action } ||
                (action == ExpansionAction.TEXT.name && replacement.isBlank())) return false
        }
        true
    }.getOrDefault(false)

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
                    .put("category", entry.category)
                    .put("favorite", entry.favorite)
            )
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_ENTRIES, array.toString()).apply()
    }
}
