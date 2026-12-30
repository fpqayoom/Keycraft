package com.keycraft.keyboard

import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext

private val SettingsBg = Color(0xFF080A14)
private val SettingsPanel = Color(0xFF151A2D)
private val SettingsAccent = Color(0xFF8B5CF6)
private val SettingsCyan = Color(0xFF22D3EE)

@Composable
fun KeyboardSettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var config by remember { mutableStateOf(SwipeTypingSettings.load(context)) }

    fun update(transform: (SwipeTypingConfig) -> SwipeTypingConfig) {
        config = transform(config)
        SwipeTypingSettings.save(context, config)
    }

    Surface(Modifier.fillMaxSize(), color = SettingsBg) {
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Default.ArrowBack, null, tint = Color.White)
                }
                Column(Modifier.weight(1f)) {
                    Text("Keyboard settings", color = Color.White,
                        fontSize = 21.sp, fontWeight = FontWeight.ExtraBold)
                    Text("Make every control clear and easy to use", color = Color(0xFF9BA6C4), fontSize = 11.sp)
                }
            }

            SettingsHero()

            SettingsSection("FLOATING KEYBOARD", "Move KeyCraft anywhere on the screen") {
                var floating by remember { mutableStateOf(FloatingKeyboardStore.load(context)) }
                fun saveFloating(next: FloatingKeyboardConfig) {
                    floating = next
                    FloatingKeyboardStore.save(context, next)
                }
                SettingSwitch(
                    "Floating mode",
                    "Show KeyCraft as a movable keyboard window instead of docked at the bottom",
                    floating.enabled
                ) { saveFloating(floating.copy(enabled = it)) }
                SettingSlider(
                    "Floating keyboard width", "${floating.widthPercent}%",
                    floating.widthPercent.toFloat(), 60f, 100f,
                    "Adjust the floating keyboard width"
                ) { value -> saveFloating(floating.copy(widthPercent = value.toInt())) }
                SettingSlider(
                    "Floating keyboard height", "${floating.heightPercent}%",
                    floating.heightPercent.toFloat(), 70f, 150f,
                    "Resize the floating keyboard vertically"
                ) { value -> saveFloating(floating.copy(heightPercent = value.toInt())) }
                TextButton(onClick = {
                    saveFloating(floating.copy(x = 12, y = 220))
                }) { Text("Reset floating position") }
            }

            SettingsSection("PC FULL KEYBOARD", "Tune the physical keyboard layout and choose which sections are visible") {
                var pc by remember { mutableStateOf(PcKeyboardStore.load(context)) }
                fun savePc(next: PcKeyboardConfig) {
                    pc = next
                    PcKeyboardStore.save(context, next)
                }
                SettingSlider(
                    "PC key size", "${pc.keySizePercent}%",
                    pc.keySizePercent.toFloat(), 75f, 125f,
                    "Adjust the size of PC Full keys"
                ) { value -> savePc(pc.copy(keySizePercent = value.toInt())) }
                SettingSwitch("Function row", "Show Escape and F1–F12", pc.showFunctionRow) {
                    savePc(pc.copy(showFunctionRow = it))
                }
                SettingSwitch("Navigation cluster", "Show Insert, Delete, Home, End, Page keys, arrows and system keys", pc.showNavigationCluster) {
                    savePc(pc.copy(showNavigationCluster = it))
                }
                SettingSwitch("Numeric keypad", "Show Num Lock and calculator-style number keys", pc.showNumpad) {
                    savePc(pc.copy(showNumpad = it))
                }
                SettingSwitch("Compact key labels", "Use smaller labels to keep the full keyboard tidy", pc.compactLabels) {
                    savePc(pc.copy(compactLabels = it))
                }
                TextButton(onClick = { savePc(PcKeyboardConfig()) }) { Text("Reset PC keyboard settings") }
            }

            SettingsSection("SPLIT KEYBOARD", "Separate the keys into left and right thumb zones") {
                var split by remember { mutableStateOf(SplitKeyboardStore.load(context)) }
                fun saveSplit(next: SplitKeyboardConfig) {
                    split = next
                    SplitKeyboardStore.save(context, next)
                }
                SettingSwitch(
                    "Enable split keyboard",
                    "Spread letter keys into two groups with a center gap",
                    split.enabled
                ) { enabled ->
                    saveSplit(split.copy(enabled = enabled))
                    if (enabled) {
                        val floating = FloatingKeyboardStore.load(context)
                        if (floating.enabled) FloatingKeyboardStore.save(context, floating.copy(enabled = false))
                    }
                }
                SettingSlider(
                    "Center gap", "${split.centerGapDp} dp",
                    split.centerGapDp.toFloat(), 12f, 72f,
                    "Adjust the space between the left and right key groups"
                ) { value -> saveSplit(split.copy(centerGapDp = value.toInt())) }
                TextButton(onClick = { saveSplit(SplitKeyboardConfig()) }) {
                    Text("Reset split keyboard layout")
                }
                Text(
                    "Split mode is designed for two-thumb typing on wider screens. It is separate from Floating mode; enabling split mode turns Floating mode off.",
                    color = Color(0xFF7F8AA6), fontSize = 10.sp
                )
            }

            LanguageSection(context)

            KeyboardSizeSection(context)

            SettingsSection("KEY ANIMATIONS", "Customize the visual response when a key is pressed") {
                var animation by remember { mutableStateOf(KeyPressAnimationStore.load(context)) }
                fun saveAnimation(next: KeyPressAnimationConfig) { animation=next; KeyPressAnimationStore.save(context,next) }
                SettingSwitch("Key press animations", "Animate key presses without changing typing behavior", animation.enabled) { saveAnimation(animation.copy(enabled=it)) }
                Text("Animation style",color=Color.White,fontSize=13.sp,fontWeight=FontWeight.SemiBold)
                Row(horizontalArrangement=Arrangement.spacedBy(7.dp)) {
                    KeyPressAnimationStyle.values().forEach { style ->
                        FilterChip(selected=animation.style==style,onClick={saveAnimation(animation.copy(style=style))},label={Text(style.name.lowercase().replaceFirstChar { it.uppercase() })})
                    }
                }
                SettingSlider("Animation intensity", "${(animation.intensity*100).toInt()}%", animation.intensity, 0.1f, 1f, "Adjust how noticeable the press effect is") { saveAnimation(animation.copy(intensity=it)) }
                SettingSlider("Animation duration", "${animation.durationMs} ms", animation.durationMs.toFloat(), 60f, 260f, "Choose a quick or softer press transition") { saveAnimation(animation.copy(durationMs=it.toLong())) }
            }

            SettingsSection("KEY REPEAT", "Hold a key to keep typing") {
                SettingSwitch("Hold-to-repeat", "Repeat letters, space and backspace while held",
                    config.keyRepeatEnabled) { update { c -> c.copy(keyRepeatEnabled = it) } }
                SettingSwitch("Continuous directional movement", "While holding a key, move into another direction to trigger that direction once immediately",
                    config.continuousDirectionalEnabled) { update { c -> c.copy(continuousDirectionalEnabled = it) } }
                SettingSwitch("Repeat directional outputs", "Repeat the current direction while you keep holding in that direction; independent of normal key repeat",
                    config.directionalRepeatEnabled) { update { c -> c.copy(directionalRepeatEnabled = it) } }
                SettingSlider(
                    "Repeat start delay", "${config.repeatStartDelayMs} ms",
                    config.repeatStartDelayMs.toFloat(), 150f, 1200f,
                    "Shorter starts repeating sooner"
                ) { value -> update { c -> c.copy(repeatStartDelayMs = value.toLong()) } }
                SettingSlider(
                    "Repeat speed", "${(1000f / config.repeatIntervalMs).toInt()} keys/sec",
                    config.repeatIntervalMs.toFloat(), 25f, 250f,
                    "Move left for faster repeating"
                ) { value -> update { c -> c.copy(repeatIntervalMs = value.toLong()) } }
                SettingSlider(
                    "Space repeat interval", "${config.spaceRepeatIntervalMs} ms",
                    config.spaceRepeatIntervalMs.toFloat(), 40f, 350f,
                    "Controls how quickly a held directional Space action repeats"
                ) { value -> update { c -> c.copy(spaceRepeatIntervalMs = value.toLong()) } }
                SettingSlider(
                    "Backspace repeat interval", "${config.backspaceRepeatIntervalMs} ms",
                    config.backspaceRepeatIntervalMs.toFloat(), 25f, 200f,
                    "Controls continuous deletion speed for directional Backspace"
                ) { value -> update { c -> c.copy(backspaceRepeatIntervalMs = value.toLong()) } }
            }

            SettingsSection("KEY PREVIEW", "Visual feedback while pressing") {
                SettingSwitch("Directional action preview", "Show the selected swipe direction and action while your finger is held",
                    config.directionalPreviewEnabled) { update { c -> c.copy(directionalPreviewEnabled = it) } }
                SettingSwitch("Popup preview", "Show an enlarged character above the pressed key",
                    config.keyPopupEnabled) { update { c -> c.copy(keyPopupEnabled = it) } }
                SettingSwitch("Repeat when popup is off", "Keep long-press typing active even when key popups are hidden",
                    config.repeatWhenPopupHidden) { update { c -> c.copy(repeatWhenPopupHidden = it) } }
            }

            SettingsSection("SOUND", "Audio feedback for each key press") {
                SettingSwitch("Key press sound", "Play a soft click when a key is activated",
                    config.keySoundEnabled) { update { c -> c.copy(keySoundEnabled = it) } }
                SettingSlider(
                    "Sound volume", "${config.keySoundVolume}%",
                    config.keySoundVolume.toFloat(), 0f, 100f,
                    "Adjust KeyCraft click volume"
                ) { value -> update { c -> c.copy(keySoundVolume = value.toInt()) } }
            }

            SettingsSection("VIBRATION & HAPTICS", "Physical feedback while typing") {
                SettingSwitch("Vibration", "Vibrate briefly for key presses",
                    config.vibrationEnabled) { update { c -> c.copy(vibrationEnabled = it) } }
                SettingSwitch("Gesture haptics", "Give feedback when a swipe action is recognized",
                    config.hapticFeedback) { update { c -> c.copy(hapticFeedback = it) } }
            }

            SettingsSection("8-DIRECTION SWIPES", "Keep your multi-action keys in control") {
                SettingSwitch("Directional typing", "Enable swipe up, down, left, right and corners",
                    config.enabled) { update { c -> c.copy(enabled = it) } }
                SettingSwitch("Show corner hints", "Show the eight assigned characters around each multi-action key",
                    config.showDirectionalHints) { update { c -> c.copy(showDirectionalHints = it) } }
                SettingSlider(
                    "Swipe sensitivity", "${config.minimumDistanceDp.toInt()} dp",
                    config.minimumDistanceDp, 8f, 100f,
                    "Lower distance makes gestures easier to trigger"
                ) { value -> update { c -> c.copy(minimumDistanceDp = value) } }
                SettingSlider(
                    "Gesture time limit", "${config.maximumGestureDurationMs} ms",
                    config.maximumGestureDurationMs.toFloat(), 150f, 2000f,
                    "Maximum duration for a directional swipe"
                ) { value -> update { c -> c.copy(maximumGestureDurationMs = value.toLong()) } }
                SettingSlider(
                    "Diagonal sensitivity", "${(config.diagonalRatio * 100).toInt()}%",
                    config.diagonalRatio, 0.25f, 0.9f,
                    "Controls how easily diagonal directions are selected"
                ) { value -> update { c -> c.copy(diagonalRatio = value) } }
                SettingSwitch("Fallback to tap", "Use the main character when a direction is unassigned",
                    config.fallbackToTapWhenUnassigned) {
                    update { c -> c.copy(fallbackToTapWhenUnassigned = it) }
                }
            }

            Text("Changes are saved automatically on this device.",
                color = Color(0xFF77819B), fontSize = 11.sp,
                modifier = Modifier.align(Alignment.CenterHorizontally).padding(bottom = 16.dp))
        }
    }
}

