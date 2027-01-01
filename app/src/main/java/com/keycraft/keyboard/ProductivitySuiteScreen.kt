package com.keycraft.keyboard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val ProductivityAccent = Color(0xFF22D3EE)
private val ProductivitySurface = Color(0xFF151A2D)

@Composable
fun ProductivitySuiteScreen(onBack: () -> Unit) {
    var tab by remember { mutableStateOf("Snippets") }
    val tabs = listOf("Snippets", "Macros", "Quick insert", "App profiles", "Expansions")
    Column(
        Modifier.fillMaxSize().background(Color(0xFF080A14)).statusBarsPadding()
            .navigationBarsPadding().padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("‹ Back", color = ProductivityAccent) }
            Column(Modifier.weight(1f)) {
                Text("PRODUCTIVITY STUDIO", color = Color.White, fontSize = 17.sp)
                Text("Keyboard tools that work while you type", color = ProductivityAccent, fontSize = 11.sp)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            tabs.forEach { item ->
                FilterChip(selected = tab == item, onClick = { tab = item },
                    label = { Text(item, fontSize = 10.sp) })
            }
        }
        when (tab) {
            "Snippets" -> SnippetManager()
            "Macros" -> MacroManager()
            "Quick insert" -> QuickInsertManager()
            "App profiles" -> AppProfileManager()
            else -> TextExpansionStudioScreen(onBack = { tab = "Snippets" })
        }
    }
}

@Composable
private fun ProductivityCard(title: String, detail: String, trailing: @Composable () -> Unit = {}) {
    Row(
        Modifier.fillMaxWidth().background(ProductivitySurface, RoundedCornerShape(13.dp)).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, color = ProductivityAccent, fontSize = 13.sp)
            Text(detail, color = Color(0xFFB5BED3), fontSize = 11.sp)
        }
        trailing()
    }
}

@Composable
private fun SnippetManager() {
    val context = LocalContext.current
    var values by remember { mutableStateOf(ProductivityStore.snippets(context)) }
    var name by remember { mutableStateOf("") }
    var shortcut by remember { mutableStateOf(";sig") }
    var template by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    fun refresh() { values = ProductivityStore.snippets(context) }
    Text("Reusable templates", color = Color.White)
    OutlinedTextField(name, { name = it.take(48) }, Modifier.fillMaxWidth(), label = { Text("Snippet name") }, singleLine = true)
    OutlinedTextField(shortcut, { shortcut = it.lowercase().filter { ch -> ch.isLetterOrDigit() || ch == ';' || ch == '_' }.take(22) },
        Modifier.fillMaxWidth(), label = { Text("Trigger shortcut (e.g. ;sig)") }, singleLine = true)
    OutlinedTextField(template, { template = it.take(4000) }, Modifier.fillMaxWidth(),
        label = { Text("Template text") }, minLines = 3)
    Text("Variables: {date}, {time}, {datetime}, {clipboard}", color = ProductivityAccent, fontSize = 11.sp)
    Button(onClick = {
        val ok = ProductivityStore.saveSnippet(context, ProductivitySnippet(
            name = name.ifBlank { "Snippet" }, template = template, shortcut = shortcut
        ))
        message = if (ok) "Snippet saved. Type its shortcut followed by a space." else "Check the shortcut and template."
        if (ok) { name = ""; template = ""; refresh() }
    }, modifier = Modifier.fillMaxWidth()) { Text("Save snippet") }
    if (message.isNotBlank()) Text(message, color = ProductivityAccent, fontSize = 11.sp)
    LazyColumn(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        items(values, key = { it.id }) { item ->
            ProductivityCard("${item.name}  ·  ${item.shortcut}", item.template.take(100)) {
                TextButton(onClick = { ProductivityStore.delete(context, "snippets", item.id); refresh() }) {
                    Text("Delete", color = Color(0xFFFCA5A5))
                }
            }
        }
    }
}

