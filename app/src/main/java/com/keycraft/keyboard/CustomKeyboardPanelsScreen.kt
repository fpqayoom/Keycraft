package com.keycraft.keyboard

import androidx.compose.foundation.background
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
    var defaultPanelId by remember { mutableStateOf(CustomKeyboardPanelStore.defaultPanelId(context)) }
    var editingPanel by remember { mutableStateOf<CustomKeyboardPanel?>(null) }
    var showCreate by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<CustomKeyboardPanel?>(null) }
    var codeTarget by remember { mutableStateOf<CustomKeyboardPanel?>(null) }
    var name by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    var notice by remember { mutableStateOf<String?>(null) }

    if (editingPanel != null) {
        UniversalLayoutEditorScreen(onBack = {
            CustomKeyboardPanelStore.finishEditing(context)
            panels = CustomKeyboardPanelStore.all(context)
            editingPanel = null
        })
        return
    }

    Surface(Modifier.fillMaxSize(), color = PanelNight) {
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()
                .verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onBack) { Text("← Back") }
                Column(Modifier.weight(1f)) {
                    Text("CUSTOM KEYBOARD PANELS", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                    Text("Choose a default; other panels open from gestures.", color = PanelCyan, fontSize = 11.sp)
                }
            }
            OutlinedButton(onClick = {
                CustomKeyboardPanelStore.setDefaultPanel(context, null)
                defaultPanelId = null
            }, modifier = Modifier.fillMaxWidth()) {
                Text(if (defaultPanelId == null) "✓ Main keyboard is default" else "Use main keyboard by default")
            }

            Text("BUILT-IN PANELS", color = PanelCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            PanelInfo("Number Pad", "Numbers only. Assign @numpad to a tap or swipe direction.", "@numpad",
                defaultPanelId == CustomKeyboardPanelStore.NUMBER_PAD_ID) {
                CustomKeyboardPanelStore.setDefaultPanel(context, CustomKeyboardPanelStore.NUMBER_PAD_ID)
                defaultPanelId = CustomKeyboardPanelStore.NUMBER_PAD_ID
            }
            PanelInfo("Emoji Panel", "Starter emoji set. Assign @emoji to a tap or swipe direction.", "@emoji",
                defaultPanelId == CustomKeyboardPanelStore.EMOJI_PANEL_ID) {
                CustomKeyboardPanelStore.setDefaultPanel(context, CustomKeyboardPanelStore.EMOJI_PANEL_ID)
                defaultPanelId = CustomKeyboardPanelStore.EMOJI_PANEL_ID
            }

            Divider(color = Color(0xFF343B56))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("YOUR PANELS", color = PanelCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Button(onClick = { name = ""; showCreate = true }, colors = ButtonDefaults.buttonColors(containerColor = PanelViolet)) {
                    Text("+ New panel")
                }
            }

            if (panels.isEmpty()) {
                Text("No custom panels yet. Create one, give it a name, and add your own keys.", color = Color(0xFFADB5CA), fontSize = 13.sp)
            }

            panels.forEach { panel ->
                Column(
                    Modifier.fillMaxWidth().background(PanelSurface, RoundedCornerShape(14.dp)).padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Text(panel.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text("ID: " + panel.code + "     Action: @" + panel.code, color = PanelCyan, fontSize = 11.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        Button(
                            onClick = {
                                if (CustomKeyboardPanelStore.beginEditing(context, panel.id)) editingPanel = panel
                                else notice = "Could not open this panel for editing."
                            },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = PanelViolet)
                        ) { Text("Edit keys") }
                        OutlinedButton(
                            onClick = { codeTarget = panel; code = panel.code },
                            modifier = Modifier.weight(1f)
                        ) { Text("Edit ID") }
                    }
                    Row {
                        TextButton(onClick = {
                            CustomKeyboardPanelStore.setDefaultPanel(context, panel.id)
                            defaultPanelId = panel.id
                        }) { Text(if (defaultPanelId == panel.id) "✓ Default" else "Set as default") }
                        TextButton(onClick = { renameTarget = panel; name = panel.name }) { Text("Rename") }
                        TextButton(onClick = {
                            if (CustomKeyboardPanelStore.delete(context, panel.id)) panels = CustomKeyboardPanelStore.all(context)
                            else notice = "Could not delete this panel."
                        }) { Text("Delete", color = Color(0xFFFF7B86)) }
                    }
                }
            }

            Text(
                "The main keyboard always opens by default. Panels are temporary and open only when a key tap or swipe action calls their ID. You can enter either fav or @fav in an output field; both work.",
                color = Color(0xFFADB5CA), fontSize = 11.sp
            )
        }
    }

    if (showCreate || renameTarget != null || codeTarget != null) {
        val target = renameTarget
        AlertDialog(
            onDismissRequest = { showCreate = false; renameTarget = null; codeTarget = null },
            title = { Text(if (codeTarget != null) "Edit panel ID" else if (target == null) "Create panel" else "Rename panel") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (codeTarget != null) {
                        OutlinedTextField(
                            value = code,
                            onValueChange = { code = it.lowercase().filter { ch -> ch.isLetterOrDigit() || ch == '_' }.take(16) },
                            singleLine = true,
                            label = { Text("Short ID") },
                            prefix = { Text("@") }
                        )
                        Text("Use a short ID such as fav. Previous IDs remain valid after a rename, so existing gestures keep working.",
                            color = Color(0xFFADB5CA), fontSize = 11.sp)
                    } else {
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it.take(80) },
                            singleLine = true,
                            label = { Text("Panel name") }
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (codeTarget != null) {
                        val result = CustomKeyboardPanelStore.updateCode(context, codeTarget!!.id, code)
                        if (result == null) notice = "ID must start with a letter, use 2–16 letters, numbers or underscores, and be unique."
                        else panels = CustomKeyboardPanelStore.all(context)
                    } else {
                        val result = if (target == null) CustomKeyboardPanelStore.create(context, name)
                            else CustomKeyboardPanelStore.rename(context, target.id, name)
                        if (result == null) notice = "Enter a panel name and try again."
                        else {
                            panels = CustomKeyboardPanelStore.all(context)
                            if (target == null) {
                                if (CustomKeyboardPanelStore.beginEditing(context, result.id)) editingPanel = result
                            }
                        }
                    }
                    showCreate = false
                    renameTarget = null
                    codeTarget = null
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showCreate = false; renameTarget = null; codeTarget = null }) { Text("Cancel") }
            }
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

@Composable
private fun PanelInfo(title: String, description: String, actionCode: String, isDefault: Boolean, onSetDefault: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().background(PanelSurface, RoundedCornerShape(12.dp)).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = Color.White, fontWeight = FontWeight.Bold)
            Text(description, color = Color(0xFFADB5CA), fontSize = 11.sp)
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(actionCode, color = PanelCyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            TextButton(onClick = onSetDefault) { Text(if (isDefault) "✓ Default" else "Set default") }
        }
    }
}
