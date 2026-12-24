package com.keycraft.keyboard

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.UUID
import kotlin.math.abs

private val EditorBackground = Color(0xFF080A14)
private val EditorPanel = Color(0xFF14182A)
private val EditorKeyColor = Color(0xFF252B43)
private val EditorPurple = Color(0xFF8B5CF6)
private val EditorCyan = Color(0xFF22D3EE)

@Composable
fun AdvancedKeyEditorScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val layout = remember { LayoutStore.getActive(context) }
    var model by remember(layout.id) { mutableStateOf(AdvancedKeyStore.get(context, layout)) }
    var selectedId by remember { mutableStateOf(model.rows.firstOrNull()?.firstOrNull()?.id) }
    var showAddDialog by remember { mutableStateOf(false) }
    var addLabel by remember { mutableStateOf("") }
    var addOutput by remember { mutableStateOf("") }
    var addBehavior by remember { mutableStateOf(KeyBehavior.CHARACTER) }
    var behaviorMenu by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf<String?>(null) }

    val selectedLocation = model.rows.indexOfFirst { row -> row.any { it.id == selectedId } }
    val selectedKey = model.rows.getOrNull(selectedLocation)
        ?.firstOrNull { it.id == selectedId }

    fun update(next: EditableKeyboardLayout) {
        model = next
        AdvancedKeyStore.save(context, next)
    }

    fun moveKey(rowIndex: Int, from: Int, to: Int) {
        val rows = model.rows.map { it.toMutableList() }.toMutableList()
        if (rowIndex !in rows.indices || from !in rows[rowIndex].indices) return
        val destination = to.coerceIn(0, rows[rowIndex].lastIndex)
        if (from == destination) return
        val key = rows[rowIndex].removeAt(from)
        rows[rowIndex].add(destination, key)
        update(model.copy(rows = rows.map { it.toList() }))
    }

    fun replaceSelected(transform: (EditableKey) -> EditableKey) {
        val id = selectedId ?: return
        update(model.copy(rows = model.rows.map { row ->
            row.map { key -> if (key.id == id) transform(key) else key }
        }))
    }

    Surface(Modifier.fillMaxSize(), color = EditorBackground) {
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()
                .verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Default.ArrowBack, null, tint = Color.White)
                }
                Column(Modifier.weight(1f)) {
                    Text("ADVANCED KEY EDITOR", color = Color.White,
                        fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)
                    Text("Stage 3 • Drag, resize and customize",
                        color = EditorCyan, fontSize = 12.sp)
                }
                Icon(Icons.Default.Tune, null, tint = EditorCyan)
            }

            Column(
                Modifier.fillMaxWidth().background(EditorPanel, RoundedCornerShape(18.dp))
                    .padding(15.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("EDITING ACTIVE LAYOUT", color = EditorCyan,
                    fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Text(layout.name, color = Color.White, fontSize = 20.sp,
                    fontWeight = FontWeight.Bold)
                Text("Changes are saved on this device as you edit.",
                    color = Color(0xFFADB5CA), fontSize = 12.sp)
            }

            Column(
                Modifier.fillMaxWidth().background(EditorPanel, RoundedCornerShape(18.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("KEYBOARD CANVAS", color = Color.White,
                        fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Text("Hold + drag to reorder", color = EditorCyan, fontSize = 10.sp)
                }

                model.rows.forEachIndexed { rowIndex, row ->
                    Row(
                        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        row.forEachIndexed { keyIndex, key ->
                            val isSelected = key.id == selectedId
                            Column(
                                Modifier.width((48 * key.width).dp)
                                    .height((43 * key.height).dp)
                                    .background(
                                        if (isSelected) EditorPurple else EditorKeyColor,
                                        RoundedCornerShape(9.dp)
                                    )
                                    .pointerInput(rowIndex, keyIndex, row.size) {
                                        var travel = 0f
                                        detectDragGestures(
                                            onDragStart = { travel = 0f },
                                            onDrag = { change, amount ->
                                                change.consume()
                                                travel += amount.x
                                                val threshold = 34.dp.toPx()
                                                if (abs(travel) >= threshold) {
                                                    val direction = if (travel > 0) 1 else -1
                                                    moveKey(rowIndex, keyIndex, keyIndex + direction)
                                                    travel = 0f
                                                }
                                            }
                                        )
                                    }
                            ) {
                                TextButton(
                                    onClick = { selectedId = key.id },
                                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(key.label, color = Color.White,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1)
                                }
                            }
                        }
                    }
                }

                Button(
                    onClick = {
                        addLabel = ""
                        addOutput = ""
                        addBehavior = KeyBehavior.CHARACTER
                        showAddDialog = true
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = EditorPurple)
                ) {
                    Icon(Icons.Default.Add, null)
                    Spacer(Modifier.width(7.dp))
                    Text("Add key")
                }
            }

            if (selectedKey != null) {
                Column(
                    Modifier.fillMaxWidth().background(EditorPanel, RoundedCornerShape(18.dp))
                        .padding(15.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("SELECTED KEY", color = EditorCyan,
                        fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    Text(selectedKey.label, color = Color.White,
                        fontSize = 25.sp, fontWeight = FontWeight.Bold)
                    Text("Behavior: ${selectedKey.behavior.wireValue}",
                        color = Color(0xFFADB5CA), fontSize = 12.sp)

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Key width", color = Color.White, modifier = Modifier.weight(1f))
                        IconButton(
                            onClick = {
                                replaceSelected { it.copy(width = (it.width - 0.2f).coerceAtLeast(0.6f)) }
                            }
                        ) { Icon(Icons.Default.Remove, "Narrower", tint = EditorCyan) }
                        Text("${(selectedKey.width * 100).toInt()}%",
                            color = Color.White, fontWeight = FontWeight.Bold)
                        IconButton(
                            onClick = {
                                replaceSelected { it.copy(width = (it.width + 0.2f).coerceAtMost(2.5f)) }
                            }
                        ) { Icon(Icons.Default.Add, "Wider", tint = EditorCyan) }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Key height", color = Color.White, modifier = Modifier.weight(1f))
                        IconButton(
                            onClick = {
                                replaceSelected { it.copy(height = (it.height - 0.1f).coerceAtLeast(0.7f)) }
                            }
                        ) { Icon(Icons.Default.Remove, "Shorter", tint = EditorCyan) }
                        Text("${(selectedKey.height * 100).toInt()}%",
                            color = Color.White, fontWeight = FontWeight.Bold)
                        IconButton(
                            onClick = {
                                replaceSelected { it.copy(height = (it.height + 0.1f).coerceAtMost(1.4f)) }
                            }
                        ) { Icon(Icons.Default.Add, "Taller", tint = EditorCyan) }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                val target = (selectedLocation - 1).coerceAtLeast(0)
                                if (target != selectedLocation) {
                                    val rows = model.rows.map { it.toMutableList() }.toMutableList()
                                    val key = rows[selectedLocation].first { it.id == selectedId }
                                    rows[selectedLocation].removeAll { it.id == selectedId }
                                    rows[target].add(key)
                                    update(model.copy(rows = rows.map { it.toList() }))
                                }
                            },
                            modifier = Modifier.weight(1f),
                            enabled = selectedLocation > 0
                        ) { Text("Move up a row") }
                        OutlinedButton(
                            onClick = {
                                val target = (selectedLocation + 1).coerceAtMost(model.rows.lastIndex)
                                if (target != selectedLocation) {
                                    val rows = model.rows.map { it.toMutableList() }.toMutableList()
                                    val key = rows[selectedLocation].first { it.id == selectedId }
                                    rows[selectedLocation].removeAll { it.id == selectedId }
                                    rows[target].add(key)
                                    update(model.copy(rows = rows.map { it.toList() }))
                                }
                            },
                            modifier = Modifier.weight(1f),
                            enabled = selectedLocation < model.rows.lastIndex
                        ) { Text("Move down a row") }
                    }

                    OutlinedButton(
                        onClick = {
                            if (selectedKey.locked) {
                                notice = "This essential key is protected."
                            } else {
                                val rows = model.rows.map { row ->
                                    row.filterNot { it.id == selectedId }
                                }.filter { it.isNotEmpty() }
                                update(model.copy(rows = rows))
                                selectedId = rows.firstOrNull()?.firstOrNull()?.id
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !selectedKey.locked,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFFF7B86))
                    ) {
                        Icon(Icons.Default.Delete, null)
                        Spacer(Modifier.width(6.dp))
                        Text("Remove selected key")
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        model = AdvancedKeyStore.get(context, layout)
                        selectedId = model.rows.firstOrNull()?.firstOrNull()?.id
                        notice = "Layout reset to its original preset."
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("Reset") }
                Button(
                    onClick = {
                        AdvancedKeyStore.save(context, model)
                        notice = "Your custom keyboard layout is saved."
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = EditorPurple)
                ) { Text("Save layout") }
            }

            Text("KEYCRAFT • STAGE 3 EDITOR PREVIEW",
                color = Color(0xFF68718A), fontSize = 10.sp,
                modifier = Modifier.align(Alignment.CenterHorizontally))
        }
    }

    if (showAddDialog) {
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Add a custom key") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    OutlinedTextField(
                        value = addLabel,
                        onValueChange = { addLabel = it.take(8) },
                        label = { Text("Key label") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = addOutput,
                        onValueChange = { addOutput = it.take(32) },
                        label = { Text("Text to insert") },
                        singleLine = true
                    )
                    Box {
                        OutlinedButton(onClick = { behaviorMenu = true }) {
                            Text("Action: ${addBehavior.wireValue}")
                        }
                        DropdownMenu(
                            expanded = behaviorMenu,
                            onDismissRequest = { behaviorMenu = false }
                        ) {
                            KeyBehavior.entries.forEach { behavior ->
                                DropdownMenuItem(
                                    text = { Text(behavior.wireValue) },
                                    onClick = {
                                        addBehavior = behavior
                                        behaviorMenu = false
                                    }
                                )
                            }
                        }
                    }
                    Text("For a character key, the output is inserted when tapped.",
                        color = Color.Gray, fontSize = 11.sp)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val label = addLabel.trim()
                        if (label.isNotEmpty()) {
                            val key = EditableKey(
                                id = UUID.randomUUID().toString(),
                                label = label,
                                output = addOutput.ifBlank { label },
                                behavior = addBehavior
                            )
                            val rows = model.rows.map { it.toMutableList() }.toMutableList()
                            if (rows.isEmpty()) rows.add(mutableListOf())
                            rows.last().add(key)
                            update(model.copy(rows = rows.map { it.toList() }))
                            selectedId = key.id
                            showAddDialog = false
                        }
                    },
                    enabled = addLabel.isNotBlank()
                ) { Text("Add") }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text("Cancel") }
            }
        )
    }

    notice?.let { message ->
        AlertDialog(
            onDismissRequest = { notice = null },
            title = { Text("KeyCraft") },
            text = { Text(message) },
            confirmButton = { TextButton(onClick = { notice = null }) { Text("OK") } }
        )
    }
}
