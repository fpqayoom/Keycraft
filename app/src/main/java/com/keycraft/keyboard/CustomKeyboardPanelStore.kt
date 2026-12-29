package com.keycraft.keyboard

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class CustomKeyboardPanel(
    val id: String,
    val name: String,
    val code: String,
    val aliases: List<String> = emptyList()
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
        .replace(Regex("[^a-z0-9_]+"), "_")
        .trim('_')
        .take(16)
        .ifBlank { "panel" }

    private fun uniqueCode(context: Context, preferred: String): String {
        val used = all(context).map { it.code }.toSet() + setOf("main", "numpad", "emoji")
        val base = slug(preferred)
        if (base !in used) return base
        for (i in 2..999) {
            val suffix = "_$i"
            val candidate = base.take(16 - suffix.length) + suffix
            if (candidate !in used) return candidate
        }
        return "panel_" + System.currentTimeMillis().toString(36).takeLast(8)
    }

    fun all(context: Context): List<CustomKeyboardPanel> = runCatching {
        val array = JSONArray(prefs(context).getString(DATA, "[]") ?: "[]")
        buildList {
            for (i in 0 until array.length()) {
                val item = array.optJSONObject(i) ?: continue
                val id = item.optString("id")
                val name = item.optString("name")
                if (id.isBlank() || name.isBlank() || UnifiedKeyboardStore.get(context, id) == null) continue
                val defaultCode = id.replace("-", "").take(8).lowercase()
                val code = item.optString("code").ifBlank { defaultCode }
                val aliasesJson = item.optJSONArray("aliases") ?: JSONArray()
                val aliases = buildList {
                    for (index in 0 until aliasesJson.length()) {
                        aliasesJson.optString(index).takeIf { it.isNotBlank() }?.let(::add)
                    }
                }
                add(CustomKeyboardPanel(id, name, code, aliases))
            }
        }
    }.getOrDefault(emptyList())

    private fun save(context: Context, panels: List<CustomKeyboardPanel>): Boolean {
        val array = JSONArray()
        panels.forEach { panel ->
            val aliases = JSONArray().also { a -> panel.aliases.distinct().forEach(a::put) }
            array.put(JSONObject().put("id", panel.id).put("name", panel.name)
                .put("code", panel.code).put("aliases", aliases))
        }
        return prefs(context).edit().putString(DATA, array.toString()).commit()
    }

    fun create(context: Context, name: String): CustomKeyboardPanel? {
        val clean = name.trim().take(80)
        if (clean.isBlank()) return null
        val layout = UnifiedKeyboardStore.createBlank(context, clean) ?: return null
        val panel = CustomKeyboardPanel(layout.id, clean, uniqueCode(context, clean))
        return panel.takeIf { save(context, all(context) + it) }
    }

    fun rename(context: Context, id: String, name: String): CustomKeyboardPanel? {
        val clean = name.trim().take(80)
        if (clean.isBlank()) return null
        UnifiedKeyboardStore.rename(context, id, clean) ?: return null
        val updated = all(context).firstOrNull { it.id == id }?.copy(name = clean) ?: return null
        return updated.takeIf { save(context, all(context).map { if (it.id == id) updated else it }) }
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
            it.id.equals(candidate, true) ||
                it.code.equals(candidate, true) ||
                it.aliases.any { alias -> alias.equals(candidate, true) }
        }?.id
    }

    fun defaultPanelId(context: Context): String? =
        prefs(context).getString(DEFAULT_PANEL, null)?.takeIf { id ->
            id == NUMBER_PAD_ID || id == EMOJI_PANEL_ID || all(context).any { it.id == id }
        }

    fun setDefaultPanel(context: Context, id: String?): Boolean {
        if (id != null && id != NUMBER_PAD_ID && id != EMOJI_PANEL_ID &&
            all(context).none { it.id == id }) return false
        val editor = prefs(context).edit()
        if (id == null) editor.remove(DEFAULT_PANEL) else editor.putString(DEFAULT_PANEL, id)
        return editor.commit()
    }

    fun mainLayoutId(context: Context): String? {
        val stored = prefs(context).getString(MAIN_LAYOUT, null)
        if (!stored.isNullOrBlank() && UnifiedKeyboardStore.get(context, stored) != null) return stored
        val panelIds = all(context).map { it.id }.toSet()
        val active = UnifiedKeyboardStore.active(context)
        val candidate = active?.id?.takeIf { it !in panelIds }
            ?: UnifiedKeyboardStore.all(context).firstOrNull { it.id !in panelIds }?.id
        if (candidate != null) prefs(context).edit().putString(MAIN_LAYOUT, candidate).apply()
        return candidate
    }

    fun mainLayout(context: Context): UnifiedKeyboardLayout? =
        mainLayoutId(context)?.let { UnifiedKeyboardStore.get(context, it) }

    fun beginEditing(context: Context, panelId: String): Boolean {
        val current = UnifiedKeyboardStore.active(context)?.id
        if (current != panelId && current != null && all(context).none { it.id == current }) {
            prefs(context).edit().putString(MAIN_LAYOUT, current).apply()
        } else mainLayoutId(context)
        return UnifiedKeyboardStore.setActive(context, panelId)
    }

    fun finishEditing(context: Context) {
        val main = mainLayoutId(context)
        if (main != null) UnifiedKeyboardStore.setActive(context, main)
        else UnifiedKeyboardStore.clearActive(context)
    }

    fun delete(context: Context, id: String): Boolean {
        val current = all(context)
        if (current.none { it.id == id }) return false
        val ok = save(context, current.filterNot { it.id == id })
        if (ok) {
            if (prefs(context).getString(MAIN_LAYOUT, null) == id) prefs(context).edit().remove(MAIN_LAYOUT).apply()
            UnifiedKeyboardStore.delete(context, id)
        }
        return ok
    }
}
