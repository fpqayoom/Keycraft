package com.keycraft.keyboard

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class KeyboardThemeConfig(
    val name: String = "Midnight Violet",
    val backgroundColor: Int = 0xFF0B0E1B.toInt(),
    val keyColor: Int = 0xFF252B43.toInt(),
    val accentColor: Int = 0xFF713DE3.toInt(),
    val textColor: Int = 0xFFF7F7FF.toInt(),
    val secondaryTextColor: Int = 0xFFD7DDF2.toInt(),
    val borderColor: Int = 0x00000000,
    val cornerRadiusDp: Float = 9f,
    val keySpacingDp: Float = 5f,
    val borderWidthDp: Float = 0f,
    val gradientEnabled: Boolean = false,
    val gradientEndColor: Int = 0xFF18213A.toInt(),
    val backgroundImageUri: String = "",
    val gradientColors: List<Int> = emptyList(),
    val gradientAngle: Float = 90f,
    val specialKeyColor: Int = 0,
    val functionKeyColor: Int = 0,
    val pressedKeyColor: Int = 0,
    val suggestionBackgroundColor: Int = 0,
    val suggestionTextColor: Int = 0,
    val keyGradientEnabled: Boolean = false,
    val keyGradientEndColor: Int = 0,
    val keyShadowEnabled: Boolean = false,
    val keyShadowColor: Int = 0x66000000
)

object KeyboardThemeStore {
    private const val PREFS = "keycraft_keyboard_theme"
    private const val ACTIVE = "active_theme"
    private const val COLLECTION = "saved_themes"

    private fun preset(
        name: String, background: Long, key: Long, accent: Long,
        text: Long = 0xFFF7F7FF, secondary: Long = 0xFFD7DDF2,
        gradient: Boolean = false, end: Long = background
    ) = KeyboardThemeConfig(
        name = name, backgroundColor = background.toInt(), keyColor = key.toInt(),
        accentColor = accent.toInt(), textColor = text.toInt(),
        secondaryTextColor = secondary.toInt(), gradientEnabled = gradient,
        gradientEndColor = end.toInt()
    )

