package com.keycraft.keyboard

/**
 * Shared, platform-neutral keyboard model used by mobile and desktop-style layouts.
 *
 * The model deliberately stores semantic outputs instead of Android View objects so
 * layout creation, gesture recognition, rendering and IME dispatch can evolve separately.
 */
enum class KeyboardFormFactor {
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
    PASTE,
    OPEN_CLIPBOARD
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

/** A key's output is explicit and can be translated to the existing IME action layer. */
sealed interface KeyOutput {
    data class Text(val value: String) : KeyOutput
    data class Command(val command: KeyboardCommand) : KeyOutput
    data class Modifier(val modifier: ModifierKey) : KeyOutput
    /** Android key-code name without the legacy "pc:" prefix, e.g. "F1" or "DPAD_LEFT". */
    data class PhysicalKey(val code: String) : KeyOutput
    data class LayoutMode(val mode: String) : KeyOutput
}

/** Converts existing KeyCraft string outputs without changing their stored representation. */
object LegacyKeyOutputCodec {
    fun decode(raw: String): KeyOutput {
        val value = raw.trim()
        return when (value) {
            "space", "@space" -> KeyOutput.Command(KeyboardCommand.SPACE)
            "backspace", "@backspace" -> KeyOutput.Command(KeyboardCommand.BACKSPACE)
            "enter", "@enter" -> KeyOutput.Command(KeyboardCommand.ENTER)
            "tab", "@tab", "pc:TAB" -> if (value == "pc:TAB") {
                KeyOutput.PhysicalKey("TAB")
            } else KeyOutput.Command(KeyboardCommand.TAB)
            "escape", "@escape", "pc:ESC" -> if (value == "pc:ESC") {
                KeyOutput.PhysicalKey("ESC")
            } else KeyOutput.Command(KeyboardCommand.ESCAPE)
            "delete", "@delete", "pc:FORWARD_DEL" -> if (value.startsWith("pc:")) {
                KeyOutput.PhysicalKey("FORWARD_DEL")
            } else KeyOutput.Command(KeyboardCommand.DELETE)
            "shift", "@shift" -> KeyOutput.Command(KeyboardCommand.SHIFT)
            "symbols", "@symbols" -> KeyOutput.Command(KeyboardCommand.SYMBOLS)
            "switch_layout", "@switch_layout" -> KeyOutput.Command(KeyboardCommand.SWITCH_LAYOUT)
            "@select_all" -> KeyOutput.Command(KeyboardCommand.SELECT_ALL)
            "@copy" -> KeyOutput.Command(KeyboardCommand.COPY)
            "@paste" -> KeyOutput.Command(KeyboardCommand.PASTE)
            "@clipboard" -> KeyOutput.Command(KeyboardCommand.OPEN_CLIPBOARD)
            "ctrl" -> KeyOutput.Modifier(ModifierKey.CONTROL)
            "alt" -> KeyOutput.Modifier(ModifierKey.ALT)
            "meta" -> KeyOutput.Modifier(ModifierKey.META)
            "caps", "caps_lock", "pc:CAPS" -> KeyOutput.Modifier(ModifierKey.CAPS_LOCK)
            "altgr", "alt_graph", "pc:ALT_RIGHT" -> KeyOutput.Modifier(ModifierKey.ALT_GRAPH)
            else -> when {
                value.startsWith("pcmode:") ->
                    KeyOutput.LayoutMode(value.removePrefix("pcmode:").uppercase())
                value.startsWith("pc:") ->
                    KeyOutput.PhysicalKey(value.removePrefix("pc:"))
                else -> KeyOutput.Text(value)
            }
        }
    }

    fun encode(output: KeyOutput): String = when (output) {
        is KeyOutput.Text -> output.value
        is KeyOutput.Command -> when (output.command) {
            KeyboardCommand.SPACE -> "space"
            KeyboardCommand.BACKSPACE -> "backspace"
            KeyboardCommand.ENTER -> "enter"
            KeyboardCommand.TAB -> "@tab"
            KeyboardCommand.ESCAPE -> "@escape"
            KeyboardCommand.DELETE -> "@delete"
            KeyboardCommand.SHIFT -> "shift"
            KeyboardCommand.SYMBOLS -> "symbols"
            KeyboardCommand.SWITCH_LAYOUT -> "@switch_layout"
            KeyboardCommand.SELECT_ALL -> "@select_all"
            KeyboardCommand.COPY -> "@copy"
            KeyboardCommand.PASTE -> "@paste"
            KeyboardCommand.OPEN_CLIPBOARD -> "@clipboard"
        }
        is KeyOutput.Modifier -> when (output.modifier) {
            ModifierKey.SHIFT -> "shift"
            ModifierKey.CONTROL -> "ctrl"
            ModifierKey.ALT -> "alt"
            ModifierKey.META -> "meta"
            ModifierKey.CAPS_LOCK -> "pc:CAPS"
            ModifierKey.ALT_GRAPH -> "pc:ALT_RIGHT"
        }
        is KeyOutput.PhysicalKey -> "pc:${output.code}"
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
    val directionalOutputs: Map<UnifiedSwipeDirection, KeyOutput> = emptyMap(),
    val directionalEnabled: Boolean = true,
    val longPressOutput: KeyOutput? = null,
    val repeatPolicy: KeyRepeatPolicy = KeyRepeatPolicy.DELAYED_REPEAT,
    val locked: Boolean = false
)

data class UnifiedKeyboardLayer(
    val id: String,
    val name: String,
    val rows: List<List<UnifiedKey>>
)

data class UnifiedKeyboardLayout(
    val id: String,
    val name: String,
    val formFactor: KeyboardFormFactor,
    val layers: List<UnifiedKeyboardLayer>,
    val defaultLayerId: String
) {
    fun defaultLayer(): UnifiedKeyboardLayer? =
        layers.firstOrNull { it.id == defaultLayerId } ?: layers.firstOrNull()

    fun isStructurallyValid(): Boolean {
        if (id.isBlank() || name.isBlank() || layers.isEmpty()) return false
        if (layers.count { it.id == defaultLayerId } != 1) return false
        if (layers.any { it.id.isBlank() || it.name.isBlank() || it.rows.isEmpty() }) return false
        if (layers.map { it.id }.toSet().size != layers.size) return false
        if (layers.any { layer -> layer.rows.any { it.isEmpty() } }) return false
        val allKeys = layers.flatMap { layer -> layer.rows.flatten() }
        if (allKeys.map { it.id }.toSet().size != allKeys.size) return false
        return allKeys.all { key ->
            key.id.isNotBlank() && key.label.isNotBlank() &&
                key.widthWeight.isFinite() && key.widthWeight in 0.25f..6f &&
                key.heightWeight.isFinite() && key.heightWeight in 0.5f..3f
        }
    }
}
