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
    var editingPanel by remember { mutableStateOf<CustomKeyboardPanel?>(null) }
    var showCreate by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<CustomKeyboardPanel?>(null) }
    var name by remember { mutableStateOf("") }
    var notice by remember { mutableStateOf<String?>(null) }

    if (editingPanel != null) {
        UniversalLayoutEditorScreen(onBack = {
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
                    Text("Create independent panels and connect them to gestures.", color = PanelCyan, fontSize = 11.sp)
                }
            }
            Text("BUILT-IN PANELS", color = PanelCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            PanelCard("Number Pad", "A dedicated number-only keypad.", true,
                onOpen = { CustomKeyboardPanelStore.activate(context, CustomKeyboardPanelStore.NUMBER_PAD_ID); notice = "Number Pad is active in the keyboard." })
            PanelCard("Emoji Panel", "A starter set of emojis, ready to expand.", true,
                onOpen = { CustomKeyboardPanelStore.activate(context, CustomKeyboardPanelStore.EMOJI_PANEL_ID); notice = "Emoji Panel is active in the keyboard." })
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
                Column(Modifier.fillMaxWidth().background(PanelSurface, RoundedCornerShape(14.dp)).padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(panel.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text("Independent layout • Panel ID: ${panel.id.take(8)}", color = Color(0xFFADB5CA), fontSize = 10.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Button(onClick = {
                            UnifiedKeyboardStore.setActive(context, panel.id)
                            CustomKeyboardPanelStore.activate(context, null)
                            editingPanel = panel
                        }, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = PanelViolet)) { Text("Edit keys") }
                        OutlinedButton(onClick = {
                            CustomKeyboardPanelStore.activate(context, panel.id)
                            notice = "${panel.name} is active. Assign @panel:${panel.id} to a tap or swipe direction."
                        }, modifier = Modifier.weight(1f)) { Text("Activate") }
                    }
                    Row {
                        TextButton(onClick = { renameTarget = panel; name = panel.name }) { Text("Rename") }
                        TextButton(onClick = {
                            if (CustomKeyboardPanelStore.delete(context, panel.id)) panels = CustomKeyboardPanelStore.all(context)
                            else notice = "Could not delete this panel."
                        }) { Text("Delete", color = Color(0xFFFF7B86)) }
                    }
                }
            }
            Text("Tip: In Key Gesture Studio, assign a panel action to a key's tap or any of its eight directions. Panel IDs keep assignments valid if you rename a panel.", color = Color(0xFFADB5CA), fontSize = 11.sp)
        }
    }

    if (showCreate || renameTarget != null) {
        val target = renameTarget
        AlertDialog(
            onDismissRequest = { showCreate = false; renameTarget = null },
            title = { Text(if (target == null) "Create panel" else "Rename panel") },
            text = { OutlinedTextField(name, { name = it.take(80) }, singleLine = true, label = { Text("Panel name") }) },
            confirmButton = {
                TextButton(onClick = {
                    val result = if (target == null) CustomKeyboardPanelStore.create(context, name)
                        else CustomKeyboardPanelStore.rename(context, target.id, name)
                    if (result == null) notice = "Enter a name and try again."
                    else {
                        panels = CustomKeyboardPanelStore.all(context)
                        if (target == null) {
                            UnifiedKeyboardStore.setActive(context, result.id)
                            CustomKeyboardPanelStore.activate(context, null)
                            editingPanel = result
                        }
                    }
                    showCreate = false
                    renameTarget = null
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showCreate = false; renameTarget = null }) { Text("Cancel") } }
        )
    }
    notice?.let { message ->
        AlertDialog(onDismissRequest = { notice = null }, title = { Text("KeyCraft") }, text = { Text(message) },
            confirmButton = { TextButton(onClick = { notice = null }) { Text("OK") } })
    }
}

@Composable
private fun PanelCard(title: String, description: String, builtIn: Boolean, onOpen: () -> Unit) {
    Row(Modifier.fillMaxWidth().background(PanelSurface, RoundedCornerShape(12.dp)).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, color = Color.White, fontWeight = FontWeight.Bold)
            Text(description, color = Color(0xFFADB5CA), fontSize = 11.sp)
        }
        OutlinedButton(onClick = onOpen) { Text("Open") }
    }
}