    val presetCollections: Map<String, List<KeyboardThemeConfig>> = linkedMapOf(
        "Midnight" to listOf(
            KeyboardThemeConfig(name="Midnight Violet", backgroundColor=0xFF0B0E1B.toInt(), keyColor=0xFF252B43.toInt(), accentColor=0xFF713DE3.toInt(), textColor=0xFFF7F7FF.toInt(), secondaryTextColor=0xFFA9B0CC.toInt(), cornerRadiusDp=10f),
            KeyboardThemeConfig(name="AMOLED Mint", backgroundColor=0xFF000000.toInt(), keyColor=0xFF111314.toInt(), accentColor=0xFF2EE6A6.toInt(), textColor=0xFFF2FFF9.toInt(), secondaryTextColor=0xFF6FD9B0.toInt(), cornerRadiusDp=12f),
            KeyboardThemeConfig(name="Graphite Outline", backgroundColor=0xFF121316.toInt(), keyColor=0xFF121316.toInt(), accentColor=0xFFE8E8EA.toInt(), textColor=0xFFF4F4F5.toInt(), secondaryTextColor=0xFF9A9CA3.toInt(), cornerRadiusDp=8f, borderColor=0xFF3A3D45.toInt(), borderWidthDp=1.2f)
        ),
        "Light" to listOf(
            KeyboardThemeConfig(name="Paper", backgroundColor=0xFFECEEF3.toInt(), keyColor=0xFFFFFFFF.toInt(), accentColor=0xFF3B5BDB.toInt(), textColor=0xFF16181D.toInt(), secondaryTextColor=0xFF6B7080.toInt(), cornerRadiusDp=10f, keyShadowEnabled=true, keyShadowColor=0x33000000),
            KeyboardThemeConfig(name="Sand", backgroundColor=0xFFEFE6D8.toInt(), keyColor=0xFFFBF6EC.toInt(), accentColor=0xFFB45309.toInt(), textColor=0xFF3B2F22.toInt(), secondaryTextColor=0xFF8A7560.toInt(), cornerRadiusDp=16f, keyShadowEnabled=true, keyShadowColor=0x33000000),
            KeyboardThemeConfig(name="Sky", backgroundColor=0xFFDCEBFA.toInt(), keyColor=0xFFF7FBFF.toInt(), accentColor=0xFF0369A1.toInt(), textColor=0xFF0B2540.toInt(), secondaryTextColor=0xFF4A6B8A.toInt(), cornerRadiusDp=22f)
        ),
        "Gradient" to listOf(
            KeyboardThemeConfig(name="Aurora", backgroundColor=0xFF0E1630.toInt(), keyColor=0x33FFFFFF.toInt(), accentColor=0xFF5EEAD4.toInt(), textColor=0xFFFFFFFF.toInt(), secondaryTextColor=0xFFB8FFF0.toInt(), cornerRadiusDp=14f, gradientEnabled=true, gradientEndColor=0xFF3B2167.toInt(), gradientColors=listOf(0xFF0E1630.toInt(), 0xFF1B4B5A.toInt(), 0xFF3B2167.toInt()), gradientAngle=55f),
            KeyboardThemeConfig(name="Dusk", backgroundColor=0xFF2A1650.toInt(), keyColor=0x40000000.toInt(), accentColor=0xFFFF8FA3.toInt(), textColor=0xFFFFF4F1.toInt(), secondaryTextColor=0xFFFFC2B4.toInt(), cornerRadiusDp=18f, gradientEnabled=true, gradientEndColor=0xFFE0785A.toInt(), gradientColors=listOf(0xFF2A1650.toInt(), 0xFF8E3563.toInt(), 0xFFE0785A.toInt()), gradientAngle=55f),
            KeyboardThemeConfig(name="Ocean Glass", backgroundColor=0xFF062B45.toInt(), keyColor=0x2EFFFFFF.toInt(), accentColor=0xFF7DD3FC.toInt(), textColor=0xFFF0FAFF.toInt(), secondaryTextColor=0xFFBAE6FD.toInt(), cornerRadiusDp=12f, gradientEnabled=true, gradientEndColor=0xFF0E7490.toInt(), gradientColors=listOf(0xFF062B45.toInt(), 0xFF0E7490.toInt()), gradientAngle=55f)
        ),
        "Bold" to listOf(
            KeyboardThemeConfig(name="Terminal", backgroundColor=0xFF030805.toInt(), keyColor=0xFF0C1710.toInt(), accentColor=0xFF39FF88.toInt(), textColor=0xFF7CFFB2.toInt(), secondaryTextColor=0xFF3FAE76.toInt(), cornerRadiusDp=4f, borderColor=0xFF1F6B45.toInt(), borderWidthDp=1.2f),
            KeyboardThemeConfig(name="Candy", backgroundColor=0xFFFF6FB5.toInt(), keyColor=0xFFFFF0F7.toInt(), accentColor=0xFF7C3AED.toInt(), textColor=0xFF4A1043.toInt(), secondaryTextColor=0xFFA23C78.toInt(), cornerRadiusDp=24f, keyShadowEnabled=true, keyShadowColor=0x33000000),
            KeyboardThemeConfig(name="Mono Contrast", backgroundColor=0xFF000000.toInt(), keyColor=0xFFFFFFFF.toInt(), accentColor=0xFFFFD400.toInt(), textColor=0xFF000000.toInt(), secondaryTextColor=0xFF333333.toInt(), cornerRadiusDp=6f)
        )
    )

    val presets: List<KeyboardThemeConfig> = presetCollections.values.flatten()
    val presetCollectionNames: List<String> = presetCollections.keys.toList()

    private const val FAVORITES = "favorite_preset_names"

    fun favoritePresetNames(context: Context): Set<String> =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getStringSet(FAVORITES, emptySet())?.toSet() ?: emptySet()

    fun setPresetFavorite(context: Context, name: String, favorite: Boolean) {
        val favorites = favoritePresetNames(context).toMutableSet()
        if (favorite) favorites.add(name) else favorites.remove(name)
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putStringSet(FAVORITES, favorites).apply()
    }

