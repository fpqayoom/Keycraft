package com.keycraft.keyboard

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/** Persistent, local-only data for the keyboard productivity suite. */
data class ProductivityMacroStep(
    val action: String,
    val value: String = ""
)

data class ProductivityMacro(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val shortcut: String,
    val steps: List<ProductivityMacroStep>,
    val enabled: Boolean = true
)

data class ProductivitySnippet(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val template: String,
    val shortcut: String,
    val favorite: Boolean = false,
    val enabled: Boolean = true
)

data class ProductivityAction(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val shortcut: String,
    val action: String,
    val value: String = "",
    val enabled: Boolean = true
)

data class ProductivityAppProfile(
    val packageName: String,
    val displayName: String = "",
    val enabled: Boolean = true,
    val snippetsEnabled: Boolean = true,
    val macrosEnabled: Boolean = true,
    val suggestionsEnabled: Boolean = true,
    val autocorrectEnabled: Boolean = true
)

object ProductivityStore {
    private const val PREFS = "keycraft_productivity_suite"
    private const val MAX_ITEMS = 200
    private const val MAX_TEXT = 4000

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun macros(context: Context): List<ProductivityMacro> = readArray(context, "macros") { item ->
        val shortcut = item.optString("shortcut").trim().lowercase()
        if (!validShortcut(shortcut)) return@readArray null
        val rawSteps = item.optJSONArray("steps") ?: JSONArray()
        val steps = (0 until rawSteps.length()).mapNotNull { index ->
            rawSteps.optJSONObject(index)?.let { step ->
                val action = step.optString("action")
                if (action in ALLOWED_MACRO_ACTIONS) ProductivityMacroStep(action, step.optString("value").take(MAX_TEXT)) else null
            }
        }
        if (steps.isEmpty() || steps.size > 40) return@readArray null
        ProductivityMacro(
            id = item.optString("id").ifBlank { UUID.randomUUID().toString() },
            name = item.optString("name").take(48),
            shortcut = shortcut,
            steps = steps,
            enabled = item.optBoolean("enabled", true)
        )
    }

    fun snippets(context: Context): List<ProductivitySnippet> = readArray(context, "snippets") { item ->
        val template = item.optString("template").take(MAX_TEXT)
        val shortcut = item.optString("shortcut").trim().lowercase()
        if (template.isBlank() || !validShortcut(shortcut)) return@readArray null
        ProductivitySnippet(
            id = item.optString("id").ifBlank { UUID.randomUUID().toString() },
            name = item.optString("name").take(48),
            template = template,
            shortcut = shortcut,
            favorite = item.optBoolean("favorite", false),
            enabled = item.optBoolean("enabled", true)
        )
    }

    fun actions(context: Context): List<ProductivityAction> = readArray(context, "actions") { item ->
        val shortcut = item.optString("shortcut").trim().lowercase()
        val action = item.optString("action")
        if (!validShortcut(shortcut) || action !in ALLOWED_ACTIONS) return@readArray null
        ProductivityAction(
            id = item.optString("id").ifBlank { UUID.randomUUID().toString() },
            name = item.optString("name").take(48),
            shortcut = shortcut,
            action = action,
            value = item.optString("value").take(MAX_TEXT),
            enabled = item.optBoolean("enabled", true)
        )
    }

    fun profiles(context: Context): List<ProductivityAppProfile> = readArray(context, "profiles") { item ->
        val packageName = item.optString("packageName").trim()
        if (packageName.isBlank() || packageName.length > 200) return@readArray null
        ProductivityAppProfile(
            packageName = packageName,
            displayName = item.optString("displayName").take(64),
            enabled = item.optBoolean("enabled", true),
            snippetsEnabled = item.optBoolean("snippetsEnabled", true),
            macrosEnabled = item.optBoolean("macrosEnabled", true),
            suggestionsEnabled = item.optBoolean("suggestionsEnabled", true),
            autocorrectEnabled = item.optBoolean("autocorrectEnabled", true)
        )
    }

    fun saveMacro(context: Context, value: ProductivityMacro): Boolean {
        if (!validShortcut(value.shortcut) || value.steps.isEmpty() || value.steps.size > 40 ||
            value.steps.any { it.action !in ALLOWED_MACRO_ACTIONS || it.value.length > MAX_TEXT }) return false
        val list = macros(context).toMutableList()
        val index = list.indexOfFirst { it.id == value.id || it.shortcut == value.shortcut }
        if (index >= 0) list[index] = value.copy(shortcut = value.shortcut.lowercase())
        else if (list.size < MAX_ITEMS) list.add(value.copy(shortcut = value.shortcut.lowercase())) else return false
        writeArray(context, "macros", JSONArray().apply { list.forEach { put(it.toJson()) } })
        return true
    }

    fun saveSnippet(context: Context, value: ProductivitySnippet): Boolean {
        if (value.template.isBlank() || value.template.length > MAX_TEXT || !validShortcut(value.shortcut)) return false
        val list = snippets(context).toMutableList()
        val index = list.indexOfFirst { it.id == value.id }
        if (index >= 0) list[index] = value else if (list.size < MAX_ITEMS) list.add(value) else return false
        writeArray(context, "snippets", JSONArray().apply { list.forEach { put(it.toJson()) } })
        return true
    }

