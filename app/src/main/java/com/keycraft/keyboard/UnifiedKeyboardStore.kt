package com.keycraft.keyboard

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * Persistence for the new universal layout format.
 *
 * This store is intentionally independent from the legacy mobile and PC stores.
 * Stage F will migrate compatible data before those old stores are retired.
 */
object UnifiedKeyboardStore {
    private const val PREFS = "keycraft_unified_layouts"
    private const val DATA = "layouts"
    private const val ACTIVE = "active_layout_id"
    private const val MAX_LAYOUTS = Int.MAX_VALUE
    private const val MAX_JSON_CHARS = 1_500_000

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun all(context: Context): List<UnifiedKeyboardLayout> {
        val raw = prefs(context).getString(DATA, "[]") ?: "[]"
        return decodeList(raw)
    }

    fun get(context: Context, id: String): UnifiedKeyboardLayout? =
        all(context).firstOrNull { it.id == id }

    fun active(context: Context): UnifiedKeyboardLayout? {
        val id = prefs(context).getString(ACTIVE, null) ?: return null
        return get(context, id)
    }

    fun clearActive(context: Context) {
        prefs(context).edit().remove(ACTIVE).apply()
    }

    fun setActive(context: Context, id: String): Boolean {
        if (get(context, id) == null) return false
        return prefs(context).edit().putString(ACTIVE, id).commit()
    }

    fun save(context: Context, layout: UnifiedKeyboardLayout): Boolean {
        if (layout.builtIn || !layout.isStructurallyValid()) return false
        val current = all(context).toMutableList()
        val index = current.indexOfFirst { it.id == layout.id }
        if (index < 0 && current.size >= MAX_LAYOUTS) return false
        if (index >= 0) current[index] = layout else current.add(layout)
        val encoded = encodeList(current)
        if (encoded.length > MAX_JSON_CHARS) return false
        return prefs(context).edit().putString(DATA, encoded).commit()
    }

    fun rename(context: Context, id: String, name: String): UnifiedKeyboardLayout? {
        val current = get(context, id) ?: return null
        val clean = name.trim().take(80)
        if (clean.isBlank()) return null
        val updated = current.copy(name = clean)
        return updated.takeIf { save(context, it) }
    }

    fun duplicate(context: Context, source: UnifiedKeyboardLayout, name: String = source.name + " (Copy)"): UnifiedKeyboardLayout? {
        val copy = source.copy(
            id = UUID.randomUUID().toString(),
            name = name.trim().take(80).ifBlank { "My Layout" },
            builtIn = false,
            layers = source.layers.map { layer ->
                layer.copy(rows = layer.rows.map { row -> row.map { key -> key.copy(id = UUID.randomUUID().toString()) } })
            }
        )
        return copy.takeIf { save(context, it) }
    }

    fun createBlank(context: Context, name: String = "My Layout"): UnifiedKeyboardLayout? {
        val layer = UnifiedKeyboardLayer(
            id = "base",
            name = "Main",
            rows = listOf(emptyList())
        )
        val layout = UnifiedKeyboardLayout(
            id = UUID.randomUUID().toString(),
            name = name.trim().take(80).ifBlank { "My Layout" },
            formFactor = KeyboardFormFactor.UNIVERSAL,
            layers = listOf(layer),
            defaultLayerId = layer.id
        )
        return layout.takeIf { save(context, it) }
    }

    fun delete(context: Context, id: String): Boolean {
        val current = all(context)
        val next = current.filterNot { it.id == id }
        if (next.size == current.size) return false
        val editor = prefs(context).edit().putString(DATA, encodeList(next))
        if (prefs(context).getString(ACTIVE, null) == id) {
            if (next.isEmpty()) editor.remove(ACTIVE)
            else editor.putString(ACTIVE, next.first().id)
        }
        return editor.commit()
    }

    fun exportJson(layout: UnifiedKeyboardLayout): String =
        JSONObject()
            .put("app", "KeyCraft")
            .put("format", "UNIFIED_KEYBOARD_LAYOUT")
            .put("version", 1)
            .put("layout", encodeLayout(layout))
            .toString(2)

    fun importJson(context: Context, raw: String): UnifiedKeyboardLayout? {
        if (raw.length !in 2..MAX_JSON_CHARS) return null
        return runCatching {
            val root = JSONObject(raw)
            require(root.optString("app") == "KeyCraft")
            require(root.optString("format") == "UNIFIED_KEYBOARD_LAYOUT")
            require(root.optInt("version") == 1)
            val incoming = decodeLayout(root.getJSONObject("layout")) ?: return null
            val imported = incoming.copy(
                id = UUID.randomUUID().toString(),
                name = incoming.name.take(72) + " (Imported)",
                formFactor = KeyboardFormFactor.UNIVERSAL,
                builtIn = false
            )
            imported.takeIf { save(context, it) }
        }.getOrNull()
    }

