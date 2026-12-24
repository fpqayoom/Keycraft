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
                is KeyboardAction.Commit -> connection.commitText(action.text, 1)
                KeyboardAction.Backspace -> {
                    val selected = connection.getSelectedText(0)
                    if (!selected.isNullOrEmpty()) connection.commitText("", 1)
                    else connection.deleteSurroundingText(1, 0)
                }
                KeyboardAction.Enter -> connection.commitText("\n", 1)
                KeyboardAction.SwitchLayout -> LayoutStore.activateNext(this)
            }
        }.also { keyboardView = it }
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        keyboardView?.refreshKeyboard()
    }
}