@Composable
private fun SettingsHero() {
    Row(
        Modifier.fillMaxWidth()
            .background(
                androidx.compose.ui.graphics.Brush.linearGradient(
                    listOf(Color(0xFF30205F), Color(0xFF16394D), Color(0xFF17243B))
                ),
                RoundedCornerShape(22.dp)
            )
            .border(BorderStroke(1.dp, Color(0xFF51447C)), RoundedCornerShape(22.dp))
            .padding(18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("PERSONALIZE YOUR KEYBOARD", color = SettingsCyan,
                fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
            Text("Your typing, your rhythm.", color = Color.White,
                fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text(
                "Fine-tune layout, touch, sound and repeat behavior. Your changes save automatically.",
                color = Color(0xFFD0D7EA), fontSize = 11.sp, lineHeight = 16.sp
            )
        }
        Surface(shape = RoundedCornerShape(16.dp), color = Color(0x3322D3EE),
            border = BorderStroke(1.dp, Color(0x5522D3EE))) {
            Box(Modifier.size(54.dp), contentAlignment = Alignment.Center) {
                Icon(Icons.Default.Keyboard, null, tint = SettingsCyan, modifier = Modifier.size(29.dp))
            }
        }
    }
}

@Composable
private fun SettingsSection(
    title: String,
    subtitle: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        Modifier.fillMaxWidth()
            .background(
                androidx.compose.ui.graphics.Brush.linearGradient(
                    listOf(Color(0xFF171D31), Color(0xFF12182A))
                ),
                RoundedCornerShape(20.dp)
            )
            .border(BorderStroke(1.dp, Color(0xFF29334D)), RoundedCornerShape(20.dp))
            .padding(15.dp),
        verticalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(Modifier.width(3.dp).height(32.dp)
                .background(SettingsCyan, RoundedCornerShape(50)))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(title, color = Color.White, fontSize = 12.sp,
                    fontWeight = FontWeight.Bold, letterSpacing = 0.7.sp)
                Text(subtitle, color = Color(0xFF9BA5C0), fontSize = 10.sp, lineHeight = 14.sp)
            }
        }
        content()
    }
}

