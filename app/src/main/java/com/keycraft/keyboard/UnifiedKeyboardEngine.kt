package com.keycraft.keyboard

/**
 * Pure gesture/action resolver shared by every keyboard form factor.
 * Coordinates are supplied in pixels by the renderer; the threshold is therefore
 * also expressed in pixels and can be derived from dp at the View boundary.
 */
data class KeyGestureConfig(
    val swipeThresholdPx: Float = 24f,
    /** Minimum minor-axis / major-axis ratio required to recognize a diagonal. */
    val diagonalRatio: Float = 0.42f
) {
    fun normalized(): KeyGestureConfig = copy(
        swipeThresholdPx = swipeThresholdPx.coerceAtLeast(1f),
        diagonalRatio = diagonalRatio.coerceIn(0.15f, 0.9f)
    )
}

enum class KeyActivationSource {
    TAP,
    DIRECTIONAL_SWIPE,
    LONG_PRESS,
    REPEAT
}

data class KeyActivation(
    val keyId: String,
    val output: KeyOutput,
    val source: KeyActivationSource,
    val direction: UnifiedSwipeDirection? = null
)

object UnifiedSwipeDirectionResolver {
    fun resolve(
        deltaX: Float,
        deltaY: Float,
        config: KeyGestureConfig = KeyGestureConfig()
    ): UnifiedSwipeDirection? {
        val safe = config.normalized()
        val absX = kotlin.math.abs(deltaX)
        val absY = kotlin.math.abs(deltaY)
        if (kotlin.math.hypot(deltaX.toDouble(), deltaY.toDouble()) < safe.swipeThresholdPx) {
            return null
        }
        if (absX == 0f && absY == 0f) return null

        val horizontalSign = if (deltaX < 0f) -1 else 1
        val verticalSign = if (deltaY < 0f) -1 else 1
        val minorToMajor = minOf(absX, absY) / maxOf(absX, absY)

        return if (minorToMajor >= safe.diagonalRatio) {
            when {
                horizontalSign < 0 && verticalSign < 0 -> UnifiedSwipeDirection.UP_LEFT
                horizontalSign > 0 && verticalSign < 0 -> UnifiedSwipeDirection.UP_RIGHT
                horizontalSign < 0 && verticalSign > 0 -> UnifiedSwipeDirection.DOWN_LEFT
                else -> UnifiedSwipeDirection.DOWN_RIGHT
            }
        } else if (absX > absY) {
            if (horizontalSign < 0) UnifiedSwipeDirection.LEFT else UnifiedSwipeDirection.RIGHT
        } else {
            if (verticalSign < 0) UnifiedSwipeDirection.UP else UnifiedSwipeDirection.DOWN
        }
    }
}

/** Stateless activation engine. It does not dispatch Android events itself. */
object UnifiedKeyboardEngine {
    fun tap(key: UnifiedKey): KeyActivation =
        KeyActivation(key.id, key.output, KeyActivationSource.TAP)

    fun swipe(
        key: UnifiedKey,
        deltaX: Float,
        deltaY: Float,
        config: KeyGestureConfig = KeyGestureConfig()
    ): KeyActivation? {
        if (!key.directionalEnabled) return null
        val direction = UnifiedSwipeDirectionResolver.resolve(deltaX, deltaY, config) ?: return null
        val output = key.directionalOutputs[direction] ?: return null
        return KeyActivation(
            keyId = key.id,
            output = output,
            source = KeyActivationSource.DIRECTIONAL_SWIPE,
            direction = direction
        )
    }

    fun longPress(key: UnifiedKey): KeyActivation? =
        key.longPressOutput?.let {
            KeyActivation(key.id, it, KeyActivationSource.LONG_PRESS)
        }

    fun repeat(key: UnifiedKey): KeyActivation? {
        if (key.repeatPolicy != KeyRepeatPolicy.DELAYED_REPEAT) return null
        return KeyActivation(key.id, key.output, KeyActivationSource.REPEAT)
    }
}
