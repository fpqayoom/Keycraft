package com.keycraft.keyboard

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.window.Dialog

private val ThemePage = Color(0xFF080A14)
private val ThemePanel = Color(0xFF14182A)
private val ThemeAccent = Color(0xFF8B5CF6)
private val ThemeCyan = Color(0xFF22D3EE)
private val ThemeMuted = Color(0xFF9BA5C0)
private val themeSwatches = listOf(
    0xFF713DE3.toInt(), 0xFF22D3EE.toInt(), 0xFF087EAD.toInt(),
    0xFF16866A.toInt(), 0xFFE45B86.toInt(), 0xFFFF9F43.toInt(),
    0xFF5266D8.toInt(), 0xFFDB2777.toInt(), 0xFFFFFFFF.toInt(),
    0xFF171717.toInt(), 0xFF252B43.toInt(), 0xFFB8C1D9.toInt()
)

private enum class ThemeStudioSection(val label: String, val description: String) {
    OVERVIEW("Overview", "Your theme at a glance"),
    LIBRARY("Theme Library", "Presets and your saved designs"),
    COLORS("Colors", "Build a coordinated color palette"),
    APPEARANCE("Key Appearance", "Shape, spacing and background"),
    TYPOGRAPHY("Typography", "Main and directional key labels"),
    ADVANCED("Advanced", "History, backup and reset")
}

