package com.keycraft.keyboard

import android.content.Context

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
    val gradientEndColor: Int = 0xFF18213A.toInt()
)

object KeyboardThemeStore {
    private const val PREFS = "keycraft_keyboard_theme"

    val presets = listOf(
        KeyboardThemeConfig(
            name = "Midnight Violet",
            backgroundColor = 0xFF0B0E1B.toInt(),
            keyColor = 0xFF252B43.toInt(),
            accentColor = 0xFF713DE3.toInt(),
            textColor = 0xFFF7F7FF.toInt(),
            secondaryTextColor = 0xFFD7DDF2.toInt()
        ),
        KeyboardThemeConfig(
            name = "AMOLED Black",
            backgroundColor = 0xFF000000.toInt(),
            keyColor = 0xFF171717.toInt(),
            accentColor = 0xFF484848.toInt(),
            textColor = 0xFFFFFFFF.toInt(),
            secondaryTextColor = 0xFFBDBDBD.toInt()
        ),
        KeyboardThemeConfig(
            name = "Ocean Blue",
            backgroundColor = 0xFF071725.toInt(),
            keyColor = 0xFF12334B.toInt(),
            accentColor = 0xFF087EAD.toInt(),
            textColor = 0xFFEAF8FF.toInt(),
            secondaryTextColor = 0xFF9EDDF5.toInt()
        ),
        KeyboardThemeConfig(
            name = "Emerald",
            backgroundColor = 0xFF071A16.toInt(),
            keyColor = 0xFF123B30.toInt(),
            accentColor = 0xFF16866A.toInt(),
            textColor = 0xFFF0FFF8.toInt(),
            secondaryTextColor = 0xFFA8E4CE.toInt()
        ),
        KeyboardThemeConfig(
            name = "Light",
            backgroundColor = 0xFFE7EAF0.toInt(),
            keyColor = 0xFFFFFFFF.toInt(),
            accentColor = 0xFF5266D8.toInt(),
            textColor = 0xFF182033.toInt(),
            secondaryTextColor = 0xFF586174.toInt(),
            borderColor = 0xFFD0D5DF.toInt(),
            borderWidthDp = 0.7f
        ),
        KeyboardThemeConfig(
            name = "Sunset Gradient",
            backgroundColor = 0xFF1A1025.toInt(),
            keyColor = 0xFF382044.toInt(),
            accentColor = 0xFFE45B86.toInt(),
            textColor = 0xFFFFF6FA.toInt(),
            secondaryTextColor = 0xFFF2BBD0.toInt(),
            gradientEnabled = true,
            gradientEndColor = 0xFF102B48.toInt()
        )
    )

    fun load(context: Context): KeyboardThemeConfig {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val fallback = presets.first()
        return KeyboardThemeConfig(
            name = p.getString("name", fallback.name) ?: fallback.name,
            backgroundColor = p.getInt("background", fallback.backgroundColor),
            keyColor = p.getInt("key", fallback.keyColor),
            accentColor = p.getInt("accent", fallback.accentColor),
            textColor = p.getInt("text", fallback.textColor),
            secondaryTextColor = p.getInt("secondary", fallback.secondaryTextColor),
            borderColor = p.getInt("border", fallback.borderColor),
            cornerRadiusDp = p.getFloat("radius", fallback.cornerRadiusDp).coerceIn(0f, 24f),
            keySpacingDp = p.getFloat("spacing", fallback.keySpacingDp).coerceIn(0f, 12f),
            borderWidthDp = p.getFloat("border_width", fallback.borderWidthDp).coerceIn(0f, 4f),
            gradientEnabled = p.getBoolean("gradient", fallback.gradientEnabled),
            gradientEndColor = p.getInt("gradient_end", fallback.gradientEndColor)
        )
    }

    fun save(context: Context, theme: KeyboardThemeConfig) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString("name", theme.name)
            .putInt("background", theme.backgroundColor)
            .putInt("key", theme.keyColor)
            .putInt("accent", theme.accentColor)
            .putInt("text", theme.textColor)
            .putInt("secondary", theme.secondaryTextColor)
            .putInt("border", theme.borderColor)
            .putFloat("radius", theme.cornerRadiusDp.coerceIn(0f, 24f))
            .putFloat("spacing", theme.keySpacingDp.coerceIn(0f, 12f))
            .putFloat("border_width", theme.borderWidthDp.coerceIn(0f, 4f))
            .putBoolean("gradient", theme.gradientEnabled)
            .putInt("gradient_end", theme.gradientEndColor)
            .apply()
    }

    fun applyPreset(context: Context, preset: KeyboardThemeConfig) = save(context, preset)
}
