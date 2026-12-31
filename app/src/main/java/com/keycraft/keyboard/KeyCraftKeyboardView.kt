
package com.keycraft.keyboard

import android.content.Context
import android.animation.ValueAnimator
import android.view.animation.DecelerateInterpolator
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Handler
import android.os.Looper
import android.graphics.Canvas
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Rect
import android.net.Uri
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.PointF
import android.graphics.LinearGradient
import android.graphics.Shader
import android.view.MotionEvent
import android.view.View

sealed class KeyboardAction {
    data class Commit(val text: String) : KeyboardAction()
    data class GlideCandidates(val words: List<String>) : KeyboardAction()
    data object Backspace : KeyboardAction()
    data object Enter : KeyboardAction()
    data object SwitchLayout : KeyboardAction()
    data object Tab : KeyboardAction()
    data object SelectAll : KeyboardAction()
    data object Copy : KeyboardAction()
    data object Paste : KeyboardAction()
    data object OpenClipboard : KeyboardAction()
    data class PhysicalKey(val keyCode: Int, val metaState: Int = 0) : KeyboardAction()
    data class ContextAction(val actionId: Int) : KeyboardAction()
}

private data class Key(
    val label: String,
    val value: String,
    val weight: Float = 1f,
    val kind: String = "normal",
    val gapBefore: Float = 0f,
    val heightScale: Float = 1f,
    val directionalOutputs: Map<String, String> = emptyMap(),
    val directionalEnabled: Boolean = true,
    val longPressOutput: String? = null,
    val repeatEnabled: Boolean = true,
    val mainLabelSizeSp: Float = 22f,
    val cornerLabelSizeSp: Float = 10f,
    val directionalLabelGapDp: Float = 0f,
    val keyColor: Int? = null,
    val mainLabelColor: Int? = null,
    val cornerLabelColor: Int? = null,
    val rowWidthScale: Float = 1f,
    val rowHeightScale: Float = 1f
)

