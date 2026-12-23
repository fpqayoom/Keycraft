package com.keycraft.keyboard

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.view.MotionEvent
import android.view.View
import kotlin.math.max

sealed class KeyboardAction {
    data class Commit(val text: String) : KeyboardAction()
    data object Backspace : KeyboardAction()
    data object Enter : KeyboardAction()
}

private data class Key(val label: String, val value: String, val weight: Float = 1f, val kind: String = "normal")

class KeyCraftKeyboardView(context: Context, private val dispatch: (KeyboardAction) -> Unit) : View(context) {
    private val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF0B0E1B.toInt() }
    private val keyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF252B43.toInt() }
    private val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF713DE3.toInt() }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFF7F7FF.toInt(); textAlign = Paint.Align.CENTER; textSize = 40f
    }
    private val smallPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFD7DDF2.toInt(); textAlign = Paint.Align.CENTER; textSize = 30f
    }
    private val rows = listOf(
        "qwertyuiop".map { Key(it.uppercase(), it.toString()) },
        "asdfghjkl".map { Key(it.uppercase(), it.toString()) },
        listOf(Key("⇧", "shift", 1.35f, "special")) +
            "zxcvbnm".map { Key(it.uppercase(), it.toString()) } +
            listOf(Key("⌫", "backspace", 1.35f, "special"))
    )
    private var shifted = false
    private var symbols = false
    private var hitBoxes: List<Pair<RectF, Key>> = emptyList()

    init { isFocusable = true }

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

        val activeRows = if (!symbols) rows else listOf(
            "1234567890".map { Key(it.toString(), it.toString()) },
            listOf(Key("@", "@"), Key("#", "#"), Key("$", "$"), Key("%", "%"),
                Key("&", "&"), Key("-", "-"), Key("+", "+"), Key("(", "("), Key(")", ")")),
            listOf(Key("=\\<", "symbols", 1.35f, "special")) +
                listOf(Key("*", "*"), Key("\"", "\""), Key("'", "'"), Key(":", ":"),
                    Key(";", ";"), Key("!", "!"), Key("?", "?")) +
                listOf(Key("⌫", "backspace", 1.35f, "special"))
        )

        activeRows.forEachIndexed { rowIndex, keys ->
            val totalWeight = keys.sumOf { it.weight.toDouble() }.toFloat()
            val available = width - 2 * pad - gap * (keys.size - 1)
            var x = pad + if (rowIndex == 1 && !symbols) 12f * density else 0f
            val y = top + rowIndex * (rowHeight + gap)
            keys.forEach { key ->
                val w = available * key.weight / totalWeight
                val rect = RectF(x, y, x + w, y + rowHeight)
                val isAccent = key.value == "enter" || key.value == "shift" || key.value == "backspace" ||
                    key.value == "symbols"
                canvas.drawRoundRect(rect, 9f * density, 9f * density,
                    if (isAccent) accentPaint else keyPaint)
                val label = if (key.value.length == 1 && key.value[0].isLetter() && shifted)
                    key.value.uppercase() else key.label
                val paint = if (label.length > 2) smallPaint else textPaint
                paint.textSize = when {
                    label.length > 3 -> 25f * density
                    label.length > 1 -> 31f * density
                    else -> 40f * density
                }
                val baseline = rect.centerY() - (paint.ascent() + paint.descent()) / 2
                canvas.drawText(label, rect.centerX(), baseline, paint)
                boxes += rect to key
                x += w + gap
            }
        }

        val bottomY = top + 3 * (rowHeight + gap)
        val bottomKeys = listOf(
            Key(if (symbols) "ABC" else "?123", "symbols", 1.25f, "special"),
            Key(",", ",", 0.8f),
            Key("English (US)", "space", 4.8f),
            Key(".", ".", 0.8f),
            Key("↵", "enter", 1.25f, "special")
        )
        val total = bottomKeys.sumOf { it.weight.toDouble() }.toFloat()
        val available = width - 2 * pad - gap * (bottomKeys.size - 1)
        var x = pad
        bottomKeys.forEach { key ->
            val w = available * key.weight / total
            val rect = RectF(x, bottomY, x + w, height - 7f * density)
            canvas.drawRoundRect(rect, 9f * density, 9f * density,
                if (key.value == "enter" || key.value == "symbols") accentPaint else keyPaint)
            val paint = if (key.label.length > 3) smallPaint else textPaint
            paint.textSize = if (key.label.length > 3) 23f * density else 32f * density
            val baseline = rect.centerY() - (paint.ascent() + paint.descent()) / 2
            canvas.drawText(key.label, rect.centerX(), baseline, paint)
            boxes += rect to key
            x += w + gap
        }
        hitBoxes = boxes
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action == MotionEvent.ACTION_UP) {
            val key = hitBoxes.firstOrNull { it.first.contains(event.x, event.y) }?.second
            key?.let {
                when (it.value) {
                    "shift" -> { shifted = !shifted; invalidate() }
                    "backspace" -> dispatch(KeyboardAction.Backspace)
                    "enter" -> dispatch(KeyboardAction.Enter)
                    "space" -> dispatch(KeyboardAction.Commit(" "))
                    "symbols" -> { symbols = !symbols; invalidate() }
                    else -> {
                        val value = if (shifted) it.value.uppercase() else it.value
                        dispatch(KeyboardAction.Commit(value))
                        if (shifted) { shifted = false; invalidate() }
                    }
                }
            }
            performClick()
        }
        return true
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }
}
