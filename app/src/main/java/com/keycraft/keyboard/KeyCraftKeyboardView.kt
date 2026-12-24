
package com.keycraft.keyboard

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.view.MotionEvent
import android.view.View

sealed class KeyboardAction {
    data class Commit(val text: String) : KeyboardAction()
    data object Backspace : KeyboardAction()
    data object Enter : KeyboardAction()
    data object SwitchLayout : KeyboardAction()
}

private data class Key(
    val label: String,
    val value: String,
    val weight: Float = 1f,
    val kind: String = "normal",
    val gapBefore: Float = 0f,
    val heightScale: Float = 1f,
    val directionalOutputs: Map<String, String> = emptyMap()
)

class KeyCraftKeyboardView(
    context: Context,
    private val dispatch: (KeyboardAction) -> Unit
) : View(context) {

    private val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF0B0E1B.toInt()
    }
    private val keyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF252B43.toInt()
    }
    private val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF713DE3.toInt()
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFF7F7FF.toInt()
        textAlign = Paint.Align.CENTER
        textSize = 40f
    }
    private val smallPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFD7DDF2.toInt()
        textAlign = Paint.Align.CENTER
        textSize = 30f
    }

    private var shifted = false
    private var symbols = false
    private var hitBoxes: List<Pair<RectF, Key>> = emptyList()
    private var activePreset = "QWERTY"
    private var downX = 0f
    private var downY = 0f
    private var downAt = 0L
    private var pressedKey: Key? = null
    private var swipeConfig = SwipeTypingSettings.load(context)

    init {
        isFocusable = true
        isClickable = true
    }

    private fun letterRows(): List<List<Key>> {
        val layout = LayoutStore.getActive(context)
        activePreset = layout.preset
        val rows = AdvancedKeyStore.get(context, layout).rows.map { row ->
            row.map { editable ->
                val actionValue = when (editable.behavior) {
                    KeyBehavior.CHARACTER -> editable.output
                    KeyBehavior.SPACE -> "space"
                    KeyBehavior.BACKSPACE -> "backspace"
                    KeyBehavior.ENTER -> "enter"
                    KeyBehavior.SHIFT -> "shift"
                    KeyBehavior.SYMBOLS -> "symbols"
                    KeyBehavior.SWITCH_LAYOUT -> "switch_layout"
                }
                Key(
                    label = editable.label,
                    value = actionValue,
                    weight = editable.width,
                    kind = if (editable.behavior == KeyBehavior.CHARACTER) "normal" else "special",
                    heightScale = editable.height,
                    directionalOutputs = editable.directionalOutputs
                )
            }
        }.toMutableList()

        if (rows.isNotEmpty()) {
            val last = rows.last().toMutableList()
            if (rows.flatten().none { it.value == "shift" }) {
                last.add(0, Key("⇧", "shift", 1.2f, "special"))
            }
            if (rows.flatten().none { it.value == "backspace" }) {
                last.add(Key("⌫", "backspace", 1.2f, "special"))
            }
            rows[rows.lastIndex] = last
        }
        return rows
    }

    fun refreshKeyboard() { invalidate() }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val desiredHeight = (resources.displayMetrics.density * 270).toInt()
        setMeasuredDimension(width, resolveSize(desiredHeight, heightMeasureSpec))
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawColor(bg.color)

        val density = resources.displayMetrics.density
        val gap = 5f * density
        val pad = 5f * density
        val top = 10f * density
        val rowHeight = (height - top - 12f * density) / 4.25f
        val boxes = mutableListOf<Pair<RectF, Key>>()

        val normalRows = letterRows()
        val activeRows = if (!symbols) normalRows else listOf(
            "1234567890".map { Key(it.toString(), it.toString()) },
            listOf(
                Key("@", "@"), Key("#", "#"), Key("$", "$"), Key("%", "%"),
                Key("&", "&"), Key("-", "-"), Key("+", "+"),
                Key("(", "("), Key(")", ")")
            ),
            listOf(Key("=\\<", "symbols", 1.25f, "special")) +
                listOf(
                    Key("*", "*"), Key("\"", "\""), Key("'", "'"),
                    Key(":", ":"), Key(";", ";"), Key("!", "!"), Key("?", "?")
                ) + listOf(Key("⌫", "backspace", 1.25f, "special"))
        )

        activeRows.forEachIndexed { rowIndex, keys ->
            val centerGap = keys.sumOf { it.gapBefore.toDouble() }.toFloat() * density
            val totalWeight = keys.sumOf { it.weight.toDouble() }.toFloat()
            val available = width - 2 * pad -
                gap * (keys.size - 1) - centerGap

            var x = pad
            if (rowIndex == 1 && activePreset == "QWERTY" && !symbols) {
                x += 10f * density
            }

            keys.forEach { key ->
                x += key.gapBefore * density
                val w = available * key.weight / totalWeight
                val rowTop = top + rowIndex * (rowHeight + gap)
                val keyHeight = rowHeight * key.heightScale.coerceIn(0.7f, 1.4f)
                val rect = RectF(
                    x,
                    rowTop + (rowHeight - keyHeight) / 2f,
                    x + w,
                    rowTop + (rowHeight + keyHeight) / 2f
                )

                val accent = key.value in listOf(
                    "enter", "shift", "backspace", "symbols"
                )
                canvas.drawRoundRect(
                    rect, 9f * density, 9f * density,
                    if (accent) accentPaint else keyPaint
                )

                val label = if (
                    key.value.length == 1 &&
                    key.value[0].isLetter() &&
                    shifted
                ) key.value.uppercase() else key.label

                // Multi-action keys use a true 3x3 visual map:
                // eight directional outputs around the tap character.
                if (key.kind == "normal" && key.directionalOutputs.isNotEmpty()) {
                    val directions = listOf(
                        listOf("up_left", "up", "up_right"),
                        listOf("left", "tap", "right"),
                        listOf("down_left", "down", "down_right")
                    )
                    val cellW = rect.width() / 3f
                    val cellH = rect.height() / 3f
                    val hintPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = 0xFFDCE4FF.toInt()
                        textAlign = Paint.Align.CENTER
                        textSize = (10f * density).coerceAtLeast(8f)
                    }
                    val centerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = 0xFFFFFFFF.toInt()
                        textAlign = Paint.Align.CENTER
                        textSize = (18f * density).coerceAtLeast(13f)
                        typeface = android.graphics.Typeface.DEFAULT_BOLD
                    }
                    directions.forEachIndexed { gridY, line ->
                        line.forEachIndexed { gridX, direction ->
                            val output = if (direction == "tap") label
                                else key.directionalOutputs[direction].orEmpty()
                            if (output.isNotBlank()) {
                                val cx = rect.left + cellW * (gridX + 0.5f)
                                val cy = rect.top + cellH * (gridY + 0.5f)
                                val paint = if (direction == "tap") centerPaint else hintPaint
                                val shown = output.take(if (direction == "tap") 2 else 4)
                                val baseline = cy - (paint.ascent() + paint.descent()) / 2f
                                canvas.drawText(shown, cx, baseline, paint)
                            }
                        }
                    }
                } else {
                    val paint = if (label.length > 2) smallPaint else textPaint
                    paint.textSize = when {
                        label.length > 3 -> 25f * density
                        label.length > 1 -> 31f * density
                        else -> 40f * density
                    }
                    val baseline = rect.centerY() -
                        (paint.ascent() + paint.descent()) / 2
                    canvas.drawText(label, rect.centerX(), baseline, paint)
                }
                boxes += rect to key
                x += w + gap
            }
        }

        val bottomY = top + 3 * (rowHeight + gap)
        val bottomKeys = listOf(
            Key(if (symbols) "ABC" else "?123", "symbols", 1.2f, "special"),
            Key(",", ",", 0.8f),
            Key("English (US)", "space", 4.6f),
            Key(".", ".", 0.8f),
            Key("↵", "enter", 1.2f, "special")
        )

        val totalWeight = bottomKeys.sumOf { it.weight.toDouble() }.toFloat()
        val available = width - 2 * pad - gap * (bottomKeys.size - 1)
        var x = pad

        bottomKeys.forEach { key ->
            val w = available * key.weight / totalWeight
            val rect = RectF(x, bottomY, x + w, height - 7f * density)
            val accent = key.value == "enter" || key.value == "symbols"

            canvas.drawRoundRect(
                rect, 9f * density, 9f * density,
                if (accent) accentPaint else keyPaint
            )

            val paint = if (key.label.length > 3) smallPaint else textPaint
            paint.textSize = if (key.label.length > 3) 23f * density else 32f * density
            val baseline = rect.centerY() -
                (paint.ascent() + paint.descent()) / 2
            canvas.drawText(key.label, rect.centerX(), baseline, paint)
            boxes += rect to key
            x += w + gap
        }

        hitBoxes = boxes
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                downX = event.x
                downY = event.y
                downAt = android.os.SystemClock.uptimeMillis()
                pressedKey = hitBoxes.firstOrNull { it.first.contains(event.x, event.y) }?.second
                swipeConfig = SwipeTypingSettings.load(context)
                return true
            }

            MotionEvent.ACTION_UP -> {
                val key = pressedKey
                pressedKey = null

                key?.let {
                    val dx = event.x - downX
                    val dy = event.y - downY
                    val distance = kotlin.math.hypot(dx.toDouble(), dy.toDouble()).toFloat()
                    val elapsed = android.os.SystemClock.uptimeMillis() - downAt
                    val minDistance = swipeConfig.minimumDistanceDp * resources.displayMetrics.density
                    val isSwipe = swipeConfig.enabled && it.kind == "normal" && distance >= minDistance && elapsed <= swipeConfig.maximumGestureDurationMs
                    if (isSwipe) {
                        val direction = SwipeDirection.fromDelta(dx, dy, swipeConfig.diagonalRatio)
                        val output = it.directionalOutputs[direction.storageKey]
                        if (!output.isNullOrEmpty()) {
                            if (swipeConfig.hapticFeedback) performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP)
                            dispatch(KeyboardAction.Commit(output))
                            if (shifted) { shifted = false; invalidate() }
                            performClick()
                            return true
                        }
                        if (!swipeConfig.fallbackToTapWhenUnassigned) {
                            performClick()
                            return true
                        }
                    }
                    when (it.value) {
                        "shift" -> {
                            shifted = !shifted
                            invalidate()
                        }

                        "backspace" -> dispatch(KeyboardAction.Backspace)

                        "enter" -> dispatch(KeyboardAction.Enter)

                        "space" -> dispatch(KeyboardAction.Commit(" "))

                        "symbols" -> {
                            symbols = !symbols
                            invalidate()
                        }

                        "switch_layout" -> {
                            dispatch(KeyboardAction.SwitchLayout)
                            invalidate()
                        }

                        else -> {
                            val value = if (shifted) {
                                it.value.uppercase()
                            } else {
                                it.value
                            }
                            dispatch(KeyboardAction.Commit(value))
                            if (shifted) {
                                shifted = false
                                invalidate()
                            }
                        }
                    }
                }

                performClick()
                return true
            }

            MotionEvent.ACTION_CANCEL -> { pressedKey = null; return true }
        }
        return true
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }
}
