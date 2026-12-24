package com.keycraft.keyboard

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val ThemePage = Color(0xFF080A14)
private val ThemePanel = Color(0xFF151A2D)
private val ThemeAccent = Color(0xFF8B5CF6)
private val themeSwatches = listOf(
    0xFF713DE3.toInt(), 0xFF22D3EE.toInt(), 0xFF087EAD.toInt(),
    0xFF16866A.toInt(), 0xFFE45B86.toInt(), 0xFFFF9F43.toInt(),
    0xFF5266D8.toInt(), 0xFFDB2777.toInt(), 0xFFFFFFFF.toInt(),
    0xFF171717.toInt(), 0xFF252B43.toInt(), 0xFFB8C1D9.toInt()
)

@Composable
fun ThemeStudioScreen(onBack: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var theme by remember { mutableStateOf(KeyboardThemeStore.load(context)) }

    fun update(next: KeyboardThemeConfig) {
        theme = next.copy(name = "Custom")
        KeyboardThemeStore.save(context, theme)
    }

    Surface(Modifier.fillMaxSize(), color = ThemePage) {
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Default.ArrowBack, null, tint = Color.White)
                }
                Column(Modifier.weight(1f)) {
                    Text("THEME STUDIO", color = Color.White,
                        fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                    Text("Customize the real typing keyboard", color = Color(0xFF22D3EE),
                        fontSize = 12.sp)
                }
                Icon(Icons.Default.Palette, null, tint = Color(0xFF22D3EE))
            }

            ThemePreview(theme)

            ThemeSection("READY-MADE THEMES", "Choose a complete color style") {
                KeyboardThemeStore.presets.chunked(2).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        row.forEach { preset ->
                            Column(
                                Modifier.weight(1f)
                                    .border(
                                        if (theme.name == preset.name) 2.dp else 1.dp,
                                        if (theme.name == preset.name) Color(0xFF22D3EE) else Color(0xFF343B52),
                                        RoundedCornerShape(14.dp)
                                    )
                                    .clickable {
                                        theme = preset
                                        KeyboardThemeStore.applyPreset(context, preset)
                                    }
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    listOf(preset.backgroundColor, preset.keyColor, preset.accentColor)
                                        .forEach { color ->
                                            Box(Modifier.weight(1f).height(28.dp)
                                                .background(Color(color), RoundedCornerShape(6.dp)))
                                        }
                                }
                                Text(preset.name, color = Color.White, fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold)
                            }
                        }
                        if (row.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }

            ThemeSection("KEYBOARD COLORS", "Choose colors for each keyboard element") {
                ThemeColorPicker("Keyboard background", theme.backgroundColor) {
                    update(theme.copy(backgroundColor = it))
                }
                ThemeColorPicker("Normal key color", theme.keyColor) {
                    update(theme.copy(keyColor = it))
                }
                ThemeColorPicker("Special key color", theme.accentColor) {
                    update(theme.copy(accentColor = it))
                }
                ThemeColorPicker("Main character color", theme.textColor) {
                    update(theme.copy(textColor = it))
                }
                ThemeColorPicker("Corner character color", theme.secondaryTextColor) {
                    update(theme.copy(secondaryTextColor = it))
                }
                ThemeColorPicker("Key border color", theme.borderColor.takeIf { it != 0 } ?: 0xFF343B52.toInt()) {
                    update(theme.copy(borderColor = it, borderWidthDp = if (theme.borderWidthDp == 0f) 1f else theme.borderWidthDp))
                }
            }

            ThemeSection("KEY SHAPE & SPACING", "Fine-tune keyboard density and appearance") {
                ThemeSlider("Corner radius", "${theme.cornerRadiusDp.toInt()} dp",
                    theme.cornerRadiusDp, 0f, 24f) {
                    update(theme.copy(cornerRadiusDp = it))
                }
                ThemeSlider("Key spacing", "${theme.keySpacingDp.toInt()} dp",
                    theme.keySpacingDp, 0f, 12f) {
                    update(theme.copy(keySpacingDp = it))
                }
                ThemeSlider("Border thickness", "${theme.borderWidthDp.toInt()} dp",
                    theme.borderWidthDp, 0f, 4f) {
                    update(theme.copy(borderWidthDp = it))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Background gradient", color = Color.White,
                            fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        Text("Blend the background into a second color",
                            color = Color(0xFF929DB8), fontSize = 11.sp)
                    }
                    Switch(checked = theme.gradientEnabled,
                        onCheckedChange = { update(theme.copy(gradientEnabled = it)) })
                }
                ThemeColorPicker("Gradient end color", theme.gradientEndColor) {
                    update(theme.copy(gradientEndColor = it))
                }
            }

            OutlinedButton(
                onClick = {
                    theme = KeyboardThemeStore.presets.first()
                    KeyboardThemeStore.save(context, theme)
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Reset to default theme") }

            Text("Theme changes are saved automatically and apply to the keyboard the next time it redraws.",
                color = Color(0xFF7F8AA6), fontSize = 11.sp,
                modifier = Modifier.align(Alignment.CenterHorizontally).padding(bottom = 18.dp))
        }
    }
}

