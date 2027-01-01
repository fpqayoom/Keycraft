package com.keycraft.keyboard

import android.inputmethodservice.InputMethodService
import android.view.View
import android.view.inputmethod.EditorInfo
import android.content.ClipboardManager
import android.os.Handler
import android.os.Looper

class KeyCraftImeService : InputMethodService() {
    private var keyboardView: KeyCraftKeyboardView? = null
    private var composingWord = ""
    private var composingStart = -1
    private var composingEnd = -1
    private var previousWords = ""
    private var undoOriginal: String? = null
    private var undoCorrected: String? = null
    private var clipboardPickerOpen = false
    private var inputSessionActive = false
    private var clipboardManager: ClipboardManager? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private val clipboardListener = ClipboardManager.OnPrimaryClipChangedListener {
        mainHandler.post { captureClipboardText() }
    }

    override fun onCreate() {
        super.onCreate()
        clipboardManager = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
        clipboardManager?.addPrimaryClipChangedListener(clipboardListener)
    }

    private fun isSensitiveEditor(): Boolean {
        val info = currentInputEditorInfo ?: return false
        val inputClass = info.inputType and android.text.InputType.TYPE_MASK_CLASS
        val variation = info.inputType and android.text.InputType.TYPE_MASK_VARIATION
        return (inputClass == android.text.InputType.TYPE_CLASS_TEXT && variation in setOf(
            android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD,
            android.text.InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD,
            android.text.InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD
        )) || (inputClass == android.text.InputType.TYPE_CLASS_NUMBER &&
            variation == android.text.InputType.TYPE_NUMBER_VARIATION_PASSWORD) ||
            (android.os.Build.VERSION.SDK_INT >= 26 &&
                info.imeOptions and EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING != 0)
    }

    private fun captureClipboardText() {
        // Clipboard monitoring is scoped to an active, non-sensitive editor.
        // Never collect general device clipboard changes while the IME is idle.
        val connection = currentInputConnection ?: return
        if (!inputSessionActive || !isInputViewShown() || currentInputEditorInfo == null || isSensitiveEditor()) return
        val clip = clipboardManager?.primaryClip ?: return
        if (clip.itemCount <= 0) return
        val text = runCatching { clip.getItemAt(0).coerceToText(this)?.toString() }.getOrNull() ?: return
        if (text.isBlank()) return

        // Copying or cutting text only updates clipboard history. It must
        // never insert anything into the focused editor automatically.
        ClipboardHistoryStore.add(this, text)
        updateSuggestions()
    }

    private fun pasteLatestClipboardText(
        connection: android.view.inputmethod.InputConnection
    ) {
        if (isSensitiveEditor()) return
        val systemClipboardText = runCatching {
            clipboardManager?.primaryClip?.let { clip ->
                if (clip.itemCount > 0) clip.getItemAt(0).coerceToText(this)?.toString()
                else null
            }
        }.getOrNull()?.takeIf { it.isNotBlank() }
        val historyText = ClipboardHistoryStore.items(this)
            .filterNot { it.isSnippet }
            .maxByOrNull { it.copiedAt }
            ?.text
        val text = systemClipboardText ?: historyText ?: return
        clipboardPickerOpen = false
        commitClipboardTextIfNeeded(connection, text)
    }

    private fun commitClipboardTextIfNeeded(
        connection: android.view.inputmethod.InputConnection,
        text: String
    ) {
        if (text.isBlank()) return
        val selected = runCatching { connection.getSelectedText(0)?.toString() }.getOrNull()
        if (selected == text) return

        if (composingWord.isNotEmpty()) finishCurrentWord()
        val committed = runCatching { connection.commitText(text, 1) }.getOrDefault(false)
        if (committed) {
            connection.finishComposingText()
            composingWord = ""
            composingStart = -1
            composingEnd = -1
            clipboardPickerOpen = false
            updateSuggestions()
        }
    }

    override fun onDestroy() {
        clipboardManager?.removePrimaryClipChangedListener(clipboardListener)
        clipboardManager = null
        super.onDestroy()
    }

    override fun onStartInput(attribute: EditorInfo?, restarting: Boolean) {
        super.onStartInput(attribute, restarting)
        inputSessionActive = true
        composingWord = ""
        composingStart = -1
        composingEnd = -1
        previousWords = ""
        clipboardPickerOpen = false
    }

