package com.keycraft.keyboard

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class KeyBehavior(val wireValue: String) {
    CHARACTER("character"),
    SPACE("space"),
    BACKSPACE("backspace"),
    ENTER("enter"),
    SHIFT("shift"),
    SYMBOLS("symbols"),
    SWITCH_LAYOUT("switch_layout");

    companion object {
        fun from(value: String): KeyBehavior =
            entries.firstOrNull { it.wireValue == value } ?: CHARACTER
    }
}

data class EditableKey(
    val id: String = UUID.randomUUID().toString(),
    val label: String,
    val output: String = label,
    val behavior: KeyBehavior = KeyBehavior.CHARACTER,
    val width: Float = 1f,
    val height: Float = 1f,
    val directionalOutputs: Map<String, String> = emptyMap(),
    val directionalEnabled: Boolean = true,
    val locked: Boolean = false
)

data class EditableKeyboardLayout(
    val layoutId: String,
    val rows: List<List<EditableKey>>
)

object AdvancedKeyStore {
    private const val PREFS = "keycraft_advanced_editor"
    private const val PREFIX = "layout_"

    private fun preferences(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun get(context: Context, layout: SavedKeyboardLayout): EditableKeyboardLayout {
        val raw = preferences(context).getString(PREFIX + layout.id, null)
        if (raw != null) decode(layout.id, raw)?.let { return it }
        return defaultFor(layout)
    }

    fun save(context: Context, value: EditableKeyboardLayout) {
        preferences(context).edit()
            .putString(PREFIX + value.layoutId, encode(value))
            .apply()
    }

    fun reset(context: Context, layout: SavedKeyboardLayout) {
        preferences(context).edit().remove(PREFIX + layout.id).apply()
    }

    fun exportProfile(context: Context, layout: SavedKeyboardLayout): String =
        encode(get(context, layout))

    fun importProfile(
        context: Context,
        layoutId: String,
        raw: String
    ): EditableKeyboardLayout? {
        val imported = decode(layoutId, raw) ?: return null
        save(context, imported)
        return imported
    }

    private fun defaultFor(layout: SavedKeyboardLayout): EditableKeyboardLayout {
        val rows = when (layout.preset) {
            "AZERTY" -> listOf("AZERTYUIOP", "QSDFGHJKLM", "WXCVBN")
            "QWERTZ" -> listOf("QWERTZUIOP", "ASDFGHJKL", "YXCVBNM")
            "Dvorak" -> listOf("PYFGCRL", "AOEUIDHTNS", "QJKXBMWVZ")
            "Colemak" -> listOf("QWFPGJLUY", "ARSTDHNEIO", "ZXCVBKM")
            "Workman" -> listOf("QWDRBJFUP", "ASHTGYNEOI", "ZXMCVKL")
            "PC Extended" -> listOf("1234567890", "QWERTYUIOP", "ASDFGHJKL", "ZXCVBNM")
            "PC Full" -> listOf("QWERTYUIOP", "ASDFGHJKL", "ZXCVBNM")
            "Compact" -> listOf("QWERTYUIOP", "ASDFGHJKL", "ZXCVBNM")
            "Split" -> listOf("QWERTYUIOP", "ASDFGHJKL", "ZXCVBNM")
            else -> listOf("QWERTYUIOP", "ASDFGHJKL", "ZXCVBNM")
        }
        return EditableKeyboardLayout(
            layoutId = layout.id,
            rows = rows.map { row ->
                row.map { character ->
                    EditableKey(
                        label = character.toString(),
                        output = character.lowercase()
                    )
                }
            }
        )
    }

    private fun encode(value: EditableKeyboardLayout): String {
        val rows = JSONArray()
        value.rows.forEach { row ->
            val keys = JSONArray()
            row.forEach { key ->
                keys.put(
                    JSONObject()
                        .put("id", key.id)
                        .put("label", key.label)
                        .put("output", key.output)
                        .put("behavior", key.behavior.wireValue)
                        .put("width", key.width)
                        .put("height", key.height)
                        .put("directions", JSONObject().apply { key.directionalOutputs.forEach { (direction, output) -> put(direction, output) } })
                        .put("directionalEnabled", key.directionalEnabled)
                        .put("locked", key.locked)
                )
            }
            rows.put(keys)
        }
        return JSONObject()
            .put("version", 1)
            .put("layoutId", value.layoutId)
            .put("rows", rows)
            .toString()
    }

    private fun decode(layoutId: String, raw: String): EditableKeyboardLayout? {
        return try {
            val root = JSONObject(raw)
            if (root.optInt("version") != 1) return null
            val sourceRows = root.getJSONArray("rows")
            val rows = buildList {
                for (rowIndex in 0 until sourceRows.length()) {
                    val sourceKeys = sourceRows.optJSONArray(rowIndex) ?: continue
                    val row = buildList {
                        for (keyIndex in 0 until sourceKeys.length()) {
                            val item = sourceKeys.optJSONObject(keyIndex) ?: continue
                            val label = item.optString("label").take(8)
                            if (label.isBlank()) continue
                            add(
                                EditableKey(
                                    id = item.optString("id").ifBlank { UUID.randomUUID().toString() },
                                    label = label,
                                    output = item.optString("output", label).take(32),
                                    behavior = KeyBehavior.from(item.optString("behavior")),
                                    width = item.optDouble("width", 1.0).toFloat().coerceIn(0.6f, 2.5f),
                                    height = item.optDouble("height", 1.0).toFloat().coerceIn(0.7f, 1.4f),
                                    directionalOutputs = item.optJSONObject("directions")?.let { directions ->
                                        buildMap { directions.keys().forEach { direction ->
                                            val output = directions.optString(direction).take(32)
                                            if (output.isNotBlank()) put(direction, output)
                                        } }
                                    } ?: emptyMap(),
                                    directionalEnabled = item.optBoolean("directionalEnabled", true),
                                    locked = item.optBoolean("locked", false)
                                )
                            )
                        }
                    }
                    if (row.isNotEmpty()) add(row)
                }
            }
            if (rows.isEmpty()) null else EditableKeyboardLayout(layoutId, rows)
        } catch (_: Exception) {
            null
        }
    }
}
