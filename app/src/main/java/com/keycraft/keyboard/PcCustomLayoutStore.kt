package com.keycraft.keyboard

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class PcCustomKey(
    val label: String,
    val output: String,
    val weight: Float = 1f
)

data class PcCustomLayout(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val rows: List<List<PcCustomKey>>
)

object PcCustomLayoutStore {
    private const val PREFS = "keycraft_pc_custom_layouts"
    private const val DATA = "profiles"
    private const val ACTIVE = "active_profile"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun all(context: Context): List<PcCustomLayout> {
        val raw = runCatching { prefs(context).getString(DATA, "[]") ?: "[]" }
            .getOrElse { return emptyList() }
        return decode(raw)
    }

    fun active(context: Context): PcCustomLayout? {
        val id = prefs(context).getString(ACTIVE, null) ?: return null
        return all(context).firstOrNull { it.id == id }
    }

    fun activate(context: Context, id: String): Boolean {
        if (all(context).none { it.id == id }) return false
        prefs(context).edit().putString(ACTIVE, id).apply()
        return true
    }

    fun save(context: Context, layout: PcCustomLayout): PcCustomLayout? {
        if (!storedDataIsValid(context)) return null
        val name = layout.name.trim().take(32)
        if (name.isBlank() || layout.rows.isEmpty() || layout.rows.size > 14) return null
        if (layout.rows.any { it.isEmpty() || it.size > 18 }) return null
        val safe = layout.copy(
            name = name,
            rows = layout.rows.map { row ->
                row.map { key ->
                    key.copy(
                        label = key.label.trim().take(8),
                        output = key.output.trim().take(40),
                        weight = key.weight.coerceIn(0.6f, 3.5f)
                    )
                }.filter { it.label.isNotBlank() && it.output.isNotBlank() }
            }.filter { it.isNotEmpty() }
        )
        if (safe.rows.isEmpty()) return null
        val current = all(context).toMutableList()
        val index = current.indexOfFirst { it.id == safe.id }
        if (index >= 0) current[index] = safe else {
            if (current.size >= 30) return null
            current.add(safe)
        }
        prefs(context).edit().putString(DATA, encode(current)).apply()
        return safe
    }

    fun delete(context: Context, id: String): Boolean {
        if (!storedDataIsValid(context)) return false
        val current = all(context)
        val next = current.filterNot { it.id == id }
        if (next.size == current.size) return false
        val editor = prefs(context).edit().putString(DATA, encode(next))
        if (prefs(context).getString(ACTIVE, null) == id) editor.remove(ACTIVE)
        editor.apply()
        return true
    }

    fun exportJson(layout: PcCustomLayout): String {
        val profiles = JSONArray(encode(listOf(layout)))
        return JSONObject().put("format", "KEYCRAFT_PC_LAYOUT").put("version", 1)
            .put("profiles", profiles).toString(2)
    }

    fun exportAllJson(context: Context): String {
        return JSONObject().put("format", "KEYCRAFT_PC_LAYOUT").put("version", 1)
            .put("profiles", JSONArray(encode(all(context)))).toString(2)
    }

    fun importJson(context: Context, raw: String): Int {
        if (!storedDataIsValid(context)) return 0
        return try {
            if (raw.length !in 2..512_000) return 0
            val root = JSONObject(raw)
            if (root.optString("format") != "KEYCRAFT_PC_LAYOUT" || root.optInt("version") != 1) return 0
            val array = root.optJSONArray("profiles") ?: return 0
            if (array.length() !in 1..30) return 0
            val imported = decodeStrict(array) ?: return 0
            if (imported.isEmpty()) return 0

            val current = all(context).toMutableList()
            if (current.size >= 30) return 0
            val existingNames = current.map { it.name.lowercase() }.toMutableSet()
            var count = 0
            for (profile in imported) {
                if (current.size >= 30) break
                val base = profile.name.trim().take(32)
                var candidate = base
                var suffix = 1
                while (candidate.lowercase() in existingNames) {
                    val tag = if (suffix == 1) " (Imported)" else " (Imported $suffix)"
                    candidate = base.take((32 - tag.length).coerceAtLeast(1)) + tag
                    suffix++
                }
                existingNames.add(candidate.lowercase())
                current.add(profile.copy(id = UUID.randomUUID().toString(), name = candidate))
                count++
            }
            if (count > 0) {
                val committed = prefs(context).edit().putString(DATA, encode(current)).commit()
                if (!committed) return 0
            }
            count
        } catch (_: Exception) { 0 }
    }