    override fun onCreateInputView(): View {
        SmartTypingEngine.warmUp(this)
        val view = KeyCraftKeyboardView(this, { action -> handleAction(action) }, { word ->
            applySuggestion(word)
        }, { dx, dy -> moveFloatingWindow(dx, dy) }).also { keyboardView = it }
        return KeyboardFrame(this, view) { FloatingKeyboardStore.load(this).enabled }
    }

    private fun handleAction(action: KeyboardAction) {
        val connection = currentInputConnection ?: return
        if (action == KeyboardAction.Backspace && removeGlide(connection)) {
            updateSuggestions()
            return
        }
        glideWords = emptyList()
        when (action) {
            is KeyboardAction.Commit -> handleTypedText(action.text)
            KeyboardAction.OpenClipboard -> pasteLatestClipboardText(connection)
            is KeyboardAction.GlideCandidates -> commitGlide(connection, action.words)
            KeyboardAction.Backspace -> {
                if (composingWord.isNotEmpty()) {
                    composingWord = composingWord.dropLast(1)
                    if (composingWord.isEmpty()) {
                        connection.finishComposingText()
                        composingStart = -1
                        composingEnd = -1
                    } else {
                        connection.setComposingText(composingWord, 1)
                        syncComposingRange(connection)
                    }
                    updateSuggestions()
                } else {
                    val selected = connection.getSelectedText(0)
                    if (!selected.isNullOrEmpty()) connection.commitText("", 1)
                    else connection.deleteSurroundingText(1, 0)
                }
            }
            KeyboardAction.Enter -> {
                if (!finishCurrentWord()) connection.commitText("\n", 1)
            }
            KeyboardAction.SwitchLayout -> {
                finishCurrentWord()
                previousWords = ""
                if (Languages.next(this)) SmartTypingEngine.warmUp(this) else LayoutStore.activateNext(this)
                keyboardView?.refreshKeyboard()
                updateSuggestions()
            }
            KeyboardAction.Tab -> {
                if (!finishCurrentWord()) connection.commitText("\t", 1)
            }
            KeyboardAction.SelectAll -> connection.performContextMenuAction(android.R.id.selectAll)
            KeyboardAction.Copy -> copySelection(connection)
            KeyboardAction.Paste -> pasteLatestClipboardText(connection)
            is KeyboardAction.ContextAction -> {
                finishCurrentWord()
                connection.performContextMenuAction(action.actionId)
                updateSuggestions()
            }
            is KeyboardAction.PhysicalKey -> {
                if (finishCurrentWord()) return
                val down = android.view.KeyEvent(
                    android.os.SystemClock.uptimeMillis(),
                    android.os.SystemClock.uptimeMillis(),
                    android.view.KeyEvent.ACTION_DOWN,
                    action.keyCode,
                    0,
                    action.metaState
                )
                val up = android.view.KeyEvent(
                    android.os.SystemClock.uptimeMillis(),
                    android.os.SystemClock.uptimeMillis(),
                    android.view.KeyEvent.ACTION_UP,
                    action.keyCode,
                    0,
                    action.metaState
                )
                connection.sendKeyEvent(down)
                connection.sendKeyEvent(up)
            }
        }
    }

    private fun copySelection(connection: android.view.inputmethod.InputConnection) {
        clipboardPickerOpen = false
        connection.performContextMenuAction(android.R.id.copy)
        updateSuggestions()
    }

    private fun handleTypedText(text: String) {
        val connection = currentInputConnection ?: return

        // A single hardware/input action can contain several characters.
        // Defer suggestion generation until the complete action has been applied,
        // rather than running the typing engine once for every character.
        deferSuggestionUpdates = true
        try {
            text.forEach { char ->
                when {
                    isWordChar(char) || (char == '\'' && composingWord.isNotEmpty()) || (char == ';' && composingWord.isEmpty()) -> {
                        composingWord += char
                        connection.setComposingText(composingWord, 1)
                        syncComposingRange(connection)
                        updateSuggestions()
                    }
                    char.isDigit() -> {
                        if (!finishCurrentWord()) connection.commitText(char.toString(), 1)
                    }
                    else -> {
                        // The boundary triggers the macro. Do not then replace the
                        // newly selected document with that same space/newline.
                        if (finishCurrentWord()) {
                            updateSuggestions()
                            return@forEach
                        }
                        connection.commitText(char.toString(), 1)
                        if (char.isWhitespace()) previousWords = (previousWords + " " + lastCommittedWord)
                            .trim().split(Regex("\\s+")).takeLast(2).joinToString(" ")
                        updateSuggestions()
                    }
                }
            }
        } finally {
            deferSuggestionUpdates = false
            if (suggestionsDirty) {
                suggestionsDirty = false
                updateSuggestions()
            }
        }
    }

