package com.keycraft.keyboard

import android.inputmethodservice.InputMethodService
import android.view.View
import android.view.inputmethod.EditorInfo

class KeyCraftImeService : InputMethodService() {
    private var keyboardView: KeyCraftKeyboardView? = null

    override fun onCreateInputView(): View {
        return KeyCraftKeyboardView(this) { action ->
            val connection = currentInputConnection ?: return@KeyCraftKeyboardView
            when (action) {
                is KeyboardAction.Commit -> {
                    // Character keys and directional swipes must never submit
                    // Enter/newline. Only the dedicated Enter key may do that.
                    val safeText = action.text
                        .replace("\r", "")
                        .replace("\n", "")
                        .filter { !it.isISOControl() || it == '\t' }
                    if (safeText.isNotEmpty()) connection.commitText(safeText, 1)
                }
                KeyboardAction.Backspace -> {
                    val selected = connection.getSelectedText(0)
                    if (!selected.isNullOrEmpty()) connection.commitText("", 1)
                    else connection.deleteSurroundingText(1, 0)
                }
                KeyboardAction.Enter -> connection.commitText("\n", 1)
                KeyboardAction.SwitchLayout -> LayoutStore.activateNext(this)
                KeyboardAction.Tab -> connection.commitText("\t", 1)
                KeyboardAction.SelectAll -> connection.performContextMenuAction(android.R.id.selectAll)
                KeyboardAction.Copy -> connection.performContextMenuAction(android.R.id.copy)
                KeyboardAction.Paste -> connection.performContextMenuAction(android.R.id.paste)
            }
        }.also { keyboardView = it }
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        keyboardView?.refreshKeyboard()
    }
}
