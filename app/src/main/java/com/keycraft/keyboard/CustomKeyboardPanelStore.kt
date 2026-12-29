package com.keycraft.keyboard

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class CustomKeyboardPanel(val id: String, val name: String)

object CustomKeyboardPanelStore {
    const val NUMBER_PAD_ID = "builtin:numpad"
    const val EMOJI_PANEL_ID = "builtin:emoji"
    private const val PREFS = "keycraft_custom_panels"
    private const val DATA = "panels"

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun all(context: Context): List<CustomKeyboardPanel> = runCatching {
        val array = JSONArray(prefs(context).getString(DATA, "[]") ?: "[]")
        buildList {
            for (i in 0 until array.length()) {
                val item = array.optJSONObject(i) ?: continue
                val id = item.optString("id")
                val name = item.optString("name")
                if (id.isNotBlank() && name.isNotBlank() && UnifiedKeyboardStore.get(context, id) != null) {
                    add(CustomKeyboardPanel(id, name))
                }
            }
        }
    }.getOrDefault(emptyList())

    private fun save(context: Context, panels: List<CustomKeyboardPanel>): Boolean {
        val array = JSONArray()
        panels.forEach { array.put(JSONObject().put("id", it.id).put("name", it.name)) }
        return prefs(context).edit().putString(DATA, array.toString()).commit()
    }

    fun create(context: Context, name: String): CustomKeyboardPanel? {
        val clean = name.trim().take(80)
        if (clean.isBlank()) return null
        val layout = UnifiedKeyboardStore.createBlank(context, clean) ?: return null
        val panel = CustomKeyboardPanel(layout.id, clean)
        return panel.takeIf { save(context, all(context) + it) }
    }

    fun rename(context: Context, id: String, name: String): CustomKeyboardPanel? {
        val clean = name.trim().take(80)
        if (clean.isBlank()) return null
        val layout = UnifiedKeyboardStore.rename(context, id, clean) ?: return null
        val updated = CustomKeyboardPanel(layout.id, clean)
        val panels = all(context).map { if (it.id == id) updated else it }
        return updated.takeIf { save(context, panels) }
    }

    fun delete(context: Context, id: String): Boolean {
        if (all(context).none { it.id == id }) return false
        val ok = save(context, all(context).filterNot { it.id == id })
        if (ok) {
            if (activeId(context) == id) clearActive(context)
            UnifiedKeyboardStore.delete(context, id)
        }
        return ok
    }

    fun activeId(context: Context): String? =
        prefs(context).getString("active_panel_id", null)

    fun activate(context: Context, id: String?): Boolean {
        if (id != null && id != NUMBER_PAD_ID && id != EMOJI_PANEL_ID &&
            all(context).none { it.id == id }) return false
        val editor = prefs(context).edit()
        if (id == null) editor.remove("active_panel_id") else editor.putString("active_panel_id", id)
        return editor.commit()
    }

    fun clearActive(context: Context) { prefs(context).edit().remove("active_panel_id").apply() }
}
