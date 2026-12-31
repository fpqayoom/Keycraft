package com.keycraft.keyboard

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.DateFormat
import java.util.Date

private val ClipboardNight = Color(0xFF080A14)
private val ClipboardPanel = Color(0xFF151A2D)
private val ClipboardCyan = Color(0xFF22D3EE)

private enum class ClipboardFilter { ALL, PINNED, SNIPPETS }

@Composable
fun ClipboardManagerScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var entries by remember { mutableStateOf(ClipboardHistoryStore.items(context)) }
    var pasteMode by remember { mutableStateOf(ClipboardHistoryStore.pasteMode(context)) }
    var search by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(ClipboardFilter.ALL) }
    var showSnippetDialog by remember { mutableStateOf(false) }
    var snippetLabel by remember { mutableStateOf("") }
    var snippetText by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }

    fun refresh() { entries = ClipboardHistoryStore.items(context) }
    fun copyToSystemClipboard(entry: ClipboardEntry) {
        val manager = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val title = entry.label.ifBlank { "KeyCraft text" }
        manager.setPrimaryClip(ClipData.newPlainText(title, entry.text))
        message = if (entry.isSnippet) "Snippet copied. Use Paste in your target app." else "Text copied. Use Paste in your target app."
    }

    val visibleEntries = entries.filter { entry ->
        val matchesFilter = when (filter) {
            ClipboardFilter.ALL -> true
            ClipboardFilter.PINNED -> entry.pinned
            ClipboardFilter.SNIPPETS -> entry.isSnippet
        }
        val query = search.trim()
        matchesFilter && (query.isEmpty() ||
            entry.text.contains(query, ignoreCase = true) ||
            entry.label.contains(query, ignoreCase = true))
    }

    if (showSnippetDialog) {
        AlertDialog(
            onDismissRequest = { showSnippetDialog = false },
            title = { Text("Save text snippet") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = snippetLabel,
                        onValueChange = { snippetLabel = it.take(60) },
                        label = { Text("Snippet name") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = snippetText,
                        onValueChange = { snippetText = it.take(10000) },
                        label = { Text("Text to save") },
                        minLines = 3,
                        maxLines = 6
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (ClipboardHistoryStore.addSnippet(context, snippetLabel, snippetText)) {
                        snippetLabel = ""
                        snippetText = ""
                        showSnippetDialog = false
                        refresh()
                        message = "Snippet saved."
                    } else message = "Add a name and some text first."
                }) { Text("Save snippet") }
            },
            dismissButton = {
                TextButton(onClick = { showSnippetDialog = false }) { Text("Cancel") }
            }
        )
    }

    Surface(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color(0xFF11172B), Color(0xFF080A14)))), color = Color.Transparent) {
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Default.ArrowBack, null, tint = Color.White)
                }
                Column(Modifier.weight(1f)) {
                    Text("CLIPBOARD PRO", color = Color.White, fontSize = 18.sp)
                    Text("Search, pin and reuse your text", color = ClipboardCyan, fontSize = 11.sp)
                }
                IconButton(onClick = { showSnippetDialog = true }) {
                    Icon(Icons.Default.Add, "Add snippet", tint = ClipboardCyan)
                }
                TextButton(onClick = { ClipboardHistoryStore.clearUnpinned(context); refresh() }) {
                    Text("Clear")
                }
            }

            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                placeholder = { Text("Search clipboard and snippets") },
                label = { Text("Search") },
                shape = RoundedCornerShape(13.dp)
            )

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ClipboardFilter.values().forEach { option ->
                    FilterChip(
                        selected = filter == option,
                        onClick = { filter = option },
                        label = {
                            Text(when (option) {
                                ClipboardFilter.ALL -> "All"
                                ClipboardFilter.PINNED -> "Pinned"
                                ClipboardFilter.SNIPPETS -> "Snippets"
                            })
                        }
                    )
                }
            }

            Column(
                Modifier.fillMaxWidth().background(ClipboardPanel, RoundedCornerShape(16.dp)).padding(13.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Text("PASTE BEHAVIOR", color = ClipboardCyan, fontSize = 11.sp)
                Text("Choose how new clipboard copies are handled while KeyCraft is active.",
                    color = Color(0xFFB8C1D8), fontSize = 12.sp)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(
                        selected = pasteMode == ClipboardPasteMode.SUGGESTION_BAR,
                        onClick = {
                            pasteMode = ClipboardPasteMode.SUGGESTION_BAR
                            ClipboardHistoryStore.setPasteMode(context, pasteMode)
                        }
                    )
                    Text("Show in keyboard suggestion bar", color = Color.White, fontSize = 12.sp)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(
                        selected = pasteMode == ClipboardPasteMode.DIRECT_INPUT,
                        onClick = {
                            pasteMode = ClipboardPasteMode.DIRECT_INPUT
                            ClipboardHistoryStore.setPasteMode(context, pasteMode)
                        }
                    )
                    Text("Insert new copies directly into focused field", color = Color.White, fontSize = 12.sp)
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("${visibleEntries.size} items", color = Color.White, fontSize = 13.sp,
                    modifier = Modifier.weight(1f))
                Text("Up to 100 saved items", color = Color(0xFF929DB8), fontSize = 11.sp)
            }

            if (visibleEntries.isEmpty()) {
                Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                    Text(
                        if (search.isNotBlank()) "No matching items." else "Nothing here yet. Copy text or add a snippet.",
                        color = Color(0xFF929DB8)
                    )
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(visibleEntries, key = { it.id }) { entry ->
                        Row(
                            Modifier.fillMaxWidth()
                                .background(ClipboardPanel, RoundedCornerShape(14.dp)).padding(11.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                if (entry.isSnippet || entry.pinned) {
                                    Text(
                                        if (entry.isSnippet) "SNIPPET • ${entry.label}" else "PINNED",
                                        color = ClipboardCyan, fontSize = 10.sp
                                    )
                                }
                                Text(
                                    entry.text,
                                    color = Color.White,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis,
                                    fontSize = 13.sp
                                )
                                Text(
                                    DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
                                        .format(Date(entry.copiedAt)),
                                    color = Color(0xFF929DB8), fontSize = 10.sp
                                )
                            }
                            IconButton(onClick = { copyToSystemClipboard(entry) }) {
                                Icon(Icons.Default.ContentCopy, "Copy text", tint = ClipboardCyan)
                            }
                            IconButton(onClick = {
                                ClipboardHistoryStore.togglePin(context, entry.id)
                                refresh()
                            }) {
                                Icon(
                                    Icons.Default.PushPin, "Pin item",
                                    tint = if (entry.pinned) ClipboardCyan else Color(0xFF929DB8)
                                )
                            }
                            IconButton(onClick = {
                                ClipboardHistoryStore.delete(context, entry.id)
                                refresh()
                            }) {
                                Icon(Icons.Default.Delete, "Delete item", tint = Color(0xFFFCA5A5))
                            }
                        }
                    }
                }
            }

            if (message.isNotBlank()) {
                Text(message, color = ClipboardCyan, fontSize = 11.sp)
            }
            Text(
                "Clipboard data stays on this device. Avoid saving passwords or other sensitive text.",
                color = Color(0xFF929DB8), fontSize = 10.sp
            )
        }
    }
}
