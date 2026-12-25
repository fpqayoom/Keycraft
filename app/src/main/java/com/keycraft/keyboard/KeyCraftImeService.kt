package com.keycraft.keyboard

import android.inputmethodservice.InputMethodService
import android.view.View
import android.view.inputmethod.EditorInfo

class KeyCraftImeService : InputMethodService() {
    private var keyboardView: KeyCraftKeyboardView? = null
    private var composingWord = ""
    private var previousWords = ""

    override fun onCreateInputView(): View {
        return KeyCraftKeyboardView(this, { action -> handleAction(action) }, { word ->
            applySuggestion(word)
        }).also { keyboardView = it }
    }

    private fun handleAction(action: KeyboardAction) {
        val connection = currentInputConnection ?: return
        when (action) {
            is KeyboardAction.Commit -> handleTypedText(action.text)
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
            KeyboardAction.Copy -> connection.performContextMenuAction(android.R.id.copy)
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
            lastCommittedWord = SmartTypingEngine.autocorrect(this, composingWord)
            connection.commitText(lastCommittedWord, 1)
            SmartTypingEngine.recordWord(this, lastCommittedWord, previousWords)
            composingWord = ""
        }
        connection.finishComposingText()
        updateSuggestions()
    }

    private fun applySuggestion(word: String) {
        val connection = currentInputConnection ?: return
        if (composingWord.isNotEmpty()) {
            connection.setComposingText(word, 1)
            connection.commitText(word, 1)
            lastCommittedWord = word
            SmartTypingEngine.recordWord(this, word, previousWords)
            composingWord = ""
        } else {
            connection.commitText("$word ", 1)
            lastCommittedWord = word
            SmartTypingEngine.recordWord(this, word, previousWords)
        }
        previousWords = (previousWords + " " + word).trim().split(Regex("\\s+"))
            .takeLast(2).joinToString(" ")
        updateSuggestions()
    }

    private fun updateSuggestions() {
        keyboardView?.setSuggestions(
            SmartTypingEngine.suggestions(this, composingWord, previousWords)
        )
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        composingWord = ""
        previousWords = ""
        lastCommittedWord = ""
        keyboardView?.refreshKeyboard()
        updateSuggestions()
    }

    override fun onFinishInput() {
        finishCurrentWord()
        super.onFinishInput()
    }
}
