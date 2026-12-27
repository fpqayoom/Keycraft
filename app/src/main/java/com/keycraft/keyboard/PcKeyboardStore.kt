package com.keycraft.keyboard

import android.content.Context

data class PcKeyboardConfig(
    val keySizePercent: Int = 100,
    val showFunctionRow: Boolean = true,
    val showNavigationCluster: Boolean = true,
    val showNumpad: Boolean = true,
    val compactLabels: Boolean = true
)

object PcKeyboardStore {
    private const val PREFS = "keycraft_pc_keyboard"
    fun load(context: Context): PcKeyboardConfig {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return PcKeyboardConfig(
            keySizePercent = p.getInt("key_size", 100).coerceIn(75, 125),
            showFunctionRow = p.getBoolean("function_row", true),
            showNavigationCluster = p.getBoolean("navigation", true),
            showNumpad = p.getBoolean("numpad", true),
            compactLabels = p.getBoolean("compact_labels", true)
        )
    }
    fun save(context: Context, config: PcKeyboardConfig) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putInt("key_size", config.keySizePercent.coerceIn(75, 125))
            .putBoolean("function_row", config.showFunctionRow)
            .putBoolean("navigation", config.showNavigationCluster)
            .putBoolean("numpad", config.showNumpad)
            .putBoolean("compact_labels", config.compactLabels)
            .apply()
    }
}