@Composable
fun ThemeStudioScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var theme by remember { mutableStateOf(KeyboardThemeStore.load(context)) }
    var themeName by remember { mutableStateOf(theme.name) }
    var hexInput by remember { mutableStateOf("#713DE3") }
    var saved by remember { mutableStateOf(KeyboardThemeStore.savedThemes(context)) }
    var favoriteNames by remember { mutableStateOf(KeyboardThemeStore.favoritePresetNames(context)) }
    var selectedCollection by remember { mutableStateOf("All themes") }
    var presetSearch by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var selectedSection by remember { mutableStateOf(ThemeStudioSection.OVERVIEW) }
    val undoHistory = remember { mutableStateListOf<KeyboardThemeConfig>() }
    val redoHistory = remember { mutableStateListOf<KeyboardThemeConfig>() }
    var previewLayouts by remember { mutableStateOf(UnifiedKeyboardStore.all(context)) }
    var previewLayout by remember {
        mutableStateOf(UnifiedKeyboardStore.active(context) ?: previewLayouts.lastOrNull())
    }

    fun persist(next: KeyboardThemeConfig) {
        theme = next
        KeyboardThemeStore.save(context, next)
        message = "All changes saved"
    }

    fun update(next: KeyboardThemeConfig) {
        if (next == theme) return
        undoHistory.add(theme)
        if (undoHistory.size > 30) undoHistory.removeAt(0)
        redoHistory.clear()
        val customized = next.copy(name = "Custom")
        themeName = "Custom"
        persist(customized)
    }

    fun undo() {
        if (undoHistory.isEmpty()) return
        redoHistory.add(theme)
        val previous = undoHistory.removeAt(undoHistory.lastIndex)
        themeName = previous.name
        persist(previous)
        message = "Change undone"
    }

    fun redo() {
        if (redoHistory.isEmpty()) return
        undoHistory.add(theme)
        val next = redoHistory.removeAt(redoHistory.lastIndex)
        themeName = next.name
        persist(next)
        message = "Change restored"
    }

    fun updateLayoutAppearance(next: UnifiedKeyboardLayout) {
        if (UnifiedKeyboardStore.save(context, next)) {
            previewLayout = next
            previewLayouts = UnifiedKeyboardStore.all(context)
            message = "Keyboard label appearance saved"
        } else {
            message = "Could not save this layout. Choose a saved custom layout."
        }
    }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            update(theme.copy(backgroundImageUri = uri.toString()))
            message = "Background image applied"
        }
    }

    Surface(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color(0xFF11172B), Color(0xFF080A14)))), color = Color.Transparent) {
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                Modifier.fillMaxWidth().padding(start = 10.dp, end = 18.dp, top = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = Color.White)
                }
                Column(Modifier.weight(1f)) {
                    Text("THEME STUDIO", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)
                    Text("Make your keyboard yours", color = ThemeCyan, fontSize = 11.sp)
                }
                Icon(
                    Icons.Default.Palette,
                    contentDescription = null,
                    tint = ThemeCyan,
                    modifier = Modifier.size(25.dp)
                )
            }

            ThemePreview(theme, previewLayout, previewLayouts) { chosen ->
                previewLayout = chosen
            }

            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ThemeStudioSection.entries.forEach { section ->
                    FilterChip(
                        selected = selectedSection == section,
                        onClick = { selectedSection = section },
                        label = { Text(section.label, maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ThemeAccent.copy(alpha = 0.24f),
                            selectedLabelColor = Color.White,
                            labelColor = ThemeMuted
                        )
                    )
                }
            }

            Column(
                Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                when (selectedSection) {
                    ThemeStudioSection.OVERVIEW -> {
                        ThemeSection("YOUR CURRENT THEME", "A quick overview of the design applied to your keyboard") {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(theme.name, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                                    Text("Saved on this device", color = ThemeMuted, fontSize = 11.sp)
                                }
                                Box(
                                    Modifier.size(48.dp).background(
                                        Brush.linearGradient(listOf(Color(theme.backgroundColor), Color(theme.accentColor))),
                                        RoundedCornerShape(14.dp)
                                    ).border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(14.dp))
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { selectedSection = ThemeStudioSection.LIBRARY },
                                    modifier = Modifier.weight(1f),
                                    colors = ButtonDefaults.buttonColors(containerColor = ThemeAccent)
                                ) { Text("Browse themes") }
                                OutlinedButton(
                                    onClick = { selectedSection = ThemeStudioSection.COLORS },
                                    modifier = Modifier.weight(1f)
                                ) { Text("Customize colors") }
                            }
                        }
                        ThemeSection("QUICK CUSTOMIZATION", "Jump straight to the settings you use most") {
                            ThemeQuickAction("Keyboard background", "Change the overall keyboard surface") {
                                selectedSection = ThemeStudioSection.COLORS
                            }
                            ThemeQuickAction("Key shape and spacing", "Adjust keycaps and the space between them") {
                                selectedSection = ThemeStudioSection.APPEARANCE
                            }
                            ThemeQuickAction("Main and corner labels", "Tune the actual universal layout labels") {
                                selectedSection = ThemeStudioSection.TYPOGRAPHY
                            }
                        }
                        ThemeSection("EDITOR HISTORY", "Experiment safely and reverse recent changes") {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedButton(onClick = { undo() }, enabled = undoHistory.isNotEmpty(), modifier = Modifier.weight(1f)) {
                                    Text("Undo")
                                }
                                OutlinedButton(onClick = { redo() }, enabled = redoHistory.isNotEmpty(), modifier = Modifier.weight(1f)) {
                                    Text("Redo")
                                }
                            }
                            Text("Up to 30 recent theme changes are kept while this editor is open.", color = ThemeMuted, fontSize = 11.sp)
                        }
                    }

                    ThemeStudioSection.LIBRARY -> {
                        ThemeSection("SAVE YOUR THEME", "Give this design a name and keep it in My Themes") {
                            OutlinedTextField(
                                value = themeName,
                                onValueChange = { themeName = it.take(40) },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                label = { Text("Theme name") },
                                colors = themeFieldColors()
                            )
                            Button(
                                onClick = {
                                    val named = theme.copy(name = themeName.trim().ifBlank { "My KeyCraft Theme" })
                                    persist(named)
                                    KeyboardThemeStore.saveToCollection(context, named)
                                    saved = KeyboardThemeStore.savedThemes(context)
                                    message = "Theme saved to My Themes"
                                },
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(containerColor = ThemeAccent)
                            ) { Text("Save to My Themes") }
                            OutlinedButton(
                                onClick = {
                                    val copy = KeyboardThemeStore.duplicateTheme(context, theme, themeName.trim().ifBlank { theme.name + " Copy" } + " Copy")
                                    saved = KeyboardThemeStore.savedThemes(context)
                                    themeName = copy.name
                                    persist(copy)
                                    message = "Theme duplicated"
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Duplicate current theme") }
                        }
                        ThemeSection("READY-MADE THEMES", "40 coordinated presets across 8 collections") {
                            OutlinedTextField(
                                value = presetSearch,
                                onValueChange = { presetSearch = it },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                label = { Text("Search themes") },
                                placeholder = { Text("Try Aurora, violet, gold...") },
                                colors = themeFieldColors()
                            )
                            Row(
                                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                (listOf("All themes", "Favorites") + KeyboardThemeStore.presetCollectionNames).forEach { category ->
                                    FilterChip(
                                        selected = selectedCollection == category,
                                        onClick = { selectedCollection = category },
                                        label = { Text(category, maxLines = 1) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = ThemeAccent.copy(alpha = 0.28f),
                                            selectedLabelColor = Color.White,
                                            labelColor = ThemeMuted
                                        )
                                    )
                                }
                            }
                            val filteredPresets = KeyboardThemeStore.presets.filter { preset ->
                                val matchesCollection = when (selectedCollection) {
                                    "All themes" -> true
                                    "Favorites" -> preset.name in favoriteNames
                                    else -> preset in KeyboardThemeStore.presetCollections[selectedCollection].orEmpty()
                                }
                                matchesCollection && (presetSearch.isBlank() ||
                                    preset.name.contains(presetSearch.trim(), ignoreCase = true) ||
                                    selectedCollection.contains(presetSearch.trim(), ignoreCase = true))
                            }
                            Text(
                                "${filteredPresets.size} themes",
                                color = ThemeCyan,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (filteredPresets.isEmpty()) {
                                Text("No themes match this search. Try another name or collection.", color = ThemeMuted, fontSize = 12.sp)
                            } else {
                                filteredPresets.chunked(2).forEach { row ->
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        row.forEach { preset ->
                                            Column(Modifier.weight(1f)) {
                                                ThemePresetCard(
                                                    preset = preset,
                                                    selected = theme.name == preset.name,
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    undoHistory.add(theme)
                                                    redoHistory.clear()
                                                    themeName = preset.name
                                                    persist(preset)
                                                }
                                                TextButton(
                                                    onClick = {
                                                        val favorite = preset.name !in favoriteNames
                                                        KeyboardThemeStore.setPresetFavorite(context, preset.name, favorite)
                                                        favoriteNames = KeyboardThemeStore.favoritePresetNames(context)
                                                    },
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    Text(
                                                        if (preset.name in favoriteNames) "♥ Favorited" else "♡ Add to favorites",
                                                        color = if (preset.name in favoriteNames) ThemeCyan else ThemeMuted,
                                                        fontSize = 10.sp
                                                    )
                                                }
                                            }
                                        }
                                        if (row.size == 1) Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                        ThemeSection("MY THEMES", "Your saved designs") {
                            if (saved.isEmpty()) {
                                Text("Your saved themes will appear here after you save one.", color = ThemeMuted, fontSize = 12.sp)
                            } else {
                                saved.forEach { item ->
                                    Row(
                                        Modifier.fillMaxWidth().background(Color(0xFF20263B), RoundedCornerShape(13.dp))
                                            .clickable {
                                                undoHistory.add(theme)
                                                redoHistory.clear()
                                                theme = item
                                                themeName = item.name
                                                persist(item)
                                                message = "${item.name} applied"
                                            }.padding(11.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            Modifier.size(38.dp).background(
                                                Brush.linearGradient(listOf(Color(item.backgroundColor), Color(item.accentColor))),
                                                RoundedCornerShape(10.dp)
                                            )
                                        )
                                        Column(Modifier.weight(1f).padding(start = 10.dp)) {
                                            Text(item.name, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                            Text("Tap to apply", color = ThemeMuted, fontSize = 10.sp)
                                        }
                                        TextButton(onClick = {
                                            KeyboardThemeStore.deleteSaved(context, item.name)
                                            saved = KeyboardThemeStore.savedThemes(context)
                                            message = "Theme removed"
                                        }) { Text("Delete", color = Color(0xFFFF8B9A)) }
                                    }
                                }
                            }
                        }
                    }

                    ThemeStudioSection.COLORS -> {
                        ThemeSection("COLOR PALETTE", "Customize the colors used throughout your keyboard") {
                            ThemeColorPicker("Keyboard background", theme.backgroundColor) {
                                update(theme.copy(backgroundColor = it))
                            }
                            ThemeColorPicker("Normal key color", theme.keyColor) {
                                update(theme.copy(keyColor = it))
                            }
                            ThemeColorPicker("Special key color", theme.accentColor) {
                                update(theme.copy(accentColor = it))
                            }
                            ThemeColorPicker("Main character color", theme.textColor) {
                                update(theme.copy(textColor = it))
                            }
                            ThemeColorPicker("Corner character color", theme.secondaryTextColor) {
                                update(theme.copy(secondaryTextColor = it))
                            }
                            ThemeColorPicker("Key border color", theme.borderColor.takeIf { it != 0 } ?: 0xFF343B52.toInt()) {
                                update(theme.copy(borderColor = it, borderWidthDp = if (theme.borderWidthDp == 0f) 1f else theme.borderWidthDp))
                            }
                        }
                        ThemeSection("MULTI-STOP BACKGROUND GRADIENT", "Create a smooth blend with 2 to 8 editable color stops") {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text("Background gradient", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                    Text("Older two-color themes remain compatible.", color = ThemeMuted, fontSize = 11.sp)
                                }
                                Switch(checked = theme.gradientEnabled, onCheckedChange = { update(theme.copy(gradientEnabled = it)) })
                            }
                            val stops = theme.gradientColors.takeIf { it.size >= 2 }
                                ?: listOf(theme.backgroundColor, theme.gradientEndColor)
                            stops.forEachIndexed { index, color ->
                                ThemeColorPicker("Gradient stop " + (index + 1), color) { chosen ->
                                    update(theme.copy(gradientColors = stops.toMutableList().also { it[index] = chosen }, gradientEndColor = chosen))
                                }
                                if (stops.size > 2) {
                                    TextButton(onClick = {
                                        update(theme.copy(gradientColors = stops.toMutableList().also { it.removeAt(index) }))
                                    }) { Text("Remove stop " + (index + 1), color = Color(0xFFFF8B9A)) }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    enabled = stops.size < 8,
                                    onClick = { update(theme.copy(gradientColors = stops + theme.accentColor)) },
                                    modifier = Modifier.weight(1f)
                                ) { Text("＋ Add stop (" + stops.size + "/8)") }
                                OutlinedButton(
                                    enabled = stops.size > 2,
                                    onClick = { update(theme.copy(gradientColors = stops.dropLast(1))) },
                                    modifier = Modifier.weight(1f)
                                ) { Text("Remove last") }
                            }
                            ThemeSlider("Gradient direction", theme.gradientAngle.toInt().toString() + "°", theme.gradientAngle, 0f, 360f) {
                                update(theme.copy(gradientAngle = it))
                            }
                        }
                        ThemeSection("COLOR FORMATS", "Apply precise HEX colors to the active accent") {
                            OutlinedTextField(
                                value = hexInput,
                                onValueChange = { hexInput = it.filter { ch -> ch.isDigit() || ch in "abcdefABCDEF#" }.take(9) },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                label = { Text("#RRGGBB or #AARRGGBB") },
                                colors = themeFieldColors()
                            )
                            Button(onClick = {
                                val raw = hexInput.trim().removePrefix("#")
                                val parsed = runCatching {
                                    val value = raw.toLong(16)
                                    (if (raw.length == 6) (0xFF000000L or value) else value).toInt()
                                }.getOrNull()
                                if (parsed != null && (raw.length == 6 || raw.length == 8)) update(theme.copy(accentColor = parsed))
                                else message = "Enter a valid 6 or 8 digit HEX color"
                            }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = ThemeAccent)) {
                                Text("Apply HEX accent")
                            }
                        }
                    }

                    ThemeStudioSection.APPEARANCE -> {
                        ThemeSection("KEYCAP GEOMETRY", "Tune the visual surface without changing layout structure") {
                            ThemeSlider("Corner radius", "${theme.cornerRadiusDp.toInt()} dp", theme.cornerRadiusDp, 0f, 24f) {
                                update(theme.copy(cornerRadiusDp = it))
                            }
                            ThemeSlider("Key spacing", "${theme.keySpacingDp.toInt()} dp", theme.keySpacingDp, 0f, 12f) {
                                update(theme.copy(keySpacingDp = it))
                            }
                            ThemeSlider("Border thickness", "${theme.borderWidthDp.toInt()} dp", theme.borderWidthDp, 0f, 4f) {
                                update(theme.copy(borderWidthDp = it))
                            }
                            Text("These are visual settings only. Key positions and key assignments remain in Universal Layout Editor.", color = ThemeMuted, fontSize = 11.sp)
                        }
                        ThemeSection("KEY SURFACE STYLING", "Style normal, special and function keys independently") {
                            ThemeColorPicker("Special key color", theme.specialKeyColor.takeIf { it != 0 } ?: theme.accentColor) {
                                update(theme.copy(specialKeyColor = it))
                            }
                            ThemeColorPicker("Function key color", theme.functionKeyColor.takeIf { it != 0 } ?: theme.keyColor) {
                                update(theme.copy(functionKeyColor = it))
                            }
                            ThemeColorPicker("Pressed key color", theme.pressedKeyColor.takeIf { it != 0 } ?: theme.accentColor) {
                                update(theme.copy(pressedKeyColor = it))
                            }
                            ThemeColorPicker("Key shadow color", theme.keyShadowColor) {
                                update(theme.copy(keyShadowColor = it, keyShadowEnabled = true))
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text("Key gradient", color = Color.White, fontWeight = FontWeight.SemiBold)
                                    Text("Apply a vertical color blend to keycaps", color = ThemeMuted, fontSize = 11.sp)
                                }
                                Switch(checked = theme.keyGradientEnabled, onCheckedChange = { update(theme.copy(keyGradientEnabled = it)) })
                            }
                            ThemeColorPicker("Key gradient end", theme.keyGradientEndColor.takeIf { it != 0 } ?: theme.accentColor) {
                                update(theme.copy(keyGradientEndColor = it))
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text("Key shadow", color = Color.White, fontWeight = FontWeight.SemiBold)
                                    Text("Add depth beneath each key", color = ThemeMuted, fontSize = 11.sp)
                                }
                                Switch(checked = theme.keyShadowEnabled, onCheckedChange = { update(theme.copy(keyShadowEnabled = it)) })
                            }
                            ThemeColorPicker("Suggestion background", theme.suggestionBackgroundColor.takeIf { it != 0 } ?: theme.keyColor) {
                                update(theme.copy(suggestionBackgroundColor = it))
                            }
                            ThemeColorPicker("Suggestion text", theme.suggestionTextColor.takeIf { it != 0 } ?: theme.textColor) {
                                update(theme.copy(suggestionTextColor = it))
                            }
                            Text("These colors apply across the active keyboard renderer. Per-key custom colors remain respected.", color = ThemeMuted, fontSize = 11.sp)
                        }
                        ThemeSection("BACKGROUND IMAGE", "Use a photo or texture behind your keys") {
                            Button(onClick = { imagePicker.launch(arrayOf("image/*")) }, modifier = Modifier.fillMaxWidth()) {
                                Text("Choose background image")
                            }
                            if (theme.backgroundImageUri.isNotBlank()) {
                                Text("A custom image is selected.", color = ThemeMuted, fontSize = 11.sp)
                                OutlinedButton(onClick = { update(theme.copy(backgroundImageUri = "")) }, modifier = Modifier.fillMaxWidth()) {
                                    Text("Remove background image")
                                }
                            } else {
                                Text("No background image selected.", color = ThemeMuted, fontSize = 11.sp)
                            }
                        }
                    }

                    ThemeStudioSection.TYPOGRAPHY -> {
                        ThemeSection("UNIVERSAL KEY LABELS", "Edit the selected saved layout's main and directional labels") {
                            val appearance = previewLayout
                            if (appearance == null) {
                                Text("No saved Universal Keyboard layout is available yet. Create or save one in Layout Studio to customize its labels here.", color = ThemeMuted, fontSize = 12.sp)
                            } else {
                                Text("Editing: ${appearance.name}", color = ThemeCyan, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                ThemeSlider("Main key label size", "${appearance.mainLabelSizeSp.toInt()} sp", appearance.mainLabelSizeSp, 14f, 36f) {
                                    updateLayoutAppearance(appearance.copy(mainLabelSizeSp = it))
                                }
                                ThemeSlider("Corner label size", "${appearance.cornerLabelSizeSp.toInt()} sp", appearance.cornerLabelSizeSp, 6f, 38f) {
                                    updateLayoutAppearance(appearance.copy(cornerLabelSizeSp = it))
                                }
                                ThemeSlider("Directional label gap", "${appearance.directionalLabelGapDp.toInt()} dp", appearance.directionalLabelGapDp, 0f, 12f) {
                                    updateLayoutAppearance(appearance.copy(directionalLabelGapDp = it))
                                }
                                ThemeColorPicker("Universal key color", appearance.keyColor) {
                                    updateLayoutAppearance(appearance.copy(keyColor = it))
                                }
                                ThemeColorPicker("Main key label color", appearance.mainLabelColor) {
                                    updateLayoutAppearance(appearance.copy(mainLabelColor = it))
                                }
                                ThemeColorPicker("Corner label color", appearance.cornerLabelColor) {
                                    updateLayoutAppearance(appearance.copy(cornerLabelColor = it))
                                }
                                Text("These appearance values are stored with the selected layout, matching the current KeyCraft architecture.", color = ThemeMuted, fontSize = 11.sp)
                            }
                        }
                    }

                    ThemeStudioSection.ADVANCED -> {
                        ThemeSection("EDITOR HISTORY", "Undo and redo your recent changes") {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedButton(onClick = { undo() }, enabled = undoHistory.isNotEmpty(), modifier = Modifier.weight(1f)) {
                                    Text("Undo")
                                }
                                OutlinedButton(onClick = { redo() }, enabled = redoHistory.isNotEmpty(), modifier = Modifier.weight(1f)) {
                                    Text("Redo")
                                }
                            }
                            Text("History is kept for up to 30 changes while Theme Studio is open.", color = ThemeMuted, fontSize = 11.sp)
                        }
                        ThemeSection("IMPORT & EXPORT", "Move your theme pack between devices") {
                            OutlinedButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(KeyboardThemeStore.exportJson(context, theme)))
                                    message = "Theme pack JSON copied to clipboard"
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Export theme pack to clipboard") }
                            OutlinedButton(
                                onClick = {
                                    val raw = clipboard.getText()?.text
                                    if (raw.isNullOrBlank()) {
                                        message = "Clipboard is empty"
                                    } else {
                                        runCatching {
                                            val imported = KeyboardThemeStore.importJson(context, raw)
                                            theme = imported
                                            themeName = imported.name
                                            saved = KeyboardThemeStore.savedThemes(context)
                                            undoHistory.clear()
                                            redoHistory.clear()
                                            message = "Theme pack imported"
                                        }.onFailure { message = "Import failed: ${it.message ?: "invalid theme pack"}" }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Import theme pack from clipboard") }
                        }
                        ThemeSection("RESET", "Restore the original KeyCraft theme or clear advanced styling") {
                            OutlinedButton(
                                onClick = {
                                    update(theme.copy(
                                        gradientColors = emptyList(), gradientAngle = 90f,
                                        specialKeyColor = 0, functionKeyColor = 0, pressedKeyColor = 0,
                                        suggestionBackgroundColor = 0, suggestionTextColor = 0,
                                        keyGradientEnabled = false, keyGradientEndColor = 0,
                                        keyShadowEnabled = false
                                    ))
                                    message = "Advanced appearance reset"
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Reset advanced appearance") }
                            OutlinedButton(
                                onClick = {
                                    undoHistory.add(theme)
                                    redoHistory.clear()
                                    val original = KeyboardThemeStore.presets.first()
                                    themeName = original.name
                                    persist(original)
                                    message = "Default theme restored"
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Reset active theme") }
                        }
                    }
                }

                if (message.isNotBlank()) {
                    Text(message, color = ThemeCyan, fontSize = 12.sp, modifier = Modifier.align(Alignment.CenterHorizontally))
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun ThemePreview(
    theme: KeyboardThemeConfig,
    layout: UnifiedKeyboardLayout?,
    layouts: List<UnifiedKeyboardLayout>,
    onLayoutSelected: (UnifiedKeyboardLayout) -> Unit
) {
    val layer = layout?.defaultLayer()
    val rows = layer?.rows.orEmpty().filter { it.isNotEmpty() }
    val previewStops = theme.gradientColors.takeIf { it.size >= 2 }
        ?: listOf(theme.backgroundColor, theme.gradientEndColor)
    val previewBrush = if (theme.gradientEnabled) {
        Brush.linearGradient(
            colors = previewStops.map { Color(it) },
            start = androidx.compose.ui.geometry.Offset.Zero,
            end = androidx.compose.ui.geometry.Offset(
                kotlin.math.sin(Math.toRadians(theme.gradientAngle.toDouble())).toFloat() * 1000f + 1000f,
                kotlin.math.cos(Math.toRadians(theme.gradientAngle.toDouble())).toFloat() * 1000f + 1000f
            )
        )
    } else {
        Brush.linearGradient(listOf(Color(theme.backgroundColor), Color(theme.backgroundColor)))
    }

    Column(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp)
            .background(previewBrush, RoundedCornerShape(22.dp))
            .border(1.dp, Color.White.copy(alpha = 0.09f), RoundedCornerShape(22.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("LIVE KEYBOARD PREVIEW", color = ThemeCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                Text(layout?.name ?: "No saved layout", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
            Box(
                Modifier.background(Color.White.copy(alpha = 0.08f), RoundedCornerShape(20.dp)).padding(horizontal = 9.dp, vertical = 5.dp)
            ) {
                Text("LIVE", color = ThemeCyan, fontSize = 9.sp, fontWeight = FontWeight.Bold)
            }
        }

        if (rows.isEmpty()) {
            Text(
                "Save a Universal Keyboard layout in Layout Studio to see its real keys here. Theme Studio will not substitute a generic keyboard.",
                color = Color.White.copy(alpha = 0.72f),
                fontSize = 11.sp
            )
        } else {
            rows.forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    row.forEach { key ->
                        Box(
                            Modifier.weight(key.widthWeight.coerceIn(0.5f, 3f))
                                .height((54f * key.heightWeight.coerceIn(0.75f, 1.5f)).dp)
                                .background(
                                    if (theme.keyGradientEnabled && theme.keyGradientEndColor != 0)
                                        Brush.verticalGradient(listOf(Color(theme.keyColor), Color(theme.keyGradientEndColor)))
                                    else Brush.linearGradient(listOf(Color(theme.keyColor), Color(theme.keyColor))),
                                    RoundedCornerShape(theme.cornerRadiusDp.dp)
                                )
                                .border(
                                    theme.borderWidthDp.dp,
                                    Color(theme.borderColor.takeIf { it != 0 } ?: 0xFF343B52.toInt()),
                                    RoundedCornerShape(theme.cornerRadiusDp.dp)
                                )
                                .padding(3.dp)
                        ) {
                            Text(
                                key.label,
                                color = Color(layout?.mainLabelColor ?: theme.textColor),
                                fontSize = (layout?.mainLabelSizeSp ?: 16f).coerceIn(10f, 28f).sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                modifier = Modifier.align(Alignment.Center)
                            )
                            key.directionalOutputs.forEach { (direction, output) ->
                                val alignment = when (direction) {
                                    UnifiedSwipeDirection.UP_LEFT -> Alignment.TopStart
                                    UnifiedSwipeDirection.UP -> Alignment.TopCenter
                                    UnifiedSwipeDirection.UP_RIGHT -> Alignment.TopEnd
                                    UnifiedSwipeDirection.LEFT -> Alignment.CenterStart
                                    UnifiedSwipeDirection.RIGHT -> Alignment.CenterEnd
                                    UnifiedSwipeDirection.DOWN_LEFT -> Alignment.BottomStart
                                    UnifiedSwipeDirection.DOWN -> Alignment.BottomCenter
                                    UnifiedSwipeDirection.DOWN_RIGHT -> Alignment.BottomEnd
                                }
                                Text(
                                    previewOutputLabel(output),
                                    color = Color(layout?.cornerLabelColor ?: theme.secondaryTextColor),
                                    fontSize = (layout?.cornerLabelSizeSp ?: 7f).coerceIn(5f, 16f).sp,
                                    maxLines = 1,
                                    modifier = Modifier.align(alignment)
                                )
                            }
                        }
                    }
                }
            }
        }

        if (layouts.isNotEmpty()) {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                layouts.forEach { item ->
                    AssistChip(
                        onClick = { onLayoutSelected(item) },
                        label = { Text(item.name, maxLines = 1) },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = if (layout?.id == item.id) ThemeAccent.copy(alpha = 0.35f) else Color.White.copy(alpha = 0.07f),
                            labelColor = Color.White
                        )
                    )
                }
            }
        }
        Text("Preview only · Layout structure stays unchanged", color = Color.White.copy(alpha = 0.62f), fontSize = 10.sp)
    }
}

private fun previewOutputLabel(output: KeyOutput): String {
    val raw = LegacyKeyOutputCodec.encode(output)
    return when {
        raw.startsWith("@") -> raw.removePrefix("@").take(3).uppercase()
        raw.startsWith("pc:", ignoreCase = true) -> raw.substringAfter(':').take(3).uppercase()
        raw.startsWith("pcmode:", ignoreCase = true) -> raw.substringAfter(':').take(3).uppercase()
        else -> raw.take(3)
    }
}

@Composable
private fun ThemeSection(title: String, subtitle: String, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().background(ThemePanel, RoundedCornerShape(20.dp))
            .border(1.dp, Color.White.copy(alpha = 0.055f), RoundedCornerShape(20.dp))
            .padding(15.dp),
        verticalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, color = ThemeCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            Text(subtitle, color = ThemeMuted, fontSize = 11.sp)
        }
        content()
    }
}

@Composable
private fun ThemeQuickAction(title: String, subtitle: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().background(Color(0xFF1B2135), RoundedCornerShape(13.dp))
            .clickable(onClick = onClick).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = ThemeMuted, fontSize = 10.sp)
        }
        Text("›", color = ThemeCyan, fontSize = 24.sp)
    }
}

@Composable
private fun ThemePresetCard(
    preset: KeyboardThemeConfig,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier.border(
            if (selected) 2.dp else 1.dp,
            if (selected) ThemeCyan else Color.White.copy(alpha = 0.10f),
            RoundedCornerShape(15.dp)
        ).background(Color(0xFF1A2033), RoundedCornerShape(15.dp))
            .clickable(onClick = onClick).padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            listOf(preset.backgroundColor, preset.keyColor, preset.accentColor).forEach { color ->
                Box(Modifier.weight(1f).height(28.dp).background(Color(color), RoundedCornerShape(7.dp)))
            }
        }
        Text(preset.name, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        Text(if (selected) "Applied" else "Tap to apply", color = if (selected) ThemeCyan else ThemeMuted, fontSize = 10.sp)
    }
}

@Composable
private fun ThemeColorPicker(title: String, selected: Int, onSelect: (Int) -> Unit) {
    var showPicker by remember { mutableStateOf(false) }
    var draft by remember(selected) { mutableIntStateOf(selected) }
    var hex by remember(selected) { mutableStateOf("#%08X".format(selected)) }
    var hslMode by remember { mutableStateOf(false) }
    val recent = remember { mutableStateListOf<Int>() }

    fun setDraft(value: Int) {
        draft = value
        hex = "#%08X".format(value)
    }
    fun applyDraft() {
        onSelect(draft)
        recent.remove(draft)
        recent.add(0, draft)
        while (recent.size > 8) recent.removeAt(recent.lastIndex)
        showPicker = false
    }
    fun updateRgb(channel: Int, value: Int) {
        val alpha = android.graphics.Color.alpha(draft)
        val red = if (channel == 0) value else android.graphics.Color.red(draft)
        val green = if (channel == 1) value else android.graphics.Color.green(draft)
        val blue = if (channel == 2) value else android.graphics.Color.blue(draft)
        setDraft(android.graphics.Color.argb(alpha, red, green, blue))
    }
    fun updateAlpha(value: Int) {
        setDraft(android.graphics.Color.argb(value, android.graphics.Color.red(draft),
            android.graphics.Color.green(draft), android.graphics.Color.blue(draft)))
    }
    fun updateHsl(index: Int, value: Float) {
        val hsl = colorToHsl(draft)
        hsl[index] = value
        setDraft(hslToColor(hsl, android.graphics.Color.alpha(draft)))
    }

    Column {
        Row(
            Modifier.fillMaxWidth().background(Color(0xFF1B2236), RoundedCornerShape(12.dp))
                .border(1.dp, Color(0xFF303B56), RoundedCornerShape(12.dp))
                .clickable { setDraft(selected); showPicker = true }
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(title, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Text("Tap to open advanced color editor", color = ThemeMuted, fontSize = 10.sp)
            }
            Box(Modifier.size(36.dp).background(Color(selected), RoundedCornerShape(9.dp))
                .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(9.dp)))
            Text("  EDIT", color = ThemeCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        }
    }

    if (showPicker) {
        Dialog(onDismissRequest = { showPicker = false }) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(26.dp),
                color = Color(0xFF24262D),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF414653)),
                shadowElevation = 22.dp
            ) {
                Column(
                    Modifier.fillMaxWidth().padding(18.dp).heightIn(max = 700.dp),
                    verticalArrangement = Arrangement.spacedBy(11.dp)
                ) {
                    Text(title, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Box(
                        Modifier.fillMaxWidth().height(58.dp)
                            .background(Color(draft), RoundedCornerShape(15.dp))
                            .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(15.dp))
                    )
                    Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = hex,
                            onValueChange = { value ->
                                hex = value.filter { ch -> ch.isDigit() || ch in "abcdefABCDEF#" }.take(9)
                                val raw = hex.trim().removePrefix("#")
                                val parsed = runCatching {
                                    val v = raw.toLong(16)
                                    (if (raw.length == 6) (0xFF000000L or v) else v).toInt()
                                }.getOrNull()
                                if (parsed != null && (raw.length == 6 || raw.length == 8)) draft = parsed
                            },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            label = { Text("Hex #RRGGBB or #AARRGGBB") },
                            colors = themeFieldColors()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(selected = !hslMode, onClick = { hslMode = false }, label = { Text("RGB") })
                            FilterChip(selected = hslMode, onClick = { hslMode = true }, label = { Text("HSL") })
                        }
                        if (!hslMode) {
                            ThemeColorChannel("Red", android.graphics.Color.red(draft).toFloat(), 0f, 255f) { updateRgb(0, it.toInt()) }
                            ThemeColorChannel("Green", android.graphics.Color.green(draft).toFloat(), 0f, 255f) { updateRgb(1, it.toInt()) }
                            ThemeColorChannel("Blue", android.graphics.Color.blue(draft).toFloat(), 0f, 255f) { updateRgb(2, it.toInt()) }
                        } else {
                            val hsl = colorToHsl(draft)
                            ThemeColorChannel("Hue", hsl[0], 0f, 360f) { updateHsl(0, it) }
                            ThemeColorChannel("Saturation", hsl[1] * 100f, 0f, 100f) { updateHsl(1, it / 100f) }
                            ThemeColorChannel("Lightness", hsl[2] * 100f, 0f, 100f) { updateHsl(2, it / 100f) }
                        }
                        ThemeColorChannel("Opacity", android.graphics.Color.alpha(draft).toFloat(), 0f, 255f) { updateAlpha(it.toInt()) }
                        if (recent.isNotEmpty()) {
                            Text("RECENT", color = ThemeCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                                recent.forEach { color ->
                                    Box(Modifier.size(42.dp).background(Color(color), RoundedCornerShape(10.dp))
                                        .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(10.dp))
                                        .clickable { setDraft(color) })
                                }
                            }
                        }
                        Text("PRESETS", color = ThemeCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        themeSwatches.chunked(5).forEach { row ->
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                row.forEach { color ->
                                    Box(
                                        Modifier.weight(1f).height(42.dp).background(Color(color), RoundedCornerShape(10.dp))
                                            .border(if (draft == color) 2.dp else 1.dp,
                                                if (draft == color) ThemeCyan else Color.White.copy(alpha = 0.14f),
                                                RoundedCornerShape(10.dp))
                                            .clickable { setDraft(color) }
                                    )
                                }
                                repeat(5 - row.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = { showPicker = false }) { Text("Cancel", color = ThemeMuted) }
                        Spacer(Modifier.width(8.dp))
                        Button(onClick = { applyDraft() }, colors = ButtonDefaults.buttonColors(containerColor = ThemeAccent),
                            shape = RoundedCornerShape(12.dp)) { Text("Apply") }
                    }
                }
            }
        }
    }
}

