package com.keycraft.keyboard

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material3.*
import androidx.compose.ui.window.Dialog
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun SmartTypingSettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var config by remember { mutableStateOf(SmartTypingEngine.loadConfig(context)) }
    var newWord by remember { mutableStateOf("") }
    var words by remember { mutableStateOf(SmartTypingEngine.personalWords(context)) }
    var swipeConfig by remember { mutableStateOf(SwipeTypingSettings.load(context)) }
    var showDictionaries by remember { mutableStateOf(false) }

    fun update(transform: (SmartTypingConfig) -> SmartTypingConfig) {
        config = transform(config)
        SmartTypingEngine.saveConfig(context, config)
    }

    Surface(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color(0xFF11172B), Color(0xFF080A14)))), color = Color(0xFF080A14)) {
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()
                .verticalScroll(rememberScrollState()).padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Default.ArrowBack, null, tint = Color.White)
                }
                Column(Modifier.weight(1f)) {
                    Text("SMART TYPING", color = Color.White, fontSize = 19.sp,
                        fontWeight = FontWeight.ExtraBold)
                    Text("Suggestions and on-device learning", color = Color(0xFF22D3EE),
                        fontSize = 12.sp)
                }
                Icon(Icons.Default.AutoFixHigh, null, tint = Color(0xFF22D3EE))
            }

            Column(
                Modifier.fillMaxWidth().background(Color(0xFF151A2D), RoundedCornerShape(18.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text("SMART FEATURES", color = Color(0xFF22D3EE), fontSize = 11.sp,
                    fontWeight = FontWeight.Bold)
                SmartTypingSwitch("Word suggestions", "Show matching words above the keys",
                    config.suggestionsEnabled) { update { c -> c.copy(suggestionsEnabled = it) } }
                SmartTypingSwitch("Autocorrect", "Correct common typing mistakes when you press Space or punctuation",
                    config.autocorrectEnabled) { update { c -> c.copy(autocorrectEnabled = it) } }
                SmartTypingSwitch("Next-word prediction", "Suggest likely next words after a completed word",
                    config.nextWordEnabled) { update { c -> c.copy(nextWordEnabled = it) } }
                SmartTypingSwitch("Personal dictionary", "Include your saved words and protect them from autocorrect",
                    config.personalDictionaryEnabled) { update { c -> c.copy(personalDictionaryEnabled = it) } }
                SmartTypingSwitch("Word completion", "Complete the word you are currently typing",
                    config.wordCompletionEnabled) { update { c -> c.copy(wordCompletionEnabled = it) } }
                SmartTypingSwitch("Spelling check", "Find likely spelling mistakes and show correction choices",
                    config.spellingCheckEnabled) { update { c -> c.copy(spellingCheckEnabled = it) } }
                SmartTypingSwitch("Personalized learning", "Learn frequently used words and phrases on this device to improve future predictions",
                    config.personalizedLearningEnabled) { update { c -> c.copy(personalizedLearningEnabled = it) } }
                SmartTypingSwitch("Glide typing", "Slide your finger across letters to type a whole word. This is separate from 8-direction key gestures.",
                    swipeConfig.glideTypingEnabled) {
                    swipeConfig = swipeConfig.copy(glideTypingEnabled = it)
                    SwipeTypingSettings.save(context, swipeConfig)
                }
            }

            Column(
                Modifier.fillMaxWidth().background(Color(0xFF151A2D), RoundedCornerShape(18.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("AUTOCORRECT STRENGTH", color = Color(0xFF22D3EE), fontSize = 11.sp,
                    fontWeight = FontWeight.Bold)
                Text("Choose how readily KeyCraft changes a word when you finish typing it.",
                    color = Color(0xFF9BA5C0), fontSize = 12.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    AutocorrectMode.values().forEach { mode ->
                        FilterChip(
                            selected = config.autocorrectMode == mode,
                            onClick = { update { it.copy(autocorrectMode = mode) } },
                            label = { Text(mode.name.lowercase().replaceFirstChar { it.uppercase() }) }
                        )
                    }
                }
                Text(
                    when (config.autocorrectMode) {
                        AutocorrectMode.CONSERVATIVE -> "Only clear, common mistakes are corrected."
                        AutocorrectMode.BALANCED -> "Corrects common mistakes and only unambiguous spelling matches."
                        AutocorrectMode.AGGRESSIVE -> "Uses the closest dictionary match more readily. Review suggestions if a word looks unusual."
                    },
                    color = Color(0xFF929DB8), fontSize = 11.sp
                )
            }

            Column(
                Modifier.fillMaxWidth().background(Color(0xFF151A2D), RoundedCornerShape(18.dp))
                    .clickable { showDictionaries = true }
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("DICTIONARIES", color = Color(0xFF22D3EE), fontSize = 11.sp,
                            fontWeight = FontWeight.Bold)
                        Text("Manage language dictionaries", color = Color.White,
                            fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Text("Download, enable or disable dictionaries for supported languages.",
                            color = Color(0xFF9BA5C0), fontSize = 11.sp)
                    }
                    Text("OPEN  ›", color = Color(0xFFB69AFF), fontSize = 11.sp,
                        fontWeight = FontWeight.Bold)
                }
            }

            if (showDictionaries) {
                Dialog(onDismissRequest = { showDictionaries = false }) {
                    Surface(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 680.dp),
                        shape = RoundedCornerShape(22.dp),
                        color = Color(0xFF111729),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF34405D))
                    ) {
                        Column(
                            Modifier.fillMaxWidth().padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text("Dictionaries", color = Color.White, fontSize = 19.sp,
                                        fontWeight = FontWeight.Bold)
                                    Text("Choose the languages available to your keyboard",
                                        color = Color(0xFF9BA5C0), fontSize = 11.sp)
                                }
                                TextButton(onClick = { showDictionaries = false }) {
                                    Text("Done", color = Color(0xFFB69AFF))
                                }
                            }
                            HorizontalDivider(color = Color(0xFF2B3550))
                            LanguageSection(context)
                        }
                    }
                }
            }

            Column(
                Modifier.fillMaxWidth().background(Color(0xFF151A2D), RoundedCornerShape(18.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("MY DICTIONARY", color = Color(0xFF22D3EE), fontSize = 11.sp,
                    fontWeight = FontWeight.Bold)
                Text("Your personal words are combined with KeyCraft's built-in vocabulary and learned typing patterns.",
                    color = Color(0xFF9BA5C0), fontSize = 12.sp)
                Text("Add names, places or special words. KeyCraft keeps them on this device.",
                    color = Color(0xFF9BA5C0), fontSize = 12.sp)
                Row(verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = newWord,
                        onValueChange = { newWord = it },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        placeholder = { Text("Add a word") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = Color(0xFF8B5CF6),
                            unfocusedBorderColor = Color(0xFF46506A)
                        )
                    )
                    Button(onClick = {
                        SmartTypingEngine.addWord(context, newWord)
                        words = SmartTypingEngine.personalWords(context)
                        newWord = ""
                    }, enabled = newWord.trim().length >= 2) {
                        Text("Add")
                    }
                }
                if (words.isEmpty()) {
                    Text("No personal words yet.", color = Color(0xFF7F8AA6), fontSize = 12.sp)
                } else {
                    words.forEach { word ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(word, color = Color.White, modifier = Modifier.weight(1f))
                            TextButton(onClick = {
                                SmartTypingEngine.removeWord(context, word)
                                words = SmartTypingEngine.personalWords(context)
                            }) { Text("Remove", color = Color(0xFFFCA5A5)) }
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = { SmartTypingEngine.clearLearning(context) },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Clear learned typing data") }

            val stats = TypingInsights.stats(context)
            Column(
                Modifier.fillMaxWidth().background(Color(0xFF151A2D), RoundedCornerShape(18.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("TYPING INSIGHTS", color = Color(0xFF22D3EE), fontSize = 11.sp,
                    fontWeight = FontWeight.Bold)
                Text("Words typed: ${stats.wordsTyped}", color = Color.White, fontSize = 14.sp)
                Text("Autocorrections: ${stats.autocorrects}", color = Color.White, fontSize = 14.sp)
                Text("Emoji used: ${stats.emojiUsed}", color = Color.White, fontSize = 14.sp)
                OutlinedButton(onClick = { TypingInsights.clear(context) },
                    modifier = Modifier.fillMaxWidth()) { Text("Reset typing statistics") }
            }

            Text("Smart typing works locally. Your typed text is not uploaded.",
                color = Color(0xFF77819B), fontSize = 11.sp,
                modifier = Modifier.align(Alignment.CenterHorizontally))
        }
    }
}

@Composable
private fun SmartTypingSwitch(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Text(description, color = Color(0xFF929DB8), fontSize = 11.sp)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
