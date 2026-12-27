
package com.keycraft.keyboard

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val StudioBg = Color(0xFF080A14)
private val StudioPanel = Color(0xFF14182A)
private val StudioKey = Color(0xFF252B43)
private val StudioPurple = Color(0xFF8B5CF6)
private val StudioCyan = Color(0xFF22D3EE)

@Composable
fun LayoutStudioScreen(
    onBack: () -> Unit,
    onAdvancedEdit: () -> Unit,
    onPcBuilder: () -> Unit
) {
    val context = LocalContext.current
    var layouts by remember { mutableStateOf(LayoutStore.getLayouts(context)) }
    var active by remember { mutableStateOf(LayoutStore.getActive(context)) }
    var editingId by remember { mutableStateOf<String?>(null) }
    var layoutName by remember { mutableStateOf("My Custom Layout") }
    var selectedPreset by remember { mutableStateOf("QWERTY") }
    var importDialog by remember { mutableStateOf(false) }
    var importText by remember { mutableStateOf("") }
    var deleteTarget by remember { mutableStateOf<SavedKeyboardLayout?>(null) }
    var notice by remember { mutableStateOf<String?>(null) }

    fun refresh() {
        layouts = LayoutStore.getLayouts(context)
        active = LayoutStore.getActive(context)
    }

    fun startNew() {
        editingId = null
        layoutName = "My Custom Layout"
        selectedPreset = "QWERTY"
    }

    fun startEdit(layout: SavedKeyboardLayout) {
        editingId = layout.id
        layoutName = layout.name
        selectedPreset = layout.preset
    }

    Surface(Modifier.fillMaxSize(), color = StudioBg) {
        Column(
            Modifier.fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Default.ArrowBack, null, tint = Color.White)
                }
                Column {
                    Text("LAYOUT STUDIO", color = Color.White, fontSize = 21.sp,
                        fontWeight = FontWeight.ExtraBold)
                    Text("Build and manage your keyboard layouts",
                        color = StudioCyan, fontSize = 12.sp)
                }
                IconButton(onClick = onAdvancedEdit) {
                    Icon(Icons.Default.Tune, "Advanced key editor", tint = StudioCyan)
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text("Your layout. Your rules.", color = Color.White,
                    fontSize = 26.sp, fontWeight = FontWeight.Bold)
                Text("Create layouts, switch between them and keep your designs saved.",
                    color = Color(0xFFADB5CA), fontSize = 14.sp)
            }

            // Active layout
            Column(
                Modifier.fillMaxWidth().background(StudioPanel, RoundedCornerShape(18.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("CURRENT KEYBOARD LAYOUT", color = StudioCyan,
                    fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Text(active.name, color = Color.White, fontSize = 20.sp,
                    fontWeight = FontWeight.Bold)
                Text("${active.preset} preset • Active",
                    color = Color(0xFFADB5CA), fontSize = 13.sp)
            }

            Column(
                Modifier.fillMaxWidth().background(StudioPanel, RoundedCornerShape(18.dp)).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("CUSTOM PC LAYOUT BUILDER", color = Color.White, fontWeight = FontWeight.Bold)
                Text("Create your own physical keyboard: add keys, change outputs and widths, rearrange keys and build custom rows.", color = Color(0xFFADB5CA), fontSize = 12.sp)
                Button(onClick = onPcBuilder, colors = ButtonDefaults.buttonColors(containerColor = StudioPurple)) {
                    Icon(Icons.Default.Keyboard, null)
                    Spacer(Modifier.width(7.dp))
                    Text("Open PC Layout Builder")
                }
            }

            // Pre-built layout library
            Column(
                Modifier.fillMaxWidth().background(StudioPanel, RoundedCornerShape(18.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("PRE-BUILT LAYOUT LIBRARY", color = Color.White,
                    fontWeight = FontWeight.Bold)
                Text("Choose a typing style. It creates a separate saved layout, so your existing layouts stay safe.",
                    color = Color(0xFFADB5CA), fontSize = 12.sp)
                val libraryItems = listOf(
                    Triple("QWERTY", "Classic standard", "The familiar layout used on most phones and computers."),
                    Triple("AZERTY", "French layout", "A common French-language keyboard arrangement."),
                    Triple("QWERTZ", "Central European", "A familiar arrangement for German and nearby regions."),
                    Triple("Dvorak", "Alternative ergonomic", "Rearranges letters to reduce common finger travel."),
                    Triple("Colemak", "Modern alternative", "Keeps many familiar positions while changing frequent letters."),
                    Triple("Workman", "Ergonomic alternative", "Another alternative designed around comfortable finger movement."),
                    Triple("PC Extended", "Computer-style", "Adds a number row above the full QWERTY letter rows."),
                    Triple("PC Full", "Physical keyboard", "Adds function keys, Ctrl/Alt/Win, navigation, editing controls and a numeric keypad."),
                    Triple("Compact", "Minimal keys", "A compact three-row letter layout."),
                    Triple("Split", "Split-ready", "A separate profile intended for split keyboard settings.")
                )
                libraryItems.forEach { item ->
                    Row(
                        Modifier.fillMaxWidth().background(Color(0xFF1D2338), RoundedCornerShape(12.dp))
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(item.first, color = Color.White, fontWeight = FontWeight.SemiBold)
                            Text(item.second, color = StudioCyan, fontSize = 11.sp)
                            Text(item.third, color = Color(0xFFADB5CA), fontSize = 10.sp)
                        }
                        Button(
                            onClick = {
                                val existing = LayoutStore.getLayouts(context)
                                    .firstOrNull { it.preset == item.first }
                                val created = existing ?: LayoutStore.save(context, item.first, item.first)
                                if (created != null) {
                                    if (existing == null) AdvancedKeyStore.reset(context, created)
                                    LayoutStore.setActive(context, created.id)
                                    refresh()
                                    notice = "${item.first} layout activated."
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = StudioPurple),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp)
                        ) { Text("Use") }
                    }
                }
            }

            // Editor form
            Column(
                Modifier.fillMaxWidth().background(StudioPanel, RoundedCornerShape(18.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(if (editingId == null) "CREATE A LAYOUT" else "EDIT LAYOUT",
                    color = Color.White, fontWeight = FontWeight.Bold)

                OutlinedTextField(
                    value = layoutName,
                    onValueChange = { layoutName = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("Layout name") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = StudioPurple,
                        unfocusedBorderColor = Color(0xFF414761),
                        focusedLabelColor = StudioCyan,
                        unfocusedLabelColor = Color.Gray,
                        cursorColor = StudioCyan
                    )
                )

                Text("STARTING PRESET", color = StudioCyan,
                    fontSize = 11.sp, fontWeight = FontWeight.Bold)

                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("QWERTY", "AZERTY", "QWERTZ", "Dvorak", "Colemak", "Workman", "PC Extended", "PC Full", "Compact", "Split").forEach { preset ->
                        FilterChip(
                            selected = selectedPreset == preset,
                            onClick = { selectedPreset = preset },
                            label = { Text(preset) },
                            leadingIcon = if (selectedPreset == preset) {
                                { Icon(Icons.Default.Check, null) }
                            } else null,
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = StudioPurple,
                                selectedLabelColor = Color.White,
                                labelColor = Color.White
                            )
                        )
                    }
                }

                KeyboardLayoutPreview(selectedPreset)

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            val saved = LayoutStore.save(
                                context, layoutName, selectedPreset, editingId
                            )
                            if (saved != null) {
                                LayoutStore.setActive(context, saved.id)
                                refresh()
                                notice = "Layout saved and activated."
                                startNew()
                            }
                        },
                        modifier = Modifier.weight(1f),
                        enabled = layoutName.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = StudioPurple)
                    ) {
                        Text(if (editingId == null) "Save & Activate" else "Update Layout")
                    }

                    OutlinedButton(onClick = { startNew() }) {
                        Text("New")
                    }
                }
            }

            // Saved layouts
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("YOUR SAVED LAYOUTS", color = Color.White,
                    fontWeight = FontWeight.Bold)
                Text("${layouts.size} saved", color = StudioCyan, fontSize = 12.sp)
            }

            layouts.forEach { layout ->
                Column(
                    Modifier.fillMaxWidth().background(StudioPanel, RoundedCornerShape(16.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Keyboard, null, tint = StudioCyan)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(layout.name, color = Color.White,
                                fontWeight = FontWeight.SemiBold)
                            Text(layout.preset, color = Color(0xFFADB5CA),
                                fontSize = 12.sp)
                        }
                        if (layout.id == active.id) {
                            Surface(color = Color(0xFF263B48),
                                shape = RoundedCornerShape(20.dp)) {
                                Text("ACTIVE", Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                    color = StudioCyan, fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        Button(
                            onClick = {
                                LayoutStore.setActive(context, layout.id)
                                refresh()
                                notice = "${layout.name} is now active."
                            },
                            modifier = Modifier.weight(1f),
                            enabled = layout.id != active.id,
                            colors = ButtonDefaults.buttonColors(containerColor = StudioPurple)
                        ) { Text(if (layout.id == active.id) "Active" else "Activate") }

                        IconButton(onClick = { startEdit(layout) }) {
                            Icon(Icons.Default.Edit, "Edit", tint = StudioCyan)
                        }
                        IconButton(
                            onClick = { deleteTarget = layout },
                            enabled = layouts.size > 1
                        ) {
                            Icon(Icons.Default.Delete, "Delete",
                                tint = if (layouts.size > 1) Color(0xFFFF7B86) else Color.Gray)
                        }
                    }
                }
            }

            // Backup and restore
            Column(
                Modifier.fillMaxWidth().background(StudioPanel, RoundedCornerShape(18.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Text("BACKUP & RESTORE", color = Color.White,
                    fontWeight = FontWeight.Bold)
                Text("Copy your layouts as JSON or restore layouts from a previous backup.",
                    color = Color(0xFFADB5CA), fontSize = 13.sp)

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            val clipboard = context.getSystemService(
                                Context.CLIPBOARD_SERVICE
                            ) as ClipboardManager
                            clipboard.setPrimaryClip(
                                ClipData.newPlainText("KeyCraft layouts",
                                    LayoutStore.exportJson(context))
                            )
                            Toast.makeText(context, "Backup copied to clipboard",
                                Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.FileDownload, null)
                        Spacer(Modifier.width(5.dp))
                        Text("Export")
                    }

                    OutlinedButton(
                        onClick = { importText = ""; importDialog = true },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.FileUpload, null)
                        Spacer(Modifier.width(5.dp))
                        Text("Import")
                    }
                }
            }

            Text("KEYCRAFT LAYOUT STUDIO • STAGE 2 + 3",
                color = Color(0xFF68718A), fontSize = 10.sp,
                modifier = Modifier.align(Alignment.CenterHorizontally))
        }
    }

    notice?.let { message ->
        AlertDialog(
            onDismissRequest = { notice = null },
            title = { Text("KeyCraft") },
            text = { Text(message) },
            confirmButton = {
                TextButton(onClick = { notice = null }) { Text("OK") }
            }
        )
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Delete layout?") },
            text = { Text("Delete '${target.name}'? This cannot be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    LayoutStore.delete(context, target.id)
                    refresh()
                    deleteTarget = null
                    notice = "Layout deleted."
                }) { Text("Delete", color = Color(0xFFE45B6A)) }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("Cancel") }
            }
        )
    }

    if (importDialog) {
        AlertDialog(
            onDismissRequest = { importDialog = false },
            title = { Text("Import layout backup") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Paste a KeyCraft JSON backup below.")
                    OutlinedTextField(
                        value = importText,
                        onValueChange = { importText = it },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 4,
                        maxLines = 8,
                        placeholder = { Text("Paste backup JSON") }
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val count = LayoutStore.importJson(context, importText)
                    importDialog = false
                    refresh()
                    notice = if (count > 0) "$count layout(s) imported."
                    else "The backup could not be imported. Check the JSON."
                }) { Text("Import") }
            },
            dismissButton = {
                TextButton(onClick = { importDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun KeyboardLayoutPreview(preset: String) {
    val rows = when (preset) {
        "AZERTY" -> listOf("AZERTYUIOP", "QSDFGHJKLM", "WXCVBN")
        "QWERTZ" -> listOf("QWERTZUIOP", "ASDFGHJKL", "YXCVBNM")
        "Dvorak" -> listOf("PYFGCRL", "AOEUIDHTNS", "QJKXBMWVZ")
        "Colemak" -> listOf("QWFPGJLUY", "ARSTDHNEIO", "ZXCVBKM")
        "Workman" -> listOf("QWDRBJFUP", "ASHTGYNEOI", "ZXMCVKL")
        "PC Extended" -> listOf("1234567890", "QWERTYUIOP", "ASDFGHJKL", "ZXCVBNM")
        "Split" -> listOf("QWERTY  UIOP", "ASDFG  HJKL", "ZXCV  BNM")
        else -> listOf("QWERTYUIOP", "ASDFGHJKL", "ZXCVBNM")
    }

    Column(
        Modifier.fillMaxWidth().background(Color(0xFF0B0E1B),
            RoundedCornerShape(14.dp)).padding(9.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        rows.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                row.forEach { character ->
                    if (character == ' ') {
                        Spacer(Modifier.weight(0.6f).height(30.dp))
                    } else {
                        Box(
                            Modifier.weight(1f).height(30.dp)
                                .background(StudioKey, RoundedCornerShape(5.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(character.toString(), color = Color.White, fontSize = 10.sp)
                        }
                    }
                }
            }
        }
        Text("123          ⇧                SPACE                ⌫       ↵",
            Modifier.fillMaxWidth(), color = Color(0xFFADB5CA), fontSize = 10.sp)
    }
}
