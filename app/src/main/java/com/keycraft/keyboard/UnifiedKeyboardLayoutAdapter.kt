package com.keycraft.keyboard

/**
 * Transitional adapters let the new engine consume existing saved mobile and PC
 * layouts before their editors and renderers are migrated in later stages.
 */
object UnifiedKeyboardLayoutAdapter {
    fun fromMobile(
        layout: EditableKeyboardLayout,
        displayName: String,
        formFactor: KeyboardFormFactor = KeyboardFormFactor.MOBILE
    ): UnifiedKeyboardLayout {
        val rows = layout.rows.mapIndexed { rowIndex, row ->
            row.mapIndexed { keyIndex, key ->
                val directions = key.directionalOutputs.mapNotNull { (wireName, rawOutput) ->
                    val direction = UnifiedSwipeDirection.fromWireName(wireName) ?: return@mapNotNull null
                    direction to LegacyKeyOutputCodec.decode(rawOutput)
                }.toMap()
                UnifiedKey(
                    id = key.id.ifBlank { "mobile-$rowIndex-$keyIndex" },
                    label = key.label,
                    output = outputForEditableKey(key),
                    role = roleFor(key.behavior, key.label, key.output),
                    widthWeight = key.width.coerceIn(0.25f, 6f),
                    heightWeight = key.height.coerceIn(0.5f, 3f),
                    directionalOutputs = directions,
                    directionalEnabled = key.directionalEnabled,
                    repeatPolicy = if (key.behavior in setOf(KeyBehavior.CHARACTER, KeyBehavior.SPACE, KeyBehavior.BACKSPACE)) {
                        KeyRepeatPolicy.DELAYED_REPEAT
                    } else KeyRepeatPolicy.NEVER,
                    locked = key.locked
                )
            }
        }
        val layer = UnifiedKeyboardLayer("default", "Default", rows)
        return UnifiedKeyboardLayout(
            id = layout.layoutId,
            name = displayName,
            formFactor = formFactor,
            layers = listOf(layer),
            defaultLayerId = layer.id
        )
    }

    fun fromPcCustom(layout: PcCustomLayout): UnifiedKeyboardLayout {
        val rows = layout.rows.mapIndexed { rowIndex, row ->
            row.mapIndexed { keyIndex, key ->
                val output = LegacyKeyOutputCodec.decode(key.output)
                UnifiedKey(
                    id = "pc-${layout.id}-$rowIndex-$keyIndex",
                    label = key.label,
                    output = output,
                    role = roleForLegacyOutput(output, key.label),
                    widthWeight = key.weight.coerceIn(0.25f, 6f),
                    repeatPolicy = if (output is KeyOutput.Text ||
                        (output is KeyOutput.Command && output.command in setOf(
                            KeyboardCommand.SPACE, KeyboardCommand.BACKSPACE
                        ))) KeyRepeatPolicy.DELAYED_REPEAT else KeyRepeatPolicy.NEVER
                )
            }
        }
        val layer = UnifiedKeyboardLayer("default", "Default", rows)
        return UnifiedKeyboardLayout(
            id = layout.id,
            name = layout.name,
            formFactor = KeyboardFormFactor.DESKTOP,
            layers = listOf(layer),
            defaultLayerId = layer.id
        )
    }

    /** Adapter for built-in layouts currently assembled by the legacy View. */
    fun fromLegacyRows(
        id: String,
        name: String,
        rows: List<List<LegacyKeySpec>>,
        formFactor: KeyboardFormFactor
    ): UnifiedKeyboardLayout {
        val unifiedRows = rows.mapIndexed { rowIndex, row ->
            row.mapIndexed { keyIndex, key ->
                val output = LegacyKeyOutputCodec.decode(key.output)
                UnifiedKey(
                    id = key.id.ifBlank { "$id-$rowIndex-$keyIndex" },
                    label = key.label,
                    output = output,
                    role = roleForLegacyOutput(output, key.label),
                    widthWeight = key.widthWeight.coerceIn(0.25f, 6f),
                    heightWeight = key.heightWeight.coerceIn(0.5f, 3f),
                    directionalOutputs = key.directionalOutputs.mapNotNull { (wireName, raw) ->
                        val direction = UnifiedSwipeDirection.fromWireName(wireName) ?: return@mapNotNull null
                        direction to LegacyKeyOutputCodec.decode(raw)
                    }.toMap(),
                    directionalEnabled = key.directionalEnabled,
                    repeatPolicy = key.repeatPolicy
                )
            }
        }
        val layer = UnifiedKeyboardLayer("default", "Default", unifiedRows)
        return UnifiedKeyboardLayout(id, name, formFactor, listOf(layer), layer.id)
    }