@Composable
private fun ThemeColorChannel(
    name: String,
    value: Float,
    min: Float,
    max: Float,
    onChange: (Float) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(name, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Text(value.toInt().toString(), color = ThemeMuted, fontSize = 11.sp)
        }
        Slider(
            value = value.coerceIn(min, max),
            onValueChange = onChange,
            valueRange = min..max,
            colors = SliderDefaults.colors(
                thumbColor = Color(0xFFB9C9FF),
                activeTrackColor = Color(0xFFB9C9FF),
                inactiveTrackColor = Color(0xFF777F95)
            )
        )
    }
}

private fun colorToHsl(color: Int): FloatArray {
    val r = android.graphics.Color.red(color) / 255f
    val g = android.graphics.Color.green(color) / 255f
    val b = android.graphics.Color.blue(color) / 255f
    val max = maxOf(r, g, b)
    val min = minOf(r, g, b)
    val delta = max - min
    val lightness = (max + min) / 2f
    val saturation = if (delta == 0f) 0f else delta / (1f - kotlin.math.abs(2f * lightness - 1f))
    val hue = when {
        delta == 0f -> 0f
        max == r -> 60f * (((g - b) / delta) % 6f)
        max == g -> 60f * (((b - r) / delta) + 2f)
        else -> 60f * (((r - g) / delta) + 4f)
    }.let { if (it < 0f) it + 360f else it }
    return floatArrayOf(hue, saturation, lightness)
}

