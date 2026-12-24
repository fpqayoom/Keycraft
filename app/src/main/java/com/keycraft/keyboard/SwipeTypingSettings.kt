package com.keycraft.keyboard

import android.content.Context

/**
 * Persistent configuration for the 8-direction gesture engine.
 * Kept independent of the UI so a future Settings screen can edit it.
 */
data class SwipeTypingConfig(
    val enabled: Boolean = true,
    val minimumDistanceDp: Float = 24f,
    val maximumGestureDurationMs: Long = 650L,
    val diagonalRatio: Float = 0.55f,
    val hapticFeedback: Boolean = true,
    val fallbackToTapWhenUnassigned: Boolean = true
)

object SwipeTypingSettings {
    private const val PREFS = "keycraft_swipe_typing"
    private const val ENABLED = "enabled"
    private const val DISTANCE = "minimum_distance_dp"
    private const val DURATION = "maximum_duration_ms"
    private const val DIAGONAL = "diagonal_ratio"
    private const val HAPTIC = "haptic_feedback"
    private const val FALLBACK = "fallback_to_tap"

    fun load(context: Context): SwipeTypingConfig {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return SwipeTypingConfig(
            enabled = p.getBoolean(ENABLED, true),
            minimumDistanceDp = p.getFloat(DISTANCE, 24f).coerceIn(8f, 100f),
            maximumGestureDurationMs = p.getLong(DURATION, 650L).coerceIn(150L, 2000L),
            diagonalRatio = p.getFloat(DIAGONAL, 0.55f).coerceIn(0.25f, 0.9f),
            hapticFeedback = p.getBoolean(HAPTIC, true),
            fallbackToTapWhenUnassigned = p.getBoolean(FALLBACK, true)
        )
    }

    fun save(context: Context, config: SwipeTypingConfig) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putBoolean(ENABLED, config.enabled)
            .putFloat(DISTANCE, config.minimumDistanceDp.coerceIn(8f, 100f))
            .putLong(DURATION, config.maximumGestureDurationMs.coerceIn(150L, 2000L))
            .putFloat(DIAGONAL, config.diagonalRatio.coerceIn(0.25f, 0.9f))
            .putBoolean(HAPTIC, config.hapticFeedback)
            .putBoolean(FALLBACK, config.fallbackToTapWhenUnassigned)
            .apply()
    }

    fun update(context: Context, transform: (SwipeTypingConfig) -> SwipeTypingConfig) {
        save(context, transform(load(context)))
    }
}

enum class SwipeDirection(val storageKey: String) {
    UP("up"),
    DOWN("down"),
    LEFT("left"),
    RIGHT("right"),
    UP_LEFT("up_left"),
    UP_RIGHT("up_right"),
    DOWN_LEFT("down_left"),
    DOWN_RIGHT("down_right");

    companion object {
        fun fromDelta(dx: Float, dy: Float, diagonalRatio: Float): SwipeDirection {
            val ax = kotlin.math.abs(dx)
            val ay = kotlin.math.abs(dy)
            val diagonal = diagonalRatio.coerceIn(0.25f, 0.9f)
            return when {
                ax > ay * diagonal && ay > ax * diagonal ->
                    when {
                        dx < 0 && dy < 0 -> UP_LEFT
                        dx >= 0 && dy < 0 -> UP_RIGHT
                        dx < 0 -> DOWN_LEFT
                        else -> DOWN_RIGHT
                    }
                ax > ay -> if (dx < 0) LEFT else RIGHT
                else -> if (dy < 0) UP else DOWN
            }
        }
    }
}