class KeyCraftKeyboardView(
    context: Context,
    private val dispatch: (KeyboardAction) -> Unit,
    private val onSuggestionSelected: (String) -> Unit = {},
    private val onFloatingDrag: (Float, Float) -> Unit = { _, _ -> }
) : View(context) {

    private val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF0B0E1B.toInt()
    }
    private val keyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF252B43.toInt()
    }
    private val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF713DE3.toInt()
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFF7F7FF.toInt()
        textAlign = Paint.Align.CENTER
        textSize = 40f
    }
    private val smallPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFD7DDF2.toInt()
        textAlign = Paint.Align.CENTER
        textSize = 30f
    }

    // Reused drawing objects for the frequently executed keyboard render path.
    private val keyFillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val keyShadowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val keyGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val keyRipplePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val keyBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val cornerCenterPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = android.graphics.Typeface.DEFAULT_BOLD
    }
    private val cornerLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = android.graphics.Typeface.DEFAULT
    }
    private val keyShadowRect = RectF()
    private val keyEffectRect = RectF()

    private var shifted = false
    private var ctrlLatched = false
    private var altLatched = false
    private var metaLatched = false
    private var symbols = false
    private var hitBoxes: List<Pair<RectF, Key>> = emptyList()
    private var activePreset = "QWERTY"
    private var activePanelId: String? = null
    private var downX = 0f
    private var downY = 0f
    private var downAt = 0L
    private var pressedKey: Key? = null
    private var longPressTriggered = false
    private var longPressRunnable: Runnable? = null
    private var swipeConfig = SwipeTypingSettings.load(context)
    private val repeatHandler = Handler(Looper.getMainLooper())
    private var repeatRunnable: Runnable? = null
    private var repeatCount = 0
    private var gestureRecognized = false
    private var directionalSegmentX = 0f
    private var directionalSegmentY = 0f
    private var directionalActionDispatched = false
    private var activeDirectionalOutput: String? = null
    private var activeDirection: SwipeDirection? = null
    private var toneGenerator: ToneGenerator? = null
    private var toneGeneratorVolume: Int? = null
    private var popupKey: Key? = null
    private var popupBounds: RectF? = null
    private var loadedThemeImageUri: String? = null
    private var themeBackgroundBitmap: Bitmap? = null
    private var suggestions: List<String> = emptyList()
    private var suggestionBoxes: List<Pair<RectF, String>> = emptyList()
    private var pressedSuggestion: String? = null
    private var clipboardButtonBounds: RectF? = null
    private var clipboardButtonPressed = false
    private val glidePath = mutableListOf<String>()
    private val glidePoints = mutableListOf<PointF>()
    private var glideRecognized = false
    private var animationConfig = KeyPressAnimationStore.load(context)
    private var themeConfig = KeyboardThemeStore.load(context)
    private var animationKey: Key? = null
    private var pressProgress = 0f
    private var pressAnimator: ValueAnimator? = null
    private var floatingMode = false
    private var draggingFloatingHandle = false
    private var lastDragX = 0f
    private var lastDragY = 0f

    /** Consistent icon legends for common special keys across built-in and custom layouts. */
    private fun displayKeyLabel(key: Key): String {
        return when (key.value.lowercase()) {
            "shift", "@shift" -> "⇧"
            "enter", "@enter", "pc:num_enter" -> "↵"
            "space", "@space" -> "␣"
            "backspace", "@backspace" -> "⌫"
            "pc:dpad_left" -> "←"
            "pc:dpad_up" -> "↑"
            "pc:dpad_down" -> "↓"
            "pc:dpad_right" -> "→"
            "pc:home" -> "⇤"
            "pc:move_end" -> "⇥"
            "pc:page_up" -> "⇞"
            "pc:page_down" -> "⇟"
            "pc:backslash", "\\" -> "⧵"
            "@switch_layout", "@switch_language" -> "⇄"
            else -> key.label
        }
    }

    private fun animateKeyPress(key: Key?, down: Boolean) {
        if (!animationConfig.enabled) return
        pressAnimator?.cancel()
        if (down) animationKey = key
        val target = if (down) 1f else 0f
        pressAnimator = ValueAnimator.ofFloat(pressProgress, target).apply {
            duration = animationConfig.durationMs
            interpolator = DecelerateInterpolator()
            addUpdateListener {
                pressProgress = it.animatedValue as Float
                if (pressProgress <= 0.001f && !down) animationKey = null
                invalidate()
            }
            start()
        }
    }

    fun setFloatingMode(enabled: Boolean) { floatingMode = enabled; requestLayout(); invalidate() }

    fun setSuggestions(words: List<String>) {
        suggestions = words.take(3)
        invalidate()
    }

    private fun refreshFeedbackConfig() {
        swipeConfig = SwipeTypingSettings.load(context)
        animationConfig = KeyPressAnimationStore.load(context)
        themeConfig = KeyboardThemeStore.load(context)
        val requestedVolume = swipeConfig.keySoundVolume.takeIf {
            swipeConfig.keySoundEnabled && it > 0
        }
        if (requestedVolume != toneGeneratorVolume) {
            toneGenerator?.release()
            toneGenerator = requestedVolume?.let { volume ->
                runCatching { ToneGenerator(AudioManager.STREAM_SYSTEM, volume) }.getOrNull()
            }
            toneGeneratorVolume = requestedVolume
        }
    }

    private fun playKeyFeedback(includeVibration: Boolean = true) {
        if (swipeConfig.keySoundEnabled) {
            toneGenerator?.startTone(ToneGenerator.TONE_PROP_BEEP, 35)
        }
        if (includeVibration && swipeConfig.vibrationEnabled) {
            performHapticFeedback(
                android.view.HapticFeedbackConstants.KEYBOARD_TAP
            )
        }
    }

    private fun sendCharacter(text: String, includeVibration: Boolean = true) {
        if (text.isNotEmpty()) {
            playKeyFeedback(includeVibration)
            dispatch(KeyboardAction.Commit(text))
        }
    }

    /**
     * Direction assignments support ordinary text plus built-in commands.
     * The action tokens are stored in the existing layout JSON, so older
     * layouts remain compatible and no migration is required.
     */
    private fun performDirectionalAction(action: String) {
        val panelTarget = CustomKeyboardPanelStore.resolveAction(context, action)
        if (panelTarget != null) {
            activePanelId = panelTarget.takeUnless { it == CustomKeyboardPanelStore.MAIN_ACTION }
            cancelRepeat()
            cancelKeyLongPress()
            shifted = false
            symbols = false
            requestLayout()
            invalidate()
            return
        }
        when (action) {
            "@space" -> sendCharacter(" ")
            "@backspace" -> { playKeyFeedback(); dispatch(KeyboardAction.Backspace) }
            "@enter" -> { playKeyFeedback(); dispatch(KeyboardAction.Enter) }
            "@tab" -> { playKeyFeedback(); dispatch(KeyboardAction.Tab) }
            "@shift" -> { playKeyFeedback(); shifted = !shifted; invalidate() }
            "@symbols" -> { playKeyFeedback(); symbols = !symbols; invalidate() }
            "@switch_layout", "@switch_language" -> { playKeyFeedback(); dispatch(KeyboardAction.SwitchLayout); invalidate() }
            "@select_all" -> { playKeyFeedback(); dispatch(KeyboardAction.SelectAll) }
            "@copy" -> { playKeyFeedback(); dispatch(KeyboardAction.Copy) }
            "@cut" -> { playKeyFeedback(); dispatch(KeyboardAction.ContextAction(android.R.id.cut)) }
            "@paste" -> { playKeyFeedback(); dispatch(KeyboardAction.Paste) }
            "@delete" -> { playKeyFeedback(); dispatch(KeyboardAction.PhysicalKey(android.view.KeyEvent.KEYCODE_FORWARD_DEL)) }
            "@escape" -> { playKeyFeedback(); dispatch(KeyboardAction.PhysicalKey(android.view.KeyEvent.KEYCODE_ESCAPE)) }
            "@undo" -> { playKeyFeedback(); dispatch(KeyboardAction.ContextAction(android.R.id.undo)) }
            "@redo" -> { playKeyFeedback(); dispatch(KeyboardAction.ContextAction(android.R.id.redo)) }
            "@clipboard" -> { playKeyFeedback(); dispatch(KeyboardAction.OpenClipboard) }
            "ctrl" -> { ctrlLatched = !ctrlLatched; invalidate() }
            "alt" -> { altLatched = !altLatched; invalidate() }
            "meta" -> { metaLatched = !metaLatched; invalidate() }
            else -> when {
                action.startsWith("pc:") -> {
                    val code = physicalKeyCode(action.removePrefix("pc:"))
                    if (code != 0) {
                        val meta = (if (shifted) android.view.KeyEvent.META_SHIFT_ON else 0) or
                            (if (ctrlLatched) android.view.KeyEvent.META_CTRL_ON else 0) or
                            (if (altLatched) android.view.KeyEvent.META_ALT_ON else 0) or
                            (if (metaLatched) android.view.KeyEvent.META_META_ON else 0)
                        playKeyFeedback()
                        dispatch(KeyboardAction.PhysicalKey(code, meta))
                    }
                }
                action.startsWith("pcmode:") -> {
                    PcKeyboardStore.save(context, PcKeyboardStore.load(context).copy(activeMode = action.removePrefix("pcmode:")))
                    invalidate()
                }
                else -> sendCharacter(if (shifted) action.uppercase() else action)
            }
        }
    }

    private fun canRepeatDirectionalAction(action: String): Boolean =
        action !in setOf("@enter", "@shift", "@symbols", "@switch_layout", "@tab", "@select_all", "@copy", "@paste", "@undo", "@redo", "@clipboard", "@switch_language")
        
    private fun sendKey(key: Key) {
        if (CustomKeyboardPanelStore.resolveAction(context, key.value) != null || key.value.startsWith("@")) {
            performDirectionalAction(key.value)
            return
        }
        if (key.value.startsWith("pcmode:")) {
            val mode = key.value.removePrefix("pcmode:")
            PcKeyboardStore.save(context, PcKeyboardStore.load(context).copy(activeMode = mode))
            ctrlLatched = false
            altLatched = false
            metaLatched = false
            shifted = false
            requestLayout()
            invalidate()
            playKeyFeedback()
            return
        }
        if (ctrlLatched || altLatched || metaLatched) {
            val code = when (key.value) {
                "space" -> android.view.KeyEvent.KEYCODE_SPACE
                "backspace" -> android.view.KeyEvent.KEYCODE_DEL
                "enter" -> android.view.KeyEvent.KEYCODE_ENTER
                else -> if (key.value.length == 1) physicalCharacterKeyCode(key.value) else 0
            }
            if (code != 0) {
                val meta = (if (shifted) android.view.KeyEvent.META_SHIFT_ON else 0) or
                    (if (ctrlLatched) android.view.KeyEvent.META_CTRL_ON else 0) or
                    (if (altLatched) android.view.KeyEvent.META_ALT_ON else 0) or
                    (if (metaLatched) android.view.KeyEvent.META_META_ON else 0)
                playKeyFeedback()
                dispatch(KeyboardAction.PhysicalKey(code, meta))
                ctrlLatched = false; altLatched = false; metaLatched = false
                shifted = false
                invalidate()
                return
            }
        }
        if (key.value.startsWith("pc:")) {
            val name = key.value.removePrefix("pc:")
            val code = physicalKeyCode(name)
            if (code != 0) {
                val meta = (if (shifted) android.view.KeyEvent.META_SHIFT_ON else 0) or
                    (if (ctrlLatched) android.view.KeyEvent.META_CTRL_ON else 0) or
                    (if (altLatched) android.view.KeyEvent.META_ALT_ON else 0) or
                    (if (metaLatched) android.view.KeyEvent.META_META_ON else 0)
                playKeyFeedback()
                dispatch(KeyboardAction.PhysicalKey(code, meta))
                if (ctrlLatched || altLatched || metaLatched) {
                    ctrlLatched = false; altLatched = false; metaLatched = false
                }
                if (shifted) shifted = false
                invalidate()
            }
            return
        }
        when (key.value) {
            "ctrl" -> { ctrlLatched = !ctrlLatched; invalidate(); return }
            "alt" -> { altLatched = !altLatched; invalidate(); return }
            "meta" -> { metaLatched = !metaLatched; invalidate(); return }
            "backspace" -> {
                playKeyFeedback()
                dispatch(KeyboardAction.Backspace)
            }
            "space" -> sendCharacter(" ")
            else -> sendCharacter(if (shifted) key.value.uppercase() else key.value)
        }
        if (shifted && key.value !in listOf("shift", "symbols", "backspace")) {
            shifted = false
            invalidate()
        }
    }

    private fun physicalCharacterKeyCode(value: String): Int {
        val upper = value.uppercase()
        val named = when (upper) {
            ";" -> "SEMICOLON"; "'" -> "APOSTROPHE"; "," -> "COMMA"; "." -> "PERIOD"
            "/" -> "SLASH"; "[" -> "LEFT_BRACKET"; "]" -> "RIGHT_BRACKET"
            "\\" -> "BACKSLASH"; "`" -> "GRAVE"; "-" -> "MINUS"; "=" -> "EQUALS"
            else -> upper
        }
        return android.view.KeyEvent.keyCodeFromString("KEYCODE_$named")
    }

    private fun physicalKeyCode(name: String): Int = when (name) {
        "ESC" -> android.view.KeyEvent.KEYCODE_ESCAPE
        "F1" -> android.view.KeyEvent.KEYCODE_F1
        "F2" -> android.view.KeyEvent.KEYCODE_F2
        "F3" -> android.view.KeyEvent.KEYCODE_F3
        "F4" -> android.view.KeyEvent.KEYCODE_F4
        "F5" -> android.view.KeyEvent.KEYCODE_F5
        "F6" -> android.view.KeyEvent.KEYCODE_F6
        "F7" -> android.view.KeyEvent.KEYCODE_F7
        "F8" -> android.view.KeyEvent.KEYCODE_F8
        "F9" -> android.view.KeyEvent.KEYCODE_F9
        "F10" -> android.view.KeyEvent.KEYCODE_F10
        "F11" -> android.view.KeyEvent.KEYCODE_F11
        "F12" -> android.view.KeyEvent.KEYCODE_F12
        "TAB" -> android.view.KeyEvent.KEYCODE_TAB
        "CAPS" -> android.view.KeyEvent.KEYCODE_CAPS_LOCK
        "ALT_RIGHT" -> android.view.KeyEvent.KEYCODE_ALT_RIGHT
        "MENU" -> android.view.KeyEvent.KEYCODE_MENU
        "INSERT" -> android.view.KeyEvent.KEYCODE_INSERT
        "HOME" -> android.view.KeyEvent.KEYCODE_MOVE_HOME
        "PAGE_UP" -> android.view.KeyEvent.KEYCODE_PAGE_UP
        "FORWARD_DEL" -> android.view.KeyEvent.KEYCODE_FORWARD_DEL
        "BACKSLASH" -> android.view.KeyEvent.KEYCODE_BACKSLASH
        "MOVE_END" -> android.view.KeyEvent.KEYCODE_MOVE_END
        "PAGE_DOWN" -> android.view.KeyEvent.KEYCODE_PAGE_DOWN
        "DPAD_LEFT" -> android.view.KeyEvent.KEYCODE_DPAD_LEFT
        "DPAD_UP" -> android.view.KeyEvent.KEYCODE_DPAD_UP
        "DPAD_DOWN" -> android.view.KeyEvent.KEYCODE_DPAD_DOWN
        "DPAD_RIGHT" -> android.view.KeyEvent.KEYCODE_DPAD_RIGHT
        "SYSRQ" -> android.view.KeyEvent.KEYCODE_SYSRQ
        "SCROLL_LOCK" -> android.view.KeyEvent.KEYCODE_SCROLL_LOCK
        "BREAK" -> android.view.KeyEvent.KEYCODE_BREAK
        "NUM" -> android.view.KeyEvent.KEYCODE_NUM_LOCK
        "NUM_ENTER" -> android.view.KeyEvent.KEYCODE_NUMPAD_ENTER
        "NUM_EQUALS" -> android.view.KeyEvent.KEYCODE_NUMPAD_EQUALS
        "NUM_DIV" -> android.view.KeyEvent.KEYCODE_NUMPAD_DIVIDE
        "NUM_MUL" -> android.view.KeyEvent.KEYCODE_NUMPAD_MULTIPLY
        "NUM_SUB" -> android.view.KeyEvent.KEYCODE_NUMPAD_SUBTRACT
        "NUM_ADD" -> android.view.KeyEvent.KEYCODE_NUMPAD_ADD
        "NUM7" -> android.view.KeyEvent.KEYCODE_NUMPAD_7
        "NUM8" -> android.view.KeyEvent.KEYCODE_NUMPAD_8
        "NUM9" -> android.view.KeyEvent.KEYCODE_NUMPAD_9
        "NUM4" -> android.view.KeyEvent.KEYCODE_NUMPAD_4
        "NUM5" -> android.view.KeyEvent.KEYCODE_NUMPAD_5
        "NUM6" -> android.view.KeyEvent.KEYCODE_NUMPAD_6
        "NUM1" -> android.view.KeyEvent.KEYCODE_NUMPAD_1
        "NUM2" -> android.view.KeyEvent.KEYCODE_NUMPAD_2
        "NUM3" -> android.view.KeyEvent.KEYCODE_NUMPAD_3
        "NUM0" -> android.view.KeyEvent.KEYCODE_NUMPAD_0
        "NUM_DOT" -> android.view.KeyEvent.KEYCODE_NUMPAD_DOT
        else -> 0
    }

    private fun cancelRepeat() {
        repeatRunnable?.let(repeatHandler::removeCallbacks)
        repeatRunnable = null
    }

    private fun canRepeat(key: Key): Boolean {
        if (!key.repeatEnabled) return false
        val value = key.value.lowercase()
        val repeatableActions = setOf(
            "space", "backspace", "enter", "@space", "@backspace", "@enter", "@tab", "@delete",
            "pc:dpad_left", "pc:dpad_right", "pc:dpad_up", "pc:dpad_down",
            "pc:home", "pc:move_end", "pc:page_up", "pc:page_down", "pc:forward_del",
            "pc:backslash"
        )
        return key.kind == "normal" || value in repeatableActions
    }

    private fun cancelKeyLongPress() {
        longPressRunnable?.let(repeatHandler::removeCallbacks)
        longPressRunnable = null
    }

    private fun startLongPress(key: Key) {
        val output = key.longPressOutput?.takeIf { it.isNotBlank() } ?: return
        cancelKeyLongPress()
        val task = Runnable {
            if (pressedKey !== key || gestureRecognized || glideRecognized) return@Runnable
            longPressTriggered = true
            cancelRepeat()
            performDirectionalAction(output)
            invalidate()
        }
        longPressRunnable = task
        repeatHandler.postDelayed(task, 500L)
    }

    private fun directionalRepeatInterval(output: String): Long = when (output) {
        "@space" -> swipeConfig.spaceRepeatIntervalMs
        "@backspace" -> swipeConfig.backspaceRepeatIntervalMs
        else -> swipeConfig.repeatIntervalMs
    }

    private fun startDirectionalRepeat(output: String) {
        if (!swipeConfig.directionalRepeatEnabled) return
        if (!swipeConfig.keyPopupEnabled && !swipeConfig.repeatWhenPopupHidden) return
        cancelRepeat()
        repeatCount = 0
        val task = object : Runnable {
            override fun run() {
                if (pressedKey == null || !gestureRecognized ||
                    activeDirectionalOutput != output) return
                performDirectionalAction(output)
                repeatCount++
                invalidate()
                repeatHandler.postDelayed(this, directionalRepeatInterval(output))
            }
        }
        repeatRunnable = task
        repeatHandler.postDelayed(task, swipeConfig.repeatStartDelayMs)
    }

    private fun startRepeat(key: Key) {
        if (!swipeConfig.keyRepeatEnabled || !canRepeat(key)) return
        // Popup visibility is independent from key repeat, just like Gboard.
        if (!swipeConfig.keyPopupEnabled && !swipeConfig.repeatWhenPopupHidden) return
        cancelRepeat()
        val task = object : Runnable {
            override fun run() {
                if (pressedKey !== key) return
                if (repeatCount == 0) sendKey(key)
                else sendKey(key)
                repeatCount++
                invalidate()
                repeatHandler.postDelayed(this, swipeConfig.repeatIntervalMs)
            }
        }
        repeatRunnable = task
        repeatHandler.postDelayed(task, swipeConfig.repeatStartDelayMs)
    }

    private fun showPressPopup(key: Key?) {
        popupKey = if (swipeConfig.keyPopupEnabled) key else null
        popupBounds = key?.let { target ->
            hitBoxes.firstOrNull { it.second === target }?.first
        }
    }

    init {
        isFocusable = true
        isClickable = true
    }

    private fun letterRows(): List<List<Key>> {
        // A selected universal layout takes priority over legacy mobile/PC presets.
        // The old layouts remain available as a fallback until Stage F migration.
        val panelId = activePanelId
        if (panelId == CustomKeyboardPanelStore.NUMBER_PAD_ID) {
            activePreset = "UNIVERSAL"
            fun k(label: String, value: String = label, weight: Float = 1f) = Key(label, value, weight, if (value.startsWith("@")) "special" else "normal")
            return listOf(
                listOf(k("7"), k("8"), k("9")),
                listOf(k("4"), k("5"), k("6")),
                listOf(k("1"), k("2"), k("3")),
                listOf(k("⌨", "@main", 1.2f), k("0", "0", 1.8f), k("⌫", "@backspace", 1.2f))
            )
        }
        if (panelId == CustomKeyboardPanelStore.EMOJI_PANEL_ID) {
            activePreset = "UNIVERSAL"
            fun e(value: String) = Key(value, value, 1f, "normal")
            return listOf(
                listOf(e("😀"), e("😂"), e("🥰"), e("😍"), e("😎"), e("😭")),
                listOf(e("👍"), e("🙏"), e("❤️"), e("🔥"), e("🎉"), e("✨")),
                listOf(e("🤔"), e("👏"), e("💯"), e("😴"), e("🥳"), e("💀")),
                listOf(Key("⌨", "@main", 1.2f, "special"))
            )
        }
        val universal = if (panelId != null) UnifiedKeyboardStore.get(context, panelId) else KeyboardTemplates.forLanguage(Languages.active(context))
            ?: CustomKeyboardPanelStore.mainLayout(context)
        val universalRows = universal?.defaultLayer()?.rows
        if (universal != null && !universalRows.isNullOrEmpty()) {
            activePreset = "UNIVERSAL"
            val universalLayer = universal.defaultLayer()
            return universalRows.mapIndexed { rowIndex, row ->
                row.map { item ->
                    val encoded = LegacyKeyOutputCodec.encode(item.output)
                    val action = encoded.startsWith("@") || encoded.startsWith("pc:") ||
                        encoded.startsWith("pcmode:") || encoded in setOf("ctrl", "alt", "meta")
                    Key(
                        label = item.label,
                        value = encoded,
                        weight = item.widthWeight,
                        kind = if (action) "special" else "normal",
                        heightScale = item.heightWeight.coerceIn(0.7f, 1.4f),
                        directionalOutputs = item.directionalOutputs.mapKeys { it.key.wireName }
                            .mapValues { LegacyKeyOutputCodec.encode(it.value) },
                        directionalEnabled = item.directionalEnabled,
                        longPressOutput = item.longPressOutput?.let(LegacyKeyOutputCodec::encode),
                        repeatEnabled = item.repeatPolicy != KeyRepeatPolicy.NEVER ||
                            encoded.lowercase() in setOf(
                                "@space", "@backspace", "@enter", "@tab", "@delete",
                                "pc:dpad_left", "pc:dpad_right", "pc:dpad_up", "pc:dpad_down",
                                "pc:home", "pc:move_end", "pc:page_up", "pc:page_down",
                                "pc:forward_del", "pc:backslash", "\\"
                            ),
                        mainLabelSizeSp = universal.mainLabelSizeSp,
                        cornerLabelSizeSp = universal.cornerLabelSizeSp,
                        directionalLabelGapDp = universal.directionalLabelGapDp,
                        keyColor = universal.keyColor,
                        mainLabelColor = universal.mainLabelColor,
                        cornerLabelColor = universal.cornerLabelColor,
                        rowWidthScale = universalLayer?.rowWidth(rowIndex) ?: 1f,
                        rowHeightScale = universalLayer?.rowHeight(rowIndex) ?: 1f
                    )
                }
            }
        }

        val layout = LayoutStore.getActive(context)
        activePreset = layout.preset
        if (layout.preset == "PC Full") {
            fun key(label: String, value: String = label, weight: Float = 1f, kind: String = "normal") =
                Key(label, value, weight, kind)
            val pc = PcKeyboardStore.load(context)
            if (pc.activeMode == "FULL") {
                val custom = PcCustomLayoutStore.active(context)
                if (custom != null) {
                    val modeKeys = listOf(
                        key("FULL", "pcmode:FULL", kind = "special"),
                        key("NUM", "pcmode:NUMERIC", kind = "special"),
                        key("NAV", "pcmode:NAVIGATION", kind = "special"),
                        key("FN", "pcmode:FUNCTION", kind = "special")
                    )
                    return listOf(modeKeys) + custom.rows.map { row ->
                        row.map { item ->
                            val special = item.output in setOf("ctrl", "alt", "meta", "shift", "space", "enter", "backspace", "symbols") ||
                                item.output.startsWith("pc:")
                            Key(item.label, item.output, item.weight, if (special) "special" else "normal")
                        }
                    }
                }
            }
            val rows = mutableListOf<List<Key>>()
            rows += listOf(
                key("FULL", "pcmode:FULL", kind = "special"),
                key("NUM", "pcmode:NUMERIC", kind = "special"),
                key("NAV", "pcmode:NAVIGATION", kind = "special"),
                key("FN", "pcmode:FUNCTION", kind = "special")
            )
            when (pc.activeMode) {
                "NUMERIC" -> {
                    rows += listOf(key("Num", "pc:NUM"), key("/", "pc:NUM_DIV"), key("*", "pc:NUM_MUL"), key("-", "pc:NUM_SUB"))
                    rows += listOf(key("7", "pc:NUM7"), key("8", "pc:NUM8"), key("9", "pc:NUM9"), key("+", "pc:NUM_ADD"))
                    rows += listOf(key("4", "pc:NUM4"), key("5", "pc:NUM5"), key("6", "pc:NUM6"), key("Enter", "pc:NUM_ENTER"))
                    rows += listOf(key("1", "pc:NUM1"), key("2", "pc:NUM2"), key("3", "pc:NUM3"), key("⌫", "backspace", kind = "special"))
                    rows += listOf(key("0", "pc:NUM0", 2f), key(".", "pc:NUM_DOT"), key("=", "pc:NUM_EQUALS"))
                }
                "NAVIGATION" -> {
                    rows += listOf(key("Ins", "pc:INSERT"), key("Home", "pc:HOME"), key("PgUp", "pc:PAGE_UP"), key("Del", "pc:FORWARD_DEL"))
                    rows += listOf(key("End", "pc:MOVE_END"), key("PgDn", "pc:PAGE_DOWN"), key("PrtSc", "pc:SYSRQ"), key("Menu", "pc:MENU"))
                    rows += listOf(key("←", "pc:DPAD_LEFT"), key("↑", "pc:DPAD_UP"), key("↓", "pc:DPAD_DOWN"), key("→", "pc:DPAD_RIGHT"))
                    rows += listOf(key("ScrLk", "pc:SCROLL_LOCK"), key("Pause", "pc:BREAK"), key("Tab", "pc:TAB"), key("Esc", "pc:ESC"))
                }
                "FUNCTION" -> {
                    rows += listOf(key("Esc", "pc:ESC"), key("F1", "pc:F1"), key("F2", "pc:F2"), key("F3", "pc:F3"))
                    rows += listOf(key("F4", "pc:F4"), key("F5", "pc:F5"), key("F6", "pc:F6"), key("F7", "pc:F7"))
                    rows += listOf(key("F8", "pc:F8"), key("F9", "pc:F9"), key("F10", "pc:F10"), key("F11", "pc:F11"))
                    rows += listOf(key("F12", "pc:F12"), key("PrtSc", "pc:SYSRQ"), key("ScrLk", "pc:SCROLL_LOCK"), key("Pause", "pc:BREAK"))
                }
                else -> {
                    if (pc.showFunctionRow) {
                        rows += listOf(
                            key("Esc", "pc:ESC"), key("F1", "pc:F1"), key("F2", "pc:F2"), key("F3", "pc:F3"),
                            key("F4", "pc:F4"), key("F5", "pc:F5"), key("F6", "pc:F6"), key("F7", "pc:F7"),
                            key("F8", "pc:F8"), key("F9", "pc:F9"), key("F10", "pc:F10"), key("F11", "pc:F11"), key("F12", "pc:F12")
                        )
                    }
                    rows += listOf(
                        listOf(key("`", "`"), key("1"), key("2"), key("3"), key("4"), key("5"), key("6"), key("7"), key("8"), key("9"), key("0"), key("-", "-"), key("=", "="), key("⌫", "backspace", 1.8f, "special")),
                        listOf(key("Tab", "pc:TAB", 1.5f, "special"), key("Q"), key("W"), key("E"), key("R"), key("T"), key("Y"), key("U"), key("I"), key("O"), key("P"), key("[", "["), key("]", "]"), key("\\", "\\", 1.5f)),
                        listOf(key("Caps", "pc:CAPS", 1.7f, "special"), key("A"), key("S"), key("D"), key("F"), key("G"), key("H"), key("J"), key("K"), key("L"), key(";", ";"), key("'", "'"), key("Enter", "enter", 1.8f, "special")),
                        listOf(key("Shift", "shift", 1.8f, "special"), key("Z"), key("X"), key("C"), key("V"), key("B"), key("N"), key("M"), key(",", ","), key(".", "."), key("/", "/"), key("Shift", "shift", 1.8f, "special")),
                        listOf(key("Ctrl", "ctrl", 1.4f, "special"), key("Win", "meta", 1.2f, "special"), key("Alt", "alt", 1.2f, "special"), key("Space", "space", 5f, "special"), key("AltGr", "pc:ALT_RIGHT", 1.2f, "special"), key("Menu", "pc:MENU", 1.2f, "special"), key("Ctrl", "ctrl", 1.4f, "special"))
                    )
                    if (pc.showNavigationCluster) rows += listOf(
                        listOf(key("Ins", "pc:INSERT"), key("Home", "pc:HOME"), key("PgUp", "pc:PAGE_UP"), key("Del", "pc:FORWARD_DEL"), key("End", "pc:MOVE_END"), key("PgDn", "pc:PAGE_DOWN"), key("←", "pc:DPAD_LEFT"), key("↑", "pc:DPAD_UP"), key("↓", "pc:DPAD_DOWN"), key("→", "pc:DPAD_RIGHT")),
                        listOf(key("PrtSc", "pc:SYSRQ"), key("ScrLk", "pc:SCROLL_LOCK"), key("Pause", "pc:BREAK"))
                    )
                    if (pc.showNumpad) rows += listOf(
                        listOf(key("Num", "pc:NUM"), key("/", "pc:NUM_DIV"), key("*", "pc:NUM_MUL"), key("-", "pc:NUM_SUB")),
                        listOf(key("7", "pc:NUM7"), key("8", "pc:NUM8"), key("9", "pc:NUM9"), key("+", "pc:NUM_ADD"), key("4", "pc:NUM4"), key("5", "pc:NUM5"), key("6", "pc:NUM6"), key("1", "pc:NUM1"), key("2", "pc:NUM2"), key("3", "pc:NUM3"), key("0", "pc:NUM0", 2f), key(".", "pc:NUM_DOT"))
                    )
                }
            }
            return rows
        }
        val rows = AdvancedKeyStore.get(context, layout).rows.map { row ->
            row.map { editable ->
                val actionValue = when (editable.behavior) {
                    KeyBehavior.CHARACTER -> editable.output
                    KeyBehavior.SPACE -> "space"
                    KeyBehavior.BACKSPACE -> "backspace"
                    KeyBehavior.ENTER -> "enter"
                    KeyBehavior.SHIFT -> "shift"
                    KeyBehavior.SYMBOLS -> "symbols"
                    KeyBehavior.SWITCH_LAYOUT -> "switch_layout"
                }
                Key(
                    label = editable.label,
                    value = actionValue,
                    weight = editable.width,
                    kind = if (editable.behavior == KeyBehavior.CHARACTER) "normal" else "special",
                    heightScale = editable.height,
                    directionalOutputs = editable.directionalOutputs,
                    directionalEnabled = editable.directionalEnabled
                )
            }
        }.toMutableList()

        if (rows.isNotEmpty()) {
            val last = rows.last().toMutableList()
            if (rows.flatten().none { it.value == "shift" }) {
                last.add(0, Key("⇧", "shift", 1.2f, "special"))
            }
            if (rows.flatten().none { it.value == "backspace" }) {
                last.add(Key("⌫", "backspace", 1.2f, "special"))
            }
            rows[rows.lastIndex] = last
        }
        return rows
    }

    fun showMainPanel() {
        activePanelId = CustomKeyboardPanelStore.defaultPanelId(context)
        symbols = false
        shifted = false
        requestLayout()
        invalidate()
    }

    fun refreshKeyboard() {
        activePreset = LayoutStore.getActive(context).preset
        refreshFeedbackConfig()
        requestLayout()
        invalidate()
    }

    override fun onDetachedFromWindow() {
        cancelRepeat()
        cancelKeyLongPress()
        pressAnimator?.cancel()
        pressAnimator = null
        toneGenerator?.release()
        toneGenerator = null
        toneGeneratorVolume = null
        draggingFloatingHandle = false
        themeBackgroundBitmap?.recycle()
        themeBackgroundBitmap = null
        loadedThemeImageUri = null
        super.onDetachedFromWindow()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        activePreset = LayoutStore.getActive(context).preset
        val pcMode = if (activePreset == "PC Full") PcKeyboardStore.load(context).activeMode else "FULL"
        val desiredHeight = (FloatingKeyboardStore.keyboardHeightDp(context, floatingMode) *
            KeyboardSizeStore.load(context).height *
            resources.displayMetrics.density).toInt()
        setMeasuredDimension(width, resolveSize(desiredHeight, heightMeasureSpec))
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val theme = themeConfig
        bg.color = theme.backgroundColor
        keyPaint.color = theme.keyColor
        accentPaint.color = theme.accentColor
        textPaint.color = theme.textColor
        smallPaint.color = theme.secondaryTextColor

        val density = resources.displayMetrics.density
        if (theme.backgroundImageUri.isNotBlank()) {
            if (loadedThemeImageUri != theme.backgroundImageUri) {
                themeBackgroundBitmap?.recycle()
                themeBackgroundBitmap = runCatching {
                    context.contentResolver.openInputStream(Uri.parse(theme.backgroundImageUri))?.use {
                        BitmapFactory.decodeStream(it)
                    }
                }.getOrNull()
                loadedThemeImageUri = theme.backgroundImageUri
            }
            val image = themeBackgroundBitmap
            if (image != null && !image.isRecycled) {
                canvas.drawBitmap(image, null, Rect(0, 0, width, height), bg)
                bg.color = theme.backgroundColor
                bg.alpha = 115
                canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bg)
                bg.alpha = 255
            } else {
                canvas.drawColor(theme.backgroundColor)
            }
        } else if (theme.gradientEnabled) {
            val stops = (theme.gradientColors.takeIf { it.size >= 2 }
                ?: listOf(theme.backgroundColor, theme.gradientEndColor)).take(8)
            val radians = Math.toRadians(theme.gradientAngle.toDouble())
            val dx = (kotlin.math.sin(radians) * width * 0.5).toFloat()
            val dy = (kotlin.math.cos(radians) * height * 0.5).toFloat()
            bg.shader = LinearGradient(
                width / 2f - dx, height / 2f - dy, width / 2f + dx, height / 2f + dy,
                stops.toIntArray(), null, Shader.TileMode.CLAMP
            )
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bg)
            bg.shader = null
        } else {
            canvas.drawColor(theme.backgroundColor)
        }

        val gap = theme.keySpacingDp * density
        val pad = 5f * density
        val top = (if (floatingMode) 76f else 48f) * density

        val suggestionRects = mutableListOf<Pair<RectF, String>>()
        val barTop = (if (floatingMode) 34f else 5f) * density
        val barBottom = (if (floatingMode) 71f else 42f) * density
        val clipboardRect = RectF(4f * density, barTop, 44f * density, barBottom)
        clipboardButtonBounds = clipboardRect
        val clipboardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (clipboardButtonPressed) theme.accentColor else theme.keyColor
        }
        canvas.drawRoundRect(clipboardRect, 9f * density, 9f * density, clipboardPaint)
        if (floatingMode) {
            val handle = RectF(width * 0.38f, 5f * density, width * 0.62f, 25f * density)
            val handlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = theme.secondaryTextColor }
            canvas.drawRoundRect(handle, 10f * density, 10f * density, handlePaint)
            val hint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = theme.textColor; textAlign = Paint.Align.CENTER; textSize = 9f * density
            }
            canvas.drawText("DRAG TO MOVE", width / 2f, 19f * density, hint)
        }
        val clipboardText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.textColor
            textAlign = Paint.Align.CENTER
            textSize = 21f * density
            typeface = android.graphics.Typeface.DEFAULT_BOLD
        }
        val clipboardBaseline = clipboardRect.centerY() - (clipboardText.ascent() + clipboardText.descent()) / 2f
        canvas.drawText("▣", clipboardRect.centerX(), clipboardBaseline, clipboardText)
        if (suggestions.isNotEmpty()) {
            val left = 48f * density
            val slotWidth = (width.toFloat() - left) / suggestions.size
            suggestions.forEachIndexed { index, word ->
                val rect = RectF(
                    left + index * slotWidth + 3f * density,
                    barTop,
                    left + (index + 1) * slotWidth - 3f * density,
                    barBottom
                )
                val suggestionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = theme.suggestionBackgroundColor.takeIf { it != 0 } ?: theme.keyColor
                }
                canvas.drawRoundRect(rect, 9f * density, 9f * density, suggestionPaint)
                val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = theme.suggestionTextColor.takeIf { it != 0 } ?: theme.textColor
                    textAlign = Paint.Align.CENTER
                    textSize = 15f * density
                    typeface = android.graphics.Typeface.DEFAULT_BOLD
                }
                val baseline = rect.centerY() - (labelPaint.ascent() + labelPaint.descent()) / 2f
                canvas.drawText(word.take(18), rect.centerX(), baseline, labelPaint)
                suggestionRects += rect to word
            }
        }
        suggestionBoxes = suggestionRects
        val boxes = mutableListOf<Pair<RectF, Key>>()

        val normalRows = letterRows()
        val activeRows = if (!symbols) normalRows else listOf(
            "1234567890".map { Key(it.toString(), it.toString()) },
            listOf(
                Key("@", "@"), Key("#", "#"), Key("$", "$"), Key("%", "%"),
                Key("&", "&"), Key("-", "-"), Key("+", "+"),
                Key("(", "("), Key(")", ")")
            ),
            listOf(Key("=\\<", "symbols", 1.25f, "special")) +
                listOf(
                    Key("*", "*"), Key("\"", "\""), Key("'", "'"),
                    Key(":", ":"), Key(";", ";"), Key("!", "!"), Key("?", "?")
                ) + listOf(Key("⌫", "backspace", 1.25f, "special"))
        )

        val isPcFull = activePreset == "PC Full"
        // PC Full uses the entire keyboard surface for its physical-key rows.
        // Other layouts keep their normal bottom action row.
        val pcConfig = if (isPcFull) PcKeyboardStore.load(context) else PcKeyboardConfig()
        val defaultRowHeight = (height - top - 10f * density) /
            (activeRows.size + if (isPcFull || activePreset == "UNIVERSAL") 0.2f else 1.25f) *
            (if (isPcFull) pcConfig.keySizePercent / 100f else 1f)
        val splitConfig = SplitKeyboardStore.load(context)
        val universalHeightTotal = activeRows.sumOf { (it.firstOrNull()?.rowHeightScale ?: 1f).toDouble() }.toFloat().coerceAtLeast(0.01f)
        val universalAvailableHeight = height - top - 10f * density - gap * (activeRows.size - 1).coerceAtLeast(0)
        var currentRowTop = top
        activeRows.forEachIndexed { rowIndex, keys ->
            val rowHeight = if (activePreset == "UNIVERSAL") {
                universalAvailableHeight * (keys.firstOrNull()?.rowHeightScale ?: 1f) / universalHeightTotal
            } else defaultRowHeight
            val centerGap = keys.sumOf { it.gapBefore.toDouble() }.toFloat() * density
            val totalWeight = keys.sumOf { it.weight.toDouble() }.toFloat().coerceAtLeast(0.01f)
            val fullAvailable = width - 2 * pad - gap * (keys.size - 1) - centerGap
            val rowWidthScale = (keys.firstOrNull()?.rowWidthScale ?: 1f).coerceIn(0.5f, 1.5f)
            val available = fullAvailable * rowWidthScale
            var x = pad + (fullAvailable - available) / 2f
            if (rowIndex == 1 && activePreset in setOf("QWERTY", "PC Extended") && !symbols) {
                x += 10f * density
            }

            keys.forEach { key ->
                x += key.gapBefore * density
                val w = available * key.weight / totalWeight
                val rowTop = currentRowTop
                val keyHeight = rowHeight * key.heightScale.coerceIn(0.7f, 1.4f)
                val rect = RectF(
                    x,
                    rowTop + (rowHeight - keyHeight) / 2f,
                    x + w,
                    rowTop + (rowHeight + keyHeight) / 2f
                )

                val accent = key.value == "pcmode:${pcConfig.activeMode}" ||
                    key.value in listOf("enter", "shift", "backspace", "symbols") ||
                    (key.value == "ctrl" && ctrlLatched) ||
                    (key.value == "alt" && altLatched) ||
                    (key.value == "meta" && metaLatched)
                val keyRadius = theme.cornerRadiusDp * density
                val animating = animationConfig.enabled && animationKey?.value == key.value && animationKey?.kind == key.kind
                val progress = if (animating) pressProgress else 0f
                val drawRect = RectF(rect)
                if (animating && animationConfig.style == KeyPressAnimationStyle.SCALE) {
                    val scale = 1f - 0.10f * animationConfig.intensity * progress
                    val halfW = drawRect.width() * scale / 2f
                    val halfH = drawRect.height() * scale / 2f
                    drawRect.set(drawRect.centerX()-halfW,drawRect.centerY()-halfH,drawRect.centerX()+halfW,drawRect.centerY()+halfH)
                }
                if (animating && animationConfig.style == KeyPressAnimationStyle.GLOW && progress > 0f) {
                    keyGlowPaint.apply {
                        color = theme.accentColor
                        alpha = (110 * animationConfig.intensity * progress).toInt().coerceIn(0, 120)
                        style = Paint.Style.FILL
                    }
                    keyEffectRect.set(rect)
                    keyEffectRect.inset(-3f * density, -3f * density)
                    canvas.drawRoundRect(keyEffectRect, keyRadius + 4f * density, keyRadius + 4f * density, keyGlowPaint)
                }
                if (animating && animationConfig.style == KeyPressAnimationStyle.RIPPLE && progress > 0f) {
                    keyRipplePaint.apply {
                        color = theme.textColor
                        alpha = (95 * animationConfig.intensity * progress).toInt().coerceIn(0, 100)
                        style = Paint.Style.STROKE
                        strokeWidth = 2f * density
                    }
                    keyEffectRect.set(rect)
                    keyEffectRect.inset(-2f * density * progress, -2f * density * progress)
                    canvas.drawRoundRect(keyEffectRect, keyRadius, keyRadius, keyRipplePaint)
                }
                val isFunctionKey = key.value.startsWith("pc:") || key.value.startsWith("pcmode:") ||
                    key.value in listOf("ctrl", "alt", "meta", "tab", "escape", "delete")
                val configuredKeyColor = when {
                    accent && theme.specialKeyColor != 0 -> theme.specialKeyColor
                    isFunctionKey && theme.functionKeyColor != 0 -> theme.functionKeyColor
                    else -> key.keyColor ?: theme.keyColor
                }
                val normalFill = keyFillPaint.apply {
                    set(keyPaint)
                    color = configuredKeyColor
                    shader = null
                }
                if (theme.keyShadowEnabled) {
                    keyShadowPaint.apply {
                        color = theme.keyShadowColor
                        style = Paint.Style.FILL
                        alpha = 255
                    }
                    keyShadowRect.set(drawRect)
                    keyShadowRect.offset(0f, 2f * density)
                    canvas.drawRoundRect(keyShadowRect, keyRadius, keyRadius, keyShadowPaint)
                }
                if (theme.keyGradientEnabled && theme.keyGradientEndColor != 0) {
                    normalFill.shader = LinearGradient(
                        drawRect.left, drawRect.top, drawRect.left, drawRect.bottom,
                        configuredKeyColor, theme.keyGradientEndColor, Shader.TileMode.CLAMP
                    )
                }
                if (animating && theme.pressedKeyColor != 0 && progress > 0f) {
                    keyFillPaint.apply {
                        color = theme.pressedKeyColor
                        shader = null
                        style = Paint.Style.FILL
                        alpha = 255
                    }
                    canvas.drawRoundRect(drawRect, keyRadius, keyRadius, keyFillPaint)
                } else {
                    canvas.drawRoundRect(drawRect, keyRadius, keyRadius, if (accent && theme.specialKeyColor == 0) accentPaint else normalFill)
                }
                normalFill.shader = null
                if (theme.borderWidthDp > 0f) {
                    keyBorderPaint.apply {
                        color = theme.borderColor.takeIf { it != 0 } ?: theme.secondaryTextColor
                        style = Paint.Style.STROKE
                        strokeWidth = theme.borderWidthDp * density
                        alpha = 255
                    }
                    canvas.drawRoundRect(rect, keyRadius, keyRadius, keyBorderPaint)
                }

                val label = if (
                    key.value.length == 1 &&
                    key.value[0].isLetter() &&
                    shifted
                ) key.value.uppercase() else displayKeyLabel(key)

                // // Larger center legend with smaller alternate labels in a fixed 3x3 grid.
                val hasCornerActions = key.kind == "normal" && key.directionalEnabled &&
                    key.directionalOutputs.values.any { it.isNotBlank() }
                if (hasCornerActions && swipeConfig.showDirectionalHints) {
                    val centerLabel = if (key.value.length == 1 && key.value[0].isLetter() && shifted) key.value.uppercase() else displayKeyLabel(key)
                    cornerCenterPaint.apply {
                        color = key.mainLabelColor ?: theme.textColor
                        textSize = (key.mainLabelSizeSp * density).coerceAtMost(rect.height() * 0.48f)
                    }
                    cornerLabelPaint.apply {
                        color = key.cornerLabelColor ?: theme.secondaryTextColor
                        textSize = (key.cornerLabelSizeSp * density).coerceAtMost(rect.height() * 0.22f)
                    }
                    val centerBaseline = rect.centerY() - (cornerCenterPaint.ascent() + cornerCenterPaint.descent()) / 2f
                    canvas.drawText(centerLabel.take(2), rect.centerX(), centerBaseline, cornerCenterPaint)
                    val labelGap = key.directionalLabelGapDp * density
                    val xInset = (rect.width() / 6f - labelGap).coerceAtLeast(4f * density)
                    val yInset = (rect.height() / 6f - labelGap).coerceAtLeast(4f * density)
                    val cornerFontOffset = (cornerLabelPaint.ascent() + cornerLabelPaint.descent()) / 2f
                    val topBase = rect.top + yInset - cornerFontOffset
                    val sideBase = rect.centerY() - cornerFontOffset
                    val bottomBase = rect.bottom - yInset - cornerFontOffset
                    val positions = mapOf(
                        "up_left" to (rect.left + xInset to topBase), "up" to (rect.centerX() to topBase),
                        "up_right" to (rect.right - xInset to topBase), "left" to (rect.left + xInset to sideBase),
                        "right" to (rect.right - xInset to sideBase), "down_left" to (rect.left + xInset to bottomBase),
                        "down" to (rect.centerX() to bottomBase), "down_right" to (rect.right - xInset to bottomBase)
                    )
                    positions.forEach { (direction, position) ->
                        val output = key.directionalOutputs[direction].orEmpty()
                        if (output.isNotBlank()) {
                            val legend = when (output) {
                                "@space" -> "␣"; "@backspace" -> "⌫"; "@enter" -> "↵"; "@shift" -> "⇧"
                                "@symbols" -> "☷"; "@switch_layout" -> "⇄"; "@tab" -> "⇥"
                                "@select_all" -> "ALL"; "@copy" -> "COPY"; "@paste" -> "PASTE"
                                else -> output.take(3)
                            }
                            canvas.drawText(legend, position.first, position.second, cornerLabelPaint)
                        }
                    }
                } else {
                    val paint = if (label.length > 2) smallPaint else textPaint
                    paint.textSize = if (isPcFull) {
                        if (label.length > 3 || pcConfig.compactLabels) minOf(11f * density, rowHeight * 0.34f)
                        else minOf(15f * density, rowHeight * 0.44f)
                    } else when { label.length > 3 -> 25f * density; label.length > 1 -> 31f * density; else -> 40f * density }
                    val baseline = rect.centerY() - (paint.ascent() + paint.descent()) / 2
                    canvas.drawText(label, rect.centerX(), baseline, paint)
                }
                boxes += rect to key
                x += w + gap
            }
            currentRowTop += rowHeight + gap
        }

        val bottomY = currentRowTop
        val bottomKeys = if (isPcFull || activePreset == "UNIVERSAL") emptyList() else if (splitConfig.enabled) listOf(
            Key(if (symbols) "ABC" else "?123", "symbols", 1.2f, "special"),
            Key(",", ",", 0.8f),
            Key("space", "space", 2.3f),
            Key("space", "space", 2.3f),
            Key(".", ".", 0.8f),
            Key("↵", "enter", 1.2f, "special")
        ) else listOf(
            Key(if (symbols) "ABC" else "?123", "symbols", 1.2f, "special"),
            Key(",", ",", 0.8f),
            Key("English (US)", "space", 4.6f),
            Key(".", ".", 0.8f),
            Key("↵", "enter", 1.2f, "special")
        )

        val totalWeight = bottomKeys.sumOf { it.weight.toDouble() }.toFloat()
        val bottomGap = splitConfig.centerGapDp * density
        val halfWidth = (width - 2 * pad - bottomGap) / 2f
        val leftCount = if (splitConfig.enabled) 3 else bottomKeys.size
        val leftWeight = bottomKeys.take(leftCount).sumOf { it.weight.toDouble() }.toFloat()
        val rightWeight = bottomKeys.drop(leftCount).sumOf { it.weight.toDouble() }.toFloat()
        val leftAvailable = if (splitConfig.enabled) halfWidth - gap * (leftCount - 1) else width - 2 * pad - gap * (bottomKeys.size - 1)
        val rightAvailable = halfWidth - gap * (bottomKeys.size - leftCount - 1)
        var leftX = pad
        var rightX = pad + halfWidth + bottomGap

        bottomKeys.forEachIndexed { index, key ->
            val leftSide = !splitConfig.enabled || index < leftCount
            val w = if (splitConfig.enabled) {
                if (leftSide) leftAvailable * key.weight / leftWeight
                else rightAvailable * key.weight / rightWeight
            } else leftAvailable * key.weight / totalWeight
            val x = if (leftSide) leftX else rightX
            val rect = RectF(x, bottomY, x + w, height - 7f * density)
            val accent = key.value == "enter" || key.value == "symbols"

            val keyRadius = theme.cornerRadiusDp * density
            canvas.drawRoundRect(rect, keyRadius, keyRadius, if (accent) accentPaint else keyPaint)
            if (theme.borderWidthDp > 0f) {
                keyBorderPaint.apply {
                    color = theme.borderColor.takeIf { it != 0 } ?: theme.secondaryTextColor
                    style = Paint.Style.STROKE
                    strokeWidth = theme.borderWidthDp * density
                    alpha = 255
                }
                canvas.drawRoundRect(rect, keyRadius, keyRadius, keyBorderPaint)
            }
            val paint = if (key.label.length > 3) smallPaint else textPaint
            paint.textSize = if (isPcFull) minOf(12f * density, rect.height() * 0.42f)
                else if (key.label.length > 3) 23f * density else 32f * density
            val baseline = rect.centerY() - (paint.ascent() + paint.descent()) / 2
            canvas.drawText(displayKeyLabel(key), rect.centerX(), baseline, paint)
            boxes += rect to key
            if (leftSide) leftX = rect.right + gap else rightX = rect.right + gap
        }

        hitBoxes = boxes

        // Live glide visualization: draw the finger trail above the keys so
        // users can see exactly which route the keyboard is tracking.
        if (swipeConfig.glideTypingEnabled && glideRecognized && glidePath.size >= 2 && glidePoints.isNotEmpty()) {
            val densityForTrail = resources.displayMetrics.density
            val trailPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = theme.accentColor
                style = Paint.Style.STROKE
                strokeWidth = 5f * densityForTrail
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
                alpha = 235
            }
            val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = theme.accentColor
                style = Paint.Style.STROKE
                strokeWidth = 12f * densityForTrail
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
                alpha = 65
            }
            if (glidePoints.size > 1) {
                val trail = android.graphics.Path().apply {
                    moveTo(glidePoints.first().x, glidePoints.first().y)
                    glidePoints.drop(1).forEach { lineTo(it.x, it.y) }
                }
                canvas.drawPath(trail, glowPaint)
                canvas.drawPath(trail, trailPaint)
            }
            val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = theme.textColor
                style = Paint.Style.FILL
            }
            glidePoints.forEachIndexed { index, point ->
                canvas.drawCircle(point.x, point.y, (if (index == glidePoints.lastIndex) 7f else 4f) * densityForTrail, dotPaint)
            }
            val pathLabel = glidePath.joinToString("").take(22)
            if (pathLabel.isNotEmpty()) {
                val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = theme.textColor
                    textAlign = Paint.Align.CENTER
                    textSize = 14f * densityForTrail
                    typeface = android.graphics.Typeface.DEFAULT_BOLD
                    setShadowLayer(4f * densityForTrail, 0f, 1f * densityForTrail, 0xCC000000.toInt())
                }
                val labelY = (glidePoints.first().y - 22f * densityForTrail).coerceAtLeast(16f * densityForTrail)
                canvas.drawText(pathLabel, glidePoints.first().x, labelY, labelPaint)
            }
        }

        // Enlarged key preview appears above the key being held.
        val previewKey = popupKey
        val previewRect = popupBounds
        if (previewKey != null && previewRect != null) {
            val popupWidth = 62f * density
            val popupHeight = 66f * density
            val left = (previewRect.centerX() - popupWidth / 2f)
                .coerceIn(4f * density, width - popupWidth - 4f * density)
            val topPopup = (previewRect.top - popupHeight - 7f * density)
                .coerceAtLeast(3f * density)
            val popup = RectF(left, topPopup, left + popupWidth, topPopup + popupHeight)
            val popupPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = theme.accentColor }
            val popupText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = theme.textColor
                textAlign = Paint.Align.CENTER
                textSize = 34f * density
                typeface = android.graphics.Typeface.DEFAULT_BOLD
            }
            canvas.drawRoundRect(popup, 12f * density, 12f * density, popupPaint)
            val baseline = popup.centerY() - (popupText.ascent() + popupText.descent()) / 2f
            canvas.drawText(displayKeyLabel(previewKey).take(2), popup.centerX(), baseline, popupText)
        }

        if (swipeConfig.directionalPreviewEnabled && gestureRecognized &&
            activeDirectionalOutput != null && pressedKey != null
        ) {
            val activeBounds = hitBoxes.firstOrNull { it.second === pressedKey }?.first
            if (activeBounds != null) {
                val directionLabel = activeDirection?.name?.replace("_", " ") ?: "SWIPE"
                val actionLabel = when (activeDirectionalOutput) {
                    "@space" -> "SPACE"
                    "@backspace" -> "BACKSPACE"
                    "@enter" -> "ENTER"
                    "@shift" -> "SHIFT"
                    "@symbols" -> "SYMBOLS"
                    "@switch_layout" -> "NEXT LAYOUT"
                    "@tab" -> "TAB"
                    "@select_all" -> "SELECT ALL"
                    "@copy" -> "COPY"
                    "@paste" -> "PASTE"
                    else -> activeDirectionalOutput.orEmpty()
                }
                val previewPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = theme.keyColor
                }
                val previewText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = theme.textColor
                    textAlign = Paint.Align.CENTER
                    textSize = 13f * density
                    typeface = android.graphics.Typeface.DEFAULT_BOLD
                }
                val bubbleWidth = (actionLabel.length.coerceAtMost(16) * 9f + 38f) * density
                val bubbleHeight = 44f * density
                val left = (activeBounds.centerX() - bubbleWidth / 2f)
                    .coerceIn(4f * density, width - bubbleWidth - 4f * density)
                val topBubble = (activeBounds.top - bubbleHeight - 8f * density)
                    .coerceAtLeast(3f * density)
                val bubble = RectF(left, topBubble, left + bubbleWidth, topBubble + bubbleHeight)
                canvas.drawRoundRect(bubble, 12f * density, 12f * density, previewPaint)
                val baseline = bubble.centerY() - (previewText.ascent() + previewText.descent()) / 2f
                canvas.drawText(directionLabel + " · " + actionLabel, bubble.centerX(), baseline, previewText)
            }
        }
    }

    private fun resolveDirectionalOutput(key: Key, dx: Float, dy: Float): Pair<SwipeDirection, String?> {
        val direction = SwipeDirection.fromDelta(dx, dy, swipeConfig.diagonalRatio)
        val output = key.directionalOutputs[direction.storageKey]
            ?.takeIf { it.isNotBlank() && (it.startsWith("@") || it.none { ch -> ch.isISOControl() }) }
        return direction to output
    }

    private fun activateDirectionalOutput(key: Key, direction: SwipeDirection, output: String?) {
        val changed = direction != activeDirection || output != activeDirectionalOutput
        if (!changed) return

        cancelRepeat()
        activeDirection = direction
        activeDirectionalOutput = output
        repeatCount = 0
        if (swipeConfig.hapticFeedback) {
            performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP)
        }

        if (swipeConfig.continuousDirectionalEnabled && output != null) {
            performDirectionalAction(output)
            directionalActionDispatched = true
        }
        if (output != null && swipeConfig.directionalRepeatEnabled && canRepeatDirectionalAction(output)) {
            startDirectionalRepeat(output)
        }
        showPressPopup(null)
        invalidate()
    }

    // Avoid allocating glide samples for near-identical coordinates while
    // retaining the original path shape and all meaningful movement.
    private fun appendGlidePoint(x: Float, y: Float) {
        val last = glidePoints.lastOrNull()
        if (last == null) {
            glidePoints.add(PointF(x, y))
            return
        }
        val dx = x - last.x
        val dy = y - last.y
        if (dx * dx + dy * dy >= 4f) {
            glidePoints.add(PointF(x, y))
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val dragHandleHeight = 28f * resources.displayMetrics.density
        if (floatingMode && (draggingFloatingHandle ||
                (event.actionMasked == MotionEvent.ACTION_DOWN && event.y <= dragHandleHeight))) {
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    draggingFloatingHandle = true
                    lastDragX = event.rawX
                    lastDragY = event.rawY
                    parent?.requestDisallowInterceptTouchEvent(true)
                    return true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - lastDragX
                    val dy = event.rawY - lastDragY
                    lastDragX = event.rawX
                    lastDragY = event.rawY
                    onFloatingDrag(dx, dy)
                    return true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    draggingFloatingHandle = false
                    return true
                }
            }
        }
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = event.x
                downY = event.y
                downAt = android.os.SystemClock.uptimeMillis()
                clipboardButtonPressed = clipboardButtonBounds?.contains(event.x, event.y) == true
                pressedSuggestion = if (clipboardButtonPressed) null else suggestionBoxes.firstOrNull { it.first.contains(event.x, event.y) }?.second
                pressedKey = if (pressedSuggestion == null && !clipboardButtonPressed)
                    hitBoxes.firstOrNull { it.first.contains(event.x, event.y) }?.second else null
                repeatCount = 0
                directionalSegmentX = event.x
                directionalSegmentY = event.y
                directionalActionDispatched = false
                longPressTriggered = false
                cancelKeyLongPress()
                glidePath.clear()
                glidePoints.clear()
                glideRecognized = false
                if (swipeConfig.glideTypingEnabled && !symbols) {
                    pressedKey?.takeIf { it.kind == "normal" && it.value.length == 1 && it.value[0].isLetter() }
                        ?.let {
                            glidePath.add(it.value.lowercase())
                            glidePoints.add(PointF(event.x, event.y))
                        }
                }
                gestureRecognized = false
                activeDirection = null
                activeDirectionalOutput = null
                activeDirection = null
                refreshFeedbackConfig()
                showPressPopup(pressedKey)
                animateKeyPress(pressedKey, true)
                pressedKey?.let { key ->
                    if (canRepeat(key) && key.longPressOutput.isNullOrBlank()) startRepeat(key)
                    else startLongPress(key)
                }
                invalidate()
                return true
            }

            MotionEvent.ACTION_MOVE -> {
                val key = pressedKey
                // Keep glide and directional recognition candidates alive together.
                // A glide becomes authoritative only after crossing three distinct
                // letter keys; two letters alone are not enough to steal a directional swipe.
                val crossedKey = hitBoxes.firstOrNull { it.first.contains(event.x, event.y) }?.second
                val crossedLetter = crossedKey?.takeIf {
                    it.kind == "normal" && it.value.length == 1 && it.value[0].isLetter()
                }
                if (swipeConfig.glideTypingEnabled && glidePath.isNotEmpty() &&
                    !symbols && !gestureRecognized) {
                    for (i in 0 until event.historySize) {
                        appendGlidePoint(event.getHistoricalX(i), event.getHistoricalY(i))
                    }
                    appendGlidePoint(event.x, event.y)
                    val dx = event.x - downX
                    val dy = event.y - downY
                    val travel = kotlin.math.hypot(dx.toDouble(), dy.toDouble()).toFloat()
                    val glideStartThreshold = 18f * resources.displayMetrics.density
                    if (travel >= glideStartThreshold && crossedLetter != null) {
                        val letter = crossedLetter.value.lowercase()
                        if (glidePath.lastOrNull() != letter) {
                            glidePath.add(letter)
                            if (glidePath.size >= 3) {
                                glideRecognized = true
                                cancelRepeat()
                                cancelKeyLongPress()
                                showPressPopup(null)
                            }
                        }
                    }
                    if (glideRecognized) invalidate()
                }
                // While the finger is traversing a second letter, keep both
                // candidates pending. If it leaves the letter path before a third
                // distinct letter is reached, directional recognition takes over.
                val glideStillPlausible = !glideRecognized &&
                    swipeConfig.glideTypingEnabled && glidePath.size >= 2 &&
                    crossedLetter != null
                if (!glideRecognized && !glideStillPlausible &&
                    key != null && key.directionalEnabled && swipeConfig.enabled) {
                    val threshold = swipeConfig.minimumDistanceDp * resources.displayMetrics.density
                    val elapsed = android.os.SystemClock.uptimeMillis() - downAt

                    if (swipeConfig.continuousDirectionalEnabled) {
                        val totalDx = event.x - downX
                        val totalDy = event.y - downY
                        val totalDistance = kotlin.math.hypot(totalDx.toDouble(), totalDy.toDouble()).toFloat()

                        // The first direction is recognized relative to touch-down.
                        if (!gestureRecognized && elapsed <= swipeConfig.maximumGestureDurationMs &&
                            totalDistance >= threshold
                        ) {
                            cancelKeyLongPress()
                            gestureRecognized = true
                            cancelRepeat()
                            directionalSegmentX = downX
                            directionalSegmentY = downY
                        }

                        // After each direction fires, begin a fresh segment at the
                        // current point. This lets the user turn Up -> Right -> Down
                        // -> Left without lifting their finger.
                        if (gestureRecognized) {
                            val segmentDx = event.x - directionalSegmentX
                            val segmentDy = event.y - directionalSegmentY
                            val segmentDistance = kotlin.math.hypot(
                                segmentDx.toDouble(), segmentDy.toDouble()
                            ).toFloat()
                            if (segmentDistance >= threshold) {
                                val (direction, output) = resolveDirectionalOutput(key, segmentDx, segmentDy)
                                if (direction != activeDirection || output != activeDirectionalOutput) {
                                    activateDirectionalOutput(key, direction, output)
                                    directionalSegmentX = event.x
                                    directionalSegmentY = event.y
                                }
                            }
                        }
                    } else {
                        // Original single-direction swipe behavior remains available
                        // when continuous directional movement is switched off.
                        val dx = event.x - downX
                        val dy = event.y - downY
                        val distance = kotlin.math.hypot(dx.toDouble(), dy.toDouble()).toFloat()
                        if (!gestureRecognized && elapsed <= swipeConfig.maximumGestureDurationMs &&
                            distance >= threshold
                        ) {
                            cancelKeyLongPress()
                            gestureRecognized = true
                            cancelRepeat()
                        }
                        if (gestureRecognized) {
                            val (direction, output) = resolveDirectionalOutput(key, dx, dy)
                            activateDirectionalOutput(key, direction, output)
                        }
                    }
                }
                return true
            }

            MotionEvent.ACTION_UP -> {
                val key = pressedKey
                val suggestion = pressedSuggestion
                pressedSuggestion = null
                val openClipboard = clipboardButtonPressed &&
                    (clipboardButtonBounds?.contains(event.x, event.y) == true)
                clipboardButtonPressed = false
                if (openClipboard) {
                    dispatch(KeyboardAction.OpenClipboard)
                    invalidate()
                    performClick()
                    return true
                }
                if (suggestion != null) {
                    glidePath.clear()
                    glidePoints.clear()
                    glideRecognized = false
                    onSuggestionSelected(suggestion)
                    invalidate()
                    performClick()
                    return true
                }
                if (glideRecognized && glidePath.size >= 2) {
                    val path = glidePath.joinToString("")
                    if (glidePoints.isEmpty() ||
                        kotlin.math.hypot(
                            glidePoints.last().x - event.x,
                            glidePoints.last().y - event.y
                        ) > 1f
                    ) glidePoints.add(PointF(event.x, event.y))

                    val letterBoxes = hitBoxes.filter { (_, candidate) ->
                        candidate.kind == "normal" && candidate.value.length == 1 &&
                            candidate.value[0].isLetter()
                    }
                    val centers = letterBoxes.groupBy { it.second.value.lowercase()[0] }
                        .mapValues { (_, boxes) ->
                            boxes.first().let { (rect, _) -> rect.centerX() to rect.centerY() }
                        }
                    val keyWidth = letterBoxes.map { it.first.width() }.average().toFloat()
                    val x = FloatArray(glidePoints.size) { glidePoints[it].x }
                    val y = FloatArray(glidePoints.size) { glidePoints[it].y }

                    cancelRepeat()
                    pressedKey = null
                    glidePath.clear()
                    glidePoints.clear()
                    glideRecognized = false
                    gestureRecognized = false
                    activeDirectionalOutput = null
                    showPressPopup(null)
                    playKeyFeedback()
                    val spatial = if (centers.size >= 8 && keyWidth > 0f) {
                        SmartTypingEngine.decodeGlidePath(context, x, y, centers, keyWidth)
                    } else emptyList()
                    dispatch(KeyboardAction.GlideCandidates(
                        spatial.ifEmpty { SmartTypingEngine.decodeGlidePath(context, path) }
                    ))
                    invalidate()
                    performClick()
                    return true
                }
                // A tap is never a glide. Clear its candidate path before
                // processing the normal key/directional gesture.
                glidePath.clear()
                glidePoints.clear()
                glideRecognized = false
                animateKeyPress(key, false)
                cancelKeyLongPress()
                val now = android.os.SystemClock.uptimeMillis()
                val elapsed = now - downAt
                val repeated = repeatCount > 0
                val wasGesture = gestureRecognized
                val wasLongPress = longPressTriggered

                // Handle a very quick flick even if Android did not deliver a MOVE
                // event at the exact recognition threshold.
                if (!wasGesture && key != null && key.directionalEnabled &&
                    swipeConfig.enabled && elapsed <= swipeConfig.maximumGestureDurationMs
                ) {
                    val dx = event.x - downX
                    val dy = event.y - downY
                    val distance = kotlin.math.hypot(dx.toDouble(), dy.toDouble()).toFloat()
                    val threshold = swipeConfig.minimumDistanceDp * resources.displayMetrics.density
                    if (distance >= threshold) {
                        gestureRecognized = true
                        val (direction, output) = resolveDirectionalOutput(key, dx, dy)
                        activeDirection = direction
                        activeDirectionalOutput = output
                    }
                }

                val finalGesture = gestureRecognized
                val finalOutput = activeDirectionalOutput
                cancelRepeat()
                pressedKey = null
                pressedSuggestion = null
                gestureRecognized = false
                activeDirection = null
                activeDirectionalOutput = null
                activeDirection = null
                showPressPopup(null)
                invalidate()

                if (key != null) {
                    if (wasLongPress) {
                        performClick()
                        return true
                    }
                    if (finalGesture) {
                        val output = finalOutput
                        if (output != null) {
                            if (swipeConfig.continuousDirectionalEnabled) {
                                if (!directionalActionDispatched) {
                                    performDirectionalAction(output)
                                    directionalActionDispatched = true
                                }
                            } else if (!repeated) {
                                // Legacy mode: dispatch the selected direction on release.
                                performDirectionalAction(output)
                            }
                        } else if (swipeConfig.fallbackToTapWhenUnassigned && !repeated &&
                            !directionalActionDispatched
                        ) {
                            sendKey(key)
                        }
                        performClick()
                        return true
                    }

                    if (!repeated) {
                        when (key.value) {
                            "shift" -> {
                                playKeyFeedback()
                                shifted = !shifted
                                invalidate()
                            }
                            "backspace" -> sendKey(key)
                            "enter" -> {
                                playKeyFeedback()
                                dispatch(KeyboardAction.Enter)
                            }
                            "space" -> sendKey(key)
                            "symbols" -> {
                                playKeyFeedback()
                                symbols = !symbols
                                invalidate()
                            }
                            "switch_layout" -> {
                                playKeyFeedback()
                                dispatch(KeyboardAction.SwitchLayout)
                                invalidate()
                            }
                            else -> sendKey(key)
                        }
                    }
                }
                performClick()
                return true
            }

            MotionEvent.ACTION_CANCEL -> {
                cancelRepeat()
                cancelKeyLongPress()
                longPressTriggered = false
                pressedKey = null
                pressedSuggestion = null
                clipboardButtonPressed = false
                glidePath.clear()
                glidePoints.clear()
                glideRecognized = false
                repeatCount = 0
                directionalActionDispatched = false
                gestureRecognized = false
                activeDirection = null
                activeDirectionalOutput = null
                showPressPopup(null)
                invalidate()
                return true
            }
        }
        return true
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }
}