    private fun decodeStrict(array: JSONArray): List<PcCustomLayout>? {
        if (array.length() !in 1..30) return null
        val result = mutableListOf<PcCustomLayout>()
        for (i in 0 until array.length()) {
            val item = array.optJSONObject(i) ?: return null
            val name = item.optString("name").trim()
            val rowsJson = item.optJSONArray("rows") ?: return null
            if (name.isBlank() || name.length > 32 || rowsJson.length() !in 1..14) return null
            val rows = mutableListOf<List<PcCustomKey>>()
            for (r in 0 until rowsJson.length()) {
                val keysJson = rowsJson.optJSONArray(r) ?: return null
                if (keysJson.length() !in 1..18) return null
                val keys = mutableListOf<PcCustomKey>()
                for (k in 0 until keysJson.length()) {
                    val key = keysJson.optJSONObject(k) ?: return null
                    val label = key.optString("label").trim()
                    val output = key.optString("output").trim()
                    val weight = key.optDouble("weight", 1.0)
                    if (label.isBlank() || label.length > 8 || output.isBlank() ||
                        output.length > 40 || !weight.isFinite()) return null
                    keys.add(PcCustomKey(label, output, weight.toFloat().coerceIn(0.6f, 3.5f)))
                }
                rows.add(keys)
            }
            result.add(PcCustomLayout(UUID.randomUUID().toString(), name, rows))
        }
        return result
    }

    private fun storedDataIsValid(context: Context): Boolean = runCatching {
        val raw = prefs(context).getString(DATA, "[]") ?: "[]"
        val array = JSONArray(raw)
        if (array.length() > 30) return false
        val ids = mutableSetOf<String>()
        for (i in 0 until array.length()) {
            val item = array.optJSONObject(i) ?: return false
            val id = item.optString("id")
            val name = item.optString("name").trim()
            val rows = item.optJSONArray("rows") ?: return false
            if (id.isBlank() || !ids.add(id) || name.isBlank() || name.length > 32 ||
                rows.length() !in 1..14) return false
            for (r in 0 until rows.length()) {
                val keys = rows.optJSONArray(r) ?: return false
                if (keys.length() !in 1..18) return false
                for (k in 0 until keys.length()) {
                    val key = keys.optJSONObject(k) ?: return false
                    val label = key.optString("label").trim()
                    val output = key.optString("output").trim()
                    val weight = key.optDouble("weight", 1.0)
                    if (label.isBlank() || label.length > 8 || output.isBlank() ||
                        output.length > 40 || !weight.isFinite()) return false
                }
            }
        }
        true
    }.getOrDefault(false)

    private fun encode(layouts: List<PcCustomLayout>): String {
        val array = JSONArray()
        layouts.forEach { layout ->
            val rows = JSONArray()
            layout.rows.forEach { row ->
                val keys = JSONArray()
                row.forEach { key ->
                    keys.put(JSONObject().put("label", key.label)
                        .put("output", key.output).put("weight", key.weight.toDouble()))
                }
                rows.put(keys)
            }
            array.put(JSONObject().put("id", layout.id).put("name", layout.name).put("rows", rows))
        }
        return array.toString()
    }

    private fun decode(raw: String): List<PcCustomLayout> = try {
        val array = JSONArray(raw)
        buildList {
            for (i in 0 until array.length()) {
                val item = array.optJSONObject(i) ?: continue
                val rowsJson = item.optJSONArray("rows") ?: continue
                val rows = buildList {
                    for (r in 0 until rowsJson.length()) {
                        val keysJson = rowsJson.optJSONArray(r) ?: continue
                        val keys = buildList {
                            for (k in 0 until keysJson.length()) {
                                val key = keysJson.optJSONObject(k) ?: continue
                                val label = key.optString("label").take(8)
                                val output = key.optString("output").take(40)
                                if (label.isNotBlank() && output.isNotBlank()) {
                                    add(PcCustomKey(label, output, key.optDouble("weight", 1.0).toFloat().coerceIn(0.6f, 3.5f)))
                                }
                            }
                        }
                        if (keys.isNotEmpty()) add(keys)
                    }
                }
                val id = item.optString("id")
                val name = item.optString("name").trim()
                if (id.isNotBlank() && name.isNotBlank() && rows.isNotEmpty()) {
                    add(PcCustomLayout(id, name, rows))
                }
            }
        }
    } catch (_: Exception) { emptyList() }
}
