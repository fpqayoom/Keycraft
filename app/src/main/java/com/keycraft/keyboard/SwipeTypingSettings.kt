package com.keycraft.keyboard

import android.content.Context

/**
 * Persistent preferences shared by the keyboard view and the Settings screen.
 * Timing values are bounded to keep repeat and gesture handling predictable.
 */
data class SwipeTypingConfig(
    val enabled: Boolean = true,
    val glideTypingEnabled: Boolean = false,
    val minimumDistanceDp: Float = 24f,
    val maximumGestureDurationMs: Long = 650L,
    val diagonalRatio: Float = 0.55f,
    val hapticFeedback: Boolean = true,
    val fallbackToTapWhenUnassigned: Boolean = true,
    val keyRepeatEnabled: Boolean = true,
    val repeatWhenPopupHidden: Boolean = true,
    val directionalRepeatEnabled: Boolean = true,
    val continuousDirectionalEnabled: Boolean = true,
    val showDirectionalHints: Boolean = true,
    val repeatStartDelayMs: Long = 420L,
    val repeatIntervalMs: Long = 55L,
    val spaceRepeatIntervalMs: Long = 90L,
    val backspaceRepeatIntervalMs: Long = 45L,
    val directionalPreviewEnabled: Boolean = true,
    val keyPopupEnabled: Boolean = true,
    val keySoundEnabled: Boolean = false,
    val keySoundVolume: Int = 45,
    val vibrationEnabled: Boolean = true
)

object SwipeTypingSettings {
    private const val PREFS = "keycraft_swipe_typing"
    private const val ENABLED = "enabled"
    private const val GLIDE = "glide_typing_enabled"
    private const val DISTANCE = "minimum_distance_dp"
    private const val DURATION = "maximum_duration_ms"
    private const val DIAGONAL = "diagonal_ratio"
    private const val HAPTIC = "haptic_feedback"
    private const val FALLBACK = "fallback_to_tap"
    private const val REPEAT_ENABLED = "key_repeat_enabled"
    private const val REPEAT_WITHOUT_POPUP = "repeat_when_popup_hidden"
    private const val DIRECTIONAL_REPEAT = "directional_repeat_enabled"
    private const val CONTINUOUS_DIRECTIONAL = "continuous_directional_enabled"
    private const val DIRECTIONAL_HINTS = "show_directional_hints"
    private const val REPEAT_DELAY = "repeat_start_delay_ms"
    private const val REPEAT_INTERVAL = "repeat_interval_ms"
    private const val SPACE_REPEAT_INTERVAL = "space_repeat_interval_ms"
    private const val BACKSPACE_REPEAT_INTERVAL = "backspace_repeat_interval_ms"
    private const val DIRECTIONAL_PREVIEW = "directional_preview_enabled"
    private const val POPUP = "key_popup_enabled"
    private const val SOUND = "key_sound_enabled"
    private const val SOUND_VOLUME = "key_sound_volume"
    private const val VIBRATION = "vibration_enabled"

    fun load(context: Context): SwipeTypingConfig {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return SwipeTypingConfig(
            enabled = p.getBoolean(ENABLED, true),
            glideTypingEnabled = p.getBoolean(GLIDE, false),
            minimumDistanceDp = p.getFloat(DISTANCE, 24f).coerceIn(8f, 100f),
            maximumGestureDurationMs = p.getLong(DURATION, 650L).coerceIn(150L, 2000L),
            diagonalRatio = p.getFloat(DIAGONAL, 0.55f).coerceIn(0.25f, 0.9f),
            hapticFeedback = p.getBoolean(HAPTIC, true),
            fallbackToTapWhenUnassigned = p.getBoolean(FALLBACK, true),
            keyRepeatEnabled = p.getBoolean(REPEAT_ENABLED, true),
            repeatWhenPopupHidden = p.getBoolean(REPEAT_WITHOUT_POPUP, true),
            directionalRepeatEnabled = p.getBoolean(DIRECTIONAL_REPEAT, true),
            continuousDirectionalEnabled = p.getBoolean(CONTINUOUS_DIRECTIONAL, true),
            showDirectionalHints = p.getBoolean(DIRECTIONAL_HINTS, true),
            repeatStartDelayMs = p.getLong(REPEAT_DELAY, 420L).coerceIn(150L, 1200L),
            repeatIntervalMs = p.getLong(REPEAT_INTERVAL, 55L).coerceIn(25L, 250L),
            spaceRepeatIntervalMs = p.getLong(SPACE_REPEAT_INTERVAL, 90L).coerceIn(40L, 350L),
            backspaceRepeatIntervalMs = p.getLong(BACKSPACE_REPEAT_INTERVAL, 45L).coerceIn(25L, 200L),
            directionalPreviewEnabled = p.getBoolean(DIRECTIONAL_PREVIEW, true),
            keyPopupEnabled = p.getBoolean(POPUP, true),
            keySoundEnabled = p.getBoolean(SOUND, false),
            keySoundVolume = p.getInt(SOUND_VOLUME, 45).coerceIn(0, 100),
            vibrationEnabled = p.getBoolean(VIBRATION, true)
        )
    }

    fun save(context: Context, config: SwipeTypingConfig) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putBoolean(ENABLED, config.enabled)
            .putBoolean(GLIDE, config.glideTypingEnabled)
            .putFloat(DISTANCE, config.minimumDistanceDp.coerceIn(8f, 100f))
            .putLong(DURATION, config.maximumGestureDurationMs.coerceIn(150L, 2000L))
            .putFloat(DIAGONAL, config.diagonalRatio.coerceIn(0.25f, 0.9f))
            .putBoolean(HAPTIC, config.hapticFeedback)
            .putBoolean(FALLBACK, config.fallbackToTapWhenUnassigned)
            .putBoolean(REPEAT_ENABLED, config.keyRepeatEnabled)
            .putBoolean(REPEAT_WITHOUT_POPUP, config.repeatWhenPopupHidden)
            .putBoolean(DIRECTIONAL_REPEAT, config.directionalRepeatEnabled)
            .putBoolean(CONTINUOUS_DIRECTIONAL, config.continuousDirectionalEnabled)
            .putBoolean(DIRECTIONAL_HINTS, config.showDirectionalHints)
            .putLong(REPEAT_DELAY, config.repeatStartDelayMs.coerceIn(150L, 1200L))
            .putLong(REPEAT_INTERVAL, config.repeatIntervalMs.coerceIn(25L, 250L))
            .putLong(SPACE_REPEAT_INTERVAL, config.spaceRepeatIntervalMs.coerceIn(40L, 350L))
            .putLong(BACKSPACE_REPEAT_INTERVAL, config.backspaceRepeatIntervalMs.coerceIn(25L, 200L))
            .putBoolean(DIRECTIONAL_PREVIEW, config.directionalPreviewEnabled)
            .putBoolean(POPUP, config.keyPopupEnabled)
            .putBoolean(SOUND, config.keySoundEnabled)
            .putInt(SOUND_VOLUME, config.keySoundVolume.coerceIn(0, 100))
            .putBoolean(VIBRATION, config.vibrationEnabled)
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