    private var lastCommittedWord = ""

    private fun runProductivityMacro(
        connection: android.view.inputmethod.InputConnection,
        macro: ProductivityMacro
    ): Boolean {
        var selectedAll = false
        macro.steps.forEach { step ->
            when (step.action) {
                "TEXT" -> if (step.value.isNotEmpty()) connection.commitText(
                    TextExpansionStore.expandTemplate(this, step.value), 1
                )
                "SPACE" -> connection.commitText(" ", 1)
                "TAB" -> connection.commitText("\t", 1)
                "ENTER" -> connection.commitText("\n", 1)
                "BACKSPACE" -> connection.deleteSurroundingText(1, 0)
                "CURSOR_LEFT" -> sendProductivityKey(connection, android.view.KeyEvent.KEYCODE_DPAD_LEFT)
                "CURSOR_RIGHT" -> sendProductivityKey(connection, android.view.KeyEvent.KEYCODE_DPAD_RIGHT)
                "SELECT_ALL" -> {
                    connection.performContextMenuAction(android.R.id.selectAll)
                    selectedAll = true
                }
                "COPY" -> connection.performContextMenuAction(android.R.id.copy)
                "PASTE" -> if (!isSensitiveEditor()) connection.performContextMenuAction(android.R.id.paste)
            }
        }
        connection.finishComposingText()
        updateSuggestions()
        return selectedAll
    }

