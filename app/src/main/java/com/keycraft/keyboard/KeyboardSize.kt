package com.keycraft.keyboard

import android.content.Context
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** [height] scales the keyboard; [width] is a share of the screen; [align] is -1 left, 0 centre, 1 right. */
data class KeyboardSize(val height: Float = 1f, val width: Float = 1f, val align: Int = 0)

object KeyboardSizeStore {
    private fun prefs(context: Context) = context.getSharedPreferences("keycraft_size", Context.MODE_PRIVATE)

    fun load(context: Context) = prefs(context).let {
        KeyboardSize(
            it.getFloat("height", 1f).coerceIn(0.75f, 1.4f),
            it.getFloat("width", 1f).coerceIn(0.65f, 1f),
            it.getInt("align", 0).coerceIn(-1, 1)
        )
    }

    fun save(context: Context, size: KeyboardSize) {
        prefs(context).edit().putFloat("height", size.height).putFloat("width", size.width)
            .putInt("align", size.align).apply()
    }
}

/** Holds the keyboard view at the chosen width; the free space keeps the theme colour. */
class KeyboardFrame(context: Context, private val keyboard: View, private val floating: () -> Boolean) :
    ViewGroup(context) {
    init { addView(keyboard) }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        setBackgroundColor(KeyboardThemeStore.load(context).backgroundColor)
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val share = if (floating()) 1f else KeyboardSizeStore.load(context).width
        keyboard.measure(MeasureSpec.makeMeasureSpec((width * share).toInt(), MeasureSpec.EXACTLY), heightMeasureSpec)
        setMeasuredDimension(width, keyboard.measuredHeight)
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        val free = right - left - keyboard.measuredWidth
        val x = free * (KeyboardSizeStore.load(context).align + 1) / 2
        keyboard.layout(x, 0, x + keyboard.measuredWidth, keyboard.measuredHeight)
    }
}

@Composable
fun KeyboardSizeSection(context: Context) {
    var size by remember { mutableStateOf(KeyboardSizeStore.load(context)) }
    fun save(next: KeyboardSize) { size = next; KeyboardSizeStore.save(context, next) }
    Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(4.dp)) {
        Text("Keyboard size", color = Color.White, style = MaterialTheme.typography.titleMedium)
        Text("Height ${(size.height * 100).toInt()}%", color = Color.White)
        Slider(size.height, { save(size.copy(height = it)) }, valueRange = 0.75f..1.4f)
        Text("Width ${(size.width * 100).toInt()}%", color = Color.White)
        Slider(size.width, { save(size.copy(width = it)) }, valueRange = 0.65f..1f)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(-1 to "Left", 0 to "Centre", 1 to "Right").forEach { (value, label) ->
                FilterChip(size.align == value, { save(size.copy(align = value)) }, { Text(label) })
            }
        }
        TextButton({ save(KeyboardSize()) }) { Text("Reset size") }
    }
}
