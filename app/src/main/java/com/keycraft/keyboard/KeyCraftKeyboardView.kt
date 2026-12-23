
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
}

private data class Key(
    val label: String,
    val value: String,
    val weight: Float = 1f,
    val kind: String = "normal",
    val gapBefore: Float = 0f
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

    init {
        isFocusable = true
        isClickable = true
    }

    private fun letterRows(): List<List<Key>> {
        val preset = LayoutStore.activePreset(context)
        activePreset = preset

        return when (preset) {
            "Compact" -> listOf(
                "QWERTYUIOP".map { Key(it.toString(), it.lowercase()) },
                "ASDFGHJKL".map { Key(it.toString(), it.lowercase()) },
                listOf(Key("⇧", "shift", 1.2f, "special")) +
                    "ZXCVBNM".map { Key(it.toString(), it.lowercase()) } +
                    listOf(Key("⌫", "backspace", 1.2f, "special"))
            )

            "Split" -> listOf(
                "QWERTY".map { Key(it.toString(), it.lowercase()) } +
                    "UIOP".mapIndexed { index, ch ->
                        Key(ch.toString(), ch.lowercase(), gapBefore = if (index == 0) 0.9f else 0f)
                    },
                "ASDFG".map { Key(it.toString(), it.lowercase()) } +
                    "HJKL".mapIndexed { index, ch ->
                        Key(ch.toString(), ch.lowercase(), gapBefore = if (index == 0) 0.9f else 0f)
                    },
                listOf(Key("⇧", "shift", 1.2f, "special")) +
                    "ZXCV".map { Key(it.toString(), it.lowercase()) } +
                    "BNM".mapIndexed { index, ch ->
                        Key(ch.toString(), ch.lowercase(), gapBefore = if (index == 0) 0.9f else 0f)
                    } +
                    listOf(Key("⌫", "backspace", 1.2f, "special"))
            )

            else -> listOf(
                "qwertyuiop".map { Key(it.uppercase(), it.toString()) },
                "asdfghjkl".map { Key(it.uppercase(), it.toString()) },
                listOf(Key("⇧", "shift", 1.25f, "special")) +
                    "zxcvbnm".map { Key(it.uppercase(), it.toString()) } +
                    listOf(Key("⌫", "backspace", 1.25f, "special"))
            )
        }
    }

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
                val rect = RectF(x, top + rowIndex * (rowHeight + gap),
                    x + w, top + rowIndex * (rowHeight + gap) + rowHeight)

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

                val paint = if (label.length > 2) smallPaint else textPaint
                paint.textSize = when {
                    label.length > 3 -> 25f * density
                    label.length > 1 -> 31f * density
                    else -> 40f * density
                }
                val baseline = rect.centerY() -
                    (paint.ascent() + paint.descent()) / 2
                canvas.drawText(label, rect.centerX(), baseline, paint)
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
            MotionEvent.ACTION_DOWN -> return true

            MotionEvent.ACTION_UP -> {
                val key = hitBoxes.firstOrNull {
                    it.first.contains(event.x, event.y)
                }?.second

                key?.let {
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

            MotionEvent.ACTION_CANCEL -> return true
        }
        return true
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }
}
