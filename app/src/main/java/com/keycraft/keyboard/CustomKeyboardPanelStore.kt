package com.keycraft.keyboard

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class CustomKeyboardPanel(
    val id: String,
    val name: String,
    val code: String,
    val aliases: List<String> = emptyList(),
    val sourceTemplate: String? = null
)

object CustomKeyboardPanelStore {
    const val NUMBER_PAD_ID = "builtin:numpad"
    const val EMOJI_PANEL_ID = "builtin:emoji"
    const val MAIN_ACTION = "@main"
    private const val PREFS = "keycraft_custom_panels"
    private const val DATA = "panels"
    private const val MAIN_LAYOUT = "main_layout_id"
    private const val DEFAULT_PANEL = "default_panel_id"

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun slug(value: String): String = value.lowercase()
        .replace(Regex("[^a-z0-9_]+"), "_").trim('_').take(16).ifBlank { "panel" }

    private fun uniqueCode(preferred: String, used: Set<String>): String {
        val base = slug(preferred)
        if (base !in used) return base
        for (i in 2..999) {
            val suffix = "_$i"
            val candidate = base.take(16 - suffix.length) + suffix
            if (candidate !in used) return candidate
        }
        return "panel_" + System.currentTimeMillis().toString(36).takeLast(8)
    }

    private fun readMetadata(context: Context): List<CustomKeyboardPanel> = runCatching {
        val array = JSONArray(prefs(context).getString(DATA, "[]") ?: "[]")
        buildList {
            for (i in 0 until array.length()) {
                val item = array.optJSONObject(i) ?: continue
                val id = item.optString("id")
                val name = item.optString("name")
                if (id.isBlank() || name.isBlank()) continue
                val aliasesJson = item.optJSONArray("aliases") ?: JSONArray()
                val aliases = buildList {
                    for (index in 0 until aliasesJson.length()) {
                        aliasesJson.optString(index).takeIf { it.isNotBlank() }?.let(::add)
                    }
                }
                add(CustomKeyboardPanel(
                    id, name,
                    item.optString("code").ifBlank { id.replace("-", "").take(8).lowercase() },
                    aliases, item.optString("sourceTemplate").takeIf { it.isNotBlank() && it != "null" }
                ))
            }
        }
    }.getOrDefault(emptyList())

    private fun save(context: Context, panels: List<CustomKeyboardPanel>): Boolean {
        val array = JSONArray()
        panels.distinctBy { it.id }.forEach { panel ->
            val aliases = JSONArray().also { a -> panel.aliases.distinct().forEach(a::put) }
            array.put(JSONObject().put("id", panel.id).put("name", panel.name)
                .put("code", panel.code).put("aliases", aliases)
                .put("sourceTemplate", panel.sourceTemplate ?: JSONObject.NULL))
        }
        return prefs(context).edit().putString(DATA, array.toString()).commit()
    }

    private fun currentMainId(context: Context, layouts: List<UnifiedKeyboardLayout>): String? {
        val saved = prefs(context).getString(MAIN_LAYOUT, null)
        if (!saved.isNullOrBlank() && layouts.any { it.id == saved }) return saved
        val active = UnifiedKeyboardStore.active(context)?.id
        val candidate = active?.takeIf { id -> layouts.any { it.id == id } }
            ?: layouts.firstOrNull()?.id
        if (candidate != null) prefs(context).edit().putString(MAIN_LAYOUT, candidate).apply()
        return candidate
    }

    /** Shared index: every layout saved by Layout Studio is visible here automatically. */
    fun all(context: Context): List<CustomKeyboardPanel> {
        val layouts = UnifiedKeyboardStore.all(context)
        val mainId = currentMainId(context, layouts)
        val current = readMetadata(context).filter { item -> layouts.any { it.id == item.id } && item.id != mainId }
            .toMutableList()
        val used = current.map { it.code }.toMutableSet().apply { addAll(setOf("main", "numpad", "emoji")) }

        layouts.filter { it.id != mainId && current.none { entry -> entry.id == it.id } }.forEach { layout ->
            val entry = CustomKeyboardPanel(layout.id, layout.name, uniqueCode(layout.name, used))
            used += entry.code
            current += entry
        }

        // Starter language layouts are surfaced here as built-in templates. Their editable
        // copies are stored in the same UnifiedKeyboardStore used by Layout Studio.
        listOf("Arabic", "Chinese").forEach { templateName ->
            if (current.none { it.sourceTemplate == templateName }) {
                val template = UniversalBuiltInLayouts.create(templateName)
                val copy = UnifiedKeyboardStore.duplicate(context, template, "$templateName (Built-in)")
                if (copy != null) {
                    val entry = CustomKeyboardPanel(copy.id, copy.name, uniqueCode(templateName, used), sourceTemplate = templateName)
                    used += entry.code
                    current += entry
                }
            }
        }
        if (current != readMetadata(context)) save(context, current)
        return current
    }

    fun create(context: Context, name: String): CustomKeyboardPanel? {
        val clean = name.trim().take(80)
        if (clean.isBlank()) return null
        val layout = UnifiedKeyboardStore.createBlank(context, clean) ?: return null
        val current = all(context)
        val used = current.map { it.code }.toSet() + setOf("main", "numpad", "emoji")
        val panel = CustomKeyboardPanel(layout.id, clean, uniqueCode(clean, used))
        return panel.takeIf { save(context, current + panel) }
    }

    fun registerLayout(context: Context, layout: UnifiedKeyboardLayout): CustomKeyboardPanel? {
        val current = all(context)
        current.firstOrNull { it.id == layout.id }?.let { return it }
        val used = current.map { it.code }.toSet() + setOf("main", "numpad", "emoji")
        val panel = CustomKeyboardPanel(layout.id, layout.name, uniqueCode(layout.name, used))
        return panel.takeIf { save(context, current + panel) }
    }

