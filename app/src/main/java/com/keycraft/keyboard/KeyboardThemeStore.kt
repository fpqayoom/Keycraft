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
    val backgroundImageUri: String = ""
)

object KeyboardThemeStore {
    private const val PREFS = "keycraft_keyboard_theme"
    private const val ACTIVE = "active_theme"
    private const val COLLECTION = "saved_themes"

    val presets = listOf(
        KeyboardThemeConfig(name="Midnight Violet"),
        KeyboardThemeConfig(name="AMOLED Black", backgroundColor=0xFF000000.toInt(),
            keyColor=0xFF171717.toInt(), accentColor=0xFF484848.toInt(),
            textColor=0xFFFFFFFF.toInt(), secondaryTextColor=0xFFBDBDBD.toInt()),
        KeyboardThemeConfig(name="Ocean Blue", backgroundColor=0xFF071725.toInt(),
            keyColor=0xFF12334B.toInt(), accentColor=0xFF087EAD.toInt(),
            textColor=0xFFEAF8FF.toInt(), secondaryTextColor=0xFF9EDDF5.toInt()),
        KeyboardThemeConfig(name="Emerald", backgroundColor=0xFF071A16.toInt(),
            keyColor=0xFF123B30.toInt(), accentColor=0xFF16866A.toInt(),
            textColor=0xFFF0FFF8.toInt(), secondaryTextColor=0xFFA8E4CE.toInt()),
        KeyboardThemeConfig(name="Light", backgroundColor=0xFFE7EAF0.toInt(),
            keyColor=0xFFFFFFFF.toInt(), accentColor=0xFF5266D8.toInt(),
            textColor=0xFF182033.toInt(), secondaryTextColor=0xFF586174.toInt(),
            borderColor=0xFFD0D5DF.toInt(), borderWidthDp=0.7f),
        KeyboardThemeConfig(name="Sunset Gradient", backgroundColor=0xFF1A1025.toInt(),
            keyColor=0xFF382044.toInt(), accentColor=0xFFE45B86.toInt(),
            textColor=0xFFFFF6FA.toInt(), secondaryTextColor=0xFFF2BBD0.toInt(),
            gradientEnabled=true, gradientEndColor=0xFF102B48.toInt())
    )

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
                backgroundImageUri=p.getString("background_image","")?:""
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
            backgroundImageUri=o.optString("backgroundImageUri","")
        )
    }.getOrNull()
}
