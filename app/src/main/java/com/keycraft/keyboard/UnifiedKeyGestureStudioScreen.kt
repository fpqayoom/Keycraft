package com.keycraft.keyboard

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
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

private val UnifiedGestureNight = Color(0xFF080A14)
private val UnifiedGesturePanel = Color(0xFF14182A)
private val UnifiedGestureCyan = Color(0xFF22D3EE)
private val UnifiedGesturePurple = Color(0xFF8B5CF6)

@Composable
fun UnifiedKeyGestureStudioScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var layouts by remember { mutableStateOf(UnifiedKeyboardStore.all(context)) }
    var layoutId by remember { mutableStateOf(UnifiedKeyboardStore.active(context)?.id.orEmpty()) }
    var layoutMenu by remember { mutableStateOf(false) }
    var keyMenu by remember { mutableStateOf(false) }
    var config by remember { mutableStateOf(SwipeTypingSettings.load(context)) }
    var notice by remember { mutableStateOf<String?>(null) }
    val layout = layouts.firstOrNull { it.id == layoutId }
    val layer = layout?.defaultLayer()
    val keys = layer?.rows?.flatten().orEmpty()
    var selectedKeyId by remember(layoutId) { mutableStateOf(keys.firstOrNull()?.id.orEmpty()) }
    val key = keys.firstOrNull { it.id == selectedKeyId }
    val panelActions = remember { CustomKeyboardPanelStore.all(context) }
    val panelActionTokens = listOf(
        "@numpad" to "Number Pad",
        "@emoji" to "Emoji"
    ) + panelActions.map { "@${it.code}" to "${it.name} (@${it.code})" } + listOf("@main" to "Main keyboard")
    val directions = listOf(
        "up_left" to "↖ Up-left", "up" to "↑ Up", "up_right" to "↗ Up-right",
        "left" to "← Left", "right" to "→ Right",
        "down_left" to "↙ Down-left", "down" to "↓ Down", "down_right" to "↘ Down-right"
    )

    fun updateConfig(next: SwipeTypingConfig) {
        config = next
        SwipeTypingSettings.save(context, next)
    }
    fun updateKey(transform: (UnifiedKey) -> UnifiedKey) {
        val current = layout ?: return
        val activeLayer = current.defaultLayer() ?: return
        val changedRows = activeLayer.rows.map { row ->
            row.map { item -> if (item.id == selectedKeyId) transform(item) else item }
        }
        val changed = current.copy(layers = current.layers.map { item ->
            if (item.id == activeLayer.id) item.copy(rows = changedRows) else item
        })
        if (UnifiedKeyboardStore.save(context, changed)) {
            layouts = UnifiedKeyboardStore.all(context)
        } else {
            notice = if (current.builtIn) "This is a built-in layout. Create an editable copy in Universal Layout Editor first."
                else "Could not save the gesture assignment."
        }
    }
    fun selectLayout(id: String) {
        val chosen = UnifiedKeyboardStore.get(context, id) ?: return
        if (chosen.builtIn) {
            notice = "Create an editable copy of this built-in layout before changing its gestures."
            return
        }
        if (UnifiedKeyboardStore.setActive(context, id)) {
            layoutId = id
            layouts = UnifiedKeyboardStore.all(context)
        } else notice = "Could not activate this layout."
    }

    Surface(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color(0xFF11172B), Color(0xFF080A14)))), color = Color.Transparent) {
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()
                .verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                Modifier.fillMaxWidth().padding(bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Default.ArrowBack, null, tint = Color.White)
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("GESTURE STUDIO", color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.4.sp)
                    Text("Make every swipe do more.", color = UnifiedGestureCyan, fontSize = 12.sp)
                }
                Box(
                    Modifier.background(Color(0xFF1B2940), RoundedCornerShape(12.dp))
                        .border(1.dp, UnifiedGestureCyan.copy(alpha = 0.28f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 10.dp, vertical = 7.dp)
                ) {
                    Text("8-WAY", color = UnifiedGestureCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
            Column(
                Modifier.fillMaxWidth()
                    .background(
                        androidx.compose.ui.graphics.Brush.linearGradient(
                            listOf(Color(0xFF202B4A), Color(0xFF171B32), Color(0xFF252044))
                        ), RoundedCornerShape(22.dp)
                    )
                    .border(1.dp, Color(0xFF6673A8).copy(alpha = 0.35f), RoundedCornerShape(22.dp))
                    .padding(17.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("YOUR KEY. YOUR RULES.", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Text("Assign an action to each direction, then fine-tune how gestures feel across your keyboard.", color = Color(0xFFCAD4EC), fontSize = 12.sp, lineHeight = 18.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    listOf("↗ 8 directions", "⌁ Custom actions", "✦ Auto-save").forEach { item ->
                        Box(Modifier.background(Color.White.copy(alpha = 0.08f), RoundedCornerShape(9.dp)).padding(horizontal = 9.dp, vertical = 6.dp)) {
                            Text(item, color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
            Column(Modifier.fillMaxWidth().background(Color(0xFF141B2D), RoundedCornerShape(20.dp)).border(1.dp, Color(0xFF35415F), RoundedCornerShape(20.dp)).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(11.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("SETUP", color = UnifiedGestureCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                        Text("Choose your layout and key", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    }
                    Text("01", color = Color(0xFF697795), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                Text("ACTIVE KEYBOARD LAYOUT", color = Color(0xFF9DAAC7), fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
                Box {
                    OutlinedButton(onClick = { layoutMenu = true }, modifier = Modifier.fillMaxWidth()) {
                        Text(layout?.name ?: "Choose layout", color = Color.White)
                    }
                    DropdownMenu(expanded = layoutMenu, onDismissRequest = { layoutMenu = false }) {
                        layouts.forEach { item ->
                            DropdownMenuItem(text = { Text(item.name) }, onClick = {
                                layoutMenu = false
                                selectLayout(item.id)
                            })
                        }
                    }
                }
                Text("KEY TO CUSTOMIZE", color = Color(0xFF9DAAC7), fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
                Box {
                    OutlinedButton(onClick = { keyMenu = true }, modifier = Modifier.fillMaxWidth(), enabled = keys.isNotEmpty()) {
                        Text(key?.label ?: "Choose a key", color = Color.White)
                    }
                    DropdownMenu(expanded = keyMenu, onDismissRequest = { keyMenu = false }) {
                        keys.forEach { item ->
                            DropdownMenuItem(text = { Text(item.label) }, onClick = {
                                selectedKeyId = item.id
                                keyMenu = false
                            })
                        }
                    }
                }
                Text("You're editing the real saved key used by the keyboard.", color = Color(0xFF9DAAC7), fontSize = 11.sp)
                Text("PANEL ACTIONS", color = UnifiedGestureCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    panelActionTokens.forEach { (token, title) ->
                        AssistChip(onClick = { updateKey { it.copy(output = LegacyKeyOutputCodec.decode(token)) } }, label = { Text(title) })
                    }
                }
                OutlinedTextField(
                    value = key?.output?.let(LegacyKeyOutputCodec::encode).orEmpty(),
                    onValueChange = { next -> updateKey { it.copy(output = LegacyKeyOutputCodec.decode(next.take(32))) } },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = key != null && layout?.builtIn == false,
                    singleLine = true,
                    label = { Text("Tap output (normal key action)") },
                    placeholder = { Text("Text or command, e.g. @space") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White, unfocusedTextColor = Color.White,
                        focusedBorderColor = UnifiedGesturePurple, unfocusedBorderColor = Color(0xFF414761),
                        focusedLabelColor = UnifiedGestureCyan, unfocusedLabelColor = Color.Gray
                    )
                )
            }
            Column(Modifier.fillMaxWidth().background(Color(0xFF141B2D), RoundedCornerShape(20.dp))
                .border(1.dp, Color(0xFF35415F), RoundedCornerShape(20.dp)).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(11.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("GESTURE MAP", color = UnifiedGestureCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                        Text("Eight ways to interact", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Text("Tap stays as the key's normal output.", color = Color(0xFFADB5CA), fontSize = 11.sp)
                    }
                    Switch(checked = key?.directionalEnabled ?: false, enabled = key != null && layout?.builtIn == false,
                        onCheckedChange = { enabled -> updateKey { it.copy(directionalEnabled = enabled) } })
                }
                val cells = listOf(listOf("up_left", "up", "up_right"), listOf("left", "tap", "right"), listOf("down_left", "down", "down_right"))
                cells.forEach { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        row.forEach { direction ->
                            val output = if (direction == "tap") key?.output?.let(LegacyKeyOutputCodec::encode).orEmpty()
                                else key?.directionalOutputs?.get(UnifiedSwipeDirection.fromWireName(direction))?.let(LegacyKeyOutputCodec::encode).orEmpty()
                            Column(Modifier.weight(1f).height(58.dp)
                                 .background(if (direction == "tap") androidx.compose.ui.graphics.Brush.linearGradient(listOf(Color(0xFF8B5CF6), Color(0xFF6242C7))) else androidx.compose.ui.graphics.Brush.linearGradient(listOf(Color(0xFF202A40), Color(0xFF202A40))), RoundedCornerShape(12.dp))
                                .border(1.dp, if (direction == "tap") Color(0xFFB69BFF) else Color(0xFF3A4664), RoundedCornerShape(12.dp))
                                .padding(4.dp), horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center) {
                                Text(when(direction) {
                                    "up_left" -> "↖"; "up" -> "↑"; "up_right" -> "↗"
                                    "left" -> "←"; "tap" -> "TAP"; "right" -> "→"
                                    "down_left" -> "↙"; "down" -> "↓"; else -> "↘"
                                }, color = Color(0xFFBFC8E5), fontSize = 11.sp)
                                Text(output.ifBlank { "—" }, color = if (output.isBlank()) Color(0xFF74819D) else Color.White, fontSize = 11.sp, maxLines = 1, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("DIRECTION ACTIONS", color = UnifiedGestureCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    Spacer(Modifier.weight(1f))
                    Text("02 / 03", color = Color(0xFF697795), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
                directions.forEach { (wireName, title) ->
                    val direction = UnifiedSwipeDirection.fromWireName(wireName)!!
                    val value = key?.directionalOutputs?.get(direction)?.let(LegacyKeyOutputCodec::encode).orEmpty()
                    OutlinedTextField(
                        value = value,
                        onValueChange = { next ->
                            updateKey { item ->
                                val outputs = item.directionalOutputs.toMutableMap()
                                if (next.isBlank()) outputs.remove(direction)
                                else outputs[direction] = LegacyKeyOutputCodec.decode(next.take(32))
                                item.copy(directionalOutputs = outputs)
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = key != null && layout?.builtIn == false,
                        singleLine = true,
                        label = { Text(title) },
                        placeholder = { Text("Text or command, e.g. @space") },
                        supportingText = { Text("Commands: @space, @backspace, @enter, @shift, @symbols, @switch_layout") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White, unfocusedTextColor = Color.White,
                            focusedBorderColor = UnifiedGesturePurple, unfocusedBorderColor = Color(0xFF414761),
                            focusedLabelColor = UnifiedGestureCyan, unfocusedLabelColor = Color.Gray
                        )
                    )
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        panelActionTokens.forEach { (token, actionTitle) ->
                            AssistChip(onClick = {
                                updateKey { item -> item.copy(directionalOutputs = item.directionalOutputs.toMutableMap().apply {
                                    put(direction, LegacyKeyOutputCodec.decode(token))
                                }) }
                            }, label = { Text(actionTitle) })
                        }
                    }
                }
                Text("Changes save directly to the active universal layout used by the keyboard.", color = UnifiedGestureCyan, fontSize = 11.sp)
                Divider(color = Color(0xFF343B56))
                Text("LONG-PRESS ACTION", color = UnifiedGestureCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = key?.longPressOutput?.let(LegacyKeyOutputCodec::encode).orEmpty(),
                    onValueChange = { next ->
                        updateKey { it.copy(longPressOutput = next.trim().takeIf(String::isNotBlank)?.take(32)?.let(LegacyKeyOutputCodec::decode)) }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = key != null && layout?.builtIn == false,
                    singleLine = true,
                    label = { Text("Action when this key is held (500 ms)") },
                    placeholder = { Text("Leave empty to disable, e.g. @escape") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White, unfocusedTextColor = Color.White,
                        focusedBorderColor = UnifiedGesturePurple, unfocusedBorderColor = Color(0xFF414761),
                        focusedLabelColor = UnifiedGestureCyan, unfocusedLabelColor = Color.Gray
                    )
                )
                GestureSettingSwitch(
                    "Repeat this key while held",
                    key?.repeatPolicy != KeyRepeatPolicy.NEVER
                ) { enabled ->
                    updateKey { it.copy(repeatPolicy = if (enabled) KeyRepeatPolicy.DELAYED_REPEAT else KeyRepeatPolicy.NEVER) }
                }
                Text("Repeat timing follows the existing Keyboard Settings. A long-press action takes priority over normal key repeat.", color = Color(0xFFADB5CA), fontSize = 11.sp)
            }
            Column(Modifier.fillMaxWidth().background(Color(0xFF141B2D), RoundedCornerShape(20.dp))
                .border(1.dp, Color(0xFF35415F), RoundedCornerShape(20.dp)).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("PREFERENCES", color = UnifiedGestureCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                Text("Tune gesture behavior", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Text("03 / 03  ·  Applies across your keyboard", color = Color(0xFF9DAAC7), fontSize = 11.sp)
                GestureSettingSwitch("Enable eight-direction gestures", config.enabled) { updateConfig(config.copy(enabled = it)) }
                GestureSettingSwitch("Show direction hints on keys", config.showDirectionalHints) { updateConfig(config.copy(showDirectionalHints = it)) }
                GestureSettingSwitch("Haptic feedback", config.hapticFeedback) { updateConfig(config.copy(hapticFeedback = it)) }
                GestureSettingSwitch("Directional repeat", config.directionalRepeatEnabled) { updateConfig(config.copy(directionalRepeatEnabled = it)) }
                GestureSliderLabel("Swipe distance", "${config.minimumDistanceDp.toInt()} dp")
                Slider(value = config.minimumDistanceDp, onValueChange = { updateConfig(config.copy(minimumDistanceDp = it)) }, valueRange = 8f..70f)
                GestureSliderLabel("Gesture timeout", "${config.maximumGestureDurationMs} ms")
                Slider(value = config.maximumGestureDurationMs.toFloat(), onValueChange = { updateConfig(config.copy(maximumGestureDurationMs = it.toLong())) }, valueRange = 150f..1200f)
                GestureSliderLabel("Diagonal sensitivity", "${(config.diagonalRatio * 100).toInt()}%")
                Slider(value = config.diagonalRatio, onValueChange = { updateConfig(config.copy(diagonalRatio = it)) }, valueRange = 0.25f..0.9f)
            }
        }
    }
    notice?.let { message ->
        AlertDialog(onDismissRequest = { notice = null }, title = { Text("KeyCraft") }, text = { Text(message) },
            confirmButton = { TextButton(onClick = { notice = null }) { Text("OK") } })
    }
}

@Composable
private fun GestureSettingSwitch(title: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, color = Color.White, modifier = Modifier.weight(1f), fontSize = 13.sp)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}


@Composable
private fun GestureSliderLabel(title: String, value: String) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, color = Color(0xFFE4EAF8), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
        Text(value, color = UnifiedGestureCyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}
