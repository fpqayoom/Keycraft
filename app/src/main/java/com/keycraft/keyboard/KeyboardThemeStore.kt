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
        "Cyber Neon" to listOf(
            preset("Cyber Violet",0xFF090817,0xFF211A3B,0xFF9B5CFF,secondary=0xFFD8BFFF,gradient=true,end=0xFF172B55),
            preset("Electric Cyan",0xFF06151C,0xFF12323D,0xFF22D3EE,secondary=0xFF9CEFFF,gradient=true,end=0xFF102D4B),
            preset("Neon Pink",0xFF1A0715,0xFF35142C,0xFFFF3D9A,secondary=0xFFFFB8DC,gradient=true,end=0xFF401A53),
            preset("Matrix",0xFF030D08,0xFF10251A,0xFF39FF88,secondary=0xFFA6FFC8),
            preset("Laser",0xFF100719,0xFF29152F,0xFFFF4D6D,secondary=0xFFFFB3C1,gradient=true,end=0xFF24215C)
        ),
        "Aurora" to listOf(
            preset("Northern Lights",0xFF07131D,0xFF16313C,0xFF52E6C2,secondary=0xFFB6FFF0,gradient=true,end=0xFF39215D),
            preset("Aurora Blue",0xFF07152A,0xFF142C4B,0xFF48A8FF,secondary=0xFFB8DEFF,gradient=true,end=0xFF34246A),
            preset("Aurora Green",0xFF061A17,0xFF123A30,0xFF45D6A0,secondary=0xFFB2F7D9,gradient=true,end=0xFF163B55),
            preset("Solar",0xFF21120A,0xFF402719,0xFFFFB347,secondary=0xFFFFE0A8,gradient=true,end=0xFF692C47),
            preset("Nebula",0xFF10091F,0xFF28183F,0xFFB18CFF,secondary=0xFFE0D1FF,gradient=true,end=0xFF173B66)
        ),
        "Dark Premium" to listOf(
            preset("Obsidian",0xFF050608,0xFF17191F,0xFF777F91,secondary=0xFFD0D4DE),
            preset("Midnight",0xFF080D19,0xFF192438,0xFF5578C8,secondary=0xFFB9C9EE),
            preset("Graphite",0xFF15171B,0xFF292D34,0xFF8C96A5,secondary=0xFFD2D7E0),
            preset("Carbon",0xFF0C0E11,0xFF202329,0xFF5D6875,secondary=0xFFB5C0CC),
            preset("Onyx",0xFF09090B,0xFF222126,0xFFB2A6C8,secondary=0xFFE3DDF0)
        ),
        "Glass" to listOf(
            preset("Frosted Glass",0xFF111C2B,0xFF293B50,0xFF78C9E8,secondary=0xFFD1F2FF,gradient=true,end=0xFF34305A),
            preset("Crystal",0xFF101B28,0xFF263B50,0xFF9BD7FF,secondary=0xFFE0F5FF,gradient=true,end=0xFF4A426B),
            preset("Purple Glass",0xFF170F2C,0xFF30204B,0xFFB58AFF,secondary=0xFFE6D5FF,gradient=true,end=0xFF273C63),
            preset("Aqua Glass",0xFF071E25,0xFF153A43,0xFF65E4D2,secondary=0xFFC3FFF5,gradient=true,end=0xFF193D63),
            preset("Smoke",0xFF151820,0xFF303541,0xFF9BA8BA,secondary=0xFFE0E6F0,gradient=true,end=0xFF343044)
        ),
        "Luxury" to listOf(
            preset("Royal Gold",0xFF17120A,0xFF332817,0xFFD6AD55,secondary=0xFFF5DFA8),
            preset("Champagne",0xFF27201B,0xFF44382D,0xFFE2C9A2,secondary=0xFFFFEED8),
            preset("Bronze",0xFF1D130E,0xFF3B261B,0xFFB8794B,secondary=0xFFECC2A0),
            preset("Rose Gold",0xFF211319,0xFF432630,0xFFE6A0AC,secondary=0xFFFFD9DF),
            preset("Black Gold",0xFF090909,0xFF211D14,0xFFC6A04A,secondary=0xFFF1DCA8)
        ),
        "Pastel" to listOf(
            preset("Lavender",0xFF211C32,0xFF3C3457,0xFFC5A8FF,secondary=0xFFEBDDFF),
            preset("Cotton Candy",0xFF2A172A,0xFF49304A,0xFFFF9BCB,secondary=0xFFFFD8EB),
            preset("Mint",0xFF102720,0xFF214238,0xFF8DE0BD,secondary=0xFFD0F8E6),
            preset("Peach",0xFF2B1D19,0xFF4A332C,0xFFFFB89A,secondary=0xFFFFE0D2),
            preset("Soft Sky",0xFF142536,0xFF29445B,0xFF9CCFFF,secondary=0xFFD9ECFF)
        ),
        "Nature" to listOf(
            preset("Forest",0xFF091A13,0xFF18392A,0xFF54A879,secondary=0xFFC1E8D0),
            preset("Ocean",0xFF071B2A,0xFF14384E,0xFF35B7D9,secondary=0xFFB7EDFA),
            preset("Sunset",0xFF24121A,0xFF462331,0xFFFF8A65,secondary=0xFFFFD0B9,gradient=true,end=0xFF51305B),
            preset("Arctic",0xFF101F2A,0xFF263D4B,0xFF8CD8E8,secondary=0xFFDDF8FF),
            preset("Emerald",0xFF071A16,0xFF123B30,0xFF16866A,secondary=0xFFA8E4CE)
        ),
        "Light" to listOf(
            preset("Snow",0xFFF0F3F8,0xFFFFFFFF,0xFF5266D8,0xFF182033,0xFF586174),
            preset("Pearl",0xFFEAE7E4,0xFFFFFCF8,0xFF9A7891,0xFF302A32,0xFF756B75),
            preset("Cloud",0xFFE8EEF5,0xFFF9FBFF,0xFF5794C8,0xFF1D2A38,0xFF617286),
            preset("Ivory",0xFFF1EBDD,0xFFFFFCF2,0xFF987A42,0xFF30291C,0xFF766A53),
            preset("Clean White",0xFFF7F8FA,0xFFFFFFFF,0xFF4D66B3,0xFF171D2A,0xFF5B6475)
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
