package com.keycraft.keyboard

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import android.widget.Toast

private val ThemePage = Color(0xFF080A14)
private val ThemePanel = Color(0xFF151A2D)
private val ThemeAccent = Color(0xFF8B5CF6)
private val themeSwatches = listOf(
    0xFF713DE3.toInt(),0xFF22D3EE.toInt(),0xFF087EAD.toInt(),
    0xFF16866A.toInt(),0xFFE45B86.toInt(),0xFFFF9F43.toInt(),
    0xFF5266D8.toInt(),0xFFDB2777.toInt(),0xFFFFFFFF.toInt(),
    0xFF171717.toInt(),0xFF252B43.toInt(),0xFFB8C1D9.toInt()
)

@Composable
fun ThemeStudioScreen(onBack: () -> Unit) {
    val context=LocalContext.current
    val clipboard=LocalClipboardManager.current
    var theme by remember { mutableStateOf(KeyboardThemeStore.load(context)) }
    var themeName by remember { mutableStateOf(theme.name) }
    var hexInput by remember { mutableStateOf("#713DE3") }
    var saved by remember { mutableStateOf(KeyboardThemeStore.savedThemes(context)) }
    var message by remember { mutableStateOf("") }
    var activeLayout by remember { mutableStateOf(UnifiedKeyboardStore.active(context)) }

    fun updateLayoutAppearance(next: UnifiedKeyboardLayout) {
        if (UnifiedKeyboardStore.save(context, next)) {
            activeLayout = next
            message = "Universal key appearance saved"
        } else {
            message = "Could not save key appearance. Select a custom layout first."
        }
    }

    val imagePicker=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri!=null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri,Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            theme=theme.copy(name="Custom",backgroundImageUri=uri.toString())
            KeyboardThemeStore.save(context,theme)
            message="Background image applied"
        }
    }

    fun update(next: KeyboardThemeConfig) {
        theme=next.copy(name="Custom")
        themeName="Custom"
        KeyboardThemeStore.save(context,theme)
    }
    fun notify(text:String) { message=text }

    Surface(Modifier.fillMaxSize(),color=ThemePage) {
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()
                .verticalScroll(rememberScrollState()).padding(horizontal=18.dp,vertical=12.dp),
            verticalArrangement=Arrangement.spacedBy(15.dp)
        ) {
            Row(verticalAlignment=Alignment.CenterVertically) {
                IconButton(onClick=onBack) { Icon(Icons.Default.ArrowBack,null,tint=Color.White) }
                Column(Modifier.weight(1f)) {
                    Text("CUSTOM THEME CREATOR",color=Color.White,fontSize=19.sp,fontWeight=FontWeight.ExtraBold)
                    Text("Build, save and share your own keyboard look",color=Color(0xFF22D3EE),fontSize=11.sp)
                }
                Icon(Icons.Default.Palette,null,tint=Color(0xFF22D3EE))
            }

            ThemePreview(theme, activeLayout)

            ThemeSection("UNIVERSAL KEY APPEARANCE","Set key label sizes and colors for your active layout") {
                val appearance = activeLayout
                if (appearance == null) {
                    Text("Create or activate a universal layout in Layout Studio first.", color = Color(0xFF9BA5C0), fontSize = 12.sp)
                } else {
                    ThemeSlider("Main key label size", "${appearance.mainLabelSizeSp.toInt()} sp",
                        appearance.mainLabelSizeSp, 14f, 36f) {
                        updateLayoutAppearance(appearance.copy(mainLabelSizeSp = it))
                    }
                    ThemeSlider("Corner label size", "${appearance.cornerLabelSizeSp.toInt()} sp",
                        appearance.cornerLabelSizeSp, 6f, 38f) {
                        updateLayoutAppearance(appearance.copy(cornerLabelSizeSp = it))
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
                    Text("These settings are saved with the active layout and appear in its keyboard preview.",
                        color = Color(0xFF9BA5C0), fontSize = 11.sp)
                }
            }

            ThemeSection("NAME YOUR THEME","Give your design a name") {
                OutlinedTextField(
                    value=themeName,onValueChange={themeName=it.take(40)},
                    modifier=Modifier.fillMaxWidth(),singleLine=true,
                    label={Text("Theme name")},colors=themeFieldColors()
                )
                Button(
                    onClick={
                        val named=theme.copy(name=themeName.trim().ifBlank { "My KeyCraft Theme" })
                        theme=named
                        KeyboardThemeStore.save(context,named)
                        KeyboardThemeStore.saveToCollection(context,named)
                        saved=KeyboardThemeStore.savedThemes(context)
                        notify("Theme saved to My Themes")
                    },modifier=Modifier.fillMaxWidth()
                ) { Text("Save to My Themes") }
            }

            ThemeSection("MY THEMES","Apply or remove your saved designs") {
                if(saved.isEmpty()) {
                    Text("Your saved themes will appear here.",color=Color(0xFF9BA5C0),fontSize=12.sp)
                } else {
                    saved.forEach { item ->
                        Row(
                            Modifier.fillMaxWidth().background(Color(0xFF20263B),RoundedCornerShape(12.dp))
                                .clickable {
                                    theme=item
                                    themeName=item.name
                                    KeyboardThemeStore.save(context,item)
                                    notify("${item.name} applied")
                                }.padding(10.dp),
                            verticalAlignment=Alignment.CenterVertically
                        ) {
                            Box(Modifier.size(34.dp).background(Color(item.backgroundColor),RoundedCornerShape(8.dp))
                                .border(2.dp,Color(item.accentColor),RoundedCornerShape(8.dp)))
                            Column(Modifier.weight(1f).padding(start=10.dp)) {
                                Text(item.name,color=Color.White,fontWeight=FontWeight.SemiBold,fontSize=13.sp)
                                Text("Tap to apply",color=Color(0xFF9BA5C0),fontSize=10.sp)
                            }
                            TextButton(onClick={
                                KeyboardThemeStore.deleteSaved(context,item.name)
                                saved=KeyboardThemeStore.savedThemes(context)
                                notify("Theme removed")
                            }) { Text("Delete",color=Color(0xFFFF8B9A)) }
                        }
                    }
                }
            }

            ThemeSection("READY-MADE THEMES","Start from a preset, then customize it") {
                KeyboardThemeStore.presets.chunked(2).forEach { row ->
                    Row(horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                        row.forEach { preset ->
                            Column(
                                Modifier.weight(1f).border(
                                    if(theme.name==preset.name) 2.dp else 1.dp,
                                    if(theme.name==preset.name) Color(0xFF22D3EE) else Color(0xFF343B52),
                                    RoundedCornerShape(14.dp)
                                ).clickable {
                                    theme=preset;themeName=preset.name
                                    KeyboardThemeStore.save(context,preset)
                                }.padding(10.dp),
                                verticalArrangement=Arrangement.spacedBy(7.dp)
                            ) {
                                Row(horizontalArrangement=Arrangement.spacedBy(4.dp)) {
                                    listOf(preset.backgroundColor,preset.keyColor,preset.accentColor).forEach { color ->
                                        Box(Modifier.weight(1f).height(26.dp).background(Color(color),RoundedCornerShape(6.dp)))
                                    }
                                }
                                Text(preset.name,color=Color.White,fontSize=12.sp,fontWeight=FontWeight.SemiBold)
                            }
                        }
                        if(row.size==1) Spacer(Modifier.weight(1f))
                    }
                }
            }

            ThemeSection("CUSTOM COLORS","Choose colors for each keyboard element") {
                ThemeColorPicker("Keyboard background",theme.backgroundColor) { update(theme.copy(backgroundColor=it)) }
                ThemeColorPicker("Normal key color",theme.keyColor) { update(theme.copy(keyColor=it)) }
                ThemeColorPicker("Special key color",theme.accentColor) { update(theme.copy(accentColor=it)) }
                ThemeColorPicker("Main character color",theme.textColor) { update(theme.copy(textColor=it)) }
                ThemeColorPicker("Corner character color",theme.secondaryTextColor) { update(theme.copy(secondaryTextColor=it)) }
                ThemeColorPicker("Key border color",theme.borderColor.takeIf { it!=0 }?:0xFF343B52.toInt()) {
                    update(theme.copy(borderColor=it,borderWidthDp=if(theme.borderWidthDp==0f) 1f else theme.borderWidthDp))
                }
                Divider(color=Color(0xFF343B52))
                Text("Custom accent HEX",color=Color.White,fontSize=13.sp,fontWeight=FontWeight.SemiBold)
                Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value=hexInput,onValueChange={hexInput=it.take(9)},
                        modifier=Modifier.weight(1f),singleLine=true,label={Text("#RRGGBB")},colors=themeFieldColors())
                    Button(onClick={
                        val raw=hexInput.trim().removePrefix("#")
                        val parsed=runCatching {
                            val rgb=raw.toLong(16)
                            (if(raw.length==6) (0xFF000000L or rgb) else rgb).toInt()
                        }.getOrNull()
                        if(parsed!=null && (raw.length==6 || raw.length==8)) update(theme.copy(accentColor=parsed))
                        else notify("Enter a valid 6 or 8 digit HEX color")
                    }) { Text("Apply") }
                }
            }

            ThemeSection("BACKGROUND IMAGE","Use a photo or texture behind your keys") {
                Button(onClick={imagePicker.launch(arrayOf("image/*"))},modifier=Modifier.fillMaxWidth()) {
                    Text("Choose background image")
                }
                if(theme.backgroundImageUri.isNotBlank()) {
                    Text("A custom image is selected.",color=Color(0xFF9BA5C0),fontSize=11.sp)
                    OutlinedButton(onClick={update(theme.copy(backgroundImageUri=""))},modifier=Modifier.fillMaxWidth()) {
                        Text("Remove background image")
                    }
                } else {
                    Text("No background image selected.",color=Color(0xFF9BA5C0),fontSize=11.sp)
                }
            }

            ThemeSection("KEY SHAPE & EFFECTS","Tune the keycaps") {
                ThemeSlider("Corner radius","${theme.cornerRadiusDp.toInt()} dp",theme.cornerRadiusDp,0f,24f) {
                    update(theme.copy(cornerRadiusDp=it))
                }
                ThemeSlider("Key spacing","${theme.keySpacingDp.toInt()} dp",theme.keySpacingDp,0f,12f) {
                    update(theme.copy(keySpacingDp=it))
                }
                ThemeSlider("Border thickness","${theme.borderWidthDp.toInt()} dp",theme.borderWidthDp,0f,4f) {
                    update(theme.copy(borderWidthDp=it))
                }
                Row(verticalAlignment=Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Background gradient",color=Color.White,fontSize=13.sp,fontWeight=FontWeight.SemiBold)
                        Text("Blend two background colors",color=Color(0xFF929DB8),fontSize=11.sp)
                    }
                    Switch(checked=theme.gradientEnabled,onCheckedChange={update(theme.copy(gradientEnabled=it))})
                }
                ThemeColorPicker("Gradient end color",theme.gradientEndColor) {
                    update(theme.copy(gradientEndColor=it))
                }
            }

            ThemeSection("IMPORT & EXPORT","Move your theme pack between devices") {
                OutlinedButton(onClick={
                    clipboard.setText(AnnotatedString(KeyboardThemeStore.exportJson(context,theme)))
                    notify("Theme pack JSON copied to clipboard")
                },modifier=Modifier.fillMaxWidth()) { Text("Export theme pack to clipboard") }
                OutlinedButton(onClick={
                    val raw=clipboard.getText()?.text
                    if(raw.isNullOrBlank()) notify("Clipboard is empty")
                    else runCatching {
                        theme=KeyboardThemeStore.importJson(context,raw)
                        themeName=theme.name
                        saved=KeyboardThemeStore.savedThemes(context)
                        notify("Theme pack imported")
                    }.onFailure { notify("Import failed: ${it.message ?: "invalid theme pack"}") }
                },modifier=Modifier.fillMaxWidth()) { Text("Import theme pack from clipboard") }
            }

            OutlinedButton(onClick={
                theme=KeyboardThemeStore.presets.first()
                themeName=theme.name
                KeyboardThemeStore.save(context,theme)
                notify("Default theme restored")
            },modifier=Modifier.fillMaxWidth()) { Text("Reset active theme") }

            if(message.isNotBlank()) {
                Text(message,color=Color(0xFF22D3EE),fontSize=12.sp,modifier=Modifier.align(Alignment.CenterHorizontally))
            }
            Text("Changes are saved automatically. Reopen the keyboard to refresh its appearance.",
                color=Color(0xFF7F8AA6),fontSize=11.sp,modifier=Modifier.align(Alignment.CenterHorizontally).padding(bottom=18.dp))
        }
    }
}

