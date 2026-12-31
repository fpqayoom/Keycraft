package com.keycraft.keyboard

/**
 * Shared keyboard model. A layout is universal: it may contain ordinary text,
 * directional outputs, modifiers, physical keys and commands in the same grid.
 * Form factor remains only as migration metadata for legacy adapters.
 */
enum class KeyboardFormFactor {
    UNIVERSAL,
    MOBILE,
    DESKTOP
}

enum class UnifiedKeyRole {
    CHARACTER,
    ACTION,
    MODIFIER,
    FUNCTION,
    NAVIGATION,
    NUMPAD
}

enum class ModifierKey {
    SHIFT,
    CONTROL,
    ALT,
    META,
    CAPS_LOCK,
    ALT_GRAPH
}

enum class KeyboardCommand {
    SPACE,
    BACKSPACE,
    ENTER,
    TAB,
    ESCAPE,
    DELETE,
    SHIFT,
    SYMBOLS,
    SWITCH_LAYOUT,
    SELECT_ALL,
    COPY,
    CUT,
    PASTE,
    UNDO,
    REDO,
    OPEN_CLIPBOARD,
    SWITCH_LANGUAGE
}

enum class UnifiedSwipeDirection(val wireName: String, val dx: Int, val dy: Int) {
    UP_LEFT("up_left", -1, -1),
    UP("up", 0, -1),
    UP_RIGHT("up_right", 1, -1),
    LEFT("left", -1, 0),
    RIGHT("right", 1, 0),
    DOWN_LEFT("down_left", -1, 1),
    DOWN("down", 0, 1),
    DOWN_RIGHT("down_right", 1, 1);

    companion object {
        fun fromWireName(value: String): UnifiedSwipeDirection? =
            entries.firstOrNull { it.wireName.equals(value.trim(), ignoreCase = true) }
    }
}

sealed interface KeyOutput {
    data class Text(val value: String) : KeyOutput
    data class Command(val command: KeyboardCommand) : KeyOutput
    data class Modifier(val modifier: ModifierKey) : KeyOutput
    /** Android key-code name without the legacy "pc:" prefix, e.g. "F1". */
    data class PhysicalKey(val code: String) : KeyOutput
    data class LayoutMode(val mode: String) : KeyOutput
}

object LegacyKeyOutputCodec {
    fun decode(raw: String): KeyOutput {
        val value = raw.trim()
        return when (value.lowercase()) {
            "space", "@space" -> KeyOutput.Command(KeyboardCommand.SPACE)
            "backspace", "@backspace" -> KeyOutput.Command(KeyboardCommand.BACKSPACE)
            "enter", "@enter" -> KeyOutput.Command(KeyboardCommand.ENTER)
            "tab", "@tab" -> KeyOutput.Command(KeyboardCommand.TAB)
            "@escape", "escape" -> KeyOutput.Command(KeyboardCommand.ESCAPE)
            "@delete", "delete" -> KeyOutput.Command(KeyboardCommand.DELETE)
            "shift", "@shift" -> KeyOutput.Command(KeyboardCommand.SHIFT)
            "symbols", "@symbols" -> KeyOutput.Command(KeyboardCommand.SYMBOLS)
            "@switch_layout", "switch_layout" -> KeyOutput.Command(KeyboardCommand.SWITCH_LAYOUT)
            "@select_all" -> KeyOutput.Command(KeyboardCommand.SELECT_ALL)
            "@copy" -> KeyOutput.Command(KeyboardCommand.COPY)
            "@cut" -> KeyOutput.Command(KeyboardCommand.CUT)
            "@paste" -> KeyOutput.Command(KeyboardCommand.PASTE)
            "@undo" -> KeyOutput.Command(KeyboardCommand.UNDO)
            "@redo" -> KeyOutput.Command(KeyboardCommand.REDO)
            "@clipboard" -> KeyOutput.Command(KeyboardCommand.OPEN_CLIPBOARD)
            "@switch_language" -> KeyOutput.Command(KeyboardCommand.SWITCH_LANGUAGE)
            "ctrl", "control" -> KeyOutput.Modifier(ModifierKey.CONTROL)
            "alt" -> KeyOutput.Modifier(ModifierKey.ALT)
            "meta", "win", "super" -> KeyOutput.Modifier(ModifierKey.META)
            "caps", "caps_lock" -> KeyOutput.Modifier(ModifierKey.CAPS_LOCK)
            "altgr", "alt_graph" -> KeyOutput.Modifier(ModifierKey.ALT_GRAPH)
            else -> when {
                value.equals("pc:TAB", true) -> KeyOutput.PhysicalKey("TAB")
                value.equals("pc:ESC", true) -> KeyOutput.PhysicalKey("ESC")
                value.equals("pc:FORWARD_DEL", true) -> KeyOutput.PhysicalKey("FORWARD_DEL")
                value.equals("pc:CAPS", true) -> KeyOutput.Modifier(ModifierKey.CAPS_LOCK)
                value.equals("pc:ALT_RIGHT", true) -> KeyOutput.Modifier(ModifierKey.ALT_GRAPH)
                value.startsWith("pcmode:", true) ->
                    KeyOutput.LayoutMode(value.substringAfter(':').uppercase())
                value.startsWith("pc:", true) ->
                    KeyOutput.PhysicalKey(value.substringAfter(':').uppercase())
                else -> KeyOutput.Text(value)
            }
        }
    }

