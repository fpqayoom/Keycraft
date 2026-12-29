package com.keycraft.keyboard

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
internal fun UniversalKeyAssignmentDialog(
    initialLabel: String,
    initialOutput: String,
    initialDirectionalOutputs: Map<UnifiedSwipeDirection, KeyOutput> = emptyMap(),
    onDismiss: () -> Unit,
    onSave: (String, KeyOutput, Map<UnifiedSwipeDirection, KeyOutput>) -> Unit,
    onDelete: (() -> Unit)? = null
) {
    val positions = listOf(
        UnifiedSwipeDirection.UP_LEFT, UnifiedSwipeDirection.UP, UnifiedSwipeDirection.UP_RIGHT,
        UnifiedSwipeDirection.LEFT, null, UnifiedSwipeDirection.RIGHT,
        UnifiedSwipeDirection.DOWN_LEFT, UnifiedSwipeDirection.DOWN, UnifiedSwipeDirection.DOWN_RIGHT
    )
    val names = listOf("↖", "↑", "↗", "←", "MAIN", "→", "↙", "↓", "↘")
    val baseSuggestions = listOf(
        "a","b","c","1","2","3","@space","@enter","@backspace","@delete",
        "@tab","@escape","@shift","ctrl","alt","meta","pc:F1","pc:F2","pc:F3",
        "pc:F4","pc:F5","pc:F6","pc:F7","pc:F8","pc:F9","pc:F10","pc:F11","pc:F12",
        "@copy","@cut","@paste","@select_all","@undo","@redo","@clipboard","@switch_language"
    )
    val context = androidx.compose.ui.platform.LocalContext.current
    val panelSuggestions = remember(context) { CustomKeyboardPanelStore.all(context).map { "@panel:${it.id}" } }
    val suggestions = baseSuggestions + listOf("@main", "@panel:${CustomKeyboardPanelStore.NUMBER_PAD_ID}", "@panel:${CustomKeyboardPanelStore.EMOJI_PANEL_ID}") + panelSuggestions
    var label by remember(initialLabel) { mutableStateOf(initialLabel) }
    var search by remember { mutableStateOf("") }
    var activePosition by remember { mutableStateOf<UnifiedSwipeDirection?>(null) }
    var mainOutput by remember(initialOutput, initialLabel) { mutableStateOf(initialOutput.ifBlank { initialLabel }) }
    val directional = remember(initialLabel, initialOutput, initialDirectionalOutputs) {
        mutableStateMapOf<UnifiedSwipeDirection, KeyOutput>().apply {
            putAll(initialDirectionalOutputs)
        }
    }
    val currentText = if (activePosition == null) mainOutput else directional[activePosition]?.let(LegacyKeyOutputCodec::encode).orEmpty()
    val filtered = suggestions.filter { it.contains(search, true) }.take(12)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Configure key") },
        text = {
            Column(Modifier.fillMaxWidth().heightIn(max = 520.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                OutlinedTextField(label, { label = it.take(32) }, label = { Text("Key label") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Text("Choose the key position to configure", style = MaterialTheme.typography.labelMedium)
                for (r in 0..2) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (c in 0..2) {
                            val i = r * 3 + c
                            val direction = positions[i]
                            val selected = activePosition == direction
                            OutlinedButton(
                                onClick = { activePosition = direction },
                                modifier = Modifier.weight(1f).height(52.dp),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
                                )
                            ) { Text(names[i]) }
                        }
                    }
                }
                Text(if (activePosition == null) "Main key output" else "Output for ${activePosition?.wireName}")
                OutlinedTextField(
                    value = currentText,
                    onValueChange = { value ->
                        if (activePosition == null) mainOutput = value.take(64)
                        else if (value.isBlank()) directional.remove(activePosition)
                        else directional[activePosition!!] = LegacyKeyOutputCodec.decode(value)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Search or enter output") },
                    singleLine = true
                )
                OutlinedTextField(search, { search = it.take(40) }, modifier = Modifier.fillMaxWidth(), label = { Text("Find a key or action") }, singleLine = true)
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    filtered.chunked(3).forEach { group ->
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            group.forEach { item ->
                                AssistChip(
                                    onClick = {
                                        if (activePosition == null) mainOutput = item
                                        else directional[activePosition!!] = LegacyKeyOutputCodec.decode(item)
                                        if (label.isBlank()) label = item.removePrefix("@").removePrefix("pc:")
                                    },
                                    label = { Text(item) }
                                )
                            }
                        }
                    }
                }
                Text("Main and all eight directions are saved independently.", style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
            ) {
                if (onDelete != null) {
                    TextButton(onClick = onDelete) {
                        Text("Delete key", color = MaterialTheme.colorScheme.error)
                    }
                }
                Spacer(Modifier.weight(1f))
                TextButton(
                    onClick = {
                        if (label.isNotBlank() && mainOutput.isNotBlank()) {
                            onSave(label.trim(), LegacyKeyOutputCodec.decode(mainOutput), directional.toMap())
                        }
                    },
                    enabled = label.isNotBlank() && mainOutput.isNotBlank()
                ) { Text("Save key") }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
