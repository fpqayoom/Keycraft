package com.keycraft.keyboard

import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
    var renameTarget by remember { mutableStateOf<UnifiedKeyboardLayout?>(null) }
    var renameValue by remember { mutableStateOf("") }
    var showAddKey by remember { mutableStateOf(false) }
    var newLabel by remember { mutableStateOf("") }
    var newOutput by remember { mutableStateOf("") }
    var selectedKeyId by remember { mutableStateOf<String?>(null) }
    var notice by remember { mutableStateOf<String?>(null) }
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) runCatching {
            context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(layout?.let { item -> UnifiedKeyboardStore.exportJson(item) } ?: "") }
            notice = "Layout exported successfully."
        }.onFailure { notice = "Could not export layout: ${it.message}" }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) runCatching {
            val raw = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            val imported = raw?.let { UnifiedKeyboardStore.importJson(context, it) }
            if (imported == null) notice = "This file is not a valid KeyCraft layout."
            else {
                UnifiedKeyboardStore.setActive(context, imported.id)
                layout = imported
                notice = "Layout imported and activated."
            }
        }.onFailure { notice = "Could not import layout: ${it.message}" }
    }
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
        val item = layout ?: return
        exportLauncher.launch(item.name.replace(Regex("[^A-Za-z0-9_-]"), "_") + ".keycraft.json")
    }

    fun importLayout() {
        importLauncher.launch(arrayOf("application/json", "text/json", "application/octet-stream"))
    }
    if (showLayouts) {
        AlertDialog(
            onDismissRequest = { showLayouts = false },
            title = { Text("Layouts") },
            text = {
                Column(Modifier.heightIn(max = 440.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("BUILT-IN STARTERS", color = UniversalCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    listOf("English", "Arabic", "Chinese").forEach { name ->
                        OutlinedButton(onClick = {
                            val copy = UnifiedKeyboardStore.duplicate(context, UniversalBuiltInLayouts.create(name), "$name (Custom)")
                            if (copy != null) {
                                UnifiedKeyboardStore.setActive(context, copy.id)
                                layout = copy
                                showLayouts = false
                            } else notice = "Could not create a layout copy."
                        }, modifier = Modifier.fillMaxWidth()) { Text("$name • Create editable copy") }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("MY SAVED LAYOUTS", color = UniversalCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    UnifiedKeyboardStore.all(context).forEach { item ->
                        Column(Modifier.fillMaxWidth().background(UniversalPanel, RoundedCornerShape(10.dp)).padding(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TextButton(onClick = {
                                    UnifiedKeyboardStore.setActive(context, item.id)
                                    layout = item
                                    showLayouts = false
                                    selectedKeyId = null
                                    keyBounds.clear()
                                    rowBounds.clear()
                                }, modifier = Modifier.weight(1f)) {
                                    Text((if (layout?.id == item.id) "✓ " else "") + item.name, color = Color.White)
                                }
                                TextButton(onClick = { renameTarget = item; renameValue = item.name }) { Text("Rename") }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(onClick = {
                                    val copy = UnifiedKeyboardStore.duplicate(context, item)
                                    if (copy != null) {
                                        UnifiedKeyboardStore.setActive(context, copy.id)
                                        layout = copy
                                    } else notice = "Could not duplicate this layout."
                                }) { Text("Duplicate") }
                                TextButton(onClick = {
                                    if (UnifiedKeyboardStore.delete(context, item.id)) {
                                        layout = UnifiedKeyboardStore.active(context)
                                        selectedKeyId = null
                                    } else notice = "Could not delete this layout."
                                }) { Text("Delete", color = Color(0xFFFF7B86)) }
                            }
                        }
                    }
                    TextButton(onClick = {
                        val created = UnifiedKeyboardStore.createBlank(context)
                        if (created != null) {
                            UnifiedKeyboardStore.setActive(context, created.id)
                            layout = created
                            showLayouts = false
                        }
                    }) { Text("+ New layout", color = UniversalAccent) }
                }
            },
            confirmButton = { TextButton(onClick = { showLayouts = false }) { Text("Close") } }
        )
    }

    renameTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("Rename layout") },
            text = {
                OutlinedTextField(value = renameValue, onValueChange = { renameValue = it.take(80) },
                    singleLine = true, label = { Text("Layout name") })
            },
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
        AlertDialog(
            onDismissRequest = { notice = null },
            title = { Text("KeyCraft") },
            text = { Text(message) },
            confirmButton = { TextButton(onClick = { notice = null }) { Text("OK") } }
        )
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
                    output = KeyOutput.Text(char.toString())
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
            builtIn = true
        )
    }
}