    fun exportLayoutsJson(layouts: List<UnifiedKeyboardLayout>): String {
        val array = JSONArray()
        layouts.forEach { array.put(encodeLayout(it)) }
        return JSONObject().put("app", "KeyCraft")
            .put("format", "UNIFIED_KEYBOARD_LAYOUTS").put("version", 1)
            .put("layouts", array).toString(2)
    }

    fun importLayoutsJson(context: Context, raw: String): List<UnifiedKeyboardLayout>? {
        if (raw.length !in 2..MAX_JSON_CHARS) return null
        return runCatching {
            val root = JSONObject(raw)
            require(root.optString("app") == "KeyCraft" && root.optInt("version") == 1)
            val incoming = when (root.optString("format")) {
                "UNIFIED_KEYBOARD_LAYOUT" ->
                    listOfNotNull(decodeLayout(root.optJSONObject("layout") ?: return null))
                "UNIFIED_KEYBOARD_LAYOUTS" -> {
                    val array = root.optJSONArray("layouts") ?: return null
                    require(array.length() in 1..256)
                    buildList {
                        for (index in 0 until array.length()) {
                            val item = array.optJSONObject(index) ?: return null
                            add(decodeLayout(item) ?: return null)
                        }
                    }
                }
                else -> return null
            }
            val imported = incoming.mapIndexed { index, layout ->
                val suffix = if (incoming.size == 1) " (Imported)" else " (Imported " + (index + 1) + ")"
                layout.copy(
                    id = UUID.randomUUID().toString(),
                    name = (layout.name.take(80 - suffix.length) + suffix).take(80),
                    formFactor = KeyboardFormFactor.UNIVERSAL,
                    builtIn = false
                )
            }
            val combined = all(context) + imported
            require(combined.size <= MAX_LAYOUTS)
            val encoded = encodeList(combined)
            require(encoded.length <= MAX_JSON_CHARS)
            if (!prefs(context).edit().putString(DATA, encoded).commit()) return null
            imported
        }.getOrNull()
    }

    private fun encodeList(layouts: List<UnifiedKeyboardLayout>): String {
        val array = JSONArray()
        layouts.forEach { array.put(encodeLayout(it)) }
        return array.toString()
    }

    private fun decodeList(raw: String): List<UnifiedKeyboardLayout> = runCatching {
        if (raw.length > MAX_JSON_CHARS) return emptyList()
        val array = JSONArray(raw)
        val seenIds = mutableSetOf<String>()
        buildList {
            for (index in 0 until array.length()) {
                val layout = decodeLayout(array.optJSONObject(index) ?: continue) ?: continue
                if (!layout.builtIn && seenIds.add(layout.id)) add(layout)
                if (size >= MAX_LAYOUTS) break
            }
        }
    }.getOrElse { emptyList() }

    private fun encodeLayout(layout: UnifiedKeyboardLayout): JSONObject {
        val layers = JSONArray()
        layout.layers.forEach { layer ->
            val rows = JSONArray()
            layer.rows.forEach { row ->
                val keys = JSONArray()
                row.forEach { key ->
                    val directions = JSONObject()
                    key.directionalOutputs.forEach { (direction, output) ->
                        directions.put(direction.wireName, LegacyKeyOutputCodec.encode(output))
                    }
                    val item = JSONObject()
                        .put("id", key.id)
                        .put("label", key.label)
                        .put("output", LegacyKeyOutputCodec.encode(key.output))
                        .put("role", key.role.name)
                        .put("width", key.widthWeight.toDouble())
                        .put("height", key.heightWeight.toDouble())
                        .put("directions", directions)
                        .put("directionalEnabled", key.directionalEnabled)
                        .put("repeat", key.repeatPolicy.name)
                        .put("locked", key.locked)
                    key.longPressOutput?.let {
                        item.put("longPress", LegacyKeyOutputCodec.encode(it))
                    }
                    keys.put(item)
                }
                rows.put(keys)
            }
            layers.put(
                JSONObject()
                    .put("id", layer.id)
                    .put("name", layer.name)
                    .put("rows", rows)
                    .put("rowWidthWeights", JSONArray().apply { layer.rowWidthWeights.forEach { put(it.toDouble()) } })
                    .put("rowHeightWeights", JSONArray().apply { layer.rowHeightWeights.forEach { put(it.toDouble()) } })
            )
        }
        return JSONObject()
            .put("id", layout.id)
            .put("name", layout.name)
            .put("formFactor", layout.formFactor.name)
            .put("defaultLayerId", layout.defaultLayerId)
            .put("languageTag", layout.languageTag ?: JSONObject.NULL)
            .put("builtIn", layout.builtIn)
            .put("mainLabelSizeSp", layout.mainLabelSizeSp.toDouble())
            .put("cornerLabelSizeSp", layout.cornerLabelSizeSp.toDouble())
            .put("directionalLabelGapDp", layout.directionalLabelGapDp.toDouble())
            .put("keyColor", layout.keyColor)
            .put("mainLabelColor", layout.mainLabelColor)
            .put("cornerLabelColor", layout.cornerLabelColor)
            .put("layers", layers)
    }

