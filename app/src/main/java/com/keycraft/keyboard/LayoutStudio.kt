
package com.keycraft.keyboard

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val StudioBg = Color(0xFF080A14)
private val StudioPanel = Color(0xFF14182A)
private val StudioKey = Color(0xFF252B43)
private val StudioPurple = Color(0xFF8B5CF6)
private val StudioCyan = Color(0xFF22D3EE)

@Composable
fun LayoutStudioScreen(onBack: () -> Unit) {

    var layoutName by remember { mutableStateOf("My Custom Layout") }
    var selectedPreset by remember { mutableStateOf("QWERTY") }
    var created by remember { mutableStateOf(false) }

    val presets = listOf("QWERTY", "Compact", "Split")

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = StudioBg
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {

            // Top navigation
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        Icons.Default.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White
                    )
                }

                Spacer(Modifier.width(8.dp))

                Column {
                    Text(
                        "LAYOUT STUDIO",
                        color = Color.White,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.ExtraBold
                    )

                    Text(
                        "Design your own keyboard",
                        color = StudioCyan,
                        fontSize = 12.sp
                    )
                }
            }

            // Introduction
            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    "Your layout. Your rules.",
                    color = Color.White,
                    fontSize = 27.sp,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    "Choose a starting layout and customize your typing experience.",
                    color = Color(0xFFADB5CA),
                    fontSize = 14.sp
                )
            }

            // Layout name
            Column(
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Text(
                    "LAYOUT NAME",
                    color = StudioCyan,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )

                OutlinedTextField(
                    value = layoutName,
                    onValueChange = {
                        layoutName = it
                        created = false
                    },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("Enter layout name") },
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
            }

            // Preset selection
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    "CHOOSE A STARTING LAYOUT",
                    color = StudioCyan,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    presets.forEach { preset ->

                        FilterChip(
                            selected = selectedPreset == preset,
                            onClick = {
                                selectedPreset = preset
                                created = false
                            },
                            label = { Text(preset) },
                            leadingIcon = if (selectedPreset == preset) {
                                {
                                    Icon(
                                        Icons.Default.Check,
                                        contentDescription = null
                                    )
                                }
                            } else null,
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = StudioPurple,
                                selectedLabelColor = Color.White,
                                labelColor = Color.White
                            )
                        )
                    }
                }
            }

            // Live preview
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        StudioPanel,
                        RoundedCornerShape(20.dp)
                    )
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "LIVE PREVIEW",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )

                    Text(
                        selectedPreset,
                        color = StudioCyan,
                        fontSize = 11.sp
                    )
                }

                val keyboardRows = when (selectedPreset) {
                    "Compact" -> listOf(
                        "QWERTYUIOP",
                        "ASDFGHJKL",
                        "ZXCVBNM"
                    )

                    "Split" -> listOf(
                        "QWERTY  UIOP",
                        "ASDFG  HJKL",
                        "ZXCV  BNM"
                    )

                    else -> listOf(
                        "QWERTYUIOP",
                        "ASDFGHJKL",
                        "ZXCVBNM"
                    )
                }

                keyboardRows.forEach { row ->

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        row.forEach { character ->

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(38.dp)
                                    .background(
                                        StudioKey,
                                        RoundedCornerShape(7.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    character.toString(),
                                    color = Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    PreviewStudioKey("123", 1f)
                    PreviewStudioKey("⇧", 1f)
                    PreviewStudioKey("SPACE", 4f)
                    PreviewStudioKey("⌫", 1f)
                    PreviewStudioKey("↵", 1f)
                }
            }

            // Future editor section
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        StudioPanel,
                        RoundedCornerShape(18.dp)
                    )
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "CUSTOMIZE YOUR KEYS",
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    "Add, remove, resize and rearrange individual keys.",
                    color = Color(0xFFADB5CA),
                    fontSize = 13.sp
                )

                Text(
                    "Advanced key editing is coming in Stage 2.3.",
                    color = StudioCyan,
                    fontSize = 12.sp
                )
            }

            // Create layout
            Button(
                onClick = {
                    if (layoutName.isNotBlank()) {
                        created = true
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = StudioPurple
                ),
                enabled = layoutName.isNotBlank()
            ) {
                Text(
                    "Create Layout",
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            if (created) {
                Text(
                    "✓ ${layoutName.trim()} is ready for the next editing stage!",
                    color = StudioCyan,
                    fontSize = 13.sp
                )
            }

            Text(
                "KEYCRAFT LAYOUT STUDIO • 2.1",
                color = Color(0xFF68718A),
                fontSize = 10.sp,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        }
    }
}

@Composable
private fun RowScope.PreviewStudioKey(
    label: String,
    weight: Float
) {
    Box(
        modifier = Modifier
            .weight(weight)
            .height(36.dp)
            .background(
                StudioKey,
                RoundedCornerShape(7.dp)
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            color = Color.White,
            fontSize = 10.sp
        )
    }
}
