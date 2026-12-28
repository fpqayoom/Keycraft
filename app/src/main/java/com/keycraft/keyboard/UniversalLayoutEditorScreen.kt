package com.keycraft.keyboard

import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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

private val UniversalBg = Color(0xFF080A14)
private val UniversalPanel = Color(0xFF14182A)
private val UniversalKey = Color(0xFF252B43)
private val UniversalAccent = Color(0xFF8B5CF6)
private val UniversalCyan = Color(0xFF22D3EE)

@Composable
fun UniversalLayoutEditorScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var layout by remember { mutableStateOf(UnifiedKeyboardStore.active(context)) }
    var showLayouts by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<UnifiedKeyboardLayout?>(null) }
    var renameValue by remember { mutableStateOf("") }
    var editingKey by remember { mutableStateOf<UnifiedKey?>(null) }
    var addKeyRow by remember { mutableStateOf<Int?>(null) }
    var selectedKeyId by remember { mutableStateOf<String?>(null) }
    var notice by remember { mutableStateOf<String?>(null) }
    val keyBounds = remember { mutableStateMapOf<String, Rect>() }
    val rowBounds = remember { mutableStateMapOf<Int, Rect>() }
    var dragDelta by remember { mutableStateOf(Offset.Zero) }
    var draggingKeyId by remember { mutableStateOf<String?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) runCatching {
            val json = layout?.let { UnifiedKeyboardStore.exportJson(it) } ?: error("No layout selected")
            context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(json) } ?: error("Cannot write file")
            notice = "Layout exported successfully."
        }.onFailure { notice = "Could not export layout: ${it.message}" }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) runCatching {
            val raw = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: error("Cannot read file")
            val imported = UnifiedKeyboardStore.importJson(context, raw) ?: error("Invalid KeyCraft layout file")
            UnifiedKeyboardStore.setActive(context, imported.id)
            layout = imported
            notice = "Layout imported and activated."
        }.onFailure { notice = "Could not import layout: ${it.message}" }
    }

    fun update(next: UnifiedKeyboardLayout) {
        if (UnifiedKeyboardStore.save(context, next)) layout = next
        else notice = "Could not save this layout. Check its size or available storage."
    }
    fun ensureLayout(): UnifiedKeyboardLayout {
        layout?.let { return it }
        val created = UnifiedKeyboardStore.createBlank(context) ?: error("Could not create layout")
        UnifiedKeyboardStore.setActive(context, created.id)
        layout = created
        return created
    }
    fun changeRows(transform: (List<List<UnifiedKey>>) -> List<List<UnifiedKey>>) {
        val current = ensureLayout()
        val layer = current.defaultLayer() ?: return
        val changed = transform(layer.rows)
        update(current.copy(layers = current.layers.map { if (it.id == layer.id) it.copy(rows = changed) else it }))
        keyBounds.clear()
        rowBounds.clear()
    }
    fun addKey(rowIndex: Int, label: String, output: KeyOutput, directions: Map<UnifiedSwipeDirection, KeyOutput>) {
        val current = ensureLayout()
        val layer = current.defaultLayer() ?: return
        val rows = layer.rows.map { it.toMutableList() }.toMutableList()
        while (rows.size <= rowIndex) rows.add(mutableListOf())
        val key = UnifiedKey(
            id = UUID.randomUUID().toString(),
            label = label.take(32),
            output = output,
            role = when (output) {
                is KeyOutput.Command -> UnifiedKeyRole.ACTION
                is KeyOutput.Modifier -> UnifiedKeyRole.MODIFIER
                is KeyOutput.PhysicalKey -> UnifiedKeyRole.FUNCTION
                else -> UnifiedKeyRole.CHARACTER
            },
            directionalOutputs = directions
        )
        rows[rowIndex].add(key)
        update(current.copy(layers = current.layers.map { if (it.id == layer.id) it.copy(rows = rows.map { r -> r.toList() }) else it }))
        selectedKeyId = key.id
    }
    fun saveKey(key: UnifiedKey?, rowIndex: Int, label: String, output: KeyOutput, directions: Map<UnifiedSwipeDirection, KeyOutput>) {
        if (key == null) addKey(rowIndex, label, output, directions)
        else {
            val current = layout ?: return
            val layer = current.defaultLayer() ?: return
            val rows = layer.rows.map { row -> row.map { old ->
                if (old.id == key.id) old.copy(label = label, output = output, directionalOutputs = directions) else old
            } }
            update(current.copy(layers = current.layers.map { if (it.id == layer.id) it.copy(rows = rows) else it }))
        }
        editingKey = null
        addKeyRow = null
    }
    fun deleteKey(key: UnifiedKey) {
        val current = layout ?: return
        val layer = current.defaultLayer() ?: return
        val rows = layer.rows.map { row -> row.filterNot { it.id == key.id } }
        update(current.copy(layers = current.layers.map { if (it.id == layer.id) it.copy(rows = rows) else it }))
        if (selectedKeyId == key.id) selectedKeyId = null
        editingKey = null
        addKeyRow = null
        keyBounds.remove(key.id)
    }

    fun moveKey(keyId: String, target: Offset) {
        val current = layout ?: return
        val layer = current.defaultLayer() ?: return
        val rows = layer.rows.map { it.toMutableList() }.toMutableList()
        val source = rows.indexOfFirst { row -> row.any { it.id == keyId } }
        if (source < 0) return
        val key = rows[source].first { it.id == keyId }
        rows[source].removeAll { it.id == keyId }
        val targetRow = rowBounds.entries.minByOrNull { (_, rect) ->
            when { target.y < rect.top -> rect.top - target.y; target.y > rect.bottom -> target.y - rect.bottom; else -> 0f }
        }?.key?.coerceIn(0, rows.lastIndex.coerceAtLeast(0)) ?: source
        val destination = rows.getOrNull(targetRow) ?: return
        val insertAt = destination.indexOfFirst { other -> keyBounds[other.id]?.let { target.x < it.center.x } == true }
        if (insertAt >= 0) destination.add(insertAt, key) else destination.add(key)
        update(current.copy(layers = current.layers.map { if (it.id == layer.id) it.copy(rows = rows) else it }))
    }

    Surface(Modifier.fillMaxSize(), color = UniversalBg) {
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()
                .verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onBack) { Text("← Back") }
                Column(Modifier.weight(1f)) {
                    Text("UNIVERSAL LAYOUT EDITOR", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)
                    Text("One flexible keyboard. Build it your way.", color = UniversalCyan, fontSize = 11.sp)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Button(onClick = { showLayouts = true }, colors = ButtonDefaults.buttonColors(containerColor = UniversalAccent)) {
                    Text(layout?.name ?: "Choose layout")
                }
                OutlinedButton(onClick = { exportLauncher.launch((layout?.name ?: "KeyCraft").replace(Regex("[^A-Za-z0-9_-]"), "_") + ".keycraft.json") }) { Text("Export") }
                OutlinedButton(onClick = { importLauncher.launch(arrayOf("application/json", "text/json", "application/octet-stream")) }) { Text("Import") }
            }
            Text("Long-press a key and drag it to another position. Tap a key to edit it.", color = Color(0xFFADB5CA), fontSize = 12.sp)
            val appearance = layout ?: ensureLayout()
            Column(Modifier.fillMaxWidth().background(UniversalPanel, RoundedCornerShape(14.dp)).padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text("KEY APPEARANCE", color = UniversalCyan, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Main key label size", color = Color.White, modifier = Modifier.weight(1f), fontSize = 12.sp)
                    Text("${appearance.mainLabelSizeSp.toInt()} sp", color = UniversalCyan, fontSize = 11.sp)
                }
                Slider(value = appearance.mainLabelSizeSp, onValueChange = { update(appearance.copy(mainLabelSizeSp = it)) }, valueRange = 14f..36f)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Corner label size", color = Color.White, modifier = Modifier.weight(1f), fontSize = 12.sp)
                    Text("${appearance.cornerLabelSizeSp.toInt()} sp", color = UniversalCyan, fontSize = 11.sp)
                }
                Slider(value = appearance.cornerLabelSizeSp, onValueChange = { update(appearance.copy(cornerLabelSizeSp = it)) }, valueRange = 6f..18f)
                Text("Key color", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0xFF252B43.toInt(),0xFF171717.toInt(),0xFF713DE3.toInt(),0xFF087EAD.toInt(),0xFF16866A.toInt(),0xFFE45B86.toInt(),0xFFFF9F43.toInt(),0xFFFFFFFF.toInt()).forEach { color ->
                        Box(Modifier.weight(1f).height(27.dp).background(Color(color), RoundedCornerShape(6.dp)).clickable { update(appearance.copy(keyColor = color)) })
                    }
                }
                Text("Main label color", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0xFFF7F7FF.toInt(),0xFF22D3EE.toInt(),0xFFFFD166.toInt(),0xFF111111.toInt()).forEach { color ->
                        Box(Modifier.weight(1f).height(24.dp).background(Color(color), RoundedCornerShape(6.dp)).clickable { update(appearance.copy(mainLabelColor = color)) })
                    }
                }
                Text("Corner label color", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0xFFB8C4E8.toInt(),0xFF22D3EE.toInt(),0xFFFFD166.toInt(),0xFFFFFFFF.toInt()).forEach { color ->
                        Box(Modifier.weight(1f).height(24.dp).background(Color(color), RoundedCornerShape(6.dp)).clickable { update(appearance.copy(cornerLabelColor = color)) })
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = {
                    val current = ensureLayout()
                    val rows = current.defaultLayer()?.rows.orEmpty()
                    changeRows { listOf(emptyList<UnifiedKey>()) + it }
                }, modifier = Modifier.weight(1f)) { Text("+ Add row at top") }
                OutlinedButton(onClick = { changeRows { it + listOf(emptyList<UnifiedKey>()) } }, modifier = Modifier.weight(1f)) { Text("+ Add row at bottom") }
            }

            val activeLayout = layout ?: ensureLayout()
            val activeLayer = activeLayout.defaultLayer()
            if (activeLayer == null) {
                Text("This layout has no editable layer.", color = Color.White)
            } else {
                activeLayer.rows.forEachIndexed { rowIndex, row ->
                    Column(
                        Modifier.fillMaxWidth().onGloballyPositioned { rowBounds[rowIndex] = it.boundsInRoot() }
                            .background(UniversalPanel, RoundedCornerShape(14.dp)).padding(9.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("ROW ${rowIndex + 1}", color = UniversalCyan, fontWeight = FontWeight.Bold, fontSize = 11.sp, modifier = Modifier.weight(1f))
                            TextButton(onClick = { changeRows { rows ->
                                if (rowIndex == 0) rows else rows.toMutableList().also { r -> val v = r.removeAt(rowIndex); r.add(rowIndex - 1, v) }
                            } }, enabled = rowIndex > 0) { Text("↑") }
                            TextButton(onClick = { changeRows { rows ->
                                if (rowIndex >= rows.lastIndex) rows else rows.toMutableList().also { r -> val v = r.removeAt(rowIndex); r.add(rowIndex + 1, v) }
                            } }, enabled = rowIndex < activeLayer.rows.lastIndex) { Text("↓") }
                            TextButton(onClick = {
                                if (activeLayer.rows.size <= 1) notice = "A layout must keep at least one row."
                                else changeRows { it.filterIndexed { i, _ -> i != rowIndex } }
                            }) { Text("Delete", color = Color(0xFFFF7B86)) }
                        }
                        Row(
                            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            row.forEach { key ->
                                val selected = selectedKeyId == key.id
                                Surface(
                                    modifier = Modifier.width((88 * key.widthWeight).dp).height((94 * key.heightWeight).dp)
                                        .onGloballyPositioned { keyBounds[key.id] = it.boundsInRoot() }
                                        .graphicsLayer { translationX = if (draggingKeyId == key.id) dragDelta.x else 0f; translationY = if (draggingKeyId == key.id) dragDelta.y else 0f }
                                        .pointerInput(key.id, rowIndex) {
                                            detectDragGesturesAfterLongPress(
                                                onDragStart = { selectedKeyId = key.id; dragDelta = Offset.Zero; draggingKeyId = key.id },
                                                onDrag = { change, amount -> change.consume(); dragDelta += amount },
                                                onDragEnd = {
                                                    val origin = keyBounds[key.id]?.center ?: Offset.Zero
                                                    moveKey(key.id, origin + dragDelta)
                                                    draggingKeyId = null
                                                    dragDelta = Offset.Zero
                                                },
                                                onDragCancel = { draggingKeyId = null; dragDelta = Offset.Zero }
                                            )
                                        },
                                    shape = RoundedCornerShape(9.dp),
                                    color = if (selected) UniversalAccent else UniversalKey,
                                    onClick = { selectedKeyId = key.id; editingKey = key }
                                ) {
                                    Column(Modifier.fillMaxSize().padding(4.dp), verticalArrangement = Arrangement.SpaceEvenly) {
                                        val previewPositions = listOf(
                                            UnifiedSwipeDirection.UP_LEFT, UnifiedSwipeDirection.UP, UnifiedSwipeDirection.UP_RIGHT,
                                            UnifiedSwipeDirection.LEFT, null, UnifiedSwipeDirection.RIGHT,
                                            UnifiedSwipeDirection.DOWN_LEFT, UnifiedSwipeDirection.DOWN, UnifiedSwipeDirection.DOWN_RIGHT
                                        )
                                        previewPositions.chunked(3).forEach { previewRow ->
                                            Row(Modifier.weight(1f).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                                previewRow.forEach { direction ->
                                                    val output = if (direction == null) key.output else key.directionalOutputs[direction]
                                                    val caption = output?.let { LegacyKeyOutputCodec.encode(it) }?.let {
                                                        when { it.startsWith("@") -> it.removePrefix("@").take(3); it.startsWith("pc:") -> it.removePrefix("pc:").take(3); else -> it.take(3) }
                                                    }.orEmpty()
                                                    Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
                                                        if (direction == null) Text(key.label, color = Color(appearance.mainLabelColor), fontWeight = FontWeight.Bold,
                                                            fontSize = (appearance.mainLabelSizeSp * 0.65f).coerceIn(12f,22f).sp, maxLines = 1)
                                                        else if (caption.isNotBlank()) Text(caption, color = Color(appearance.cornerLabelColor),
                                                            fontSize = (appearance.cornerLabelSizeSp * 0.65f).coerceIn(6f,12f).sp, maxLines = 1)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            OutlinedButton(onClick = { addKeyRow = rowIndex }, modifier = Modifier.height(48.dp)) { Text("+ Key") }
                        }
                    }
                }
            }
            OutlinedButton(onClick = { addKeyRow = activeLayer?.rows?.lastIndex ?: 0 }, modifier = Modifier.fillMaxWidth()) { Text("+ Add key to last row") }
            Text("KEYCRAFT • UNIVERSAL EDITOR", color = Color(0xFF68718A), fontSize = 10.sp, modifier = Modifier.align(Alignment.CenterHorizontally))
        }
    }

    if (addKeyRow != null || editingKey != null) {
        val targetRow = addKeyRow ?: (layout?.defaultLayer()?.rows?.indexOfFirst { row -> row.any { it.id == editingKey?.id } } ?: 0).coerceAtLeast(0)
        val key = editingKey
        UniversalKeyAssignmentDialog(
            initialLabel = key?.label.orEmpty(),
            initialOutput = key?.let { LegacyKeyOutputCodec.encode(it.output) }.orEmpty(),
            initialDirectionalOutputs = key?.directionalOutputs.orEmpty(),
            onDismiss = { addKeyRow = null; editingKey = null },
            onSave = { label, output, directions ->
                saveKey(key, targetRow, label, output, directions)
            },
            onDelete = key?.let { existingKey -> { deleteKey(existingKey) } }
        )
    }

    if (showLayouts) {
        AlertDialog(
            onDismissRequest = { showLayouts = false },
            title = { Text("Choose a layout") },
            text = {
                Column(Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text("STARTER TEMPLATES", color = UniversalCyan, fontWeight = FontWeight.Bold)
                    listOf("English", "Arabic", "Chinese").forEach { name ->
                        OutlinedButton(onClick = {
                            val template = UniversalBuiltInLayouts.create(name)
                            val copy = UnifiedKeyboardStore.duplicate(context, template, "$name (Custom)")
                            if (copy != null) {
                                UnifiedKeyboardStore.setActive(context, copy.id)
                                layout = copy
                                showLayouts = false
                                selectedKeyId = null
                            } else notice = "Could not create a layout copy."
                        }, modifier = Modifier.fillMaxWidth()) { Text("$name • Create editable copy") }
                    }
                    Divider()
                    Text("SAVED LAYOUTS", color = UniversalCyan, fontWeight = FontWeight.Bold)
                    UnifiedKeyboardStore.all(context).forEach { item ->
                        Column(Modifier.fillMaxWidth().background(UniversalPanel, RoundedCornerShape(10.dp)).padding(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TextButton(onClick = {
                                    UnifiedKeyboardStore.setActive(context, item.id)
                                    layout = item
                                    selectedKeyId = null
                                    showLayouts = false
                                    keyBounds.clear()
                                    rowBounds.clear()
                                }, modifier = Modifier.weight(1f)) { Text((if (layout?.id == item.id) "✓ " else "") + item.name) }
                                TextButton(onClick = { renameTarget = item; renameValue = item.name }) { Text("Rename") }
                            }
                            Row {
                                TextButton(onClick = {
                                    val copy = UnifiedKeyboardStore.duplicate(context, item)
                                    if (copy != null) { UnifiedKeyboardStore.setActive(context, copy.id); layout = copy }
                                    else notice = "Could not duplicate layout."
                                }) { Text("Duplicate") }
                                TextButton(onClick = {
                                    if (UnifiedKeyboardStore.delete(context, item.id)) layout = UnifiedKeyboardStore.active(context)
                                    else notice = "Could not delete layout."
                                }) { Text("Delete", color = Color(0xFFFF7B86)) }
                            }
                        }
                    }
                    TextButton(onClick = {
                        val created = UnifiedKeyboardStore.createBlank(context)
                        if (created != null) { UnifiedKeyboardStore.setActive(context, created.id); layout = created; showLayouts = false }
                        else notice = "Could not create layout."
                    }) { Text("+ New blank layout") }
                }
            },
            confirmButton = { TextButton(onClick = { showLayouts = false }) { Text("Close") } }
        )
    }
    renameTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("Rename layout") },
            text = { OutlinedTextField(renameValue, { renameValue = it.take(80) }, singleLine = true, label = { Text("Layout name") }) },
            confirmButton = {
                TextButton(onClick = {
                    val updated = UnifiedKeyboardStore.rename(context, target.id, renameValue)
                    if (updated != null && layout?.id == target.id) layout = updated
                    if (updated == null) notice = "Please enter a valid name."
                    renameTarget = null
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { renameTarget = null }) { Text("Cancel") } }
        )
    }
    notice?.let { message ->
        AlertDialog(onDismissRequest = { notice = null }, title = { Text("KeyCraft") }, text = { Text(message) },
            confirmButton = { TextButton(onClick = { notice = null }) { Text("OK") } })
    }
}


private object UniversalBuiltInLayouts {
    fun create(name: String): UnifiedKeyboardLayout {
        val id = "builtin-${name.lowercase()}"
        val rows = when (name) {
            "Arabic" -> listOf("ضصثقفغعهخح", "شسيبلاتنم", "ئءؤرلاىةوز")
            "Chinese" -> listOf("QWERTYUIOP", "ASDFGHJKL", "ZXCVBNM")
            else -> listOf("QWERTYUIOP", "ASDFGHJKL", "ZXCVBNM")
        }
        val keys = rows.mapIndexed { rowIndex, row ->
            row.map { char -> UnifiedKey(
                id = "${id}-${rowIndex}-${char.code}",
                label = char.toString(),
                output = KeyOutput.Text(char.toString())
            ) }
        }
        val layer = UnifiedKeyboardLayer("main", "Main", keys)
        return UnifiedKeyboardLayout(
            id = id, name = name, formFactor = KeyboardFormFactor.UNIVERSAL,
            layers = listOf(layer), defaultLayerId = "main",
            languageTag = when (name) { "Arabic" -> "ar"; "Chinese" -> "zh"; else -> "en" },
            builtIn = true
        )
    }
}