    private fun decodeLayout(item: JSONObject): UnifiedKeyboardLayout? = runCatching {
        val id = item.optString("id").takeIf { it.isNotBlank() } ?: return null
        val name = item.optString("name").takeIf { it.isNotBlank() } ?: return null
        val layersJson = item.optJSONArray("layers") ?: return null
        if (layersJson.length() !in 1..16) return null
        val layers = mutableListOf<UnifiedKeyboardLayer>()
        for (layerIndex in 0 until layersJson.length()) {
            val layerJson = layersJson.optJSONObject(layerIndex) ?: return null
            val layerId = layerJson.optString("id")
            val layerName = layerJson.optString("name")
            val rowsJson = layerJson.optJSONArray("rows") ?: return null
            if (rowsJson.length() > 128) return null
            val rows = mutableListOf<List<UnifiedKey>>()
            for (rowIndex in 0 until rowsJson.length()) {
                val keysJson = rowsJson.optJSONArray(rowIndex) ?: return null
                if (keysJson.length() > 128) return null
                val keys = mutableListOf<UnifiedKey>()
                for (keyIndex in 0 until keysJson.length()) {
                    val keyJson = keysJson.optJSONObject(keyIndex) ?: return null
                    val directionsJson = keyJson.optJSONObject("directions") ?: JSONObject()
                    val directions = mutableMapOf<UnifiedSwipeDirection, KeyOutput>()
                    directionsJson.keys().forEach { rawDirection ->
                        val direction = UnifiedSwipeDirection.fromWireName(rawDirection) ?: return@forEach
                        directions[direction] = LegacyKeyOutputCodec.decode(directionsJson.optString(rawDirection))
                    }
                    val role = runCatching {
                        UnifiedKeyRole.valueOf(keyJson.optString("role", "CHARACTER"))
                    }.getOrDefault(UnifiedKeyRole.CHARACTER)
                    val repeat = runCatching {
                        KeyRepeatPolicy.valueOf(keyJson.optString("repeat", "DELAYED_REPEAT"))
                    }.getOrDefault(KeyRepeatPolicy.DELAYED_REPEAT)
                    val longPress = keyJson.optString("longPress").takeIf {
                        it.isNotBlank() && it != "null"
                    }?.let(LegacyKeyOutputCodec::decode)
                    keys.add(
                        UnifiedKey(
                            id = keyJson.optString("id"),
                            label = keyJson.optString("label"),
                            output = LegacyKeyOutputCodec.decode(keyJson.optString("output")),
                            role = role,
                            widthWeight = keyJson.optDouble("width", 1.0).toFloat(),
                            heightWeight = keyJson.optDouble("height", 1.0).toFloat(),
                            directionalOutputs = directions,
                            directionalEnabled = keyJson.optBoolean("directionalEnabled", true),
                            longPressOutput = longPress,
                            repeatPolicy = repeat,
                            locked = keyJson.optBoolean("locked", false)
                        )
                    )
                }
                rows.add(keys)
            }
            val rowWidthsJson = layerJson.optJSONArray("rowWidthWeights")
            val rowHeightsJson = layerJson.optJSONArray("rowHeightWeights")
            val rowWidths = buildList {
                if (rowWidthsJson != null) for (i in 0 until minOf(rowWidthsJson.length(), rows.size)) add(rowWidthsJson.optDouble(i, 1.0).toFloat())
            }
            val rowHeights = buildList {
                if (rowHeightsJson != null) for (i in 0 until minOf(rowHeightsJson.length(), rows.size)) add(rowHeightsJson.optDouble(i, 1.0).toFloat())
            }
            layers.add(UnifiedKeyboardLayer(layerId, layerName, rows, rowWidths, rowHeights))
        }
        val formFactor = runCatching {
            KeyboardFormFactor.valueOf(item.optString("formFactor", "UNIVERSAL"))
        }.getOrDefault(KeyboardFormFactor.UNIVERSAL)
        val language = item.optString("languageTag").takeIf {
            it.isNotBlank() && it != "null"
        }
        UnifiedKeyboardLayout(
            id = id,
            name = name,
            formFactor = formFactor,
            layers = layers,
            defaultLayerId = item.optString("defaultLayerId"),
            languageTag = language,
            builtIn = item.optBoolean("builtIn", false),
            mainLabelSizeSp = item.optDouble("mainLabelSizeSp", 22.0).toFloat(),
            cornerLabelSizeSp = item.optDouble("cornerLabelSizeSp", 10.0).toFloat(),
            directionalLabelGapDp = item.optDouble("directionalLabelGapDp", 0.0).toFloat(),
            keyColor = item.optInt("keyColor", 0xFF252B43.toInt()),
            mainLabelColor = item.optInt("mainLabelColor", 0xFFF7F7FF.toInt()),
            cornerLabelColor = item.optInt("cornerLabelColor", 0xFFB8C4E8.toInt())
        ).takeIf { it.isStructurallyValid() }
    }.getOrNull()
}
