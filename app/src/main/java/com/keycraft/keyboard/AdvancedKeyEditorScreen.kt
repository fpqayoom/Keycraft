package com.keycraft.keyboard

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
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
    var layouts by remember { mutableStateOf(LayoutStore.getLayouts(context)) }
    var layout by remember { mutableStateOf(LayoutStore.getActive(context)) }
    var model by remember(layout.id) { mutableStateOf(AdvancedKeyStore.get(context, layout)) }
    var layoutName by remember(layout.id) { mutableStateOf(layout.name) }
    var selectedPreset by remember(layout.id) { mutableStateOf(layout.preset) }
    var selectedId by remember(layout.id) { mutableStateOf(model.rows.firstOrNull()?.firstOrNull()?.id) }
    var layoutMenu by remember { mutableStateOf(false) }
    var showAddDialog by remember { mutableStateOf(false) }
    var addLabel by remember { mutableStateOf("") }
    var addOutput by remember { mutableStateOf("") }
    var addBehavior by remember { mutableStateOf(KeyBehavior.CHARACTER) }
    var behaviorMenu by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf<String?>(null) }

    val keyBounds = remember { mutableStateMapOf<String, Rect>() }
    val rowBounds = remember { mutableStateMapOf<Int, Rect>() }
    var draggingId by remember { mutableStateOf<String?>(null) }
    var dragOrigin by remember { mutableStateOf(Offset.Zero) }
    var dragDelta by remember { mutableStateOf(Offset.Zero) }

    val selectedLocation = model.rows.indexOfFirst { row -> row.any { it.id == selectedId } }
    val selectedKey = model.rows.getOrNull(selectedLocation)?.firstOrNull { it.id == selectedId }

    fun persist(next: EditableKeyboardLayout) {
        model = next
        AdvancedKeyStore.save(context, next)
    }

    fun loadLayout(target: SavedKeyboardLayout) {
        LayoutStore.setActive(context, target.id)
        layout = target
        layoutName = target.name
        selectedPreset = target.preset
        model = AdvancedKeyStore.get(context, target)
        selectedId = model.rows.firstOrNull()?.firstOrNull()?.id
        layouts = LayoutStore.getLayouts(context)
        keyBounds.clear()
        rowBounds.clear()
    }

    fun saveLayout() {
        val saved = LayoutStore.save(context, layoutName, selectedPreset, layout.id)
        if (saved != null) {
            LayoutStore.setActive(context, saved.id)
            layout = saved
            model = model.copy(layoutId = saved.id)
            AdvancedKeyStore.save(context, model)
            layouts = LayoutStore.getLayouts(context)
            notice = "Layout saved and activated."
        }
    }

    fun moveKeyToDrop(keyId: String, drop: Offset) {
        val sourceRows = model.rows.map { it.toMutableList() }.toMutableList()
        val moving = sourceRows.asSequence().flatten().firstOrNull { it.id == keyId } ?: return
        sourceRows.forEach { row -> row.removeAll { it.id == keyId } }

        val nonEmptyRows = sourceRows.map { it.toMutableList() }.toMutableList()
        while (nonEmptyRows.size < model.rows.size) nonEmptyRows.add(mutableListOf())
        if (nonEmptyRows.isEmpty()) nonEmptyRows.add(mutableListOf())

        val targetRow = rowBounds.entries.minByOrNull { (_, rect) ->
            when {
                drop.y < rect.top -> rect.top - drop.y
                drop.y > rect.bottom -> drop.y - rect.bottom
                else -> 0f
            }
        }?.key?.coerceIn(0, nonEmptyRows.lastIndex) ?: 0

        val rowKeys = nonEmptyRows[targetRow]
        val insertAt = rowKeys.indexOfFirst { candidate ->
            val bounds = keyBounds[candidate.id]
            bounds != null && drop.x < bounds.center.x
        }.let { if (it < 0) rowKeys.size else it }

        rowKeys.add(insertAt, moving)
        val cleaned = nonEmptyRows.map { it.toList() }.filter { it.isNotEmpty() }
        persist(model.copy(rows = cleaned))
    }

    fun replaceSelected(transform: (EditableKey) -> EditableKey) {
        val id = selectedId ?: return
        persist(model.copy(rows = model.rows.map { row ->
            row.map { key -> if (key.id == id) transform(key) else key }
        }))
    }

    Surface(Modifier.fillMaxSize(), color = EditorBackground) {
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()
                .verticalScroll(androidx.compose.foundation.rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(13.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Default.ArrowBack, null, tint = Color.White)
                }
                Column(Modifier.weight(1f)) {
                    Text("KEYCRAFT LAYOUT EDITOR", color = Color.White,
                        fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                    Text("Design, arrange and customize in one place",
                        color = EditorCyan, fontSize = 11.sp)
                }
                Icon(Icons.Default.Tune, null, tint = EditorCyan)
            }

            Column(
                Modifier.fillMaxWidth().background(EditorPanel, RoundedCornerShape(16.dp))
                    .padding(13.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("SAVED LAYOUT", color = EditorCyan,
                            fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        Text(layout.name, color = Color.White, fontSize = 18.sp,
                            fontWeight = FontWeight.Bold)
                    }
                    Box {
                        OutlinedButton(onClick = { layoutMenu = true }) {
                            Icon(Icons.Default.Keyboard, null)
                            Spacer(Modifier.width(5.dp))
                            Text("Switch")
                        }
                        DropdownMenu(expanded = layoutMenu,
                            onDismissRequest = { layoutMenu = false }) {
                            layouts.forEach { item ->
                                DropdownMenuItem(
                                    text = { Text(if (item.id == layout.id) "✓  ${item.name}" else item.name) },
                                    onClick = {
                                        layoutMenu = false
                                        loadLayout(item)
                                    }
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = layoutName,
                    onValueChange = { layoutName = it.take(32) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("Layout name") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White, unfocusedTextColor = Color.White,
                        focusedBorderColor = EditorPurple, unfocusedBorderColor = Color(0xFF414761),
                        focusedLabelColor = EditorCyan, unfocusedLabelColor = Color.Gray
                    )
                )

                Text("PRESET", color = EditorCyan, fontSize = 10.sp,
                    fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    listOf("QWERTY", "Compact", "Split").forEach { preset ->
                        FilterChip(
                            selected = selectedPreset == preset,
                            onClick = { selectedPreset = preset },
                            label = { Text(preset) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = EditorPurple,
                                selectedLabelColor = Color.White,
                                labelColor = Color.White
                            )
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            val created = LayoutStore.save(
                                context, "My Custom Layout", "QWERTY", null
                            )
                            if (created != null) loadLayout(created)
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = EditorKeyColor)
                    ) { Icon(Icons.Default.Add, null); Spacer(Modifier.width(5.dp)); Text("New layout") }
                    Button(
                        onClick = { saveLayout() },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = EditorPurple)
                    ) { Text("Save layout") }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE)
                                as? android.content.ClipboardManager
                            clipboard?.setPrimaryClip(
                                android.content.ClipData.newPlainText(
                                    "KeyCraft gesture profile",
                                    AdvancedKeyStore.exportProfile(context, layout)
                                )
                            )
                            notice = "Gesture profile JSON copied. You can save or share the text."
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Export profile") }
                    OutlinedButton(
                        onClick = {
                            val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE)
                                as? android.content.ClipboardManager
                            val raw = clipboard?.primaryClip?.takeIf { it.itemCount > 0 }
                                ?.getItemAt(0)?.coerceToText(context)?.toString()
                            val imported = raw?.let {
                                AdvancedKeyStore.importProfile(context, layout.id, it)
                            }
                            if (imported != null) {
                                persist(imported)
                                selectedId = imported.rows.firstOrNull()?.firstOrNull()?.id
                                notice = "Gesture profile imported successfully."
                            } else {
                                notice = "Clipboard does not contain a valid KeyCraft profile JSON."
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Import clipboard") }
                }
            }

            Column(
                Modifier.fillMaxWidth().background(EditorPanel, RoundedCornerShape(16.dp))
                    .padding(11.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("KEYBOARD CANVAS", color = Color.White,
                        fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Text("Long-press + drag anywhere", color = EditorCyan, fontSize = 9.sp)
                }
                Text("Hold a key, move it across rows, then release to place it.",
                    color = Color(0xFFADB5CA), fontSize = 11.sp)

                model.rows.forEachIndexed { rowIndex, row ->
                    Row(
                        Modifier.fillMaxWidth()
                            .onGloballyPositioned { rowBounds[rowIndex] = it.boundsInRoot() },
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        row.forEach { key ->
                            val selected = key.id == selectedId
                            val isDragging = key.id == draggingId
                            Box(
                                Modifier
                                    .weight(key.width.coerceIn(0.6f, 2.5f))
                                    .height((42 * key.height).dp)
                                    .onGloballyPositioned { keyBounds[key.id] = it.boundsInRoot() }
                                    .graphicsLayer {
                                        if (isDragging) {
                                            translationX = dragDelta.x
                                            translationY = dragDelta.y
                                            shadowElevation = 16f
                                        }
                                    }
                                    .background(
                                        when {
                                            isDragging -> EditorCyan
                                            selected -> EditorPurple
                                            else -> EditorKeyColor
                                        },
                                        RoundedCornerShape(8.dp)
                                    )
                                    .pointerInput(key.id) {
                                        detectDragGesturesAfterLongPress(
                                            onDragStart = {
                                                selectedId = key.id
                                                draggingId = key.id
                                                dragOrigin = keyBounds[key.id]?.center ?: Offset.Zero
                                                dragDelta = Offset.Zero
                                            },
                                            onDrag = { change, amount ->
                                                change.consume()
                                                dragDelta += amount
                                            },
                                            onDragEnd = {
                                                val drop = dragOrigin + dragDelta
                                                moveKeyToDrop(key.id, drop)
                                                draggingId = null
                                                dragDelta = Offset.Zero
                                            },
                                            onDragCancel = {
                                                draggingId = null
                                                dragDelta = Offset.Zero
                                            }
                                        )
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    key.label,
                                    color = Color.White,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 13.sp,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            addLabel = ""
                            addOutput = ""
                            addBehavior = KeyBehavior.CHARACTER
                            showAddDialog = true
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = EditorPurple)
                    ) { Icon(Icons.Default.Add, null); Spacer(Modifier.width(5.dp)); Text("Add key") }
                    OutlinedButton(
                        onClick = { persist(model.copy(rows = model.rows + listOf(emptyList()))) },
                        modifier = Modifier.weight(1f)
                    ) { Text("Add row") }
                }
            }

            if (selectedKey != null) {
                Column(
                    Modifier.fillMaxWidth().background(EditorPanel, RoundedCornerShape(16.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    Text("KEY PROPERTIES", color = EditorCyan,
                        fontWeight = FontWeight.Bold, fontSize = 10.sp)
                    Text(selectedKey.label, color = Color.White,
                        fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Text("Action: ${selectedKey.behavior.wireValue}",
                        color = Color(0xFFADB5CA), fontSize = 11.sp)

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Eight-direction gestures", color = Color.White,
                                fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            Text("Enable or disable swipes for this key only",
                                color = Color(0xFFADB5CA), fontSize = 10.sp)
                        }
                        Switch(
                            checked = selectedKey.directionalEnabled,
                            onCheckedChange = { enabled ->
                                replaceSelected { it.copy(directionalEnabled = enabled) }
                            }
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Width", color = Color.White, modifier = Modifier.weight(1f))
                        IconButton(onClick = {
                            replaceSelected { it.copy(width = (it.width - 0.2f).coerceAtLeast(0.6f)) }
                        }) { Icon(Icons.Default.Remove, "Narrower", tint = EditorCyan) }
                        Text("${(selectedKey.width * 100).toInt()}%",
                            color = Color.White, fontWeight = FontWeight.Bold)
                        IconButton(onClick = {
                            replaceSelected { it.copy(width = (it.width + 0.2f).coerceAtMost(2.5f)) }
                        }) { Icon(Icons.Default.Add, "Wider", tint = EditorCyan) }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Height", color = Color.White, modifier = Modifier.weight(1f))
                        IconButton(onClick = {
                            replaceSelected { it.copy(height = (it.height - 0.1f).coerceAtLeast(0.7f)) }
                        }) { Icon(Icons.Default.Remove, "Shorter", tint = EditorCyan) }
                        Text("${(selectedKey.height * 100).toInt()}%",
                            color = Color.White, fontWeight = FontWeight.Bold)
                        IconButton(onClick = {
                            replaceSelected { it.copy(height = (it.height + 0.1f).coerceAtMost(1.4f)) }
                        }) { Icon(Icons.Default.Add, "Taller", tint = EditorCyan) }
                    }

                    Text("LIVE 3 × 3 GESTURE MAP", color = EditorCyan,
                        fontWeight = FontWeight.Bold, fontSize = 10.sp)
                    val gestureCells = listOf(
                        listOf("up_left", "up", "up_right"),
                        listOf("left", "tap", "right"),
                        listOf("down_left", "down", "down_right")
                    )
                    Column(
                        Modifier.fillMaxWidth().background(Color(0xFF090C18), RoundedCornerShape(12.dp))
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        gestureCells.forEach { line ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                line.forEach { direction ->
                                    val rawValue = if (direction == "tap") selectedKey.output
                                        else selectedKey.directionalOutputs[direction].orEmpty()
                                    val value = when (rawValue) {
                                        "@space" -> "␣"
                                        "@backspace" -> "⌫"
                                        "@enter" -> "↵"
                                        "@shift" -> "⇧"
                                        "@symbols" -> "☷"
                                        "@switch_layout" -> "⇄"
                                        "@tab" -> "⇥"
                                        "@select_all" -> "ALL"
                                        "@copy" -> "COPY"
                                        "@paste" -> "PASTE"
                                        else -> rawValue
                                    }
                                    val caption = when (direction) {
                                        "up_left" -> "↖"; "up" -> "↑"; "up_right" -> "↗"
                                        "left" -> "←"; "tap" -> "TAP"; "right" -> "→"
                                        "down_left" -> "↙"; "down" -> "↓"; else -> "↘"
                                    }
                                    Column(
                                        Modifier.weight(1f).height(54.dp)
                                            .background(if (direction == "tap") EditorPurple else EditorKeyColor,
                                                RoundedCornerShape(8.dp))
                                            .padding(3.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Text(caption, color = Color(0xFFBFC8E5), fontSize = 10.sp)
                                        Text(value.ifBlank { "—" }, color = Color.White,
                                            fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                    }
                                }
                            }
                        }
                    }
                    Text("Assign text or commands to each direction. Commands can insert a space, delete, enter, change shift/symbols, or switch layout.",
                        color = Color(0xFFADB5CA), fontSize = 11.sp)
                    Text("8-WAY SWIPE OUTPUTS", color = EditorCyan,
                        fontWeight = FontWeight.Bold, fontSize = 10.sp)
                    Text("Leave a direction empty to keep normal tap behavior.",
                        color = Color(0xFFADB5CA), fontSize = 11.sp)
                    listOf(
                        "up_left" to "↖ Up-left",
                        "up" to "↑ Up",
                        "up_right" to "↗ Up-right",
                        "left" to "← Left",
                        "right" to "→ Right",
                        "down_left" to "↙ Down-left",
                        "down" to "↓ Down",
                        "down_right" to "↘ Down-right"
                    ).forEach { (direction, title) ->
                        val assigned = selectedKey.directionalOutputs[direction].orEmpty()
                        val commandNames = listOf(
                            "Text character" to "",
                            "Space" to "@space",
                            "Backspace" to "@backspace",
                            "Enter" to "@enter",
                            "Shift" to "@shift",
                            "Symbols layer" to "@symbols",
                            "Next keyboard layout" to "@switch_layout"
                        )
                        var actionMenuExpanded by remember(selectedKey.id, direction) {
                            mutableStateOf(false)
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Box {
                                OutlinedButton(
                                    onClick = { actionMenuExpanded = true },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("$title action: " + (commandNames.firstOrNull { it.second == assigned }?.first
                                        ?: if (assigned.isBlank()) "Not assigned" else "Text: $assigned"))
                                }
                                DropdownMenu(
                                    expanded = actionMenuExpanded,
                                    onDismissRequest = { actionMenuExpanded = false }
                                ) {
                                    commandNames.forEach { (name, token) ->
                                        DropdownMenuItem(
                                            text = { Text(name) },
                                            onClick = {
                                                actionMenuExpanded = false
                                                replaceSelected { key ->
                                                    key.copy(directionalOutputs = key.directionalOutputs.toMutableMap().apply {
                                                        if (token.isBlank()) remove(direction) else put(direction, token)
                                                    })
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                            if (!assigned.startsWith("@")) {
                                OutlinedTextField(
                                    value = assigned,
                                    onValueChange = { value ->
                                        replaceSelected { key ->
                                            key.copy(directionalOutputs = key.directionalOutputs.toMutableMap().apply {
                                                if (value.isBlank()) remove(direction) else put(direction, value.take(32))
                                            })
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    label = { Text("$title character or text") },
                                    singleLine = true,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedTextColor = Color.White, unfocusedTextColor = Color.White,
                                        focusedBorderColor = EditorPurple, unfocusedBorderColor = Color(0xFF414761),
                                        focusedLabelColor = EditorCyan, unfocusedLabelColor = Color.Gray
                                    )
                                )
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            if (selectedKey.locked) {
                                notice = "This essential key is protected."
                            } else {
                                val remaining = model.rows.map { row ->
                                    row.filterNot { it.id == selectedId }
                                }.filter { it.isNotEmpty() }
                                persist(model.copy(rows = remaining))
                                selectedId = remaining.firstOrNull()?.firstOrNull()?.id
                            }
                        },
                        enabled = !selectedKey.locked,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFFF7B86))
                    ) { Icon(Icons.Default.Delete, null); Spacer(Modifier.width(5.dp)); Text("Remove key") }
                }
            }

            Text("KEYCRAFT • UNIFIED LAYOUT EDITOR",
                color = Color(0xFF68718A), fontSize = 10.sp,
                modifier = Modifier.align(Alignment.CenterHorizontally))
        }
    }

    if (showAddDialog) {
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Add custom key") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = addLabel, onValueChange = { addLabel = it.take(8) },
                        label = { Text("Key label") }, singleLine = true)
                    OutlinedTextField(value = addOutput, onValueChange = { addOutput = it.take(32) },
                        label = { Text("Text to insert") }, singleLine = true)
                    Box {
                        OutlinedButton(onClick = { behaviorMenu = true }) {
                            Text("Action: ${addBehavior.wireValue}")
                        }
                        DropdownMenu(expanded = behaviorMenu, onDismissRequest = { behaviorMenu = false }) {
                            KeyBehavior.entries.forEach { behavior ->
                                DropdownMenuItem(
                                    text = { Text(behavior.wireValue) },
                                    onClick = { addBehavior = behavior; behaviorMenu = false }
                                )
                            }
                        }
                    }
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
                            persist(model.copy(rows = rows.map { it.toList() }))
                            selectedId = key.id
                            showAddDialog = false
                        }
                    },
                    enabled = addLabel.isNotBlank()
                ) { Text("Add key") }
            },
            dismissButton = { TextButton(onClick = { showAddDialog = false }) { Text("Cancel") } }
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
