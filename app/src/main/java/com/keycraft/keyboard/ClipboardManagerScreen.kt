package com.keycraft.keyboard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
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

@Composable
fun ClipboardManagerScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var entries by remember { mutableStateOf(ClipboardHistoryStore.items(context)) }
    var pasteMode by remember { mutableStateOf(ClipboardHistoryStore.pasteMode(context)) }
    fun refresh() { entries = ClipboardHistoryStore.items(context) }
    Surface(Modifier.fillMaxSize(), color = Color(0xFF080A14)) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, null, tint = Color.White) }
                Column(Modifier.weight(1f)) {
                    Text("CLIPBOARD MANAGER", color = Color.White, fontSize = 18.sp)
                    Text("Choose how copied text is handled", color = Color(0xFF22D3EE), fontSize = 11.sp)
                }
                TextButton(onClick = { ClipboardHistoryStore.clearUnpinned(context); refresh() }) {
                    Text("Clear unpinned")
                }
            }

            Column(Modifier.fillMaxWidth().background(Color(0xFF151A2D), RoundedCornerShape(16.dp)).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("PASTE BEHAVIOR", color = Color(0xFF22D3EE), fontSize = 11.sp)
                Text("Choose where copied text goes. You can change this anytime.",
                    color = Color(0xFFB8C1D8), fontSize = 12.sp)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(
                        selected = pasteMode == ClipboardPasteMode.SUGGESTION_BAR,
                        onClick = {
                            pasteMode = ClipboardPasteMode.SUGGESTION_BAR
                            ClipboardHistoryStore.setPasteMode(context, pasteMode)
                        }
                    )
                    Column(Modifier.weight(1f)) {
                        Text("Show in suggestion bar", color = Color.White)
                        Text("Copy items stay in Clipboard. Tap an item to paste it.",
                            color = Color(0xFF929DB8), fontSize = 11.sp)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(
                        selected = pasteMode == ClipboardPasteMode.DIRECT_INPUT,
                        onClick = {
                            pasteMode = ClipboardPasteMode.DIRECT_INPUT
                            ClipboardHistoryStore.setPasteMode(context, pasteMode)
                        }
                    )
                    Column(Modifier.weight(1f)) {
                        Text("Paste directly into input", color = Color.White)
                        Text("When KeyCraft is active, newly copied text is inserted into the focused field automatically.",
                            color = Color(0xFF929DB8), fontSize = 11.sp)
                    }
                }
            }

            Text("Up to 30 recent text items. Password and no-personalized-learning fields are excluded. Pin important items to keep them.",
                color = Color(0xFF929DB8), fontSize = 12.sp)
            if (entries.isEmpty()) {
                Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                    Text("No copied text yet. Copy something while KeyCraft is active.", color = Color(0xFF929DB8))
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                    items(entries, key = { it.id }) { entry ->
                        Row(Modifier.fillMaxWidth().background(Color(0xFF151A2D), RoundedCornerShape(14.dp)).padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(entry.text, color = Color.White, maxLines = 3, overflow = TextOverflow.Ellipsis)
                                if (entry.pinned) Text("PINNED", color = Color(0xFF22D3EE), fontSize = 10.sp)
                            }
                            IconButton(onClick = { ClipboardHistoryStore.togglePin(context, entry.id); refresh() }) {
                                Icon(Icons.Default.PushPin, null, tint = if (entry.pinned) Color(0xFF22D3EE) else Color(0xFF929DB8))
                            }
                            IconButton(onClick = { ClipboardHistoryStore.delete(context, entry.id); refresh() }) {
                                Icon(Icons.Default.Delete, null, tint = Color(0xFFFCA5A5))
                            }
                        }
                    }
                }
            }
            OutlinedButton(onClick = { ClipboardHistoryStore.clearAll(context); refresh() },
                modifier = Modifier.fillMaxWidth()) { Text("Delete all clipboard history") }
        }
    }
}