    fun saveAction(context: Context, value: ProductivityAction): Boolean {
        if (!validShortcut(value.shortcut) || value.action !in ALLOWED_ACTIONS) return false
        val list = actions(context).toMutableList()
        val index = list.indexOfFirst { it.id == value.id || it.shortcut == value.shortcut }
        if (index >= 0) list[index] = value.copy(shortcut = value.shortcut.lowercase())
        else if (list.size < MAX_ITEMS) list.add(value.copy(shortcut = value.shortcut.lowercase())) else return false
        writeArray(context, "actions", JSONArray().apply { list.forEach { put(it.toJson()) } })
        return true
    }

    fun saveProfile(context: Context, value: ProductivityAppProfile): Boolean {
        if (value.packageName.isBlank() || value.packageName.length > 200) return false
        val list = profiles(context).toMutableList()
        val index = list.indexOfFirst { it.packageName == value.packageName }
        if (index >= 0) list[index] = value else if (list.size < MAX_ITEMS) list.add(value) else return false
        writeArray(context, "profiles", JSONArray().apply { list.forEach { put(it.toJson()) } })
        return true
    }

    fun delete(context: Context, collection: String, id: String): Boolean {
        val key = when (collection) {
            "macros" -> "macros"
            "snippets" -> "snippets"
            "actions" -> "actions"
            "profiles" -> "profiles"
            else -> return false
        }
        val array = runCatching { JSONArray(prefs(context).getString(key, "[]") ?: "[]") }.getOrNull() ?: return false
        val filtered = JSONArray()
        var removed = false
        for (i in 0 until array.length()) {
            val item = array.optJSONObject(i) ?: continue
            val itemId = if (key == "profiles") item.optString("packageName") else item.optString("id")
            if (itemId == id) removed = true else filtered.put(item)
        }
        if (removed) writeArray(context, key, filtered)
        return removed
    }

    fun findSnippet(context: Context, shortcut: String): ProductivitySnippet? =
        snippets(context).firstOrNull { it.enabled && it.shortcut.equals(shortcut, true) }

    fun findMacro(context: Context, shortcut: String): ProductivityMacro? =
        macros(context).firstOrNull { it.enabled && it.shortcut.equals(shortcut, true) }

    fun findAction(context: Context, shortcut: String): ProductivityAction? =
        actions(context).firstOrNull { it.enabled && it.shortcut.equals(shortcut, true) }

    fun profileFor(context: Context, packageName: String?): ProductivityAppProfile? {
        if (packageName.isNullOrBlank()) return null
        return profiles(context).firstOrNull { it.enabled && it.packageName == packageName }
    }

    private inline fun <T> readArray(context: Context, key: String, decode: (JSONObject) -> T?): List<T> {
        val raw = runCatching { prefs(context).getString(key, "[]") ?: "[]" }.getOrDefault("[]")
        return runCatching {
            val array = JSONArray(raw)
            (0 until array.length()).mapNotNull { index -> array.optJSONObject(index)?.let(decode) }.take(MAX_ITEMS)
        }.getOrDefault(emptyList())
    }

    private fun writeArray(context: Context, key: String, value: JSONArray) {
        prefs(context).edit().putString(key, value.toString()).apply()
    }

    private fun validShortcut(value: String) = value.matches(Regex(";[a-z0-9_]{1,20}"))

    private fun ProductivityMacro.toJson() = JSONObject().put("id", id).put("name", name)
        .put("shortcut", shortcut).put("enabled", enabled).put("steps", JSONArray().apply {
            steps.forEach { put(JSONObject().put("action", it.action).put("value", it.value)) }
        })

    private fun ProductivitySnippet.toJson() = JSONObject().put("id", id).put("name", name)
        .put("template", template).put("shortcut", shortcut).put("favorite", favorite).put("enabled", enabled)

    private fun ProductivityAction.toJson() = JSONObject().put("id", id).put("name", name)
        .put("shortcut", shortcut).put("action", action).put("value", value).put("enabled", enabled)

    private fun ProductivityAppProfile.toJson() = JSONObject().put("packageName", packageName)
        .put("displayName", displayName).put("enabled", enabled)
        .put("snippetsEnabled", snippetsEnabled).put("macrosEnabled", macrosEnabled)
        .put("suggestionsEnabled", suggestionsEnabled).put("autocorrectEnabled", autocorrectEnabled)

    val ALLOWED_MACRO_ACTIONS = setOf("TEXT", "SPACE", "TAB", "ENTER", "BACKSPACE", "CURSOR_LEFT", "CURSOR_RIGHT", "SELECT_ALL", "COPY", "PASTE")
    val ALLOWED_ACTIONS = ALLOWED_MACRO_ACTIONS + setOf("UPPERCASE", "LOWERCASE", "TITLE_CASE", "WRAP_QUOTES", "WRAP_PARENS", "INSERT_DATE", "INSERT_TIME")
}
