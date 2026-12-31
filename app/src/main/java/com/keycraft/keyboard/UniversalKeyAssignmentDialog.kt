package com.keycraft.keyboard

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog

private val KeyDialogBg = Color(0xFF111729)
private val KeyDialogPanel = Color(0xFF1B243A)
private val KeyDialogAccent = Color(0xFF8B5CF6)
private val KeyDialogCyan = Color(0xFF22D3EE)
private val KeyDialogMuted = Color(0xFF9BA5C0)

@Composable
internal fun UniversalKeyAssignmentDialog(
    initialLabel: String,
    initialOutput: String,
    initialDirectionalOutputs: Map<UnifiedSwipeDirection, KeyOutput> = emptyMap(),
    initialWidthWeight: Float = 1f,
    initialHeightWeight: Float = 1f,
    onDismiss: () -> Unit,
    onSave: (String, KeyOutput, Map<UnifiedSwipeDirection, KeyOutput>, Float, Float) -> Unit,
    onDelete: (() -> Unit)? = null
) {
    val positions = listOf(
        UnifiedSwipeDirection.UP_LEFT, UnifiedSwipeDirection.UP, UnifiedSwipeDirection.UP_RIGHT,
        UnifiedSwipeDirection.LEFT, null, UnifiedSwipeDirection.RIGHT,
        UnifiedSwipeDirection.DOWN_LEFT, UnifiedSwipeDirection.DOWN, UnifiedSwipeDirection.DOWN_RIGHT
    )
    val names = listOf("↖", "↑", "↗", "←", "MAIN", "→", "↙", "↓", "↘")
    val context = androidx.compose.ui.platform.LocalContext.current
    val baseSuggestions = listOf(
        "a","b","c","1","2","3","@space","@enter","@backspace","@delete",
        "@tab","@escape","@shift","ctrl","alt","meta","pc:BACKSLASH",
        "pc:DPAD_LEFT","pc:DPAD_RIGHT","pc:DPAD_UP","pc:DPAD_DOWN",
        "pc:HOME","pc:MOVE_END","pc:PAGE_UP","pc:PAGE_DOWN","pc:INSERT",
        "pc:F1","pc:F2","pc:F3","pc:F4","pc:F5","pc:F6","pc:F7","pc:F8",
        "pc:F9","pc:F10","pc:F11","pc:F12",
        "@copy","@cut","@paste","@select_all","@undo","@redo","@clipboard","@switch_language"
    )
    val panelSuggestions = remember(context) { CustomKeyboardPanelStore.all(context).map { "@${it.code}" } }
    val suggestions = baseSuggestions + listOf("@main", "@numpad", "@emoji") + panelSuggestions
    var label by remember(initialLabel) { mutableStateOf(initialLabel) }
    var keyWidth by remember(initialWidthWeight) { mutableStateOf(initialWidthWeight.coerceIn(0.5f, 3f)) }
    var keyHeight by remember(initialHeightWeight) { mutableStateOf(initialHeightWeight.coerceIn(0.7f, 1.4f)) }
    var search by remember { mutableStateOf("") }
    var activePosition by remember { mutableStateOf<UnifiedSwipeDirection?>(null) }
    var mainOutput by remember(initialOutput, initialLabel) { mutableStateOf(initialOutput.ifBlank { initialLabel }) }
    val directional = remember(initialLabel, initialOutput, initialDirectionalOutputs) {
        mutableStateMapOf<UnifiedSwipeDirection, KeyOutput>().apply { putAll(initialDirectionalOutputs) }
    }
    val currentText = if (activePosition == null) mainOutput
        else directional[activePosition]?.let(LegacyKeyOutputCodec::encode).orEmpty()
    val filtered = suggestions.filter { it.contains(search, true) }.take(18)

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(26.dp),
            color = KeyDialogBg,
            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF35415F)),
            shadowElevation = 20.dp
        ) {
            Column(
                Modifier.fillMaxWidth().padding(18.dp).heightIn(max = 680.dp),
                verticalArrangement = Arrangement.spacedBy(13.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("CONFIGURE KEY", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
                        Text("Set the main output and all eight swipe directions", color = KeyDialogMuted, fontSize = 11.sp)
                    }
                    Surface(shape = RoundedCornerShape(12.dp), color = KeyDialogCyan.copy(alpha = 0.12f)) {
                        Text("KEY", color = KeyDialogCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp))
                    }
                }
                HorizontalDivider(color = Color(0xFF303B56))
                Column(
                    Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(11.dp)
                ) {
                    OutlinedTextField(
                        value = label, onValueChange = { label = it.take(32) },
                        label = { Text("Key label") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                        colors = keyDialogFieldColors()
                    )
                    Surface(color = KeyDialogPanel, shape = RoundedCornerShape(14.dp)) {
                        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("KEY WIDTH", color = KeyDialogCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                Text("${(keyWidth * 100).toInt()}%", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                            Slider(value = keyWidth, onValueChange = { keyWidth = it }, valueRange = 0.5f..3f)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("KEY HEIGHT", color = KeyDialogCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                Text("${(keyHeight * 100).toInt()}%", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                            Slider(value = keyHeight, onValueChange = { keyHeight = it }, valueRange = 0.7f..1.4f)
                            Text("Resize this key independently from the rest of its row.", color = KeyDialogMuted, fontSize = 10.sp)
                        }
                    }
                    Text("DIRECTION MAP", color = KeyDialogCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text("Choose which position you are editing", color = KeyDialogMuted, fontSize = 11.sp)
                    positions.chunked(3).forEachIndexed { rowIndex, row ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                            row.forEachIndexed { colIndex, direction ->
                                val index = rowIndex * 3 + colIndex
                                val selected = activePosition == direction
                                Surface(
                                    onClick = { activePosition = direction },
                                    modifier = Modifier.weight(1f).height(54.dp),
                                    shape = RoundedCornerShape(13.dp),
                                    color = if (selected) KeyDialogAccent.copy(alpha = 0.34f) else KeyDialogPanel,
                                    border = androidx.compose.foundation.BorderStroke(
                                        if (selected) 1.5.dp else 1.dp,
                                        if (selected) KeyDialogCyan else Color(0xFF3A4664)
                                    )
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(names[index], color = if (selected) Color.White else KeyDialogCyan,
                                            fontSize = if (direction == null) 11.sp else 22.sp,
                                            fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                    Surface(color = KeyDialogPanel, shape = RoundedCornerShape(14.dp)) {
                        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(if (activePosition == null) "MAIN KEY OUTPUT" else "OUTPUT · ${activePosition?.wireName?.uppercase()}",
                                color = KeyDialogCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            OutlinedTextField(
                                value = currentText,
                                onValueChange = { value ->
                                    if (activePosition == null) mainOutput = value.take(64)
                                    else if (value.isBlank()) directional.remove(activePosition)
                                    else directional[activePosition!!] = LegacyKeyOutputCodec.decode(value)
                                },
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text("Search or enter output") }, singleLine = true,
                                colors = keyDialogFieldColors()
                            )
                        }
                    }
                    OutlinedTextField(
                        value = search, onValueChange = { search = it.take(40) },
                        modifier = Modifier.fillMaxWidth(), label = { Text("Find a key or action") },
                        singleLine = true, colors = keyDialogFieldColors()
                    )
                    Text("QUICK ASSIGN", color = KeyDialogCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    filtered.chunked(3).forEach { group ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            group.forEach { item ->
                                AssistChip(
                                    onClick = {
                                        if (activePosition == null) mainOutput = item
                                        else directional[activePosition!!] = LegacyKeyOutputCodec.decode(item)
                                        if (label.isBlank()) label = item.removePrefix("@").removePrefix("pc:")
                                    },
                                    label = { Text(item, maxLines = 1, fontSize = 10.sp) },
                                    colors = AssistChipDefaults.assistChipColors(
                                        containerColor = KeyDialogPanel,
                                        labelColor = Color(0xFFD9DFF0)
                                    )
                                )
                            }
                            repeat(3 - group.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
                HorizontalDivider(color = Color(0xFF303B56))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    if (onDelete != null) {
                        TextButton(onClick = onDelete) { Text("Delete key", color = Color(0xFFFF8798)) }
                    }
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = onDismiss) { Text("Cancel", color = KeyDialogMuted) }
                    Button(
                        onClick = {
                            if (label.isNotBlank() && mainOutput.isNotBlank()) {
                                onSave(label.trim(), LegacyKeyOutputCodec.decode(mainOutput), directional.toMap(), keyWidth, keyHeight)
                            }
                        },
                        enabled = label.isNotBlank() && mainOutput.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = KeyDialogAccent),
                        shape = RoundedCornerShape(12.dp)
                    ) { Text("Save key") }
                }
            }
        }
    }
}

@Composable
private fun keyDialogFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = Color.White,
    unfocusedTextColor = Color.White,
    focusedBorderColor = KeyDialogCyan,
    unfocusedBorderColor = Color(0xFF46516D),
    focusedLabelColor = KeyDialogCyan,
    unfocusedLabelColor = KeyDialogMuted,
    cursorColor = KeyDialogCyan
)
