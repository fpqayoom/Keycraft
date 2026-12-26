package com.keycraft.keyboard

import android.inputmethodservice.InputMethodService
import android.view.View
import android.view.inputmethod.EditorInfo
import android.content.ClipboardManager

class KeyCraftImeService : InputMethodService() {
    private var keyboardView: KeyCraftKeyboardView? = null
    private var composingWord = ""
    private var previousWords = ""
    private var undoOriginal: String? = null
    private var undoCorrected: String? = null
    private var clipboardPickerOpen = false
    private var clipboardManager: ClipboardManager? = null
    private var pendingDirectClipboardText: String? = null
    // A keyboard Copy command must never be interpreted as a request to paste.
    private var suppressNextClipboardAutoPaste = false
    private val clipboardListener = ClipboardManager.OnPrimaryClipChangedListener { captureClipboardText() }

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
        if (isSensitiveEditor()) return
        val clip = clipboardManager?.primaryClip ?: return
        if (clip.itemCount <= 0) return
        val text = runCatching { clip.getItemAt(0).coerceToText(this)?.toString() }.getOrNull() ?: return
        ClipboardHistoryStore.add(this, text)

        if (ClipboardHistoryStore.pasteMode(this) == ClipboardPasteMode.DIRECT_INPUT) {
            // A clipboard update closes any previously opened clipboard picker.
            // Clipboard entries must not remain in the typing suggestion strip.
            clipboardPickerOpen = false
            val suppressPaste = suppressNextClipboardAutoPaste
            suppressNextClipboardAutoPaste = false
            val connection = currentInputConnection
            if (suppressPaste) {
                pendingDirectClipboardText = null
            } else if (connection != null) {
                commitClipboardTextIfNeeded(connection, text)
                pendingDirectClipboardText = null
            } else {
                pendingDirectClipboardText = text
            }
            updateSuggestions()
        }
    }

    private fun commitClipboardTextIfNeeded(
        connection: android.view.inputmethod.InputConnection,
        text: String
    ) {
        // Copying selected text in the current field leaves that text immediately
        // before the cursor (or still selected). Do not insert it a second time.
        val selected = connection.getSelectedText(0)?.toString()
        val before = connection.getTextBeforeCursor(text.length, 0)?.toString().orEmpty()
        if (selected == text || before.endsWith(text)) return

        connection.commitText(text, 1)
        connection.finishComposingText()
        composingWord = ""
    }

    override fun onDestroy() {
        clipboardManager?.removePrimaryClipChangedListener(clipboardListener)
        clipboardManager = null
        super.onDestroy()
    }

    override fun onCreateInputView(): View {
        return KeyCraftKeyboardView(this, { action -> handleAction(action) }, { word ->
            applySuggestion(word)
        }, { dx, dy -> moveFloatingWindow(dx, dy) }).also { keyboardView = it }
    }

    private fun handleAction(action: KeyboardAction) {
        val connection = currentInputConnection ?: return
        when (action) {
            is KeyboardAction.Commit -> handleTypedText(action.text)
            KeyboardAction.OpenClipboard -> {
                clipboardPickerOpen = true
                keyboardView?.setSuggestions(ClipboardHistoryStore.items(this).take(3).map { it.text })
            }
            is KeyboardAction.GlideCandidates -> {
                keyboardView?.setSuggestions(action.words.take(3))
            }
            KeyboardAction.Backspace -> {
                if (composingWord.isNotEmpty()) {
                    composingWord = composingWord.dropLast(1)
                    if (composingWord.isEmpty()) connection.finishComposingText()
                    else connection.setComposingText(composingWord, 1)
                    updateSuggestions()
                } else {
                    val selected = connection.getSelectedText(0)
                    if (!selected.isNullOrEmpty()) connection.commitText("", 1)
                    else connection.deleteSurroundingText(1, 0)
                }
            }
            KeyboardAction.Enter -> {
                finishCurrentWord()
                connection.commitText("\n", 1)
            }
            KeyboardAction.SwitchLayout -> LayoutStore.activateNext(this)
            KeyboardAction.Tab -> {
                finishCurrentWord()
                connection.commitText("\t", 1)
            }
            KeyboardAction.SelectAll -> connection.performContextMenuAction(android.R.id.selectAll)
            KeyboardAction.Copy -> {
                // The copy action itself must never trigger Direct Input.
                suppressNextClipboardAutoPaste = true
                clipboardPickerOpen = false
                connection.performContextMenuAction(android.R.id.copy)
                updateSuggestions()
            }
            KeyboardAction.Paste -> {
                finishCurrentWord()
                connection.performContextMenuAction(android.R.id.paste)
            }
        }
    }

    private fun handleTypedText(text: String) {
        val connection = currentInputConnection ?: return
        text.forEach { char ->
            when {
                char.isLetter() || (char == '\'' && composingWord.isNotEmpty()) -> {
                    composingWord += char
                    connection.setComposingText(composingWord, 1)
                    updateSuggestions()
                }
                char.isDigit() -> {
                    finishCurrentWord()
                    connection.commitText(char.toString(), 1)
                }
                else -> {
                    finishCurrentWord()
                    connection.commitText(char.toString(), 1)
                    if (char.isWhitespace()) previousWords = (previousWords + " " + lastCommittedWord)
                        .trim().split(Regex("\\s+")).takeLast(2).joinToString(" ")
                    updateSuggestions()
                }
            }
        }
    }

    private var lastCommittedWord = ""

    private fun finishCurrentWord() {
        val connection = currentInputConnection ?: return
        if (composingWord.isNotEmpty()) {
            val original = composingWord
            lastCommittedWord = SmartTypingEngine.autocorrect(this, original)
            connection.commitText(lastCommittedWord, 1)
            SmartTypingEngine.recordWord(this, lastCommittedWord, previousWords)
            TypingInsights.recordWord(this, lastCommittedWord != original)
            if (lastCommittedWord != original) {
                undoOriginal = original
                undoCorrected = lastCommittedWord
            } else {
                undoOriginal = null
                undoCorrected = null
            }
            composingWord = ""
        }
        connection.finishComposingText()
        updateSuggestions()
    }

    private fun applySuggestion(word: String) {
        val connection = currentInputConnection ?: return
        if (clipboardPickerOpen) {
            connection.commitText(word, 1)
            connection.finishComposingText()
            composingWord = ""
            clipboardPickerOpen = false
            updateSuggestions()
            return
        }
        if (word == "↶ Undo" && undoOriginal != null && undoCorrected != null) {
            connection.deleteSurroundingText(undoCorrected!!.length + 1, 0)
            connection.commitText("$undoOriginal ", 1)
            undoOriginal = null
            undoCorrected = null
            composingWord = ""
            updateSuggestions()
            return
        }
        val isEmoji = word.any { Character.getType(it) == Character.OTHER_SYMBOL.toInt() }
        // commitText replaces the active composing region (if any), so a tapped
        // completion never gets appended to the partially typed word.
        connection.commitText("$word ", 1)
        connection.finishComposingText()
        composingWord = ""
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

    private fun updateSuggestions() {
        val items = SmartTypingEngine.suggestions(this, composingWord, previousWords).toMutableList()
        if (composingWord.isEmpty() && undoOriginal != null && undoCorrected != null) {
            items.add(0, "↶ Undo")
        }
        keyboardView?.setSuggestions(items.take(3))
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        composingWord = ""
        previousWords = ""
        clipboardPickerOpen = false
        lastCommittedWord = ""
        undoOriginal = null
        undoCorrected = null
        keyboardView?.refreshKeyboard()
        applyFloatingWindow()
        updateSuggestions()
        if (ClipboardHistoryStore.pasteMode(this) == ClipboardPasteMode.DIRECT_INPUT) {
            pendingDirectClipboardText?.let { text ->
                currentInputConnection?.let { connection ->
                    commitClipboardTextIfNeeded(connection, text)
                }
                pendingDirectClipboardText = null
            }
        }
    }


    private fun applyFloatingWindow() {
        val config = FloatingKeyboardStore.load(this)
        val dialog = getWindow()
        val win = dialog?.window ?: return
        val density = resources.displayMetrics.density
        val metrics = resources.displayMetrics
        val width = if (config.enabled) {
            (metrics.widthPixels * config.widthPercent / 100f).toInt()
        } else metrics.widthPixels
        val height = (if (config.enabled) 310f * config.heightPercent / 100f else 270f) * density
        val params = win.attributes
        if (config.enabled) {
            params.gravity = android.view.Gravity.TOP or android.view.Gravity.START
            params.x = config.x
            params.y = config.y
            win.attributes = params
            win.setLayout(width, height.toInt())
        } else {
            params.gravity = android.view.Gravity.BOTTOM or android.view.Gravity.CENTER_HORIZONTAL
            params.x = 0
            params.y = 0
            win.attributes = params
            win.setLayout(android.view.ViewGroup.LayoutParams.MATCH_PARENT, height.toInt())
        }
        keyboardView?.setFloatingMode(config.enabled)
    }

    private fun moveFloatingWindow(dx: Float, dy: Float) {
        val config = FloatingKeyboardStore.load(this)
        if (!config.enabled) return
        val density = resources.displayMetrics.density
        val maxX = (resources.displayMetrics.widthPixels -
            resources.displayMetrics.widthPixels * config.widthPercent / 100f).toInt().coerceAtLeast(0)
        val maxY = (resources.displayMetrics.heightPixels - 310f * config.heightPercent / 100f * density).toInt().coerceAtLeast(0)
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
        super.onFinishInput()
    }
}
