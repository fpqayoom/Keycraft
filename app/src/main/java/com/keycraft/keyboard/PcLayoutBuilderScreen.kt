package com.keycraft.keyboard

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val PcStudioBg = Color(0xFF080A14)
private val PcStudioPanel = Color(0xFF14182A)
private val PcStudioAccent = Color(0xFF8B5CF6)
private val PcStudioCyan = Color(0xFF22D3EE)

private fun pcKey(label: String, output: String = if (label.length == 1 && label[0].isLetter()) label.lowercase() else label, weight: Float = 1f) =
    PcCustomKey(label, output, weight)

private fun pcTemplateRows(template: String): List<List<PcCustomKey>> = when (template) {
    "Gaming" -> listOf(
        listOf(pcKey("Esc", "pc:ESC"), pcKey("1"), pcKey("2"), pcKey("3"), pcKey("4"), pcKey("5"), pcKey("6"), pcKey("7"), pcKey("8"), pcKey("9"), pcKey("0")),
        listOf(pcKey("Tab", "pc:TAB", 1.4f), pcKey("Q"), pcKey("W"), pcKey("E"), pcKey("R"), pcKey("T"), pcKey("Y"), pcKey("U"), pcKey("I"), pcKey("O"), pcKey("P")),
        listOf(pcKey("Ctrl", "ctrl", 1.4f), pcKey("A"), pcKey("S"), pcKey("D"), pcKey("F"), pcKey("G"), pcKey("H"), pcKey("J"), pcKey("K"), pcKey("L")),
        listOf(pcKey("Shift", "shift", 1.5f), pcKey("Z"), pcKey("X"), pcKey("C"), pcKey("V"), pcKey("B"), pcKey("N"), pcKey("M"), pcKey("Shift", "shift", 1.5f)),
        listOf(pcKey("Alt", "alt"), pcKey("Space", "space", 4f), pcKey("Enter", "enter", 1.4f), pcKey("←", "pc:DPAD_LEFT"), pcKey("↓", "pc:DPAD_DOWN"), pcKey("→", "pc:DPAD_RIGHT"))
    )
    "Numeric Pad" -> listOf(
        listOf(pcKey("Num", "pc:NUM"), pcKey("/", "pc:NUM_DIV"), pcKey("*", "pc:NUM_MUL"), pcKey("-", "pc:NUM_SUB")),
        listOf(pcKey("7", "pc:NUM7"), pcKey("8", "pc:NUM8"), pcKey("9", "pc:NUM9"), pcKey("+", "pc:NUM_ADD")),
        listOf(pcKey("4", "pc:NUM4"), pcKey("5", "pc:NUM5"), pcKey("6", "pc:NUM6"), pcKey("Enter", "pc:NUM_ENTER")),
        listOf(pcKey("1", "pc:NUM1"), pcKey("2", "pc:NUM2"), pcKey("3", "pc:NUM3"), pcKey(".", "pc:NUM_DOT")),
        listOf(pcKey("0", "pc:NUM0", 2f), pcKey("=", "pc:NUM_EQUALS"))
    )
    "Navigation" -> listOf(
        listOf(pcKey("Ins", "pc:INSERT"), pcKey("Home", "pc:HOME"), pcKey("PgUp", "pc:PAGE_UP")),
        listOf(pcKey("Del", "pc:FORWARD_DEL"), pcKey("End", "pc:MOVE_END"), pcKey("PgDn", "pc:PAGE_DOWN")),
        listOf(pcKey("←", "pc:DPAD_LEFT"), pcKey("↑", "pc:DPAD_UP"), pcKey("↓", "pc:DPAD_DOWN"), pcKey("→", "pc:DPAD_RIGHT")),
        listOf(pcKey("PrtSc", "pc:SYSRQ"), pcKey("ScrLk", "pc:SCROLL_LOCK"), pcKey("Pause", "pc:BREAK"))
    )
    "Compact Laptop" -> listOf(
        listOf(pcKey("Esc", "pc:ESC"), pcKey("F1", "pc:F1"), pcKey("F2", "pc:F2"), pcKey("F3", "pc:F3"), pcKey("F4", "pc:F4"), pcKey("F5", "pc:F5"), pcKey("F6", "pc:F6"), pcKey("F7", "pc:F7"), pcKey("F8", "pc:F8"), pcKey("F9", "pc:F9"), pcKey("F10", "pc:F10"), pcKey("F11", "pc:F11"), pcKey("F12", "pc:F12")),
        listOf(pcKey("`", "`"), pcKey("1"), pcKey("2"), pcKey("3"), pcKey("4"), pcKey("5"), pcKey("6"), pcKey("7"), pcKey("8"), pcKey("9"), pcKey("0"), pcKey("-", "-"), pcKey("=", "="), pcKey("⌫", "backspace", 1.6f)),
        listOf(pcKey("Tab", "pc:TAB", 1.4f)) + "QWERTYUIOP".map { pcKey(it.toString()) } + listOf(pcKey("[", "["), pcKey("]", "]")),
        listOf(pcKey("Caps", "pc:CAPS", 1.5f)) + "ASDFGHJKL".map { pcKey(it.toString()) } + listOf(pcKey("Enter", "enter", 1.6f)),
        listOf(pcKey("Shift", "shift", 1.7f)) + "ZXCVBNM".map { pcKey(it.toString()) } + listOf(pcKey("Shift", "shift", 1.7f)),
        listOf(pcKey("Ctrl", "ctrl", 1.3f), pcKey("Win", "meta"), pcKey("Alt", "alt"), pcKey("Space", "space", 4f), pcKey("AltGr", "pc:ALT_RIGHT"), pcKey("Menu", "pc:MENU"))
    )
    "Blank" -> emptyList()
    else -> listOf(
        listOf(pcKey("Esc", "pc:ESC"), pcKey("F1", "pc:F1"), pcKey("F2", "pc:F2"), pcKey("F3", "pc:F3"), pcKey("F4", "pc:F4"), pcKey("F5", "pc:F5"), pcKey("F6", "pc:F6"), pcKey("F7", "pc:F7"), pcKey("F8", "pc:F8"), pcKey("F9", "pc:F9"), pcKey("F10", "pc:F10"), pcKey("F11", "pc:F11"), pcKey("F12", "pc:F12")),
        listOf(pcKey("`", "`")) + "1234567890".map { pcKey(it.toString()) } + listOf(pcKey("-", "-"), pcKey("=", "="), pcKey("⌫", "backspace", 1.5f)),
        listOf(pcKey("Tab", "pc:TAB", 1.4f)) + "QWERTYUIOP".map { pcKey(it.toString()) } + listOf(pcKey("[", "["), pcKey("]", "]")),
        listOf(pcKey("Caps", "pc:CAPS", 1.5f)) + "ASDFGHJKL".map { pcKey(it.toString()) } + listOf(pcKey("Enter", "enter", 1.5f)),
        listOf(pcKey("Shift", "shift", 1.7f)) + "ZXCVBNM".map { pcKey(it.toString()) } + listOf(pcKey(",", ","), pcKey(".", "."), pcKey("/", "/"), pcKey("Shift", "shift", 1.7f)),
        listOf(pcKey("Ctrl", "ctrl", 1.3f), pcKey("Win", "meta"), pcKey("Alt", "alt"), pcKey("Space", "space", 4f), pcKey("AltGr", "pc:ALT_RIGHT"), pcKey("Menu", "pc:MENU"), pcKey("Ctrl", "ctrl", 1.3f))
    )
}

