package com.keycraft.keyboard

import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.ui.window.Dialog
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
    var layout by remember { mutableStateOf(UnifiedKeyboardStore.active(context) ?: CustomKeyboardPanelStore.mainLayout(context)) }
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
        fun carrySizing(newRow: List<UnifiedKey>, oldSizing: List<Float>): Float {
            val oldIndex = layer.rows.indexOfFirst { oldRow ->
                oldRow.any { oldKey -> newRow.any { it.id == oldKey.id } }
            }
            return if (oldIndex >= 0) oldSizing.getOrNull(oldIndex) ?: 1f else 1f
        }
        val updatedLayer = layer.copy(
            rows = changed,
            rowWidthWeights = changed.map { carrySizing(it, layer.rowWidthWeights) },
            rowHeightWeights = changed.map { carrySizing(it, layer.rowHeightWeights) }
        )
        update(current.copy(layers = current.layers.map { if (it.id == layer.id) updatedLayer else it }))
        keyBounds.clear()
        rowBounds.clear()
    }

    fun updateRowSizing(rowIndex: Int, width: Float? = null, height: Float? = null) {
        val current = layout ?: return
        val layer = current.defaultLayer() ?: return
        val widths = layer.rows.indices.map { layer.rowWidth(it) }.toMutableList()
        val heights = layer.rows.indices.map { layer.rowHeight(it) }.toMutableList()
        if (width != null) widths[rowIndex] = width.coerceIn(0.5f, 1.5f)
        if (height != null) heights[rowIndex] = height.coerceIn(0.5f, 1.5f)
        val updated = layer.copy(rowWidthWeights = widths, rowHeightWeights = heights)
        update(current.copy(layers = current.layers.map { if (it.id == layer.id) updated else it }))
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
    fun saveKey(key: UnifiedKey?, rowIndex: Int, label: String, output: KeyOutput, directions: Map<UnifiedSwipeDirection, KeyOutput>, width: Float, height: Float) {
        if (key == null) addKey(rowIndex, label, output, directions)
        else {
            val current = layout ?: return
            val layer = current.defaultLayer() ?: return
            val rows = layer.rows.map { row -> row.map { old ->
                if (old.id == key.id) old.copy(label = label, output = output, directionalOutputs = directions, widthWeight = width, heightWeight = height) else old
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

    Surface(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color(0xFF11172B), Color(0xFF080A14)))), color = Color.Transparent) {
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
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = {
                    val current = ensureLayout()
                    val rows = current.defaultLayer()?.rows.orEmpty()
                    changeRows { listOf(emptyList<UnifiedKey>()) + it }
                }, modifier = Modifier.weight(1f)) { Text("+ Add row at top") }
                OutlinedButton(onClick = { changeRows { it + listOf(emptyList<UnifiedKey>()) } }, modifier = Modifier.weight(1f)) { Text("+ Add row at bottom") }
            }

            val activeLayout = layout ?: ensureLayout()
            val appearance = activeLayout
            val activeLayer = activeLayout.defaultLayer()
            if (activeLayer == null) {
                Text("This layout has no editable layer.", color = Color.White)
            } else {
                activeLayer.rows.forEachIndexed { rowIndex, row ->
                    val rowWidth = activeLayer.rowWidth(rowIndex)
                    val rowHeight = activeLayer.rowHeight(rowIndex)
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
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Column(Modifier.weight(1f)) {
                                Text("WIDTH " + (rowWidth * 100).toInt() + "%", color = UniversalCyan, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                Slider(value = rowWidth, onValueChange = { updateRowSizing(rowIndex, width = it) }, valueRange = 0.5f..1.5f)
                            }
                            Column(Modifier.weight(1f)) {
                                Text("HEIGHT " + (rowHeight * 100).toInt() + "%", color = UniversalCyan, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                Slider(value = rowHeight, onValueChange = { updateRowSizing(rowIndex, height = it) }, valueRange = 0.5f..1.5f)
                            }
                        }
                        Row(
                            Modifier.fillMaxWidth(rowWidth).align(Alignment.CenterHorizontally).horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            row.forEach { key ->
                                val selected = selectedKeyId == key.id
                                Surface(
                                    modifier = Modifier.width((88 * key.widthWeight).dp).height((94 * key.heightWeight * rowHeight).dp)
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
            initialWidthWeight = key?.widthWeight ?: 1f,
            initialHeightWeight = key?.heightWeight ?: 1f,
            onDismiss = { addKeyRow = null; editingKey = null },
            onSave = { label, output, directions, width, height ->
                saveKey(key, targetRow, label, output, directions, width, height)
            },
            onDelete = key?.let { existingKey -> { deleteKey(existingKey) } }
        )
    }

    if (showLayouts) {
        Dialog(onDismissRequest = { showLayouts = false }) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = Color(0xFF171D30),
                border = BorderStroke(1.dp, Color(0xFF3A4664))
            ) {
                Column(
                    Modifier.fillMaxWidth().padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Choose a layout", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                            Text("Start with a ready-made design, then customize every key.",
                                color = Color(0xFF9BA5C0), fontSize = 11.sp)
                        }
                        TextButton(onClick = { showLayouts = false }) { Text("Close", color = UniversalCyan) }
                    }
                    HorizontalDivider(color = Color(0xFF303B56))
                    Text("STARTER LAYOUTS", color = UniversalCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Column(
                        Modifier.heightIn(max = 330.dp).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        KeyboardTemplates.names.forEach { name ->
                            Column(
                                Modifier.fillMaxWidth()
                                    .background(Color(0xFF202941), RoundedCornerShape(14.dp))
                                    .border(1.dp, Color(0xFF35425F), RoundedCornerShape(14.dp))
                                    .padding(12.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text(name, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                        Text(KeyboardTemplates.description(name), color = Color(0xFF9BA5C0), fontSize = 10.sp)
                                    }
                                    Button(
                                        onClick = {
                                            val template = UniversalBuiltInLayouts.create(name)
                                            val copy = UnifiedKeyboardStore.duplicate(context, template, "$name (Custom)")
                                            if (copy != null) {
                                                UnifiedKeyboardStore.setActive(context, copy.id)
                                                layout = copy
                                                showLayouts = false
                                                selectedKeyId = null
                                                keyBounds.clear()
                                                rowBounds.clear()
                                            } else notice = "Could not create a layout copy."
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = UniversalAccent)
                                    ) { Text("Use layout", fontSize = 11.sp) }
                                }
                                val sample = UniversalBuiltInLayouts.create(name).defaultLayer()?.rows.orEmpty().take(2)
                                sample.forEach { row ->
                                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                        row.take(10).forEach { key ->
                                            Box(
                                                Modifier.weight(key.widthWeight.coerceIn(0.7f, 1.8f))
                                                    .height(25.dp)
                                                    .background(Color(0xFF303A55), RoundedCornerShape(5.dp)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(key.label, color = Color(0xFFE7ECFA), fontSize = 8.sp, maxLines = 1)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    HorizontalDivider(color = Color(0xFF303B56))
                    Text("SAVED LAYOUTS", color = UniversalCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Column(
                        Modifier.heightIn(max = 180.dp).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        UnifiedKeyboardStore.all(context).forEach { item ->
                            Row(
                                Modifier.fillMaxWidth().background(Color(0xFF202941), RoundedCornerShape(12.dp)).padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(onClick = {
                                    UnifiedKeyboardStore.setActive(context, item.id)
                                    layout = item
                                    selectedKeyId = null
                                    showLayouts = false
                                    keyBounds.clear()
                                    rowBounds.clear()
                                }, modifier = Modifier.weight(1f)) {
                                    Text((if (layout?.id == item.id) "✓ " else "") + item.name, color = Color.White)
                                }
                                TextButton(onClick = { renameTarget = item; renameValue = item.name }) { Text("Rename") }
                                TextButton(onClick = {
                                    if (UnifiedKeyboardStore.delete(context, item.id)) layout = UnifiedKeyboardStore.active(context)
                                    else notice = "Could not delete layout."
                                }) { Text("Delete", color = Color(0xFFFF8794)) }
                            }
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            val created = UnifiedKeyboardStore.createBlank(context)
                            if (created != null) {
                                UnifiedKeyboardStore.setActive(context, created.id)
                                layout = created
                                showLayouts = false
                            } else notice = "Could not create layout."
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("+ New blank layout") }
                }
            }
        }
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


internal object UniversalBuiltInLayouts {
    fun create(name: String): UnifiedKeyboardLayout {
        KeyboardTemplates.create(name)?.let { return it }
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