@Composable
private fun ThemePreview(theme: KeyboardThemeConfig, layout: UnifiedKeyboardLayout?) {
    val layer = layout?.defaultLayer()
    val rows = layer?.rows.orEmpty().filter { it.isNotEmpty() }
    val keyColor = layout?.keyColor?.let(::Color) ?: Color(theme.keyColor)
    val mainColor = layout?.mainLabelColor?.let(::Color) ?: Color(theme.textColor)
    val cornerColor = layout?.cornerLabelColor?.let(::Color) ?: Color(theme.secondaryTextColor)
    val mainSize = (layout?.mainLabelSizeSp ?: 16f).coerceIn(14f, 36f)
    val cornerSize = (layout?.cornerLabelSizeSp ?: 7f).coerceIn(6f, 38f)

    Column(
        Modifier.fillMaxWidth()
            .background(Color(theme.backgroundColor), RoundedCornerShape(20.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Text(
            "LIVE PREVIEW",
            color = Color(theme.secondaryTextColor),
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold
        )
        if (rows.isEmpty()) {
            Text(
                "No keys in the active layout yet. Add keys in Universal Layout Editor to preview them here.",
                color = Color(theme.secondaryTextColor),
                fontSize = 11.sp
            )
        } else {
            rows.forEach { row ->
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    row.forEach { key ->
                        Column(
                            Modifier.weight(key.widthWeight.coerceIn(0.5f, 3f))
                                .height((66f * key.heightWeight.coerceIn(0.75f, 1.5f)).dp)
                                .background(keyColor, RoundedCornerShape(theme.cornerRadiusDp.dp))
                                .border(
                                    theme.borderWidthDp.dp,
                                    Color(theme.borderColor.takeIf { it != 0 } ?: 0xFF343B52.toInt()),
                                    RoundedCornerShape(theme.cornerRadiusDp.dp)
                                )
                                .padding(horizontal = 3.dp, vertical = 2.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            val directions = listOf(
                                UnifiedSwipeDirection.UP_LEFT, UnifiedSwipeDirection.UP,
                                UnifiedSwipeDirection.UP_RIGHT, UnifiedSwipeDirection.LEFT,
                                null, UnifiedSwipeDirection.RIGHT,
                                UnifiedSwipeDirection.DOWN_LEFT, UnifiedSwipeDirection.DOWN,
                                UnifiedSwipeDirection.DOWN_RIGHT
                            )
                            directions.chunked(3).forEach { directionRow ->
                                Row(
                                    Modifier.weight(1f).fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    directionRow.forEach { direction ->
                                        val output = if (direction == null) key.output
                                            else key.directionalOutputs[direction]
                                        val caption = output?.let { previewOutputLabel(it) }.orEmpty()
                                        Box(
                                            Modifier.weight(1f).fillMaxHeight(),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (direction == null) {
                                                Text(
                                                    key.label,
                                                    color = mainColor,
                                                    fontSize = mainSize.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            } else if (caption.isNotBlank()) {
                                                Text(
                                                    caption,
                                                    color = cornerColor,
                                                    fontSize = cornerSize.sp,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        Text(
            layout?.name?.let { "Previewing: $it" } ?: "Previewing sample keyboard",
            color = Color(theme.secondaryTextColor),
            fontSize = 10.sp
        )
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
private fun ThemeSection(title:String,subtitle:String,content:@Composable ColumnScope.()->Unit) {
    Column(Modifier.fillMaxWidth().background(ThemePanel,RoundedCornerShape(18.dp)).padding(15.dp),
        verticalArrangement=Arrangement.spacedBy(12.dp)) {
        Column(verticalArrangement=Arrangement.spacedBy(3.dp)) {
            Text(title,color=Color(0xFF22D3EE),fontSize=10.sp,fontWeight=FontWeight.Bold,letterSpacing=1.sp)
            Text(subtitle,color=Color(0xFF9BA5C0),fontSize=11.sp)
        }
        content()
    }
}

@Composable
private fun ThemeColorPicker(title:String,selected:Int,onSelect:(Int)->Unit) {
    Column(verticalArrangement=Arrangement.spacedBy(7.dp)) {
        Text(title,color=Color.White,fontSize=13.sp,fontWeight=FontWeight.SemiBold)
        themeSwatches.chunked(6).forEach { row ->
            Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                row.forEach { color ->
                    Box(Modifier.weight(1f).height(30.dp).background(Color(color),RoundedCornerShape(8.dp))
                        .border(if(selected==color) 2.dp else 1.dp,
                            if(selected==color) Color(0xFF22D3EE) else Color(0xFF4A5268),RoundedCornerShape(8.dp))
                        .clickable { onSelect(color) })
                }
            }
        }
    }
}

@Composable
private fun ThemeSlider(title:String,label:String,value:Float,min:Float,max:Float,onChange:(Float)->Unit) {
    Column(verticalArrangement=Arrangement.spacedBy(3.dp)) {
        Row(verticalAlignment=Alignment.CenterVertically) {
            Text(title,color=Color.White,fontSize=13.sp,fontWeight=FontWeight.SemiBold,modifier=Modifier.weight(1f))
            Text(label,color=Color(0xFF22D3EE),fontSize=12.sp)
        }
        Slider(value=value.coerceIn(min,max),onValueChange=onChange,valueRange=min..max,
            colors=SliderDefaults.colors(thumbColor=Color(0xFF22D3EE),activeTrackColor=ThemeAccent,
                inactiveTrackColor=Color(0xFF343B52)))
    }
}

@Composable
private fun themeFieldColors()=OutlinedTextFieldDefaults.colors(
    focusedTextColor=Color.White,unfocusedTextColor=Color.White,
    focusedBorderColor=Color(0xFF22D3EE),unfocusedBorderColor=Color(0xFF4A5268),
    focusedLabelColor=Color(0xFF22D3EE),unfocusedLabelColor=Color(0xFF9BA5C0),
    cursorColor=Color(0xFF22D3EE)
)
