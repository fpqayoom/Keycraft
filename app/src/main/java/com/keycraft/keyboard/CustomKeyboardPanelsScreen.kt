package com.keycraft.keyboard

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val PanelNight = Color(0xFF080A14)
private val PanelSurface = Color(0xFF14182A)
private val PanelCyan = Color(0xFF22D3EE)
private val PanelViolet = Color(0xFF8B5CF6)

@Composable
fun CustomKeyboardPanelsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var panels by remember { mutableStateOf(CustomKeyboardPanelStore.all(context)) }
    var defaultId by remember { mutableStateOf(CustomKeyboardPanelStore.defaultPanelId(context)) }
    var editing by remember { mutableStateOf<CustomKeyboardPanel?>(null) }
    var rename by remember { mutableStateOf<CustomKeyboardPanel?>(null) }
    var editCode by remember { mutableStateOf<CustomKeyboardPanel?>(null) }
    var delete by remember { mutableStateOf<CustomKeyboardPanel?>(null) }
    var create by remember { mutableStateOf(false) }
    var importOpen by remember { mutableStateOf(false) }
    var exportOpen by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    var importText by remember { mutableStateOf("") }
    var exportText by remember { mutableStateOf("") }
    var notice by remember { mutableStateOf<String?>(null) }

    fun refresh() {
        panels = CustomKeyboardPanelStore.all(context)
        defaultId = CustomKeyboardPanelStore.defaultPanelId(context)
    }
    fun copyText(label: String, value: String) {
        (context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager)
            .setPrimaryClip(ClipData.newPlainText(label, value))
        notice = "$label copied."
    }
    fun share(title: String, value: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, value)
        }
        context.startActivity(Intent.createChooser(intent, title))
    }

    if (editing != null) {
        UniversalLayoutEditorScreen(onBack = {
            CustomKeyboardPanelStore.finishEditing(context)
            refresh()
            editing = null
        })
        return
    }

    Surface(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color(0xFF11172B), Color(0xFF080A14)))), color = Color.Transparent) {
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()
                .verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onBack) { Text("← Back") }
                Column(Modifier.weight(1f)) {
                    Text("PANEL STUDIO", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                    Text("One synchronized library for all keyboard layouts.", color = PanelCyan, fontSize = 11.sp)
                }
            }

            PanelCard("Main Keyboard", "@main",
                "Your primary layout. Main is the initial default.",
                defaultId == null, "MAIN",
                onShare = { notice = "Select a saved layout below to share its JSON." },
                onRenameId = { notice = "@main is reserved." },
                onCopy = {
                    val main = CustomKeyboardPanelStore.mainLayout(context)
                    val duplicate = main?.let { UnifiedKeyboardStore.duplicate(context, it, it.name + " (Copy)") }
                    if (duplicate != null) { CustomKeyboardPanelStore.registerLayout(context, duplicate); refresh() }
                    else notice = "Could not copy main layout."
                },
                onDelete = { notice = "Main keyboard cannot be deleted." },
                onDefault = { CustomKeyboardPanelStore.setDefaultPanel(context, null); refresh() },
                onEdit = {
                    val main = CustomKeyboardPanelStore.mainLayout(context)
                    if (main != null && CustomKeyboardPanelStore.beginEditing(context, main.id))
                        editing = CustomKeyboardPanel(main.id, main.name, "main")
                    else notice = "No main layout is saved yet."
                }, canDelete = false, canRenameId = false
            )

            PanelCard("Number Pad", "@numpad", "Built-in number panel. Assign @numpad to a tap or swipe.",
                defaultId == CustomKeyboardPanelStore.NUMBER_PAD_ID, "BUILT-IN",
                onShare = { share("KeyCraft Number Pad", "@numpad") },
                onRenameId = { notice = "Built-in ID is reserved." },
                onCopy = { notice = "Number Pad is built in." },
                onDelete = { notice = "Built-in panels cannot be deleted." },
                onDefault = { CustomKeyboardPanelStore.setDefaultPanel(context, CustomKeyboardPanelStore.NUMBER_PAD_ID); refresh() },
                onEdit = { notice = "Number Pad is a built-in panel." }, canDelete = false, canRenameId = false
            )

            PanelCard("Emoji Panel", "@emoji", "Built-in emoji panel. Assign @emoji to a tap or swipe.",
                defaultId == CustomKeyboardPanelStore.EMOJI_PANEL_ID, "BUILT-IN",
                onShare = { share("KeyCraft Emoji Panel", "@emoji") },
                onRenameId = { notice = "Built-in ID is reserved." },
                onCopy = { notice = "Emoji Panel is built in." },
                onDelete = { notice = "Built-in panels cannot be deleted." },
                onDefault = { CustomKeyboardPanelStore.setDefaultPanel(context, CustomKeyboardPanelStore.EMOJI_PANEL_ID); refresh() },
                onEdit = { notice = "Emoji Panel is a built-in panel." }, canDelete = false, canRenameId = false
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("SYNCHRONIZED LAYOUTS", color = PanelCyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Text("Arabic, Chinese and saved Layout Studio designs appear here.", color = Color(0xFFADB5CA), fontSize = 11.sp)
                }
                Button(onClick = { name = ""; create = true },
                    colors = ButtonDefaults.buttonColors(containerColor = PanelViolet)) { Text("+ Create") }
            }

            panels.forEach { panel ->
                val builtIn = panel.sourceTemplate != null
                PanelCard(panel.name, "@" + panel.code,
                    if (builtIn) "Built-in " + panel.sourceTemplate + " starter layout • editable copy."
                    else "Shared Layout Studio design • changes stay synchronized.",
                    defaultId == panel.id, if (builtIn) "LANGUAGE TEMPLATE" else "SAVED LAYOUT",
                    onShare = {
                        val json = CustomKeyboardPanelStore.exportPanelJson(context, panel.id)
                        if (json != null) share("Share " + panel.name, json) else notice = "Could not export layout."
                    },
                    onRenameId = { editCode = panel; code = panel.code },
                    onCopy = {
                        if (CustomKeyboardPanelStore.duplicate(context, panel.id) != null) {
                            refresh(); notice = "Panel copied with a new independent ID."
                        } else notice = "Could not copy panel."
                    },
                    onDelete = { delete = panel },
                    onDefault = {
                        if (CustomKeyboardPanelStore.setDefaultPanel(context, panel.id)) refresh()
                        else notice = "Could not set default."
                    },
                    onEdit = {
                        if (CustomKeyboardPanelStore.beginEditing(context, panel.id)) editing = panel
                        else notice = "Could not open layout."
                    },
                    onRenameName = { rename = panel; name = panel.name },
                    canDelete = !builtIn
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(onClick = { importOpen = true }, modifier = Modifier.weight(1f)) { Text("Import JSON") }
                Button(onClick = { exportText = CustomKeyboardPanelStore.exportAllJson(context); exportOpen = true },
                    modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = PanelViolet)) {
                    Text("Export All")
                }
            }
            Button(onClick = { name = ""; create = true }, modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = Color.Black)) {
                Text("＋ Create New Panel", color = Color.White)
            }
            Text("Main is the initial default. Choosing Default changes the keyboard shown for new text fields. Other panels remain available through @ID gesture actions.",
                color = Color(0xFFADB5CA), fontSize = 11.sp)
        }
    }

    if (create || rename != null || editCode != null) {
        val codeMode = editCode != null
        val renameMode = rename != null
        AlertDialog(
            onDismissRequest = { create = false; rename = null; editCode = null },
            title = { Text(if (codeMode) "Rename panel ID" else if (renameMode) "Rename layout" else "Create new panel") },
            text = {
                OutlinedTextField(
                    value = if (codeMode) code else name,
                    onValueChange = {
                        if (codeMode) code = it.lowercase().filter { c -> c.isLetterOrDigit() || c == '_' }.take(16)
                        else name = it.take(80)
                    },
                    singleLine = true,
                    label = { Text(if (codeMode) "Short ID" else "Panel name") },
                    prefix = if (codeMode) ({ Text("@") }) else null
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    when {
                        codeMode -> {
                            if (CustomKeyboardPanelStore.updateCode(context, editCode!!.id, code) == null)
                                notice = "ID must start with a letter, be 2–16 characters and be unique."
                            else refresh()
                        }
                        renameMode -> {
                            if (CustomKeyboardPanelStore.rename(context, rename!!.id, name) == null)
                                notice = "Could not rename layout."
                            else refresh()
                        }
                        else -> {
                            val newPanel = CustomKeyboardPanelStore.create(context, name)
                            if (newPanel == null) notice = "Enter a valid panel name."
                            else {
                                refresh()
                                if (CustomKeyboardPanelStore.beginEditing(context, newPanel.id)) editing = newPanel
                            }
                        }
                    }
                    create = false; rename = null; editCode = null
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { create = false; rename = null; editCode = null }) { Text("Cancel") } }
        )
    }

    delete?.let { target ->
        AlertDialog(
            onDismissRequest = { delete = null },
            title = { Text("Delete " + target.name + "?") },
            text = { Text("This removes the layout from the shared library. Gesture actions pointing to it will stop opening it.") },
            confirmButton = {
                TextButton(onClick = {
                    if (CustomKeyboardPanelStore.delete(context, target.id)) refresh()
                    else notice = "Could not delete layout."
                    delete = null
                }) { Text("Delete", color = Color(0xFFFF7B86)) }
            },
            dismissButton = { TextButton(onClick = { delete = null }) { Text("Cancel") } }
        )
    }

    if (importOpen) {
        AlertDialog(
            onDismissRequest = { importOpen = false },
            title = { Text("Import panel JSON") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(importText, { importText = it },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 150.dp, max = 320.dp),
                        placeholder = { Text("Paste one panel JSON or an Export All bundle") }, minLines = 5)
                    Text("Imports one panel or multiple panels. Existing layouts are never overwritten.",
                        color = Color(0xFFADB5CA), fontSize = 11.sp)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val imported = CustomKeyboardPanelStore.importJson(context, importText)
                    if (imported == null) notice = "Invalid KeyCraft JSON. Nothing was imported."
                    else { refresh(); notice = "Imported " + imported.size + " panel(s)."; importText = "" }
                    importOpen = false
                }) { Text("Import") }
            },
            dismissButton = { TextButton(onClick = { importOpen = false }) { Text("Cancel") } }
        )
    }

    if (exportOpen) {
        AlertDialog(
            onDismissRequest = { exportOpen = false },
            title = { Text("Export all panels") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(exportText, {}, readOnly = true,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 150.dp, max = 340.dp), minLines = 5)
                    Text("Copy or share this complete JSON bundle, then paste it into Import JSON on another KeyCraft installation.",
                        color = Color(0xFFADB5CA), fontSize = 11.sp)
                }
            },
            confirmButton = {
                TextButton(onClick = { share("KeyCraft Panel Studio Export All", exportText); exportOpen = false }) { Text("Share All") }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = { copyText("KeyCraft Panel Studio export", exportText) }) { Text("Copy JSON") }
                    TextButton(onClick = { exportOpen = false }) { Text("Close") }
                }
            }
        )
    }

    notice?.let { message ->
        AlertDialog(onDismissRequest = { notice = null }, title = { Text("Panel Studio") }, text = { Text(message) },
            confirmButton = { TextButton(onClick = { notice = null }) { Text("OK") } })
    }
}