    fun rename(context: Context, id: String, name: String): CustomKeyboardPanel? {
        val clean = name.trim().take(80)
        if (clean.isBlank()) return null
        val updatedLayout = UnifiedKeyboardStore.rename(context, id, clean) ?: return null
        val current = all(context)
        val old = current.firstOrNull { it.id == id } ?: return null
        val updated = old.copy(name = updatedLayout.name)
        return updated.takeIf { save(context, current.map { if (it.id == id) updated else it }) }
    }

    fun updateCode(context: Context, id: String, rawCode: String): CustomKeyboardPanel? {
        val code = rawCode.trim().lowercase()
        if (!code.matches(Regex("[a-z][a-z0-9_]{1,15}")) ||
            code in setOf("main", "numpad", "emoji", "space", "enter", "shift", "backspace")) return null
        val current = all(context)
        if (current.any { it.id != id && it.code.equals(code, true) }) return null
        val panel = current.firstOrNull { it.id == id } ?: return null
        val updated = panel.copy(code = code, aliases = (panel.aliases + panel.code).distinct())
        return updated.takeIf { save(context, current.map { if (it.id == id) updated else it }) }
    }

    fun resolveAction(context: Context, rawAction: String): String? {
        val raw = rawAction.trim()
        if (raw.equals(MAIN_ACTION, true)) return MAIN_ACTION
        val candidate = when {
            raw.startsWith("@panel:", true) -> raw.substringAfter(':')
            raw.startsWith("@") -> raw.drop(1)
            else -> raw
        }.trim().lowercase()
        if (candidate == "numpad" || candidate == NUMBER_PAD_ID) return NUMBER_PAD_ID
        if (candidate == "emoji" || candidate == EMOJI_PANEL_ID) return EMOJI_PANEL_ID
        return all(context).firstOrNull {
            it.id.equals(candidate, true) || it.code.equals(candidate, true) ||
                it.aliases.any { alias -> alias.equals(candidate, true) }
        }?.id
    }

    fun defaultPanelId(context: Context): String? =
        prefs(context).getString(DEFAULT_PANEL, null)?.takeIf { id ->
            id == NUMBER_PAD_ID || id == EMOJI_PANEL_ID || all(context).any { it.id == id }
        }

    fun setDefaultPanel(context: Context, id: String?): Boolean {
        if (id != null && id != NUMBER_PAD_ID && id != EMOJI_PANEL_ID && all(context).none { it.id == id }) return false
        val editor = prefs(context).edit()
        if (id == null) editor.remove(DEFAULT_PANEL) else editor.putString(DEFAULT_PANEL, id)
        return editor.commit()
    }

    fun mainLayoutId(context: Context): String? {
        val layouts = UnifiedKeyboardStore.all(context)
        return currentMainId(context, layouts)
    }

    fun mainLayout(context: Context): UnifiedKeyboardLayout? {
        mainLayoutId(context)?.let { id -> UnifiedKeyboardStore.get(context, id)?.let { return it } }
        // First launch starts with the new universal QWERTY design as the main keyboard.
        val starter = UnifiedKeyboardStore.duplicate(
            context,
            UniversalBuiltInLayouts.create("QWERTY"),
            "QWERTY"
        ) ?: return null
        prefs(context).edit().putString(MAIN_LAYOUT, starter.id).apply()
        return starter
    }

    fun beginEditing(context: Context, panelId: String): Boolean {
        val current = UnifiedKeyboardStore.active(context)?.id
        if (current != panelId && current != null && current != mainLayoutId(context)) {
            // The editor is selecting a record from the shared library; do not change its identity.
        }
        return UnifiedKeyboardStore.setActive(context, panelId)
    }

    fun finishEditing(context: Context) {
        val main = mainLayoutId(context)
        if (main != null) UnifiedKeyboardStore.setActive(context, main) else UnifiedKeyboardStore.clearActive(context)
    }

    fun duplicate(context: Context, id: String): CustomKeyboardPanel? {
        val source = UnifiedKeyboardStore.get(context, id) ?: return null
        val copy = UnifiedKeyboardStore.duplicate(context, source) ?: return null
        return registerLayout(context, copy)
    }

    fun delete(context: Context, id: String): Boolean {
        val current = all(context)
        if (current.none { it.id == id }) return false
        val ok = save(context, current.filterNot { it.id == id })
        if (ok) {
            if (prefs(context).getString(MAIN_LAYOUT, null) == id) prefs(context).edit().remove(MAIN_LAYOUT).apply()
            if (prefs(context).getString(DEFAULT_PANEL, null) == id) prefs(context).edit().remove(DEFAULT_PANEL).apply()
            UnifiedKeyboardStore.delete(context, id)
        }
        return ok
    }

    fun exportPanelJson(context: Context, id: String): String? {
        val layout = UnifiedKeyboardStore.get(context, id) ?: return null
        return UnifiedKeyboardStore.exportJson(layout)
    }

    fun exportAllJson(context: Context): String {
        val layouts = buildList {
            mainLayout(context)?.let(::add)
            all(context).mapNotNullTo(this) { UnifiedKeyboardStore.get(context, it.id) }
        }.distinctBy { it.id }
        return UnifiedKeyboardStore.exportLayoutsJson(layouts)
    }

    fun importJson(context: Context, raw: String): List<CustomKeyboardPanel>? {
        val imported = UnifiedKeyboardStore.importLayoutsJson(context, raw) ?: return null
        val registered = imported.mapNotNull { registerLayout(context, it) }
        return registered.takeIf { it.size == imported.size }
    }
}