    fun duplicateTheme(context: Context, source: KeyboardThemeConfig, requestedName: String): KeyboardThemeConfig {
        val base = requestedName.trim().take(40).ifBlank { "My Theme" }
        val existing = savedThemes(context).map { it.name.lowercase() }.toMutableSet()
        var candidate = base
        var index = 2
        while (candidate.lowercase() in existing) {
            val suffix = " ($index)"
            candidate = base.take((40 - suffix.length).coerceAtLeast(1)) + suffix
            index++
        }
        return source.copy(name = candidate, backgroundImageUri = "").also {
            saveToCollection(context, it)
        }
    }

    fun load(context: Context): KeyboardThemeConfig {
        val p=context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val d=presets.first()
        return runCatching {
            KeyboardThemeConfig(
                name=p.getString("name",d.name)?:d.name,
                backgroundColor=p.getInt("background",d.backgroundColor),
                keyColor=p.getInt("key",d.keyColor), accentColor=p.getInt("accent",d.accentColor),
                textColor=p.getInt("text",d.textColor), secondaryTextColor=p.getInt("secondary",d.secondaryTextColor),
                borderColor=p.getInt("border",d.borderColor),
                cornerRadiusDp=p.getFloat("radius",d.cornerRadiusDp).coerceIn(0f,24f),
                keySpacingDp=p.getFloat("spacing",d.keySpacingDp).coerceIn(0f,12f),
                borderWidthDp=p.getFloat("border_width",d.borderWidthDp).coerceIn(0f,4f),
                gradientEnabled=p.getBoolean("gradient",d.gradientEnabled),
                gradientEndColor=p.getInt("gradient_end",d.gradientEndColor),
                backgroundImageUri=p.getString("background_image","")?:"",
                gradientColors=runCatching { JSONArray(p.getString("gradient_colors","[]") ?: "[]").let { a -> (0 until a.length()).map { a.getInt(it) }.take(8) } }.getOrDefault(emptyList()),
                gradientAngle=p.getFloat("gradient_angle",90f).coerceIn(0f,360f),
                specialKeyColor=p.getInt("special_key",0),
                functionKeyColor=p.getInt("function_key",0),
                pressedKeyColor=p.getInt("pressed_key",0),
                suggestionBackgroundColor=p.getInt("suggestion_bg",0),
                suggestionTextColor=p.getInt("suggestion_text",0),
                keyGradientEnabled=p.getBoolean("key_gradient",false),
                keyGradientEndColor=p.getInt("key_gradient_end",0),
                keyShadowEnabled=p.getBoolean("key_shadow",false),
                keyShadowColor=p.getInt("key_shadow_color",0x66000000)
            )
        }.getOrDefault(d)
    }

    fun save(context: Context, theme: KeyboardThemeConfig) {
        context.getSharedPreferences(PREFS,Context.MODE_PRIVATE).edit().also {
            putTheme(it, theme)
            it.apply()
        }
    }

    private fun putTheme(editor: android.content.SharedPreferences.Editor, theme: KeyboardThemeConfig) {
        editor.putString("name",theme.name).putInt("background",theme.backgroundColor)
            .putInt("key",theme.keyColor).putInt("accent",theme.accentColor)
            .putInt("text",theme.textColor).putInt("secondary",theme.secondaryTextColor)
            .putInt("border",theme.borderColor).putFloat("radius",theme.cornerRadiusDp.coerceIn(0f,24f))
            .putFloat("spacing",theme.keySpacingDp.coerceIn(0f,12f))
            .putFloat("border_width",theme.borderWidthDp.coerceIn(0f,4f))
            .putBoolean("gradient",theme.gradientEnabled).putInt("gradient_end",theme.gradientEndColor)
            .putString("background_image",theme.backgroundImageUri)
            .putString("gradient_colors",JSONArray().also { a -> theme.gradientColors.take(8).forEach(a::put) }.toString())
            .putFloat("gradient_angle",theme.gradientAngle.coerceIn(0f,360f))
            .putInt("special_key",theme.specialKeyColor).putInt("function_key",theme.functionKeyColor)
            .putInt("pressed_key",theme.pressedKeyColor).putInt("suggestion_bg",theme.suggestionBackgroundColor)
            .putInt("suggestion_text",theme.suggestionTextColor).putBoolean("key_gradient",theme.keyGradientEnabled)
            .putInt("key_gradient_end",theme.keyGradientEndColor).putBoolean("key_shadow",theme.keyShadowEnabled)
            .putInt("key_shadow_color",theme.keyShadowColor)
    }

