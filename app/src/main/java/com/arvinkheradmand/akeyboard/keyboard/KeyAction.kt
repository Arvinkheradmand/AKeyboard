package com.arvinkheradmand.akeyboard.keyboard

sealed class KeyAction {
    data class Text(val value: String) : KeyAction()
    data class EmojiInsert(val value: String) : KeyAction()
    object Delete : KeyAction()
    object Enter : KeyAction()
    object Shift : KeyAction()
    object Language : KeyAction()
    object Symbols : KeyAction()
    object Letters : KeyAction()
    object Emoji : KeyAction()
    object EmojiSearch : KeyAction()
    data class EmojiCategory(val index: Int) : KeyAction()
    data class EmojiPage(val delta: Int) : KeyAction()
    object Dictation : KeyAction()
    object Space : KeyAction()
}
