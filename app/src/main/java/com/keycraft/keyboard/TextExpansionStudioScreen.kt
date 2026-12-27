package com.keycraft.keyboard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val ExpansionNight = Color(0xFF080A14)
private val ExpansionPanel = Color(0xFF151A2D)
private val ExpansionCyan = Color(0xFF22D3EE)

@Composable
fun TextExpansionStudioScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var entries by remember { mutableStateOf(TextExpansionStore.entries(context)) }
    var enabled by remember { mutableStateOf(TextExpansionStore.isEnabled(context)) }
    var showEditor by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<TextExpansion?>(null) }
    var shortcut by remember { mutableStateOf(";omw") }
    var replacement by remember { mutableStateOf("On my way!") }
    var action by remember { mutableStateOf(ExpansionAction.TEXT) }
    var message by remember { mutableStateOf("") }
    var exportText by remember { mutableStateOf("") }
    var showExport by remember { mutableStateOf(false) }
    var importText by remember { mutableStateOf("") }
    var showImport by remember { mutableStateOf(false) }

    fun refresh() { entries = TextExpansionStore.entries(context) }
    fun openNew() {
        editing = null
        shortcut = ";omw"
        replacement = "On my way!"
        action = ExpansionAction.TEXT
        showEditor = true
    }
    fun openEdit(entry: TextExpansion) {
        editing = entry
        shortcut = entry.shortcut
        replacement = entry.replacement
        action = entry.action
        showEditor = true
    }

    if (showEditor) {
        AlertDialog(
            onDismissRequest = { showEditor = false },
            title = { Text(if (editing == null) "New shortcut" else "Edit shortcut") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = shortcut,
                        onValueChange = { shortcut = it.lowercase().filter { ch -> ch.isLetterOrDigit() || ch == ';' || ch == '_' }.take(22) },
                        label = { Text("Shortcut (starts with ;)") },
                        singleLine = true
                    )
                    Text("Example: ;omw", color = ExpansionCyan, fontSize = 11.sp)
                    Text("Action", fontWeight = FontWeight.SemiBold)
                    ExpansionAction.values().forEach { option ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected = action == option, onClick = { action = option })
                            Text(option.title, fontSize = 13.sp)
                        }
                    }
                    if (action == ExpansionAction.TEXT) {
                        OutlinedTextField(
                            value = replacement,
                            onValueChange = { replacement = it.take(4000) },
                            label = { Text("Expanded text") },
                            minLines = 3,
                            maxLines = 6
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val entry = TextExpansion(
                        id = editing?.id ?: java.util.UUID.randomUUID().toString(),
                        shortcut = shortcut,
                        replacement = replacement,
                        action = action
                    )
                    if (TextExpansionStore.save(context, entry)) {
                        showEditor = false
                        refresh()
                        message = "Shortcut saved. Type it followed by a space to trigger it."
                    } else message = "Use a unique shortcut like ;omw and enter replacement text."
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showEditor = false }) { Text("Cancel") } }
        )
    }

    if (showExport) {
        AlertDialog(
            onDismissRequest = { showExport = false },
            title = { Text("Export shortcuts") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Copy this JSON to keep a backup of your shortcuts.", fontSize = 12.sp)
                    OutlinedTextField(value = exportText, onValueChange = {}, readOnly = true, minLines = 5)
                    TextButton(onClick = {
                        val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                        clipboard.setPrimaryClip(android.content.ClipData.newPlainText("KeyCraft shortcuts", exportText))
                        message = "Shortcut backup copied."
                    }) { Text("Copy backup") }
                }
            },
            confirmButton = { TextButton(onClick = { showExport = false }) { Text("Close") } }
        )
    }

    if (showImport) {
        AlertDialog(
            onDismissRequest = { showImport = false },
            title = { Text("Import shortcuts") },
            text = {
                OutlinedTextField(
                    value = importText,
                    onValueChange = { importText = it.take(100000) },
                    label = { Text("Paste exported JSON") },
                    minLines = 5,
                    maxLines = 8
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val count = TextExpansionStore.importJson(context, importText)
                    refresh()
                    message = if (count > 0) "Imported $count shortcut(s)." else "No valid shortcuts found."
                    showImport = false
                }) { Text("Import") }
            },
            dismissButton = { TextButton(onClick = { showImport = false }) { Text("Cancel") } }
        )
    }

    Surface(Modifier.fillMaxSize(), color = ExpansionNight) {
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Default.ArrowBack, null, tint = Color.White)
                }
                Column(Modifier.weight(1f)) {
                    Text("PRODUCTIVITY STUDIO", color = Color.White, fontSize = 17.sp)
                    Text("Text expansion and macros", color = ExpansionCyan, fontSize = 11.sp)
                }
                IconButton(onClick = { openNew() }) {
                    Icon(Icons.Default.Add, "Add shortcut", tint = ExpansionCyan)
                }
            }

            Row(
                Modifier.fillMaxWidth().background(ExpansionPanel, RoundedCornerShape(15.dp)).padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Text expansion", color = Color.White, fontWeight = FontWeight.SemiBold)
                    Text("Automatically replace shortcuts when you type a space or punctuation.",
                        color = Color(0xFF9DA8C2), fontSize = 11.sp)
                }
                Switch(checked = enabled, onCheckedChange = {
                    enabled = it
                    TextExpansionStore.setEnabled(context, it)
                })
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = {
                    exportText = TextExpansionStore.exportJson(context)
                    showExport = true
                }, modifier = Modifier.weight(1f)) { Text("Export") }
                OutlinedButton(onClick = { importText = ""; showImport = true },
                    modifier = Modifier.weight(1f)) { Text("Import") }
            }

            Text("SHORTCUTS  •  ${entries.size}/200", color = ExpansionCyan, fontSize = 11.sp)
            if (entries.isEmpty()) {
                Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("No shortcuts yet", color = Color.White, fontWeight = FontWeight.SemiBold)
                        Text("Create ;omw → On my way!", color = Color(0xFF9DA8C2), fontSize = 12.sp)
                    }
                }
            } else {
                LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(entries, key = { it.id }) { entry ->
                        Row(
                            Modifier.fillMaxWidth().background(ExpansionPanel, RoundedCornerShape(14.dp)).padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(entry.shortcut, color = ExpansionCyan, fontWeight = FontWeight.Bold)
                                Text(
                                    if (entry.action == ExpansionAction.TEXT) entry.replacement else entry.action.title,
                                    color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis,
                                    fontSize = 12.sp
                                )
                                Text(if (entry.enabled) "Enabled" else "Disabled",
                                    color = Color(0xFF9DA8C2), fontSize = 10.sp)
                            }
                            Switch(checked = entry.enabled, onCheckedChange = {
                                TextExpansionStore.toggle(context, entry.id)
                                refresh()
                            })
                            TextButton(onClick = { openEdit(entry) }) { Text("Edit") }
                            IconButton(onClick = {
                                TextExpansionStore.delete(context, entry.id)
                                refresh()
                            }) { Icon(Icons.Default.Delete, "Delete shortcut", tint = Color(0xFFFCA5A5)) }
                        }
                    }
                }
            }

            if (message.isNotBlank()) Text(message, color = ExpansionCyan, fontSize = 11.sp)
            Text("Shortcuts are stored locally on your device. Use a unique prefix such as ; to avoid accidental replacements.",
                color = Color(0xFF929DB8), fontSize = 10.sp)
        }
    }
}