    fun applyPreset(context: Context, preset: KeyboardThemeConfig) = save(context,preset)

    fun saveToCollection(context: Context, theme: KeyboardThemeConfig) {
        if (!savedCollectionIsValid(context)) return
        val all=savedThemes(context).filterNot { it.name.equals(theme.name,true) }.toMutableList()
        all.add(0,theme)
        val array=JSONArray()
        all.take(30).forEach { array.put(toJson(it)) }
        context.getSharedPreferences(PREFS,Context.MODE_PRIVATE).edit()
            .putString(COLLECTION,array.toString()).commit()
    }

    fun savedThemes(context: Context): List<KeyboardThemeConfig> = runCatching {
        val raw=context.getSharedPreferences(PREFS,Context.MODE_PRIVATE).getString(COLLECTION,"[]") ?: "[]"
        val array=JSONArray(raw)
        (0 until array.length()).mapNotNull { fromJson(array.optJSONObject(it) ?: return@mapNotNull null) }
    }.getOrDefault(emptyList())

    fun deleteSaved(context: Context, name: String) {
        if (!savedCollectionIsValid(context)) return
        val array=JSONArray()
        savedThemes(context).filterNot { it.name==name }.forEach { array.put(toJson(it)) }
        context.getSharedPreferences(PREFS,Context.MODE_PRIVATE).edit().putString(COLLECTION,array.toString()).apply()
    }

    fun exportJson(context: Context, current: KeyboardThemeConfig): String {
        val root=JSONObject()
        root.put("format","keycraft-theme-pack")
        root.put("version",1)
        root.put("active",toJson(current))
        val themes=JSONArray()
        savedThemes(context).forEach { themes.put(toJson(it)) }
        root.put("themes",themes)
        return root.toString(2)
    }

    fun importJson(context: Context, raw: String): KeyboardThemeConfig {
        require(savedCollectionIsValid(context)) { "Your saved theme collection is damaged. It was left unchanged." }
        require(raw.length in 2..512_000) { "Theme pack is too large or empty." }
        val root=JSONObject(raw)
        require(root.optString("format")=="keycraft-theme-pack" && root.optInt("version") == 1) {
            "This KeyCraft theme pack version is not supported."
        }
        val activeSource=fromJson(root.getJSONObject("active")) ?: error("Theme data is invalid.")
        val active=activeSource.copy(backgroundImageUri="")
        val imported=root.optJSONArray("themes") ?: JSONArray()
        require(imported.length() <= 30) { "Theme pack contains too many saved themes." }

        val validated=mutableListOf<KeyboardThemeConfig>()
        for (i in 0 until imported.length()) {
            val item=imported.optJSONObject(i) ?: error("Theme entry is invalid.")
            val theme=fromJson(item) ?: error("Theme entry is invalid.")
            require(theme.name.isNotBlank()) { "Theme name is missing." }
            validated.add(theme.copy(backgroundImageUri=""))
        }

        val collection=savedThemes(context).toMutableList()
        val usedNames=collection.map { it.name.lowercase() }.toMutableSet()
        for (source in validated) {
            if (collection.size >= 30) break
            val base=source.name.trim().take(40)
            var name=base
            var suffix=1
            while (name.lowercase() in usedNames) {
                val tag=if (suffix == 1) " (Imported)" else " (Imported $suffix)"
                name=base.take((40-tag.length).coerceAtLeast(1))+tag
                suffix++
            }
            usedNames.add(name.lowercase())
            collection.add(source.copy(name=name))
        }
        val array=JSONArray()
        collection.take(30).forEach { array.put(toJson(it)) }
        val editor=context.getSharedPreferences(PREFS,Context.MODE_PRIVATE).edit()
            .putString(COLLECTION,array.toString())
        putTheme(editor,active)
        require(editor.commit()) { "Could not save the imported theme pack." }
        return active
    }

