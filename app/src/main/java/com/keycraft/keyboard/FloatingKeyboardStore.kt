package com.keycraft.keyboard

import android.content.Context

data class FloatingKeyboardConfig(
    val enabled: Boolean = false,
    val widthPercent: Int = 82,
    val heightPercent: Int = 100,
    val x: Int = 12,
    val y: Int = 220
)

object FloatingKeyboardStore {
    private const val PREFS = "keycraft_floating_keyboard"
    fun load(context: Context): FloatingKeyboardConfig {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return FloatingKeyboardConfig(
            enabled = p.getBoolean("enabled", false),
            widthPercent = p.getInt("width_percent", 82).coerceIn(60, 100),
            heightPercent = p.getInt("height_percent", 100).coerceIn(70, 150),
            x = p.getInt("x", 12).coerceAtLeast(0),
            y = p.getInt("y", 220).coerceAtLeast(0)
        )
    }
    fun save(context: Context, config: FloatingKeyboardConfig) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putBoolean("enabled", config.enabled)
            .putInt("width_percent", config.widthPercent.coerceIn(60, 100))
            .putInt("height_percent", config.heightPercent.coerceIn(70, 150))
            .putInt("x", config.x.coerceAtLeast(0))
            .putInt("y", config.y.coerceAtLeast(0))
            .apply()
    }
    /**
     * Keep the floating window and the custom View on one shared height
     * calculation. This prevents the window from clipping the PC keyboard
     * when its full layout is taller than the standard letter keyboard.
     */
    fun keyboardHeightDp(context: Context, floating: Boolean): Int {
        val metrics = context.resources.displayMetrics
        val landscape = metrics.widthPixels > metrics.heightPixels
        val preset = LayoutStore.getActive(context).preset
        val pcMode = if (preset == "PC Full") PcKeyboardStore.load(context).activeMode else "FULL"
        val baseHeight = when {
            preset == "PC Full" && pcMode != "FULL" -> if (landscape) 285 else 340
            preset == "PC Full" -> if (landscape) 390 else if (floating) 540 else 520
            floating -> 310
            else -> 270
        }
        val percent = if (floating) load(context).heightPercent else 100
        return (baseHeight * percent / 100f).toInt().coerceAtLeast(1)
    }

}