@Composable
private fun MacroManager() {
    val context = LocalContext.current
    var values by remember { mutableStateOf(ProductivityStore.macros(context)) }
    var name by remember { mutableStateOf("") }
    var shortcut by remember { mutableStateOf(";meet") }
    var stepsText by remember { mutableStateOf("TEXT:Hello,\\n\\nSPACE\\nTEXT:How can I help?") }
    var message by remember { mutableStateOf("") }
    fun refresh() { values = ProductivityStore.macros(context) }
    Text("One shortcut can run a sequence of safe keyboard actions.", color = Color.White, fontSize = 12.sp)
    OutlinedTextField(name, { name = it.take(48) }, Modifier.fillMaxWidth(), label = { Text("Macro name") }, singleLine = true)
    OutlinedTextField(shortcut, { shortcut = it.lowercase().filter { ch -> ch.isLetterOrDigit() || ch == ';' || ch == '_' }.take(22) },
        Modifier.fillMaxWidth(), label = { Text("Trigger shortcut") }, singleLine = true)
    OutlinedTextField(stepsText, { stepsText = it.take(12000) }, Modifier.fillMaxWidth(),
        label = { Text("One step per line: TEXT:hello, SPACE, TAB, ENTER, BACKSPACE, CURSOR_LEFT, CURSOR_RIGHT, SELECT_ALL, COPY, PASTE") },
        minLines = 4)
    Button(onClick = {
        val steps = stepsText.lines().mapNotNull { line ->
            val parts = line.trim().split(":", limit = 2)
            val action = parts[0].uppercase()
            if (action !in ProductivityStore.ALLOWED_MACRO_ACTIONS) null
            else ProductivityMacroStep(action, parts.getOrElse(1) { "" })
        }
        val ok = ProductivityStore.saveMacro(context, ProductivityMacro(
            name = name.ifBlank { "Macro" }, shortcut = shortcut, steps = steps
        ))
        message = if (ok) "Macro saved. Type its shortcut followed by a space." else "Check the shortcut and supported steps."
        if (ok) { name = ""; refresh() }
    }, modifier = Modifier.fillMaxWidth()) { Text("Save macro") }
    if (message.isNotBlank()) Text(message, color = ProductivityAccent, fontSize = 11.sp)
    LazyColumn(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        items(values, key = { it.id }) { item ->
            ProductivityCard("${item.name}  ·  ${item.shortcut}", item.steps.joinToString(" → ") { it.action }) {
                TextButton(onClick = { ProductivityStore.delete(context, "macros", item.id); refresh() }) {
                    Text("Delete", color = Color(0xFFFCA5A5))
                }
            }
        }
    }
}