    private fun savedCollectionIsValid(context: Context): Boolean = runCatching {
        val raw=context.getSharedPreferences(PREFS,Context.MODE_PRIVATE)
            .getString(COLLECTION,"[]") ?: "[]"
        val array=JSONArray(raw)
        if (array.length() > 30) return false
        val names=mutableSetOf<String>()
        for (i in 0 until array.length()) {
            val item=array.optJSONObject(i) ?: return false
            val theme=fromJson(item) ?: return false
            if (theme.name.isBlank() || !names.add(theme.name.lowercase())) return false
        }
        true
    }.getOrDefault(false)

    private fun toJson(t: KeyboardThemeConfig)=JSONObject().apply {
        put("name",t.name); put("background",t.backgroundColor); put("key",t.keyColor)
        put("accent",t.accentColor); put("text",t.textColor); put("secondary",t.secondaryTextColor)
        put("border",t.borderColor); put("radius",t.cornerRadiusDp); put("spacing",t.keySpacingDp)
        put("borderWidth",t.borderWidthDp); put("gradient",t.gradientEnabled)
        put("gradientEnd",t.gradientEndColor); put("backgroundImageUri",t.backgroundImageUri)
        put("gradientColors",JSONArray().also { a -> t.gradientColors.take(8).forEach(a::put) })
        put("gradientAngle",t.gradientAngle).put("specialKey",t.specialKeyColor)
        put("functionKey",t.functionKeyColor).put("pressedKey",t.pressedKeyColor)
        put("suggestionBackground",t.suggestionBackgroundColor).put("suggestionText",t.suggestionTextColor)
        put("keyGradient",t.keyGradientEnabled).put("keyGradientEnd",t.keyGradientEndColor)
        put("keyShadow",t.keyShadowEnabled).put("keyShadowColor",t.keyShadowColor)
    }

    private fun fromJson(o: JSONObject)=runCatching {
        KeyboardThemeConfig(
            name=o.optString("name","Imported Theme").take(40),
            backgroundColor=o.optInt("background",0xFF0B0E1B.toInt()),
            keyColor=o.optInt("key",0xFF252B43.toInt()), accentColor=o.optInt("accent",0xFF713DE3.toInt()),
            textColor=o.optInt("text",0xFFF7F7FF.toInt()),
            secondaryTextColor=o.optInt("secondary",0xFFD7DDF2.toInt()),
            borderColor=o.optInt("border",0), cornerRadiusDp=o.optDouble("radius",9.0).toFloat().coerceIn(0f,24f),
            keySpacingDp=o.optDouble("spacing",5.0).toFloat().coerceIn(0f,12f),
            borderWidthDp=o.optDouble("borderWidth",0.0).toFloat().coerceIn(0f,4f),
            gradientEnabled=o.optBoolean("gradient",false),
            gradientEndColor=o.optInt("gradientEnd",0xFF18213A.toInt()),
            backgroundImageUri=o.optString("backgroundImageUri",""),
            gradientColors=o.optJSONArray("gradientColors")?.let { a -> (0 until a.length()).map { a.getInt(it) }.take(8) } ?: emptyList(),
            gradientAngle=o.optDouble("gradientAngle",90.0).toFloat().coerceIn(0f,360f),
            specialKeyColor=o.optInt("specialKey",0), functionKeyColor=o.optInt("functionKey",0),
            pressedKeyColor=o.optInt("pressedKey",0), suggestionBackgroundColor=o.optInt("suggestionBackground",0),
            suggestionTextColor=o.optInt("suggestionText",0), keyGradientEnabled=o.optBoolean("keyGradient",false),
            keyGradientEndColor=o.optInt("keyGradientEnd",0), keyShadowEnabled=o.optBoolean("keyShadow",false),
            keyShadowColor=o.optInt("keyShadowColor",0x66000000)
        )
    }.getOrNull()
}
