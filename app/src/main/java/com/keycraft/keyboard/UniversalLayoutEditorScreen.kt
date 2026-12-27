package com.keycraft.keyboard

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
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
import kotlin.math.hypot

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
    var showAddKey by remember { mutableStateOf(false) }
    var newLabel by remember { mutableStateOf("") }
    var newOutput by remember { mutableStateOf("") }
    var selectedKeyId by remember { mutableStateOf<String?>(null) }
    var notice by remember { mutableStateOf<String?>(null) }
    val keyBounds = remember { mutableStateMapOf<String, Rect>() }
    val rowBounds = remember { mutableStateMapOf<Int, Rect>() }
    var draggingId by remember { mutableStateOf<String?>(null) }
    var dragDelta by remember { mutableStateOf(Offset.Zero) }

    fun update(next: UnifiedKeyboardLayout) {
        if (UnifiedKeyboardStore.save(context, next)) layout = next
        else notice = "Could not save this layout. Check its size or available storage."
    }

    fun ensureLayout(): UnifiedKeyboardLayout {
        layout?.let { return it }
        val created = UnifiedKeyboardStore.createBlank(context)
        if (created != null) {
            UnifiedKeyboardStore.setActive(context, created.id)
            layout = created
            return created
        }
        return UnifiedKeyboardStore.createBlank(context, "My Keyboard")!!
    }

    fun addRow(atTop: Boolean) {
        val current = ensureLayout()
        val layer = current.defaultLayer() ?: return
        val rows = layer.rows.toMutableList()
        if (atTop) rows.add(0, emptyList()) else rows.add(emptyList())
        update(current.copy(layers = current.layers.map {
            if (it.id == layer.id) it.copy(rows = rows) else it
        }))
    }

    fun addKeyToRow(rowIndex: Int, label: String, output: String) {
        val current = ensureLayout()
        val layer = current.defaultLayer() ?: return
        val rows = layer.rows.map { it.toMutableList() }.toMutableList()
        while (rows.size <= rowIndex) rows.add(mutableListOf())
        val key = UnifiedKey(
            id = UUID.randomUUID().toString(),
            label = label.take(32),
            output = LegacyKeyOutputCodec.decode(output.ifBlank { label }),
            role = if (output.startsWith("pc:")) UnifiedKeyRole.FUNCTION else UnifiedKeyRole.CHARACTER
        )
        rows[rowIndex].add(key)
        update(current.copy(layers = current.layers.map {
            if (it.id == layer.id) it.copy(rows = rows.map { row -> row.toList() }) else it
        }))
        selectedKeyId = key.id
    }

    fun moveKey(keyId: String, dropAt: Offset) {
        val current = layout ?: return
        val layer = current.defaultLayer() ?: return
        val rows = layer.rows.map { it.toMutableList() }.toMutableList()
        val sourceRow = rows.indexOfFirst { row -> row.any { it.id == keyId } }
        if (sourceRow < 0) return
        val moving = rows[sourceRow].first { it.id == keyId }
        rows[sourceRow].removeAll { it.id == keyId }
        val targetRow = rowBounds.entries.minByOrNull { (_, rect) ->
            if (dropAt.y < rect.top) rect.top - dropAt.y
            else if (dropAt.y > rect.bottom) dropAt.y - rect.bottom else 0f
        }?.key?.coerceIn(0, rows.lastIndex.coerceAtLeast(0)) ?: sourceRow
        val target = rows.getOrNull(targetRow) ?: return
        val targetKeyIndex = target.indexOfFirst { key ->
            val rect = keyBounds[key.id]
            rect != null && dropAt.x < rect.center.x
        }
        if (targetKeyIndex >= 0) target.add(targetKeyIndex, moving) else target.add(moving)
        update(current.copy(layers = current.layers.map {
            if (it.id == layer.id) it.copy(rows = rows) else it
        }))
    }

    fun reorderRow(index: Int, delta: Int) {
        val current = layout ?: return
        val layer = current.defaultLayer() ?: return
        val target = index + delta
        if (target !in layer.rows.indices) return
        val rows = layer.rows.toMutableList()
        val item = rows.removeAt(index)
        rows.add(target, item)
        update(current.copy(layers = current.layers.map {
            if (it.id == layer.id) it.copy(rows = rows) else it
        }))
        keyBounds.clear()
        rowBounds.clear()
    }

    fun removeRow(index: Int) {
        val current = layout ?: return
        val layer = current.defaultLayer() ?: return
        if (layer.rows.size <= 1) {
            notice = "A layout must keep at least one row."
            return
        }
        val rows = layer.rows.toMutableList().also { it.removeAt(index) }
        update(current.copy(layers = current.layers.map {
            if (it.id == layer.id) it.copy(rows = rows) else it
        }))
        keyBounds.clear()
        rowBounds.clear()
    }

    fun updateSelectedKey(transform: (UnifiedKey) -> UnifiedKey) {
        val current = layout ?: return
        val layer = current.defaultLayer() ?: return
        val id = selectedKeyId ?: return
        val rows = layer.rows.map { row ->
            row.map { key -> if (key.id == id) transform(key) else key }
        }
        update(current.copy(layers = current.layers.map {
            if (it.id == layer.id) it.copy(rows = rows) else it
        }))
    }

    fun deleteSelectedKey() {
        val current = layout ?: return
        val layer = current.defaultLayer() ?: return
        val id = selectedKeyId ?: return
        val rows = layer.rows.map { row -> row.filterNot { it.id == id } }
        if (rows.sumOf { it.size } == layer.rows.sumOf { it.size }) return
        update(current.copy(layers = current.layers.map {
            if (it.id == layer.id) it.copy(rows = rows) else it
        }))
        keyBounds.remove(id)
        selectedKeyId = null
        notice = "Key deleted."
    }

    fun exportLayout() {
        val current = layout ?: return
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("KeyCraft layout JSON", UnifiedKeyboardStore.exportJson(current)))
        notice = "Layout JSON copied to clipboard. You can save or share it."
    }

    fun importLayout() {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val raw = clipboard.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(context)?.toString()
        val imported = raw?.let { UnifiedKeyboardStore.importJson(context, it) }
        if (imported == null) notice = "No valid KeyCraft layout JSON was found in the clipboard."
        else {
            UnifiedKeyboardStore.setActive(context, imported.id)
            layout = imported
            notice = "Layout imported and activated."
        }
    }

    val current = layout
    val layer = current?.defaultLayer()

    Surface(Modifier.fillMaxSize(), color = UniversalBg) {
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onBack) { Text("‹ Back", color = Color.White) }
                Column(Modifier.weight(1f)) {
                    Text("UNIVERSAL LAYOUT EDITOR", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp)
                    Text("One editor • Mobile + PC keys", color = UniversalCyan, fontSize = 11.sp)
                }
                TextButton(onClick = { showLayouts = true }) { Text("Layouts", color = UniversalCyan) }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Button(onClick = { addRow(true) }, colors = ButtonDefaults.buttonColors(containerColor = UniversalAccent)) { Text("+ Row top") }
                Button(onClick = { addRow(false) }, colors = ButtonDefaults.buttonColors(containerColor = UniversalKey)) { Text("+ Row bottom") }
            }

            Row(
                Modifier.fillMaxWidth().background(UniversalPanel, RoundedCornerShape(14.dp)).padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(Modifier.weight(1f)) {
                    Text(current?.name ?: "Create your layout", color = Color.White, fontWeight = FontWeight.Bold)
                    Text("${layer?.rows?.size ?: 0} rows • ${layer?.rows?.sumOf { it.size } ?: 0} keys",
                        color = UniversalCyan, fontSize = 11.sp)
                }
                TextButton(onClick = { exportLayout() }) { Text("Export") }
                TextButton(onClick = { importLayout() }) { Text("Import") }
            }

            Column(
                Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                val rows = layer?.rows.orEmpty()
                rows.forEachIndexed { rowIndex, row ->
                    Row(
                        Modifier.fillMaxWidth().background(UniversalPanel, RoundedCornerShape(12.dp)).padding(7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            Modifier.weight(1f).onGloballyPositioned { rowBounds[rowIndex] = it.boundsInRoot() }
                        ) {
                            Row(
                                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                row.forEach { key ->
                                    val isDragging = draggingId == key.id
                                    Surface(
                                        modifier = Modifier
                                            .width((54f * key.widthWeight).dp)
                                            .height((54f * key.heightWeight).dp)
                                            .graphicsLayer {
                                                translationX = if (isDragging) dragDelta.x else 0f
                                                translationY = if (isDragging) dragDelta.y else 0f
                                                alpha = if (isDragging) 0.65f else 1f
                                            }
                                            .onGloballyPositioned { keyBounds[key.id] = it.boundsInRoot() }
                                            .pointerInput(key.id, rowIndex, rows.size) {
                                                detectDragGesturesAfterLongPress(
                                                    onDragStart = {
                                                        draggingId = key.id
                                                        dragDelta = Offset.Zero
                                                    },
                                                    onDrag = { change, amount ->
                                                        change.consume()
                                                        dragDelta += amount
                                                    },
                                                    onDragEnd = {
                                                        val start = keyBounds[key.id]?.center ?: Offset.Zero
                                                        moveKey(key.id, start + dragDelta)
                                                        draggingId = null
                                                        dragDelta = Offset.Zero
                                                    },
                                                    onDragCancel = {
                                                        draggingId = null
                                                        dragDelta = Offset.Zero
                                                    }
                                                )
                                            },
                                        color = if (selectedKeyId == key.id) UniversalAccent else UniversalKey,
                                        shape = RoundedCornerShape(9.dp),
                                        onClick = { selectedKeyId = key.id; newLabel = key.label; newOutput = LegacyKeyOutputCodec.encode(key.output); showAddKey = true }
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(key.label, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                                        }
                                    }
                                }
                            }
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            TextButton(onClick = { showAddKey = true; newLabel = ""; newOutput = ""; selectedKeyId = "row:$rowIndex" }) {
                                Text("+", color = UniversalCyan, fontSize = 22.sp)
                            }
                            Row {
                                TextButton(onClick = { reorderRow(rowIndex, -1) }, enabled = rowIndex > 0) { Text("↑", color = Color.White) }
                                TextButton(onClick = { reorderRow(rowIndex, 1) }, enabled = rowIndex < rows.lastIndex) { Text("↓", color = Color.White) }
                            }
                            TextButton(onClick = { removeRow(rowIndex) }) { Text("⌫", color = Color(0xFFFF7B86)) }
                        }
                    }
                }
                Button(onClick = { addRow(false) }, Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = UniversalAccent)) {
                    Text("+ ADD ROW")
                }
                Text("Long-press a key and drag it to another position or row. Tap a key to select it.",
                    color = Color(0xFF9DA8C0), fontSize = 11.sp)
            }

            val selectedKey = layer?.rows?.flatten()?.firstOrNull { it.id == selectedKeyId }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Button(onClick = {
                    selectedKeyId = null
                    showAddKey = true
                    newLabel = ""
                    newOutput = ""
                    selectedKeyId = "row:${(layer?.rows?.lastIndex ?: 0).coerceAtLeast(0)}"
                }, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = UniversalAccent)) {
                    Text("+ Add key")
                }
                OutlinedButton(
                    onClick = { updateSelectedKey { it.copy(widthWeight = (it.widthWeight - 0.25f).coerceAtLeast(0.25f)) } },
                    enabled = selectedKey != null
                ) { Text("W−") }
                OutlinedButton(
                    onClick = { updateSelectedKey { it.copy(widthWeight = (it.widthWeight + 0.25f).coerceAtMost(8f)) } },
                    enabled = selectedKey != null
                ) { Text("W+") }
                OutlinedButton(
                    onClick = { updateSelectedKey { it.copy(heightWeight = (it.heightWeight - 0.25f).coerceAtLeast(0.5f)) } },
                    enabled = selectedKey != null
                ) { Text("H−") }
                OutlinedButton(
                    onClick = { updateSelectedKey { it.copy(heightWeight = (it.heightWeight + 0.25f).coerceAtMost(4f)) } },
                    enabled = selectedKey != null
                ) { Text("H+") }
                TextButton(onClick = { deleteSelectedKey() }, enabled = selectedKey != null) {
                    Text("Delete", color = Color(0xFFFF7B86))
                }
            }
            Text(
                selectedKey?.let { "Selected: ${it.label} • width ${it.widthWeight} • height ${it.heightWeight}" }
                    ?: "Select a key to resize or delete it.",
                color = Color(0xFF9DA8C0),
                fontSize = 11.sp
            )
        }
    }

    if (showAddKey) {
        UniversalKeyAssignmentDialog(
            initialLabel = newLabel,
            initialOutput = newOutput,
            onDismiss = { showAddKey = false },
            onSave = { label, output, directions ->
                val rowIndex = selectedKeyId?.removePrefix("row:")?.toIntOrNull()
                    ?: (layer?.rows?.lastIndex ?: 0).coerceAtLeast(0)
                val currentLayout = ensureLayout()
                val currentLayer = currentLayout.defaultLayer()
                if (currentLayer != null) {
                    val rows = currentLayer.rows.map { it.toMutableList() }.toMutableList()
                    while (rows.size <= rowIndex) rows.add(mutableListOf())
                    val existing = rows.flatten().firstOrNull { it.id == selectedKeyId }
                    val key = if (existing != null) {
                        existing.copy(
                            label = label,
                            output = output,
                            directionalOutputs = directions
                        )
                    } else {
                        UnifiedKey(
                            id = UUID.randomUUID().toString(),
                            label = label,
                            output = output,
                            role = when (output) {
                                is KeyOutput.Modifier -> UnifiedKeyRole.MODIFIER
                                is KeyOutput.PhysicalKey -> UnifiedKeyRole.FUNCTION
                                is KeyOutput.Command -> UnifiedKeyRole.ACTION
                                else -> UnifiedKeyRole.CHARACTER
                            },
                            directionalOutputs = directions
                        )
                    }
                    if (existing != null) {
                        for (r in rows.indices) {
                            val idx = rows[r].indexOfFirst { it.id == existing.id }
                            if (idx >= 0) rows[r][idx] = key
                        }
                    } else rows[rowIndex].add(key)
                    update(currentLayout.copy(layers = currentLayout.layers.map {
                        if (it.id == currentLayer.id) it.copy(rows = rows.map { row -> row.toList() }) else it
                    }))
                    selectedKeyId = key.id
                }
                showAddKey = false
            }
        )
    }

    if (showLayouts) {
        AlertDialog(
            onDismissRequest = { showLayouts = false },
            title = { Text("Choose a layout") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    val saved = UnifiedKeyboardStore.all(context)
                    saved.forEach { item ->
                        TextButton(onClick = {
                            UnifiedKeyboardStore.setActive(context, item.id)
                            layout = item
                            showLayouts = false
                            selectedKeyId = null
                            keyBounds.clear()
                            rowBounds.clear()
                        }) { Text(item.name, color = Color.White) }
                    }
                    listOf("English", "Arabic", "Chinese").forEach { name ->
                        TextButton(onClick = {
                            val preset = UniversalBuiltInLayouts.create(name)
                            UnifiedKeyboardStore.save(context, preset)
                            UnifiedKeyboardStore.setActive(context, preset.id)
                            layout = preset
                            showLayouts = false
                        }) { Text("$name • built-in", color = UniversalCyan) }
                    }
                    TextButton(onClick = {
                        val created = UnifiedKeyboardStore.createBlank(context)
                        if (created != null) {
                            UnifiedKeyboardStore.setActive(context, created.id)
                            layout = created
                        }
                        showLayouts = false
                    }) { Text("+ New layout", color = UniversalAccent) }
                }
            },
            confirmButton = { TextButton(onClick = { showLayouts = false }) { Text("Close") } }
        )
    }

    notice?.let { message ->
        AlertDialog(onDismissRequest = { notice = null }, title = { Text("KeyCraft") },
            text = { Text(message) }, confirmButton = { TextButton(onClick = { notice = null }) { Text("OK") } })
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
            row.map { char ->
                UnifiedKey(
                    id = "${id}-${rowIndex}-${char.code}",
                    label = char.toString(),
                    output = KeyOutput.Text(char.lowercaseChar().toString())
                )
            }
        }
        val layer = UnifiedKeyboardLayer("main", "Main", keys)
        return UnifiedKeyboardLayout(
            id = id,
            name = name,
            formFactor = KeyboardFormFactor.UNIVERSAL,
            layers = listOf(layer),
            defaultLayerId = "main",
            languageTag = when (name) { "Arabic" -> "ar"; "Chinese" -> "zh"; else -> "en" },
            builtIn = false
        )
    }
}
