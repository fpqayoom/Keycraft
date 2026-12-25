package com.keycraft.keyboard

import android.content.Context

data class TypingStats(
    val wordsTyped: Int = 0,
    val autocorrects: Int = 0,
    val emojiUsed: Int = 0
)

object TypingInsights {
    private const val PREFS = "keycraft_typing_insights"

    fun stats(context: Context): TypingStats {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return TypingStats(
            wordsTyped = p.getInt("words_typed", 0),
            autocorrects = p.getInt("autocorrects", 0),
            emojiUsed = p.getInt("emoji_used", 0)
        )
    }

    fun recordWord(context: Context, corrected: Boolean) {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        p.edit().putInt("words_typed", (p.getInt("words_typed", 0) + 1).coerceAtMost(10000000))
            .apply {
                if (corrected) putInt("autocorrects", (p.getInt("autocorrects", 0) + 1).coerceAtMost(1000000))
            }.apply()
    }

    fun recordEmoji(context: Context) {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        p.edit().putInt("emoji_used", (p.getInt("emoji_used", 0) + 1).coerceAtMost(1000000)).apply()
    }

    fun clear(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().clear().apply()
    }
}
