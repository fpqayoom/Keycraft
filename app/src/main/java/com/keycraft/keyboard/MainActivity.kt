
package com.keycraft.keyboard

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import android.content.Context

import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.*

import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Night = Color(0xFF080A14)
private val Panel = Color(0xFF14182A)
private val Violet = Color(0xFF8B5CF6)
private val Cyan = Color(0xFF22D3EE)

class MainActivity : ComponentActivity() {
    private var previewRefreshToken by mutableIntStateOf(0)

    override fun onResume() {
        super.onResume()
        previewRefreshToken++
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Import existing user layouts before the IME or editor reads the active layout.
        UniversalLayoutMigration.migrateIfNeeded(applicationContext)

        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Violet,
                    secondary = Cyan,
                    background = Night,
                    surface = Panel
                )
            ) {
                KeyCraftHome(
                    previewRefreshToken = previewRefreshToken,
                    onEnable = {
                        startActivity(
                            Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)
                        )
                    },
                    onChoose = {
                        val imm = getSystemService(
                            Context.INPUT_METHOD_SERVICE
                        ) as InputMethodManager

                        imm.showInputMethodPicker()
                    }
                )
            }
        }
    }
}

@Composable
private fun KeyCraftHome(
    previewRefreshToken: Int,
    onEnable: () -> Unit,
    onChoose: () -> Unit
) {
    var showUniversalLayoutEditor by remember { mutableStateOf(false) }
    var showKeyboardSettings by remember { mutableStateOf(false) }
    var showThemeStudio by remember { mutableStateOf(false) }
    var showSmartTyping by remember { mutableStateOf(false) }
    var showClipboardManager by remember { mutableStateOf(false) }
    var showBackupRestore by remember { mutableStateOf(false) }
    var showGestureStudio by remember { mutableStateOf(false) }
    var showProductivityStudio by remember { mutableStateOf(false) }
    var showPanels by remember { mutableStateOf(false) }

    if (showPanels) { CustomKeyboardPanelsScreen(onBack = { showPanels = false }); return }
    if (showProductivityStudio) { TextExpansionStudioScreen(onBack = { showProductivityStudio = false }); return }
    if (showKeyboardSettings) { KeyboardSettingsScreen(onBack = { showKeyboardSettings = false }); return }
    if (showThemeStudio) { ThemeStudioScreen(onBack = { showThemeStudio = false }); return }
    if (showSmartTyping) { SmartTypingSettingsScreen(onBack = { showSmartTyping = false }); return }
    if (showGestureStudio) { KeyGestureStudioScreen(onBack = { showGestureStudio = false }); return }
    if (showBackupRestore) { BackupRestoreScreen(onBack = { showBackupRestore = false }); return }
    if (showClipboardManager) { ClipboardManagerScreen(onBack = { showClipboardManager = false }); return }
    if (showUniversalLayoutEditor) { UniversalLayoutEditorScreen(onBack = { showUniversalLayoutEditor = false }); return }

    Surface(modifier = Modifier.fillMaxSize(), color = Night) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(Color(0xFF11152B), Night)))
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(shape = RoundedCornerShape(15.dp), color = Color(0xFF35206B)) {
                    Text("K", modifier = Modifier.padding(horizontal = 15.dp, vertical = 8.dp),
                        color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.Black)
                }
                Spacer(Modifier.width(11.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text("KEYCRAFT", color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold)
                    Text("YOUR KEYBOARD. YOUR RULES.", color = Color(0xFF9BA6C4),
                        fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                }
                Surface(shape = RoundedCornerShape(50), color = Color(0x2222D3EE)) {
                    Row(Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Box(Modifier.size(6.dp).background(Cyan, RoundedCornerShape(50)))
                        Text("PERSONAL", color = Cyan, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Make every key\nyour own.", color = Color.White, fontSize = 30.sp,
                    lineHeight = 35.sp, fontWeight = FontWeight.ExtraBold)
                Text("A powerful keyboard that adapts to the way you type.",
                    color = Color(0xFFADB7D0), fontSize = 14.sp)
            }

            // Setup actions are grouped into one compact card to keep the main screen focused.
            Column(
                Modifier.fillMaxWidth()
                    .background(Brush.linearGradient(listOf(Color(0xFF211B48), Color(0xFF171D35))),
                        RoundedCornerShape(20.dp))
                    .padding(15.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("GET STARTED", color = Cyan, fontSize = 10.sp,
                            fontWeight = FontWeight.Bold, letterSpacing = 1.3.sp)
                        Text("Set up your keyboard", color = Color.White, fontSize = 17.sp,
                            fontWeight = FontWeight.Bold)
                        Text("Enable KeyCraft, then make it your active keyboard.",
                            color = Color(0xFFADB7D0), fontSize = 12.sp)
                    }
                    Icon(Icons.Default.Keyboard, contentDescription = null,
                        tint = Color(0xFFBBA5FF), modifier = Modifier.size(34.dp))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    Button(onClick = onEnable, modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Violet),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 11.dp)) {
                        Text("Enable keyboard", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(onClick = onChoose, modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF62558F)),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 11.dp)) {
                        Text("Choose keyboard", fontSize = 12.sp, fontWeight = FontWeight.Bold,
                            color = Color.White)
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("YOUR KEYBOARD", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Text("A live look at your saved layout", color = Color(0xFF8995B2), fontSize = 11.sp)
                    }
                    Text("PREVIEW", color = Cyan, fontSize = 9.sp, fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp)
                }
                KeyboardPreview(previewRefreshToken)
            }

            Column(verticalArrangement = Arrangement.spacedBy(11.dp)) {
                SectionHeading("QUICK ACCESS", "Your most-used customization tools")
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FeatureTile(Modifier.weight(1f), Icons.Default.Palette, "Theme Studio",
                        "Colors & style", onClick = { showThemeStudio = true })
                    FeatureTile(Modifier.weight(1f), Icons.Default.Tune, "Layout Studio",
                        "Design your keys", onClick = { showUniversalLayoutEditor = true })
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FeatureTile(Modifier.weight(1f), Icons.Default.Keyboard, "Typing Settings",
                        "Feel & behavior", onClick = { showKeyboardSettings = true })
                    FeatureTile(Modifier.weight(1f), Icons.Default.Tune, "Smart Typing",
                        "Auto-correct & more", onClick = { showSmartTyping = true })
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(11.dp)) {
                SectionHeading("MORE TOOLS", "Explore everything KeyCraft can do")
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FeatureTile(Modifier.weight(1f), Icons.Default.Tune, "Gesture Studio",
                        "Eight swipe directions", onClick = { showGestureStudio = true })
                    FeatureTile(Modifier.weight(1f), Icons.Default.Keyboard, "Keyboard Panels",
                        "Build custom panels", onClick = { showPanels = true })
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FeatureTile(Modifier.weight(1f), Icons.Default.ContentCopy, "Clipboard",
                        "History & pinned text", onClick = { showClipboardManager = true })
                    FeatureTile(Modifier.weight(1f), Icons.Default.Tune, "Productivity",
                        "Macros & shortcuts", onClick = { showProductivityStudio = true })
                }
                FeatureTile(Modifier.fillMaxWidth(), Icons.Default.ContentCopy, "Backup & Restore",
                    "Export or restore your KeyCraft setup", onClick = { showBackupRestore = true })
            }

            Text("KEYCRAFT  •  VERSION 0.1.0", color = Color(0xFF65708C),
                fontSize = 10.sp, fontWeight = FontWeight.Medium,
                modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 2.dp, bottom = 8.dp))
        }
    }
}