@Composable
fun PcLayoutBuilderScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var profiles by remember { mutableStateOf(PcCustomLayoutStore.all(context)) }
    var name by remember { mutableStateOf("My PC Layout") }
    var rows by remember { mutableStateOf(pcTemplateRows("Full PC")) }
    var editingId by remember { mutableStateOf<String?>(null) }
    var editingKey by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var addToRow by remember { mutableIntStateOf(-1) }
    var keyLabel by remember { mutableStateOf("") }
    var keyOutput by remember { mutableStateOf("") }
    var keyWeight by remember { mutableFloatStateOf(1f) }
    var dialog by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf<String?>(null) }
    var importText by remember { mutableStateOf("") }
    var showImport by remember { mutableStateOf(false) }
    var draggedKey by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    val density = androidx.compose.ui.platform.LocalDensity.current

    fun refresh() { profiles = PcCustomLayoutStore.all(context) }
    fun shareLayout(layout: PcCustomLayout) {
        val json = PcCustomLayoutStore.exportJson(layout)
        val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("KeyCraft PC layout", json))
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/json"
            putExtra(Intent.EXTRA_SUBJECT, "KeyCraft layout: ${layout.name}")
            putExtra(Intent.EXTRA_TEXT, json)
        }
        context.startActivity(Intent.createChooser(intent, "Share KeyCraft layout"))
    }
    fun moveDraggedKey(fromRow: Int, fromCol: Int, dx: Float, dy: Float) {
        val source = rows.getOrNull(fromRow)?.getOrNull(fromCol) ?: return
        val rowStep = with(density) { 88.dp.toPx() }
        val keyStep = with(density) { 48.dp.toPx() }
        val targetRow = (fromRow + (dy / rowStep).toInt()).coerceIn(rows.indices)
        val next = rows.map { it.toMutableList() }.toMutableList()
        next[fromRow].removeAt(fromCol)
        if (next[fromRow].isEmpty() && next.size > 1) next.removeAt(fromRow)
        val adjustedTarget = if (targetRow > fromRow && next.size < rows.size) targetRow - 1 else targetRow
        val safeTarget = adjustedTarget.coerceIn(next.indices)
        val insertAt = if (safeTarget == fromRow) {
            (fromCol + (dx / keyStep).toInt()).coerceIn(0, next[safeTarget].size)
        } else {
            (dx / keyStep).toInt().coerceIn(0, next[safeTarget].size)
        }
        next[safeTarget].add(insertAt, source)
        rows = next.map { it.toList() }
    }
    fun activatePcPreset() {
        val pcLayout = LayoutStore.getLayouts(context).firstOrNull { it.preset == "PC Full" }
            ?: LayoutStore.save(context, "PC Full", "PC Full")
        if (pcLayout != null) LayoutStore.setActive(context, pcLayout.id)
    }
    fun startNew(template: String = "Full PC") {
        editingId = null
        name = if (template == "Full PC") "My PC Layout" else "My $template Layout"
        rows = pcTemplateRows(template)
    }
    fun openKey(row: Int, col: Int) {
        val key = rows.getOrNull(row)?.getOrNull(col) ?: return
        editingKey = row to col
        addToRow = -1
        keyLabel = key.label
        keyOutput = key.output
        keyWeight = key.weight
        dialog = true
    }
    fun saveKey() {
        val position = editingKey
        if (position != null && keyLabel.isNotBlank() && keyOutput.isNotBlank()) {
            rows = rows.mapIndexed { r, row ->
                if (r != position.first) row else row.mapIndexed { c, key ->
                    if (c == position.second) PcCustomKey(keyLabel.trim().take(8), keyOutput.trim().take(40), keyWeight) else key
                }
            }
        } else if (position == null && keyLabel.isNotBlank() && keyOutput.isNotBlank()) {
            val targetRow = addToRow
            if (targetRow in rows.indices) {
                rows = rows.mapIndexed { i, row -> if (i == targetRow) row + PcCustomKey(keyLabel.trim().take(8), keyOutput.trim().take(40), keyWeight) else row }
            }
        }
        dialog = false
    }

    Surface(Modifier.fillMaxSize(), color = PcStudioBg) {
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()
                .verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, null, tint = Color.White) }
                Column(Modifier.weight(1f)) {
                    Text("CUSTOM PC LAYOUT BUILDER", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                    Text("Build a physical keyboard that fits your workflow", color = PcStudioCyan, fontSize = 11.sp)
                }
            }
            Column(Modifier.fillMaxWidth().background(PcStudioPanel, RoundedCornerShape(16.dp)).padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Text("START FROM A TEMPLATE", color = Color.White, fontWeight = FontWeight.Bold)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    listOf("Full PC", "Compact Laptop", "Gaming", "Numeric Pad", "Navigation", "Blank").forEach { template ->
                        FilterChip(selected = false, onClick = {
                            startNew(template)
                            notice = "$template template loaded. Customize its keys below."
                        }, label = { Text(template) })
                    }
                }
                OutlinedTextField(value = name, onValueChange = { name = it }, modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text("Layout name") })
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { importText = ""; showImport = true }, modifier = Modifier.weight(1f)) {
                        Text("Import profile")
                    }
                    OutlinedButton(onClick = {
                        val export = PcCustomLayoutStore.exportAllJson(context)
                        val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as ClipboardManager
                        clipboard.setPrimaryClip(ClipData.newPlainText("KeyCraft PC layouts", export))
                        notice = "All saved PC profiles copied as JSON. Paste or share the backup."
                    }, modifier = Modifier.weight(1f)) { Text("Export all") }
                }
                Text("EDIT KEYBOARD ROWS", color = PcStudioCyan, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                Text("Tap a key to edit it. Long-press and drag keys to reorder or move them between rows. Use arrows for precise moves.", color = Color(0xFFADB5CA), fontSize = 12.sp)
                rows.forEachIndexed { rowIndex, row ->
                    Column(Modifier.fillMaxWidth().background(Color(0xFF0D1120), RoundedCornerShape(10.dp)).padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("ROW ${rowIndex + 1}", color = PcStudioCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            TextButton(contentPadding = PaddingValues(2.dp), onClick = {
                                if (rowIndex > 0) {
                                    val next = rows.toMutableList()
                                    val moved = next.removeAt(rowIndex)
                                    next.add(rowIndex - 1, moved)
                                    rows = next
                                }
                            }) { Text("↑", color = Color.White) }
                            TextButton(contentPadding = PaddingValues(2.dp), onClick = {
                                if (rowIndex < rows.lastIndex) {
                                    val next = rows.toMutableList()
                                    val moved = next.removeAt(rowIndex)
                                    next.add(rowIndex + 1, moved)
                                    rows = next
                                }
                            }) { Text("↓", color = Color.White) }
                            TextButton(onClick = { rows = rows.filterIndexed { i, _ -> i != rowIndex } }) { Text("Remove row", color = Color(0xFFE87988)) }
                        }
                        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            row.forEachIndexed { colIndex, key ->
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Surface(
                                        onClick = { openKey(rowIndex, colIndex) },
                                        modifier = Modifier.pointerInput(rowIndex, colIndex, rows) {
                                            var dragX = 0f
                                            var dragY = 0f
                                            detectDragGesturesAfterLongPress(
                                                onDragStart = { draggedKey = rowIndex to colIndex; dragX = 0f; dragY = 0f },
                                                onDrag = { change, amount ->
                                                    change.consume()
                                                    dragX += amount.x
                                                    dragY += amount.y
                                                },
                                                onDragEnd = {
                                                    moveDraggedKey(rowIndex, colIndex, dragX, dragY)
                                                    draggedKey = null
                                                },
                                                onDragCancel = { draggedKey = null }
                                            )
                                        },
                                        color = if (draggedKey == (rowIndex to colIndex)) PcStudioAccent else Color(0xFF252B43),
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Box(Modifier.width((key.weight * 42).dp).height(38.dp), contentAlignment = Alignment.Center) {
                                            Text(key.label, color = Color.White, fontSize = 10.sp, maxLines = 1)
                                        }
                                    }
                                    Row {
                                        TextButton(contentPadding = PaddingValues(0.dp), onClick = {
                                            val next = row.toMutableList()
                                            if (colIndex > 0) { val item = next.removeAt(colIndex); next.add(colIndex - 1, item); rows = rows.toMutableList().also { it[rowIndex] = next } }
                                        }) { Text("‹", color = Color.White) }
                                        TextButton(contentPadding = PaddingValues(0.dp), onClick = {
                                            val next = row.toMutableList()
                                            if (colIndex < next.lastIndex) { val item = next.removeAt(colIndex); next.add(colIndex + 1, item); rows = rows.toMutableList().also { it[rowIndex] = next } }
                                        }) { Text("›", color = Color.White) }
                                    }
                                }
                            }
                        }
                        TextButton(onClick = {
                            editingKey = null
                            addToRow = rowIndex
                            keyLabel = ""
                            keyOutput = ""
                            keyWeight = 1f
                            dialog = true
                        }) { Icon(Icons.Default.Add, null); Text("Add key to this row") }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { if (rows.size < 14) rows = rows + listOf(listOf(pcKey("?", "?"))) }, modifier = Modifier.weight(1f)) { Icon(Icons.Default.Add, null); Text("Add row") }
                    Button(onClick = {
                        val saved = PcCustomLayoutStore.save(context, PcCustomLayout(editingId ?: java.util.UUID.randomUUID().toString(), name, rows))
                        if (saved != null) {
                            editingId = saved.id
                            PcCustomLayoutStore.activate(context, saved.id)
                            activatePcPreset()
                            refresh()
                            notice = "Layout saved and activated. PC Full is now selected."
                        } else notice = "Could not save. Check the name and ensure rows contain valid keys."
                    }, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = PcStudioAccent), enabled = name.isNotBlank() && rows.isNotEmpty()) { Text("Save & Activate") }
                }
            }
            Column(Modifier.fillMaxWidth().background(PcStudioPanel, RoundedCornerShape(16.dp)).padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("SAVED PC LAYOUTS", color = Color.White, fontWeight = FontWeight.Bold)
                if (profiles.isEmpty()) Text("Your saved layouts will appear here.", color = Color(0xFFADB5CA), fontSize = 12.sp)
                profiles.forEach { profile ->
                    Row(Modifier.fillMaxWidth().background(Color(0xFF1D2338), RoundedCornerShape(10.dp)).padding(9.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(profile.name, color = Color.White, fontWeight = FontWeight.SemiBold)
                            Text("${profile.rows.size} rows • ${profile.rows.sumOf { it.size }} keys", color = Color(0xFFADB5CA), fontSize = 11.sp)
                        }
                        TextButton(onClick = { shareLayout(profile) }) { Text("Share") }
                        TextButton(onClick = {
                            name = profile.name
                            editingId = profile.id
                            rows = profile.rows
                            PcCustomLayoutStore.activate(context, profile.id)
                            activatePcPreset()
                            notice = " ${profile.name} activated."
                        }) { Text("Use") }
                        IconButton(onClick = {
                            name = profile.name
                            editingId = profile.id
                            rows = profile.rows
                        }) { Icon(Icons.Default.Edit, null, tint = PcStudioCyan) }
                        IconButton(onClick = { PcCustomLayoutStore.delete(context, profile.id); refresh() }) { Icon(Icons.Default.Delete, null, tint = Color(0xFFE87988)) }
                    }
                }
            }
            Column(Modifier.fillMaxWidth().background(PcStudioPanel, RoundedCornerShape(14.dp)).padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("KEY OUTPUT CHEAT SHEET", color = PcStudioCyan, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                Text("Letters and symbols: enter the character itself (A → a). Special outputs: ctrl, shift, alt, meta, space, enter, backspace. Physical keys: pc:F1, pc:TAB, pc:HOME, pc:DPAD_LEFT, pc:NUM7, pc:NUM_ADD.", color = Color(0xFFADB5CA), fontSize = 11.sp)
            }
        }
    }

    if (showImport) {
        AlertDialog(
            onDismissRequest = { showImport = false },
            title = { Text("Import shared PC layout") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Paste a KeyCraft PC layout JSON profile or backup.")
                    OutlinedTextField(
                        value = importText, onValueChange = { importText = it },
                        modifier = Modifier.fillMaxWidth(), minLines = 5, maxLines = 9,
                        placeholder = { Text("Paste JSON here") }
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val count = PcCustomLayoutStore.importJson(context, importText)
                    showImport = false
                    refresh()
                    notice = if (count > 0) "$count profile(s) imported. Open Edit to customize or Use to activate."
                    else "Import failed. Check that this is a valid KeyCraft PC layout JSON file."
                }) { Text("Import") }
            },
            dismissButton = { TextButton(onClick = { showImport = false }) { Text("Cancel") } }
        )
    }

    if (dialog) {
        AlertDialog(
            onDismissRequest = { dialog = false },
            title = { Text(if (editingKey == null) "Add key" else "Edit key") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = keyLabel, onValueChange = { keyLabel = it }, label = { Text("Key label") }, singleLine = true)
                    OutlinedTextField(value = keyOutput, onValueChange = { keyOutput = it }, label = { Text("Key output") }, singleLine = true)
                    Text("Key width: ${"%.1f".format(keyWeight)}x", color = Color.Gray)
                    Slider(value = keyWeight, onValueChange = { keyWeight = it }, valueRange = 0.6f..3.5f)
                    if (editingKey != null) TextButton(onClick = {
                        val pos = editingKey!!
                        rows = rows.mapIndexed { r, row -> if (r == pos.first) row.filterIndexed { c, _ -> c != pos.second } else row }
                        dialog = false
                    }) { Text("Remove this key", color = Color(0xFFE87988)) }
                }
            },
            confirmButton = { TextButton(onClick = { saveKey() }) { Text("Save key") } },
            dismissButton = { TextButton(onClick = { dialog = false }) { Text("Cancel") } }
        )
    }
    notice?.let { message ->
        AlertDialog(onDismissRequest = { notice = null }, title = { Text("PC Layout Builder") }, text = { Text(message) }, confirmButton = { TextButton(onClick = { notice = null }) { Text("OK") } })
    }
}
