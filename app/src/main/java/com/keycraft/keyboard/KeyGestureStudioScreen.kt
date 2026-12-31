package com.keycraft.keyboard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val GestureNight = Color(0xFF080A14)
private val GesturePanel = Color(0xFF14182A)
private val GestureCyan = Color(0xFF22D3EE)
private val GesturePurple = Color(0xFF8B5CF6)

@Composable
fun KeyGestureStudioScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    if (UnifiedKeyboardStore.active(context) != null) {
        UnifiedKeyGestureStudioScreen(onBack)
    } else {
        LegacyKeyGestureStudioScreen(onBack)
    }
}

@Composable
private fun LegacyKeyGestureStudioScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var layouts by remember { mutableStateOf(LayoutStore.getLayouts(context)) }
    var layoutId by remember { mutableStateOf(LayoutStore.getActive(context).id) }
    val layout = layouts.firstOrNull { it.id == layoutId } ?: LayoutStore.getActive(context)
    var model by remember(layoutId) { mutableStateOf(AdvancedKeyStore.get(context, layout)) }
    var selectedKeyId by remember(layoutId) { mutableStateOf(model.rows.flatten().firstOrNull()?.id.orEmpty()) }
    var layoutMenu by remember { mutableStateOf(false) }
    var keyMenu by remember { mutableStateOf(false) }
    var config by remember { mutableStateOf(SwipeTypingSettings.load(context)) }
    val directions = listOf(
        "up_left" to "↖ Up-left", "up" to "↑ Up", "up_right" to "↗ Up-right",
        "left" to "← Left", "right" to "→ Right",
        "down_left" to "↙ Down-left", "down" to "↓ Down", "down_right" to "↘ Down-right"
    )
    val key = model.rows.flatten().firstOrNull { it.id == selectedKeyId }
    fun updateKey(transform: (EditableKey) -> EditableKey) {
        val id = selectedKeyId
        val updated = model.copy(rows = model.rows.map { row ->
            row.map { item -> if (item.id == id) transform(item) else item }
        })
        model = updated
        AdvancedKeyStore.save(context, updated)
    }
    fun updateConfig(next: SwipeTypingConfig) {
        config = next
        SwipeTypingSettings.save(context, next)
    }

    Surface(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color(0xFF11172B), Color(0xFF080A14)))), color = Color.Transparent) {
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()
                .verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Default.ArrowBack, null, tint = Color.White)
                }
                Column(Modifier.weight(1f)) {
                    Text("KEY GESTURE STUDIO", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                    Text("Build your own eight-direction keyboard", color = GestureCyan, fontSize = 11.sp)
                }
            }

            Column(Modifier.fillMaxWidth().background(GesturePanel, RoundedCornerShape(16.dp)).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("SELECT LAYOUT", color = GestureCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Box {
                    OutlinedButton(onClick = { layoutMenu = true }, modifier = Modifier.fillMaxWidth()) {
                        Text(layout.name, color = Color.White)
                    }
                    DropdownMenu(expanded = layoutMenu, onDismissRequest = { layoutMenu = false }) {
                        layouts.forEach { item ->
                            DropdownMenuItem(text = { Text(item.name) }, onClick = {
                                layoutMenu = false
                                layoutId = item.id
                                model = AdvancedKeyStore.get(context, item)
                                selectedKeyId = model.rows.flatten().firstOrNull()?.id.orEmpty()
                            })
                        }
                    }
                }
                Text("SELECT KEY", color = GestureCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Box {
                    OutlinedButton(onClick = { keyMenu = true }, modifier = Modifier.fillMaxWidth(),
                        enabled = model.rows.flatten().isNotEmpty()) {
                        Text(key?.label ?: "Choose a key", color = Color.White)
                    }
                    DropdownMenu(expanded = keyMenu, onDismissRequest = { keyMenu = false }) {
                        model.rows.flatten().forEach { item ->
                            DropdownMenuItem(text = { Text(item.label) }, onClick = {
                                selectedKeyId = item.id
                                keyMenu = false
                            })
                        }
                    }
                }
            }

            Column(Modifier.fillMaxWidth().background(GesturePanel, RoundedCornerShape(16.dp)).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("GESTURES FOR THIS KEY", color = Color.White, fontWeight = FontWeight.Bold)
                        Text("Tap stays as the key's normal output.", color = Color(0xFFADB5CA), fontSize = 11.sp)
                    }
                    Switch(checked = key?.directionalEnabled ?: false, enabled = key != null,
                        onCheckedChange = { enabled -> updateKey { it.copy(directionalEnabled = enabled) } })
                }
                val cells = listOf(listOf("up_left", "up", "up_right"), listOf("left", "tap", "right"), listOf("down_left", "down", "down_right"))
                cells.forEach { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        row.forEach { direction ->
                            val output = if (direction == "tap") key?.output.orEmpty()
                                else key?.directionalOutputs?.get(direction).orEmpty()
                            Column(Modifier.weight(1f).height(58.dp)
                                .background(if (direction == "tap") GesturePurple else Color(0xFF252B43), RoundedCornerShape(9.dp))
                                .padding(4.dp), horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center) {
                                Text(when(direction) {
                                    "up_left" -> "↖"; "up" -> "↑"; "up_right" -> "↗"
                                    "left" -> "←"; "tap" -> "TAP"; "right" -> "→"
                                    "down_left" -> "↙"; "down" -> "↓"; else -> "↘"
                                }, color = Color(0xFFBFC8E5), fontSize = 11.sp)
                                Text(output.ifBlank { "—" }, color = Color.White, fontSize = 12.sp, maxLines = 1)
                            }
                        }
                    }
                }
                Text("ASSIGN SWIPE ACTIONS", color = GestureCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                directions.forEach { (direction, title) ->
                    val value = key?.directionalOutputs?.get(direction).orEmpty()
                    OutlinedTextField(
                        value = value,
                        onValueChange = { next ->
                            updateKey { item ->
                                item.copy(directionalOutputs = item.directionalOutputs.toMutableMap().apply {
                                    if (next.isBlank()) remove(direction) else put(direction, next.take(32))
                                })
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        label = { Text(title) },
                        placeholder = { Text("Text or command, e.g. @space") },
                        supportingText = { Text("Commands: @space, @backspace, @enter, @shift, @symbols, @switch_layout") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White, unfocusedTextColor = Color.White,
                            focusedBorderColor = GesturePurple, unfocusedBorderColor = Color(0xFF414761),
                            focusedLabelColor = GestureCyan, unfocusedLabelColor = Color.Gray
                        )
                    )
                }
                Text("Changes save automatically to this layout and key.", color = GestureCyan, fontSize = 11.sp)
            }

            Column(Modifier.fillMaxWidth().background(GesturePanel, RoundedCornerShape(16.dp)).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("GLOBAL GESTURE SETTINGS", color = GestureCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                SettingSwitch("Enable eight-direction gestures", config.enabled) { updateConfig(config.copy(enabled = it)) }
                SettingSwitch("Show direction hints on keys", config.showDirectionalHints) { updateConfig(config.copy(showDirectionalHints = it)) }
                SettingSwitch("Haptic feedback", config.hapticFeedback) { updateConfig(config.copy(hapticFeedback = it)) }
                SettingSwitch("Directional repeat", config.directionalRepeatEnabled) { updateConfig(config.copy(directionalRepeatEnabled = it)) }
                Text("Swipe distance: ${config.minimumDistanceDp.toInt()} dp", color = Color.White)
                Slider(value = config.minimumDistanceDp, onValueChange = {
                    updateConfig(config.copy(minimumDistanceDp = it))
                }, valueRange = 8f..70f)
                Text("Gesture timeout: ${config.maximumGestureDurationMs} ms", color = Color.White)
                Slider(value = config.maximumGestureDurationMs.toFloat(), onValueChange = {
                    updateConfig(config.copy(maximumGestureDurationMs = it.toLong()))
                }, valueRange = 150f..1200f)
                Text("Diagonal sensitivity: ${(config.diagonalRatio * 100).toInt()}%", color = Color.White)
                Slider(value = config.diagonalRatio, onValueChange = {
                    updateConfig(config.copy(diagonalRatio = it))
                }, valueRange = 0.25f..0.9f)
            }
        }
    }
}

@Composable
private fun SettingSwitch(title: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, color = Color.White, modifier = Modifier.weight(1f), fontSize = 13.sp)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