    private fun runProductivityAction(
        connection: android.view.inputmethod.InputConnection,
        action: String,
        value: String
    ): Boolean {
        when (action) {
            "TEXT" -> connection.commitText(TextExpansionStore.expandTemplate(this, value), 1)
            "SPACE" -> connection.commitText(" ", 1)
            "TAB" -> connection.commitText("\t", 1)
            "ENTER" -> connection.commitText("\n", 1)
            "BACKSPACE" -> connection.deleteSurroundingText(1, 0)
            "CURSOR_LEFT" -> sendProductivityKey(connection, android.view.KeyEvent.KEYCODE_DPAD_LEFT)
            "CURSOR_RIGHT" -> sendProductivityKey(connection, android.view.KeyEvent.KEYCODE_DPAD_RIGHT)
            "SELECT_ALL" -> {
                connection.performContextMenuAction(android.R.id.selectAll)
                return true
            }
            "COPY" -> connection.performContextMenuAction(android.R.id.copy)
            "PASTE" -> connection.performContextMenuAction(android.R.id.paste)
            "INSERT_DATE" -> connection.commitText(java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault()).format(java.util.Date()), 1)
            "INSERT_TIME" -> connection.commitText(java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault()).format(java.util.Date()), 1)
            "UPPERCASE", "LOWERCASE", "TITLE_CASE", "WRAP_QUOTES", "WRAP_PARENS" -> {
                val selected = runCatching { connection.getSelectedText(0)?.toString() }.getOrNull()
                if (!selected.isNullOrEmpty()) {
                    val transformed = when (action) {
                        "UPPERCASE" -> selected.uppercase()
                        "LOWERCASE" -> selected.lowercase()
                        "TITLE_CASE" -> selected.split(Regex("(\\s+)")).joinToString("") { part ->
                            if (part.isBlank()) part else part.replaceFirstChar { it.uppercase() }
                        }
                        "WRAP_QUOTES" -> "\"$selected\""
                        else -> "($selected)"
                    }
                    connection.commitText(transformed, 1)
                }
            }
        }
        connection.finishComposingText()
        updateSuggestions()
        return false
    }

    private fun sendProductivityKey(
        connection: android.view.inputmethod.InputConnection,
        keyCode: Int
    ) {
        val now = android.os.SystemClock.uptimeMillis()
        connection.sendKeyEvent(android.view.KeyEvent(now, now, android.view.KeyEvent.ACTION_DOWN, keyCode, 0))
        connection.sendKeyEvent(android.view.KeyEvent(android.os.SystemClock.uptimeMillis(), android.os.SystemClock.uptimeMillis(), android.view.KeyEvent.ACTION_UP, keyCode, 0))
    }

    private fun finishCurrentWord(): Boolean {
        val connection = currentInputConnection ?: return false
        var selectedAll = false
        if (composingWord.isNotEmpty()) {
            val original = composingWord
            val sensitive = isSensitiveEditor()
            val profile = ProductivityStore.profileFor(this, currentInputEditorInfo?.packageName)
            val productivityAllowed = !sensitive
            val snippet = if (productivityAllowed && (profile?.snippetsEnabled ?: true))
                ProductivityStore.findSnippet(this, original) else null
            val macro = if (productivityAllowed && (profile?.macrosEnabled ?: true))
                ProductivityStore.findMacro(this, original) else null
            val customAction = if (productivityAllowed) ProductivityStore.findAction(this, original) else null
            val expansion = if (productivityAllowed && (profile?.snippetsEnabled ?: true))
                TextExpansionStore.find(this, original) else null
            if (snippet != null || macro != null || customAction != null || expansion != null) {
                connection.commitText("", 1)
                composingWord = ""
                composingStart = -1
                composingEnd = -1
                undoOriginal = null
                undoCorrected = null
                if (snippet != null) {
                    val expandedText = TextExpansionStore.expandTemplate(this, snippet.template)
                    connection.commitText(expandedText, 1)
                    lastCommittedWord = expandedText
                } else if (macro != null) {
                    selectedAll = runProductivityMacro(connection, macro)
                } else if (customAction != null) {
                    selectedAll = runProductivityAction(connection, customAction.action, customAction.value)
                } else if (expansion != null) when (expansion.action) {
                    ExpansionAction.TEXT -> {
                        val expandedText = TextExpansionStore.expandTemplate(this, expansion.replacement)
                        connection.commitText(expandedText, 1)
                        lastCommittedWord = expandedText
                    }
                    ExpansionAction.SELECT_ALL -> {
                        connection.performContextMenuAction(android.R.id.selectAll)
                        selectedAll = true
                    }
                    ExpansionAction.COPY -> copySelection(connection)
                    ExpansionAction.PASTE -> connection.performContextMenuAction(android.R.id.paste)
                    ExpansionAction.TAB -> connection.commitText("\t", 1)
                }
            } else {
                lastCommittedWord = if (sensitive || original.startsWith(";") ||
                    !(profile?.autocorrectEnabled ?: true)) original
                    else SmartTypingEngine.autocorrect(this, original)
                connection.commitText(lastCommittedWord, 1)
                if (!sensitive) {
                    SmartTypingEngine.recordWord(this, lastCommittedWord, previousWords)
                    TypingInsights.recordWord(this, lastCommittedWord != original)
                }
                if (!sensitive && lastCommittedWord != original) {
                    undoOriginal = original
                    undoCorrected = lastCommittedWord
                } else {
                    undoOriginal = null
                    undoCorrected = null
                }
                composingWord = ""
                composingStart = -1
                composingEnd = -1
            }
        }
        connection.finishComposingText()
        composingStart = -1
        composingEnd = -1
        updateSuggestions()
        return selectedAll
    }

    private fun applySuggestion(word: String) {
        if (isSensitiveEditor()) return
        val connection = currentInputConnection ?: return
        // Tapping an alternative swaps out the glided word.
        if (word in glideWords && removeGlide(connection)) {
            connection.commitText("$word ", 1)
            previousWords = "$previousWords $word".trim().split(' ').takeLast(2).joinToString(" ")
            updateSuggestions()
            return
        }
        glideWords = emptyList()
        if (clipboardPickerOpen) {
            connection.commitText(word, 1)
            connection.finishComposingText()
            composingWord = ""
            composingStart = -1
            composingEnd = -1
            clipboardPickerOpen = false
            updateSuggestions()
            return
        }
        if (word == "↶ Undo" && undoOriginal != null && undoCorrected != null) {
            val expected = "$undoCorrected "
            val beforeCursor = runCatching {
                connection.getTextBeforeCursor(expected.length, 0)?.toString()
            }.getOrNull()
            if (beforeCursor?.endsWith(expected) != true) {
                undoOriginal = null
                undoCorrected = null
                updateSuggestions()
                return
            }
            connection.deleteSurroundingText(expected.length, 0)
            connection.commitText("$undoOriginal ", 1)
            undoOriginal = null
            undoCorrected = null
            composingWord = ""
            composingStart = -1
            composingEnd = -1
            updateSuggestions()
            return
        }
        val isEmoji = word.any { Character.getType(it) == Character.OTHER_SYMBOL.toInt() }
        // commitText replaces the active composing region (if any), so a tapped
        // completion never gets appended to the partially typed word.
        connection.commitText("$word ", 1)
        connection.finishComposingText()
        composingWord = ""
        composingStart = -1
        composingEnd = -1
        if (isEmoji) {
            TypingInsights.recordEmoji(this)
            undoOriginal = null
            undoCorrected = null
        } else {
            lastCommittedWord = word
            SmartTypingEngine.recordWord(this, word, previousWords)
            TypingInsights.recordWord(this, false)
            previousWords = (previousWords + " " + word).trim()
                .split(Regex("\\s+")).filter { it.isNotBlank() }
                .takeLast(2).joinToString(" ")
        }
        updateSuggestions()
    }

    private var glideWords: List<String> = emptyList()

    private fun commitGlide(connection: android.view.inputmethod.InputConnection, words: List<String>) {
        if (words.isEmpty() || isSensitiveEditor()) return
        finishCurrentWord()
        val before = connection.getTextBeforeCursor(1, 0)?.lastOrNull()
        if (before != null && !before.isWhitespace()) connection.commitText(" ", 1)
        val caps = connection.getCursorCapsMode(currentInputEditorInfo?.inputType ?: 0) != 0
        glideWords = words.map { w ->
            val word = w.lowercase()
            if (caps || word == "i" || word.startsWith("i'")) word.replaceFirstChar { it.uppercase() } else word
        }
        val first = glideWords.first()
        connection.commitText("$first ", 1)
        SmartTypingEngine.recordWord(this, first, previousWords)
        previousWords = "$previousWords $first".trim().split(' ').takeLast(2).joinToString(" ")
        keyboardView?.setSuggestions(glideWords.take(3))
    }

    /** Backspace right after a glide removes the whole word. */
    private fun removeGlide(connection: android.view.inputmethod.InputConnection): Boolean {
        val inserted = (glideWords.firstOrNull() ?: return false) + " "
        if (connection.getTextBeforeCursor(inserted.length, 0)?.toString() != inserted) return false
        connection.deleteSurroundingText(inserted.length, 0)
        glideWords = emptyList()
        return true
    }

    private var deferSuggestionUpdates = false
    private var suggestionsDirty = false

    private fun updateSuggestions() {
        if (deferSuggestionUpdates) {
            suggestionsDirty = true
            return
        }
        val profile = ProductivityStore.profileFor(this, currentInputEditorInfo?.packageName)
        val items = if (isSensitiveEditor() || composingWord.startsWith(";") ||
            !(profile?.suggestionsEnabled ?: true)) mutableListOf()
            else SmartTypingEngine.suggestions(this, composingWord, previousWords).toMutableList()
        if (composingWord.isEmpty() && undoOriginal != null && undoCorrected != null) {
            items.add(0, "↶ Undo")
        }
        keyboardView?.setSuggestions(items.take(3))
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        composingWord = ""
        composingStart = -1
        composingEnd = -1
        previousWords = ""
        clipboardPickerOpen = false
        lastCommittedWord = ""
        undoOriginal = null
        undoCorrected = null
        keyboardView?.refreshKeyboard()
        keyboardView?.showMainPanel()
        keyboardView?.requestLayout()
        glideWords = emptyList()
        applyFloatingWindow()
        updateSuggestions()
    }

    private fun syncComposingRange(connection: android.view.inputmethod.InputConnection) {
        if (composingWord.isEmpty()) {
            composingStart = -1
            composingEnd = -1
            return
        }
        val extracted = runCatching {
            connection.getExtractedText(android.view.inputmethod.ExtractedTextRequest(), 0)
        }.getOrNull()
        val cursor = extracted?.selectionEnd ?: -1
        if (cursor >= composingWord.length) {
            composingEnd = cursor
            composingStart = cursor - composingWord.length
        }
    }

    override fun onUpdateSelection(
        oldSelStart: Int,
        oldSelEnd: Int,
        newSelStart: Int,
        newSelEnd: Int,
        candidatesStart: Int,
        candidatesEnd: Int
    ) {
        super.onUpdateSelection(
            oldSelStart, oldSelEnd, newSelStart, newSelEnd, candidatesStart, candidatesEnd
        )
        if (composingWord.isEmpty()) return

        val hasCandidateRange = candidatesStart >= 0 && candidatesEnd >= candidatesStart
        if (hasCandidateRange) {
            composingStart = candidatesStart
            composingEnd = candidatesEnd
        }
        val expectedEnd = composingEnd
        val compositionStillActive = composingStart >= 0 && expectedEnd >= composingStart &&
            newSelStart == newSelEnd && newSelEnd == expectedEnd
        if (!compositionStillActive) {
            composingWord = ""
            composingStart = -1
            composingEnd = -1
            undoOriginal = null
            undoCorrected = null
            currentInputConnection?.finishComposingText()
            updateSuggestions()
        }
    }

    private fun applyFloatingWindow() {
        val config = FloatingKeyboardStore.load(this)
        val win = getWindow()?.window ?: return
        val metrics = resources.displayMetrics
        val density = metrics.density
        val width = if (config.enabled) {
            (metrics.widthPixels * config.widthPercent / 100f).toInt().coerceAtLeast(1)
        } else metrics.widthPixels
        val height = (FloatingKeyboardStore.keyboardHeightDp(this, config.enabled) *
            KeyboardSizeStore.load(this).height * density).toInt().coerceAtLeast(1)
        val maxX = (metrics.widthPixels - width).coerceAtLeast(0)
        val maxY = (metrics.heightPixels - height).coerceAtLeast(0)
        val safeX = if (config.enabled) config.x.coerceIn(0, maxX) else 0
        val safeY = if (config.enabled) config.y.coerceIn(0, maxY) else 0
        if (config.enabled && (safeX != config.x || safeY != config.y)) {
            FloatingKeyboardStore.save(this, config.copy(x = safeX, y = safeY))
        }
        val params = win.attributes
        if (config.enabled) {
            params.gravity = android.view.Gravity.TOP or android.view.Gravity.START
            params.x = safeX
            params.y = safeY
            win.attributes = params
            win.setLayout(width, height)
        } else {
            params.gravity = android.view.Gravity.BOTTOM or android.view.Gravity.CENTER_HORIZONTAL
            params.x = 0
            params.y = 0
            win.attributes = params
            win.setLayout(android.view.ViewGroup.LayoutParams.MATCH_PARENT, height)
        }
        keyboardView?.setFloatingMode(config.enabled)
    }

    private fun moveFloatingWindow(dx: Float, dy: Float) {
        val config = FloatingKeyboardStore.load(this)
        if (!config.enabled) return
        val metrics = resources.displayMetrics
        val density = metrics.density
        val width = (metrics.widthPixels * config.widthPercent / 100f).toInt().coerceAtLeast(1)
        val height = (FloatingKeyboardStore.keyboardHeightDp(this, true) *
            KeyboardSizeStore.load(this).height * density).toInt().coerceAtLeast(1)
        val maxX = (metrics.widthPixels - width).coerceAtLeast(0)
        val maxY = (metrics.heightPixels - height).coerceAtLeast(0)
        val next = config.copy(
            x = (config.x + dx.toInt()).coerceIn(0, maxX),
            y = (config.y + dy.toInt()).coerceIn(0, maxY)
        )
        FloatingKeyboardStore.save(this, next)
        val win = getWindow()?.window ?: return
        val params = win.attributes
        params.gravity = android.view.Gravity.TOP or android.view.Gravity.START
        params.x = next.x
        params.y = next.y
        win.attributes = params
    }

    override fun onFinishInput() {
        finishCurrentWord()
        inputSessionActive = false
        composingWord = ""
        composingStart = -1
        composingEnd = -1
        previousWords = ""
        clipboardPickerOpen = false
        super.onFinishInput()
    }
}
