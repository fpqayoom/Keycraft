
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

    if (showPanels) {
        CustomKeyboardPanelsScreen(onBack = { showPanels = false })
        return
    }

    if (showProductivityStudio) {
        TextExpansionStudioScreen(onBack = { showProductivityStudio = false })
        return
    }

    if (showKeyboardSettings) {
        KeyboardSettingsScreen(onBack = { showKeyboardSettings = false })
        return
    }

    if (showThemeStudio) {
        ThemeStudioScreen(onBack = { showThemeStudio = false })
        return
    }

    if (showSmartTyping) {
        SmartTypingSettingsScreen(onBack = { showSmartTyping = false })
        return
    }
    if (showGestureStudio) {
        KeyGestureStudioScreen(onBack = { showGestureStudio = false })
        return
    }

    if (showBackupRestore) {
        BackupRestoreScreen(onBack = { showBackupRestore = false })
        return
    }

    if (showClipboardManager) {
        ClipboardManagerScreen(onBack = { showClipboardManager = false })
        return
    }

    if (showUniversalLayoutEditor) {
        UniversalLayoutEditorScreen(onBack = { showUniversalLayoutEditor = false })
        return
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = Night
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF11132B), Night)
                    )
                )
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),

            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {

            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color(0xFF35206B)
                ) {
                    Text(
                        "K",
                        modifier = Modifier.padding(
                            horizontal = 17.dp,
                            vertical = 10.dp
                        ),
                        color = Color.White,
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Black
                    )
                }

                Spacer(Modifier.width(12.dp))

                Column {
                    Text(
                        "KEYCRAFT",
                        color = Color.White,
                        fontSize = 25.sp,
                        fontWeight = FontWeight.ExtraBold
                    )

                    Text(
                        "Your keyboard. Your rules.",
                        color = Cyan,
                        fontSize = 13.sp
                    )
                }
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    "Make typing yours.",
                    color = Color.White,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    "A keyboard built around the way you think, type and create.",
                    color = Color(0xFFB7BED2),
                    fontSize = 15.sp
                )
            }

            KeyboardPreview(previewRefreshToken)

            ActionCard(
                icon = {
                    Icon(
                        Icons.Default.Keyboard,
                        contentDescription = null,
                        tint = Cyan
                    )
                },
                title = "Enable KeyCraft",
                subtitle = "Open Android keyboard settings and turn on KeyCraft.",
                button = "Open settings",
                onClick = onEnable
            )

            ActionCard(
                icon = {
                    Icon(
                        Icons.Default.Tune,
                        contentDescription = null,
                        tint = Violet
                    )
                },
                title = "Choose your keyboard",
                subtitle = "Switch the active input method to KeyCraft.",
                button = "Choose keyboard",
                onClick = onChoose
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {

                FeatureTile(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Default.Palette,
                    title = "Theme Studio",
                    subtitle = "Customize keyboard",
                    onClick = { showThemeStudio = true }
                )

                FeatureTile(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Default.Tune,
                    title = "Layout Studio",
                    subtitle = "Design keys",
                    onClick = { showUniversalLayoutEditor = true }
                )
                FeatureTile(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Default.Keyboard,
                    title = "Typing Settings",
                    subtitle = "Repeat, sound & haptics",
                    onClick = { showKeyboardSettings = true }
                )
            }

            FeatureTile(
                modifier = Modifier.fillMaxWidth(),
                icon = Icons.Default.Keyboard,
                title = "Smart Typing",
                subtitle = "Suggestions, autocorrect & personal dictionary",
                onClick = { showSmartTyping = true }
            )

            FeatureTile(
                modifier = Modifier.fillMaxWidth(),
                icon = Icons.Default.ContentCopy,
                title = "Clipboard Manager",
                subtitle = "Recent copied text, pinned items & cleanup",
                onClick = { showClipboardManager = true }
            )

            FeatureTile(
                modifier = Modifier.fillMaxWidth(),
                icon = Icons.Default.Keyboard,
                title = "Custom Keyboard Panels",
                subtitle = "Create number, emoji and your own panels",
                onClick = { showPanels = true }
            )

            FeatureTile(
                modifier = Modifier.fillMaxWidth(),
                icon = Icons.Default.Tune,
                title = "Key Gesture Studio",
                subtitle = "Customize eight swipe directions for every key",
                onClick = { showGestureStudio = true }
            )

            FeatureTile(
                modifier = Modifier.fillMaxWidth(),
                icon = Icons.Default.Tune,
                title = "Productivity Studio",
                subtitle = "Text expansion, macros & programmable shortcuts",
                onClick = { showProductivityStudio = true }
            )

            FeatureTile(
                modifier = Modifier.fillMaxWidth(),
                icon = Icons.Default.Tune,
                title = "Backup & Restore",
                subtitle = "Export or restore your KeyCraft setup",
                onClick = { showBackupRestore = true }
            )

            Text(
                "KEYCRAFT  •  VERSION 0.1.0",
                color = Color(0xFF68718A),
                fontSize = 11.sp,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        }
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
private fun ActionCard(
    icon: @Composable () -> Unit,
    title: String,
    subtitle: String,
    button: String,
    onClick: () -> Unit
) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(Panel, RoundedCornerShape(18.dp))
            .padding(16.dp),

        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            icon()

            Text(
                title,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp
            )
        }

        Text(
            subtitle,
            color = Color(0xFFADB5CA),
            fontSize = 13.sp
        )

        Button(
            onClick = onClick,
            modifier = Modifier.fillMaxWidth(),

            colors = ButtonDefaults.buttonColors(
                containerColor = Violet
            ),

            shape = RoundedCornerShape(12.dp)
        ) {
            Text(
                button,
                fontWeight = FontWeight.Bold
            )
        }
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
    Column(
        modifier
            .clickable(onClick = onClick)
            .background(Panel, RoundedCornerShape(16.dp))
            .padding(13.dp),

        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {

        Icon(
            icon,
            contentDescription = null,
            tint = Cyan
        )

        Text(
            title,
            color = Color.White,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp
        )

        Text(
            subtitle,
            color = Color(0xFF8993AC),
            fontSize = 11.sp
        )
    }
}