@Composable
private fun SectionHeading(title: String, subtitle: String) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(title, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold,
            letterSpacing = 1.1.sp)
        Text(subtitle, color = Color(0xFF8995B2), fontSize = 11.sp)
    }
}

@Composable
private fun KeyboardPreview(refreshToken: Int) {
    val context = androidx.compose.ui.platform.LocalContext.current
    // Prefer the selected active layout. If none is selected, show the most
    // recently saved layout instead of presenting a misleading default.
    val savedLayout = remember(context, refreshToken) {
        UnifiedKeyboardStore.active(context) ?: UnifiedKeyboardStore.all(context).lastOrNull()
    }
    val rows = savedLayout?.defaultLayer()?.rows.orEmpty()

    Column(
        Modifier
            .fillMaxWidth()
            .background(Panel, RoundedCornerShape(22.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    "Preview",
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    savedLayout?.name ?: "Default keyboard",
                    color = Color(0xFF9AA5C0),
                    fontSize = 10.sp,
                    maxLines = 1
                )
            }
            Text(
                if (savedLayout != null) "SAVED LAYOUT" else "DARK / NEON",
                color = Cyan,
                fontSize = 10.sp
            )
        }

        if (savedLayout == null) {
            listOf("QWERTYUIOP", "ASDFGHJKL", "⇧ZXCVBNM⌫").forEach { row ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    row.forEach { ch ->
                        Box(
                            Modifier
                                .weight(1f)
                                .height(34.dp)
                                .background(Color(0xFF252B43), RoundedCornerShape(7.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(ch.toString(), color = Color.White, fontSize = 12.sp)
                        }
                    }
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                PreviewKey("123", Modifier.weight(1f))
                PreviewKey("🌐", Modifier.weight(1f))
                PreviewKey("space", Modifier.weight(5f))
                PreviewKey("↵", Modifier.weight(1f), true)
            }
        } else if (rows.isEmpty() || rows.all { it.isEmpty() }) {
            Text(
                "This saved layout is empty. Add keys in Layout Studio.",
                color = Color(0xFFADB5CA),
                fontSize = 12.sp
            )
        } else {
            rows.filter { it.isNotEmpty() }.forEach { row ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    row.forEach { key ->
                        Box(
                            Modifier.weight(key.widthWeight.coerceIn(0.25f, 8f))
                                .height((54f * key.heightWeight.coerceIn(0.75f, 1.5f)).dp)
                                .background(Color(savedLayout.keyColor), RoundedCornerShape(7.dp))
                                .padding(3.dp)
                        ) {
                            val positions = listOf(
                                UnifiedSwipeDirection.UP_LEFT, UnifiedSwipeDirection.UP, UnifiedSwipeDirection.UP_RIGHT,
                                UnifiedSwipeDirection.LEFT, null, UnifiedSwipeDirection.RIGHT,
                                UnifiedSwipeDirection.DOWN_LEFT, UnifiedSwipeDirection.DOWN, UnifiedSwipeDirection.DOWN_RIGHT
                            )
                            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceEvenly) {
                                positions.chunked(3).forEach { previewRow ->
                                    Row(Modifier.weight(1f).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                        previewRow.forEach { direction ->
                                            val output = if (direction == null) key.output else key.directionalOutputs[direction]
                                            val label = output?.let { LegacyKeyOutputCodec.encode(it) }?.let {
                                                when { it.startsWith("@") -> it.removePrefix("@").take(3); it.startsWith("pc:") -> it.removePrefix("pc:").take(3); else -> it.take(3) }
                                            }.orEmpty()
                                            Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
                                                if (direction == null) Text(key.label, color = Color(savedLayout.mainLabelColor),
                                                    fontSize = (savedLayout.mainLabelSizeSp * 0.48f).coerceIn(9f,18f).sp,
                                                    fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                                                else if (label.isNotBlank()) Text(label, color = Color(savedLayout.cornerLabelColor),
                                                    fontSize = (savedLayout.cornerLabelSizeSp * 0.48f).coerceIn(5f,9f).sp,
                                                    maxLines = 1, softWrap = false)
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
    }
}

@Composable
private fun PreviewKey(
    label: String,
    modifier: Modifier,
    accent: Boolean = false
) {
    Box(
        modifier
            .height(34.dp)
            .background(
                if (accent) Violet else Color(0xFF252B43),
                RoundedCornerShape(7.dp)
            ),

        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            color = Color.White,
            fontSize = 11.sp
        )
    }
}

@Composable
private fun FeatureTile(
    modifier: Modifier,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit = {}
) {
    Row(
        modifier.fillMaxWidth()
            .clickable(onClick = onClick)
            .background(Color(0xFF151B30), RoundedCornerShape(16.dp))
            .padding(13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(11.dp)
    ) {
        Surface(shape = RoundedCornerShape(11.dp), color = Color(0x2222D3EE)) {
            Box(Modifier.size(38.dp), contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = Cyan, modifier = Modifier.size(20.dp))
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 12.sp,
                maxLines = 1, softWrap = false)
            Text(subtitle, color = Color(0xFF8995B2), fontSize = 10.sp, maxLines = 2,
                lineHeight = 13.sp)
        }
    }
}