@Composable
private fun QuickInsertManager() {
    val context = LocalContext.current
    var values by remember { mutableStateOf(ProductivityStore.actions(context)) }
    var name by remember { mutableStateOf("") }
    var shortcut by remember { mutableStateOf(";date") }
    var action by remember { mutableStateOf("INSERT_DATE") }
    var value by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    val supported = listOf("TEXT", "INSERT_DATE", "INSERT_TIME", "SPACE", "TAB", "ENTER", "CURSOR_LEFT", "CURSOR_RIGHT",
        "SELECT_ALL", "COPY", "PASTE", "UPPERCASE", "LOWERCASE", "TITLE_CASE", "WRAP_QUOTES", "WRAP_PARENS")
    fun refresh() { values = ProductivityStore.actions(context) }
    Text("Create shortcuts for inserts, cursor movement and selected-text formatting.", color = Color.White, fontSize = 12.sp)
    OutlinedTextField(name, { name = it.take(48) }, Modifier.fillMaxWidth(), label = { Text("Action name") }, singleLine = true)
    OutlinedTextField(shortcut, { shortcut = it.lowercase().filter { ch -> ch.isLetterOrDigit() || ch == ';' || ch == '_' }.take(22) },
        Modifier.fillMaxWidth(), label = { Text("Trigger shortcut") }, singleLine = true)
    var expanded by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) { Text("Action: $action") }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            supported.forEach { option -> DropdownMenuItem(text = { Text(option) }, onClick = { action = option; expanded = false }) }
        }
    }
    if (action == "TEXT") OutlinedTextField(value, { value = it.take(4000) }, Modifier.fillMaxWidth(), label = { Text("Text to insert") })
    Button(onClick = {
        val ok = ProductivityStore.saveAction(context, ProductivityAction(
            name = name.ifBlank { action }, shortcut = shortcut, action = action, value = value
        ))
        message = if (ok) "Quick action saved." else "Check the shortcut and action."
        if (ok) { name = ""; value = ""; refresh() }
    }, modifier = Modifier.fillMaxWidth()) { Text("Save quick action") }
    if (message.isNotBlank()) Text(message, color = ProductivityAccent, fontSize = 11.sp)
    LazyColumn(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        items(values, key = { it.id }) { item ->
            ProductivityCard("${item.name}  ·  ${item.shortcut}", "${item.action} ${item.value}") {
                TextButton(onClick = { ProductivityStore.delete(context, "actions", item.id); refresh() }) {
                    Text("Delete", color = Color(0xFFFCA5A5))
                }
            }
        }
    }
}

@Composable
private fun AppProfileManager() {
    val context = LocalContext.current
    var values by remember { mutableStateOf(ProductivityStore.profiles(context)) }
    var packageName by remember { mutableStateOf("") }
    var displayName by remember { mutableStateOf("") }
    var snippets by remember { mutableStateOf(true) }
    var macros by remember { mutableStateOf(true) }
    var suggestions by remember { mutableStateOf(true) }
    var autocorrect by remember { mutableStateOf(true) }
    var message by remember { mutableStateOf("") }
    fun refresh() { values = ProductivityStore.profiles(context) }
    Text("Profiles match the active app package. Password and private fields always bypass productivity actions.", color = Color.White, fontSize = 12.sp)
    OutlinedTextField(packageName, { packageName = it.take(200) }, Modifier.fillMaxWidth(),
        label = { Text("App package name (e.g. com.example.app)") }, singleLine = true)
    OutlinedTextField(displayName, { displayName = it.take(64) }, Modifier.fillMaxWidth(), label = { Text("Display name") }, singleLine = true)
    Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(snippets, { snippets = it }); Text("Snippets", color = Color.White) }
    Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(macros, { macros = it }); Text("Macros", color = Color.White) }
    Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(suggestions, { suggestions = it }); Text("Suggestions", color = Color.White) }
    Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(autocorrect, { autocorrect = it }); Text("Autocorrect", color = Color.White) }
    Button(onClick = {
        val ok = ProductivityStore.saveProfile(context, ProductivityAppProfile(
            packageName = packageName.trim(), displayName = displayName, snippetsEnabled = snippets,
            macrosEnabled = macros, suggestionsEnabled = suggestions, autocorrectEnabled = autocorrect
        ))
        message = if (ok) "App profile saved." else "Enter a valid package name."
        if (ok) { packageName = ""; displayName = ""; refresh() }
    }, modifier = Modifier.fillMaxWidth()) { Text("Save app profile") }
    if (message.isNotBlank()) Text(message, color = ProductivityAccent, fontSize = 11.sp)
    LazyColumn(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        items(values, key = { it.packageName }) { item ->
            ProductivityCard(item.displayName.ifBlank { item.packageName },
                "Snippets ${if (item.snippetsEnabled) "on" else "off"} · Macros ${if (item.macrosEnabled) "on" else "off"} · Suggestions ${if (item.suggestionsEnabled) "on" else "off"}") {
                TextButton(onClick = { ProductivityStore.delete(context, "profiles", item.packageName); refresh() }) {
                    Text("Delete", color = Color(0xFFFCA5A5))
                }
            }
        }
    }
}
