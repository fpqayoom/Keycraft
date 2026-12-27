package com.keycraft.keyboard

import android.content.Context

data class SplitKeyboardConfig(
    val enabled: Boolean = false,
    val centerGapDp: Int = 28
)

object SplitKeyboardStore {
    private const val PREFS = "keycraft_split_keyboard"
    fun load(context: Context): SplitKeyboardConfig {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return SplitKeyboardConfig(
            enabled = prefs.getBoolean("enabled", false),
            centerGapDp = prefs.getInt("center_gap_dp", 28).coerceIn(12, 72)
        )
    }
    fun save(context: Context, config: SplitKeyboardConfig) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putBoolean("enabled", config.enabled)
            .putInt("center_gap_dp", config.centerGapDp.coerceIn(12, 72))
            .apply()
    }
}