    private fun outputForEditableKey(key: EditableKey): KeyOutput = when (key.behavior) {
        KeyBehavior.CHARACTER -> LegacyKeyOutputCodec.decode(key.output)
        KeyBehavior.SPACE -> KeyOutput.Command(KeyboardCommand.SPACE)
        KeyBehavior.BACKSPACE -> KeyOutput.Command(KeyboardCommand.BACKSPACE)
        KeyBehavior.ENTER -> KeyOutput.Command(KeyboardCommand.ENTER)
        KeyBehavior.SHIFT -> KeyOutput.Command(KeyboardCommand.SHIFT)
        KeyBehavior.SYMBOLS -> KeyOutput.Command(KeyboardCommand.SYMBOLS)
        KeyBehavior.SWITCH_LAYOUT -> KeyOutput.Command(KeyboardCommand.SWITCH_LAYOUT)
    }

    private fun roleFor(behavior: KeyBehavior, label: String, rawOutput: String): UnifiedKeyRole =
        when {
            behavior != KeyBehavior.CHARACTER -> UnifiedKeyRole.ACTION
            rawOutput.startsWith("pc:F") -> UnifiedKeyRole.FUNCTION
            rawOutput.startsWith("pc:DPAD") || rawOutput.startsWith("pc:HOME") ||
                rawOutput.startsWith("pc:PAGE") || rawOutput.startsWith("pc:MOVE") ->
                UnifiedKeyRole.NAVIGATION
            label.length == 1 -> UnifiedKeyRole.CHARACTER
            else -> UnifiedKeyRole.ACTION
        }

    private fun roleForLegacyOutput(output: KeyOutput, label: String): UnifiedKeyRole = when (output) {
        is KeyOutput.Modifier -> UnifiedKeyRole.MODIFIER
        is KeyOutput.PhysicalKey -> when {
            output.code.startsWith("F") -> UnifiedKeyRole.FUNCTION
            output.code.startsWith("NUM") -> UnifiedKeyRole.NUMPAD
            output.code.startsWith("DPAD") || output.code in setOf(
                "HOME", "MOVE_END", "PAGE_UP", "PAGE_DOWN", "INSERT", "FORWARD_DEL"
            ) -> UnifiedKeyRole.NAVIGATION
            else -> UnifiedKeyRole.ACTION
        }
        is KeyOutput.LayoutMode -> UnifiedKeyRole.ACTION
        is KeyOutput.Command -> if (output.command in setOf(
            KeyboardCommand.SPACE, KeyboardCommand.BACKSPACE, KeyboardCommand.ENTER,
            KeyboardCommand.TAB, KeyboardCommand.DELETE
        )) UnifiedKeyRole.ACTION else UnifiedKeyRole.ACTION
        is KeyOutput.Text -> if (label.length == 1) UnifiedKeyRole.CHARACTER else UnifiedKeyRole.ACTION
    }
}

data class LegacyKeySpec(
    val id: String = "",
    val label: String,
    val output: String,
    val widthWeight: Float = 1f,
    val heightWeight: Float = 1f,
    val directionalOutputs: Map<String, String> = emptyMap(),
    val directionalEnabled: Boolean = true,
    val repeatPolicy: KeyRepeatPolicy = KeyRepeatPolicy.DELAYED_REPEAT
)