@Composable
private fun ThemePreview(theme: KeyboardThemeConfig) {
    Column(
        Modifier.fillMaxWidth()
            .background(Color(theme.backgroundColor), RoundedCornerShape(20.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text("LIVE PREVIEW", color = Color(theme.secondaryTextColor),
            fontSize = 10.sp, fontWeight = FontWeight.Bold)
        listOf("QWERTYUIOP", "ASDFGHJKL", "⇧ZXCVBNM⌫").forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                row.forEach { letter ->
                    Box(Modifier.weight(1f).height(35.dp)
                        .background(Color(theme.keyColor), RoundedCornerShape(theme.cornerRadiusDp.dp)),
                        contentAlignment = Alignment.Center) {
                        Text(letter.toString(), color = Color(theme.textColor), fontSize = 12.sp)
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            listOf("?123", ",", "space", ".", "↵").forEachIndexed { index, label ->
                Box(Modifier.weight(if (index == 2) 4.5f else 1f).height(34.dp)
                    .background(Color(if (index == 0 || index == 4) theme.accentColor else theme.keyColor),
                        RoundedCornerShape(theme.cornerRadiusDp.dp)),
                    contentAlignment = Alignment.Center) {
                    Text(label, color = Color(theme.textColor), fontSize = 10.sp)
                }
            }
        }
    }
}

@Composable
private fun ThemeSection(title: String, subtitle: String, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().background(ThemePanel, RoundedCornerShape(18.dp)).padding(15.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, color = Color(0xFF22D3EE), fontSize = 10.sp,
                fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            Text(subtitle, color = Color(0xFF9BA5C0), fontSize = 11.sp)
        }
        content()
    }
}

@Composable
private fun ThemeColorPicker(title: String, selected: Int, onSelect: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Text(title, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            themeSwatches.chunked(6).first().forEach { color ->
                Box(Modifier.weight(1f).height(30.dp)
                    .background(Color(color), RoundedCornerShape(8.dp))
                    .border(if (selected == color) 2.dp else 1.dp,
                        if (selected == color) Color(0xFF22D3EE) else Color(0xFF4A5268),
                        RoundedCornerShape(8.dp))
                    .clickable { onSelect(color) })
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            themeSwatches.drop(6).forEach { color ->
                Box(Modifier.weight(1f).height(30.dp)
                    .background(Color(color), RoundedCornerShape(8.dp))
                    .border(if (selected == color) 2.dp else 1.dp,
                        if (selected == color) Color(0xFF22D3EE) else Color(0xFF4A5268),
                        RoundedCornerShape(8.dp))
                    .clickable { onSelect(color) })
            }
        }
    }
}

@Composable
private fun ThemeSlider(title: String, valueLabel: String, value: Float,
                        min: Float, max: Float, onChange: (Float) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, color = Color.White, fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Text(valueLabel, color = Color(0xFF22D3EE), fontSize = 12.sp)
        }
        Slider(value = value.coerceIn(min, max), onValueChange = onChange,
            valueRange = min..max,
            colors = SliderDefaults.colors(thumbColor = Color(0xFF22D3EE),
                activeTrackColor = ThemeAccent, inactiveTrackColor = Color(0xFF343B52)))
    }
}