private fun hslToColor(hsl: FloatArray, alpha: Int): Int {
    val h = hsl[0] / 60f
    val s = hsl[1].coerceIn(0f, 1f)
    val l = hsl[2].coerceIn(0f, 1f)
    val c = (1f - kotlin.math.abs(2f * l - 1f)) * s
    val x = c * (1f - kotlin.math.abs(h % 2f - 1f))
    val (r1, g1, b1) = when (h.toInt()) {
        0 -> Triple(c, x, 0f)
        1 -> Triple(x, c, 0f)
        2 -> Triple(0f, c, x)
        3 -> Triple(0f, x, c)
        4 -> Triple(x, 0f, c)
        else -> Triple(c, 0f, x)
    }
    val m = l - c / 2f
    return android.graphics.Color.argb(alpha,
        ((r1 + m) * 255f).toInt().coerceIn(0, 255),
        ((g1 + m) * 255f).toInt().coerceIn(0, 255),
        ((b1 + m) * 255f).toInt().coerceIn(0, 255))
}

@Composable
private fun ThemeSlider(
    title: String,
    label: String,
    value: Float,
    min: Float,
    max: Float,
    onChange: (Float) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Text(label, color = ThemeCyan, fontSize = 12.sp)
        }
        Slider(
            value = value.coerceIn(min, max),
            onValueChange = onChange,
            valueRange = min..max,
            colors = SliderDefaults.colors(
                thumbColor = ThemeCyan,
                activeTrackColor = ThemeAccent,
                inactiveTrackColor = Color(0xFF343B52)
            )
        )
    }
}

@Composable
private fun themeFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = Color.White,
    unfocusedTextColor = Color.White,
    focusedBorderColor = ThemeCyan,
    unfocusedBorderColor = Color(0xFF4A5268),
    focusedLabelColor = ThemeCyan,
    unfocusedLabelColor = ThemeMuted,
    cursorColor = ThemeCyan
)