    fun encode(output: KeyOutput): String = when (output) {
        is KeyOutput.Text -> output.value
        is KeyOutput.Command -> when (output.command) {
            KeyboardCommand.SPACE -> "@space"
            KeyboardCommand.BACKSPACE -> "@backspace"
            KeyboardCommand.ENTER -> "@enter"
            KeyboardCommand.TAB -> "@tab"
            KeyboardCommand.ESCAPE -> "@escape"
            KeyboardCommand.DELETE -> "@delete"
            KeyboardCommand.SHIFT -> "@shift"
            KeyboardCommand.SYMBOLS -> "@symbols"
            KeyboardCommand.SWITCH_LAYOUT -> "@switch_layout"
            KeyboardCommand.SELECT_ALL -> "@select_all"
            KeyboardCommand.COPY -> "@copy"
            KeyboardCommand.CUT -> "@cut"
            KeyboardCommand.PASTE -> "@paste"
            KeyboardCommand.UNDO -> "@undo"
            KeyboardCommand.REDO -> "@redo"
            KeyboardCommand.OPEN_CLIPBOARD -> "@clipboard"
            KeyboardCommand.SWITCH_LANGUAGE -> "@switch_language"
        }
        is KeyOutput.Modifier -> when (output.modifier) {
            ModifierKey.SHIFT -> "@shift"
            ModifierKey.CONTROL -> "ctrl"
            ModifierKey.ALT -> "alt"
            ModifierKey.META -> "meta"
            ModifierKey.CAPS_LOCK -> "pc:CAPS"
            ModifierKey.ALT_GRAPH -> "pc:ALT_RIGHT"
        }
        is KeyOutput.PhysicalKey -> "pc:${output.code.uppercase()}"
        is KeyOutput.LayoutMode -> "pcmode:${output.mode.uppercase()}"
    }
}

enum class KeyRepeatPolicy {
    NEVER,
    DELAYED_REPEAT
}

data class UnifiedKey(
    val id: String,
    val label: String,
    val output: KeyOutput,
    val role: UnifiedKeyRole = UnifiedKeyRole.CHARACTER,
    val widthWeight: Float = 1f,
    val heightWeight: Float = 1f,
    /** Eight surrounding positions: four sides and four corners. */
    val directionalOutputs: Map<UnifiedSwipeDirection, KeyOutput> = emptyMap(),
    val directionalEnabled: Boolean = true,
    val longPressOutput: KeyOutput? = null,
    val repeatPolicy: KeyRepeatPolicy = KeyRepeatPolicy.DELAYED_REPEAT,
    val locked: Boolean = false
)

data class UnifiedKeyboardLayer(
    val id: String,
    val name: String,
    /** Empty rows are allowed while a user is building a layout. */
    val rows: List<List<UnifiedKey>>,
    /** Width and height multipliers for each row, indexed in the same order as rows. */
    val rowWidthWeights: List<Float> = emptyList(),
    val rowHeightWeights: List<Float> = emptyList()
) {
    fun rowWidth(index: Int): Float = rowWidthWeights.getOrNull(index) ?: 1f
    fun rowHeight(index: Int): Float = rowHeightWeights.getOrNull(index) ?: 1f
}

data class UnifiedKeyboardLayout(
    val id: String,
    val name: String,
    val formFactor: KeyboardFormFactor,
    val layers: List<UnifiedKeyboardLayer>,
    val defaultLayerId: String,
    val languageTag: String? = null,
    val builtIn: Boolean = false,
    val mainLabelSizeSp: Float = 22f,
    val cornerLabelSizeSp: Float = 10f,
    /** Extra spacing between the center legend and directional labels. */
    val directionalLabelGapDp: Float = 0f,
    val keyColor: Int = 0xFF252B43.toInt(),
    val mainLabelColor: Int = 0xFFF7F7FF.toInt(),
    val cornerLabelColor: Int = 0xFFB8C4E8.toInt()
) {
    fun defaultLayer(): UnifiedKeyboardLayer? =
        layers.firstOrNull { it.id == defaultLayerId } ?: layers.firstOrNull()

    /**
     * Generous safety bounds protect the renderer and SharedPreferences while
     * allowing substantially larger custom layouts than the former PC editor.
     */
    fun isStructurallyValid(): Boolean {
        if (id.isBlank() || name.isBlank() || name.length > 80 || layers.isEmpty()) return false
        if (!mainLabelSizeSp.isFinite() || mainLabelSizeSp !in 14f..36f) return false
        if (!cornerLabelSizeSp.isFinite() || cornerLabelSizeSp !in 6f..38f) return false
        if (!directionalLabelGapDp.isFinite() || directionalLabelGapDp !in 0f..12f) return false
        if (layers.size > 16 || layers.count { it.id == defaultLayerId } != 1) return false
        if (layers.any { layer ->
            layer.id.isBlank() || layer.name.isBlank() || layer.name.length > 48 || layer.rows.size > 128 ||
                layer.rowWidthWeights.size > layer.rows.size || layer.rowHeightWeights.size > layer.rows.size ||
                layer.rowWidthWeights.any { !it.isFinite() || it !in 0.5f..1.5f } ||
                layer.rowHeightWeights.any { !it.isFinite() || it !in 0.5f..1.5f }
        }) return false
        if (layers.map { it.id }.toSet().size != layers.size) return false
        if (layers.any { layer -> layer.rows.any { it.size > 128 } }) return false
        val allKeys = layers.flatMap { layer -> layer.rows.flatten() }
        if (allKeys.size > 4096 || allKeys.map { it.id }.toSet().size != allKeys.size) return false
        return allKeys.all { key ->
            key.id.isNotBlank() && key.label.isNotBlank() && key.label.length <= 32 &&
                key.widthWeight.isFinite() && key.widthWeight in 0.25f..8f &&
                key.heightWeight.isFinite() && key.heightWeight in 0.5f..4f &&
                key.directionalOutputs.size <= UnifiedSwipeDirection.entries.size &&
                key.directionalOutputs.keys.all { it in UnifiedSwipeDirection.entries }
        }
    }
}