@Composable
private fun SettingSwitch(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        Modifier.fillMaxWidth()
            .background(Color(0xFF1B2338), RoundedCornerShape(14.dp))
            .border(
                BorderStroke(1.dp, if (checked) Color(0x555B4AA0) else Color(0x332F3A55)),
                RoundedCornerShape(14.dp)
            )
            .padding(start = 12.dp, top = 11.dp, bottom = 11.dp, end = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Text(description, color = Color(0xFF929DB8), fontSize = 10.sp, lineHeight = 14.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = SettingsAccent,
                checkedBorderColor = SettingsAccent,
                uncheckedThumbColor = Color(0xFFB6BED0),
                uncheckedTrackColor = Color(0xFF343B52),
                uncheckedBorderColor = Color(0xFF4A5570)
            )
        )
    }
}

@Composable
private fun SettingSlider(
    title: String,
    valueLabel: String,
    value: Float,
    min: Float,
    max: Float,
    description: String,
    onValueChange: (Float) -> Unit
) {
    Column(
        Modifier.fillMaxWidth()
            .background(Color(0xFF1B2338), RoundedCornerShape(14.dp))
            .border(BorderStroke(1.dp, Color(0x332F3A55)), RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, color = Color.White, fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Surface(shape = RoundedCornerShape(8.dp), color = Color(0x3322D3EE),
                border = BorderStroke(1.dp, Color(0x4422D3EE))) {
                Text(valueLabel, color = SettingsCyan, fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp))
            }
        }
        Slider(
            value = value.coerceIn(min, max),
            onValueChange = onValueChange,
            valueRange = min..max,
            colors = SliderDefaults.colors(
                thumbColor = SettingsCyan,
                activeTrackColor = SettingsAccent,
                inactiveTrackColor = Color(0xFF343B52),
                activeTickColor = Color.Transparent,
                inactiveTickColor = Color.Transparent
            )
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("MIN  ${min.toInt()}", color = Color(0xFF75819D), fontSize = 9.sp)
            Text("MAX  ${max.toInt()}", color = Color(0xFF75819D), fontSize = 9.sp)
        }
        Text(description, color = Color(0xFF8995B0), fontSize = 10.sp, lineHeight = 14.sp)
    }
}
