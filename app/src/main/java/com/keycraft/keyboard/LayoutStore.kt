
package com.keycraft.keyboard

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class SavedKeyboardLayout(
    val id: String,
    val name: String,
    val preset: String
)

object LayoutStore {
    private const val PREFS = "keycraft_layouts"
    private const val SAVED = "saved_layouts"
    private const val ACTIVE = "active_layout_id"

    val presets = listOf(
        "QWERTY", "AZERTY", "QWERTZ", "Dvorak", "Colemak", "Workman",
        "PC Extended", "PC Full", "Compact", "Split"
    ).toSet()

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun encode(layouts: List<SavedKeyboardLayout>): String {
        val array = JSONArray()
        layouts.forEach { layout ->
            array.put(
                JSONObject()
                    .put("id", layout.id)
                    .put("name", layout.name)
                    .put("preset", layout.preset)
            )
        }
        return array.toString()
    }

    private fun decode(raw: String): List<SavedKeyboardLayout> {
        return try {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val item = array.optJSONObject(i) ?: continue
                    val id = item.optString("id")
                    val name = item.optString("name").trim()
                    val preset = item.optString("preset", "QWERTY")
                    if (id.isNotBlank() && name.isNotBlank() && preset in presets) {
                        add(SavedKeyboardLayout(id, name, preset))
                    }
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun getLayouts(context: Context): List<SavedKeyboardLayout> {
        val saved = prefs(context).getString(SAVED, "[]") ?: "[]"
        val layouts = decode(saved)
        if (layouts.isNotEmpty()) return layouts

        val default = SavedKeyboardLayout(
            id = "default-qwerty",
            name = "Default QWERTY",
            preset = "QWERTY"
        )
        prefs(context).edit()
            .putString(SAVED, encode(listOf(default)))
            .putString(ACTIVE, default.id)
            .apply()
        return listOf(default)
    }

    fun getActive(context: Context): SavedKeyboardLayout {
        val layouts = getLayouts(context)
        val activeId = prefs(context).getString(ACTIVE, null)
        return layouts.firstOrNull { it.id == activeId } ?: layouts.first().also {
            setActive(context, it.id)
        }
    }

    fun setActive(context: Context, id: String): Boolean {
        val layout = getLayouts(context).firstOrNull { it.id == id } ?: return false
        prefs(context).edit().putString(ACTIVE, layout.id).apply()
        return true
    }

    fun save(
        context: Context,
        name: String,
        preset: String,
        existingId: String? = null
    ): SavedKeyboardLayout? {
        val cleanName = name.trim()
        if (cleanName.isEmpty() || preset !in presets) return null

        val layouts = getLayouts(context).toMutableList()
        val index = existingId?.let { id -> layouts.indexOfFirst { it.id == id } } ?: -1

        val layout = SavedKeyboardLayout(
            id = if (index >= 0) layouts[index].id else
                "layout-${System.currentTimeMillis()}",
            name = cleanName,
            preset = preset
        )

        if (index >= 0) layouts[index] = layout else layouts.add(layout)

        prefs(context).edit().putString(SAVED, encode(layouts)).apply()
        return layout
    }

    fun rename(context: Context, id: String, newName: String): Boolean {
        val cleanName = newName.trim()
        if (cleanName.isEmpty()) return false
        val layouts = getLayouts(context).toMutableList()
        val index = layouts.indexOfFirst { it.id == id }
        if (index < 0) return false
        layouts[index] = layouts[index].copy(name = cleanName)
        prefs(context).edit().putString(SAVED, encode(layouts)).apply()
        return true
    }

    fun delete(context: Context, id: String): Boolean {
        val layouts = getLayouts(context).toMutableList()
        if (layouts.size <= 1) return false
        val remaining = layouts.filterNot { it.id == id }
        if (remaining.size == layouts.size) return false

        val editor = prefs(context).edit().putString(SAVED, encode(remaining))
        if (prefs(context).getString(ACTIVE, null) == id) {
            editor.putString(ACTIVE, remaining.first().id)
        }
        editor.apply()
        return true
    }

    fun exportJson(context: Context): String {
        return JSONObject()
            .put("app", "KeyCraft")
            .put("formatVersion", 1)
            .put("layouts", JSONArray(encode(getLayouts(context))))
            .put("activeLayoutId", getActive(context).id)
            .toString(2)
    }

    fun importJson(context: Context, raw: String): Int {
        return try {
            val root = JSONObject(raw)
            require(root.optString("app") == "KeyCraft")
            require(root.optInt("formatVersion") == 1)
            val imported = decode(root.getJSONArray("layouts").toString())
            if (imported.isEmpty()) return 0

            val current = getLayouts(context).toMutableList()
            imported.forEach { incoming ->
                val index = current.indexOfFirst {
                    it.name.equals(incoming.name, ignoreCase = true)
                }
                val safe = incoming.copy(
                    id = if (current.any { it.id == incoming.id }) {
                        "import-${System.currentTimeMillis()}-${current.size}"
                    } else incoming.id
                )
                if (index >= 0) current[index] = safe else current.add(safe)
            }

            val importedActive = root.optString("activeLayoutId")
            val active = imported.firstOrNull { it.id == importedActive }
            val editor = prefs(context).edit().putString(SAVED, encode(current))
            if (active != null) {
                val matching = current.firstOrNull { it.name == active.name }
                if (matching != null) editor.putString(ACTIVE, matching.id)
            }
            editor.apply()
            imported.size
        } catch (_: Exception) {
            0
        }
    }

    fun activateNext(context: Context): SavedKeyboardLayout {
        val layouts = getLayouts(context)
        val current = getActive(context)
        val currentIndex = layouts.indexOfFirst { it.id == current.id }
        val next = layouts[(currentIndex + 1).mod(layouts.size)]
        setActive(context, next.id)
        return next
    }

    fun activePreset(context: Context): String = getActive(context).preset
}
