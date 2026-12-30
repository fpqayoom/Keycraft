package com.keycraft.keyboard

import android.content.Context
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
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
    Column(
        Modifier.fillMaxWidth()
            .background(Color(0xFF151A2D), RoundedCornerShape(20.dp))
            .border(BorderStroke(1.dp, Color(0xFF29334D)), RoundedCornerShape(20.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("KEYBOARD SIZE", color = Color(0xFF22D3EE), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Text("Adjust the on-screen keyboard dimensions", color = Color(0xFF9BA5C0), fontSize = 11.sp)
            }
            Text("LIVE", color = Color(0xFF22D3EE), fontSize = 10.sp, fontWeight = FontWeight.Bold)
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Text("Height", color = Color.White, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                Text("${(size.height * 100).toInt()}%", color = Color(0xFF22D3EE), fontWeight = FontWeight.Bold)
            }
            Slider(size.height, { save(size.copy(height = it)) }, valueRange = 0.75f..1.4f,
                colors = SliderDefaults.colors(thumbColor = Color(0xFF22D3EE), activeTrackColor = Color(0xFF8B5CF6), inactiveTrackColor = Color(0xFF343B52)))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("MIN 75%", color = Color(0xFF75819D), fontSize = 9.sp)
                Text("MAX 140%", color = Color(0xFF75819D), fontSize = 9.sp)
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Text("Width", color = Color.White, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                Text("${(size.width * 100).toInt()}%", color = Color(0xFF22D3EE), fontWeight = FontWeight.Bold)
            }
            Slider(size.width, { save(size.copy(width = it)) }, valueRange = 0.65f..1f,
                colors = SliderDefaults.colors(thumbColor = Color(0xFF22D3EE), activeTrackColor = Color(0xFF8B5CF6), inactiveTrackColor = Color(0xFF343B52)))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("MIN 65%", color = Color(0xFF75819D), fontSize = 9.sp)
                Text("MAX 100%", color = Color(0xFF75819D), fontSize = 9.sp)
            }
        }
        Text("Keyboard alignment", color = Color.White, fontWeight = FontWeight.SemiBold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(-1 to "Left", 0 to "Centre", 1 to "Right").forEach { (value, label) ->
                FilterChip(size.align == value, { save(size.copy(align = value)) }, { Text(label) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Color(0xFF392B63), selectedLabelColor = Color.White, labelColor = Color(0xFFB8C1D9)))
            }
        }
        TextButton({ save(KeyboardSize()) }) { Text("Reset keyboard size", color = Color(0xFFB69AFF)) }
    }
}