@Composable
private fun PanelCard(
    title: String, code: String, description: String, isDefault: Boolean, badge: String,
    onShare: () -> Unit, onRenameId: () -> Unit, onCopy: () -> Unit, onDelete: () -> Unit,
    onDefault: () -> Unit, onEdit: () -> Unit, onRenameName: (() -> Unit)? = null,
    canDelete: Boolean = true, canRenameId: Boolean = true
) {
    Column(Modifier.fillMaxWidth()
        .background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color(0xFF1B2338), Color(0xFF141A2B))), RoundedCornerShape(18.dp))
        .border(1.dp, Color(0xFF303B59), RoundedCornerShape(18.dp))
        .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("ID: " + code, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 19.sp)
                Text(description, color = Color(0xFFE3E7F2), fontSize = 11.sp)
            }
            Surface(color = if (isDefault) PanelViolet else PanelSurface, shape = RoundedCornerShape(8.dp)) {
                Text(if (isDefault) "DEFAULT" else badge, color = Color.White, fontSize = 9.sp,
                    fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp))
            }
        }
        Text(title, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp)
        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp), modifier = Modifier.fillMaxWidth()) {
                PanelAction("Share", onShare, Modifier.weight(1f))
                PanelAction("Copy", onCopy, Modifier.weight(1f))
                PanelAction(if (isDefault) "Default ✓" else "Set default", onDefault, Modifier.weight(1.15f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp), modifier = Modifier.fillMaxWidth()) {
                PanelAction("Rename ID", onRenameId, Modifier.weight(1f), canRenameId)
                PanelAction("Delete", onDelete, Modifier.weight(1f), canDelete)
            }
        }
        Row {
            TextButton(onClick = onEdit) { Text("Edit layout") }
            if (onRenameName != null) TextButton(onClick = onRenameName) { Text("Rename name") }
        }
    }
}

@Composable
private fun PanelAction(label: String, onClick: () -> Unit, modifier: Modifier, enabled: Boolean = true) {
    Button(onClick = onClick, modifier = modifier.heightIn(min = 38.dp), enabled = enabled,
        contentPadding = PaddingValues(horizontal = 3.dp, vertical = 6.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF8B5CF6), contentColor = Color.White,
            disabledContainerColor = Color(0xFF343B52), disabledContentColor = Color(0xFF8995B2)),
        shape = RoundedCornerShape(11.dp)
    ) { Text(label, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1) }
}
