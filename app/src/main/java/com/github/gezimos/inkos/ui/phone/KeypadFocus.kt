package com.github.gezimos.inkos.ui.phone

/**
 * 3×4 dial-pad focus math. Pure so unit tests can pin neighbor/wrap behavior.
 * Layout matches Ink Phone: rows "123", "456", "789", "*0#".
 */
object KeypadFocus {
    val KEYS: List<Char> = listOf(
        '1', '2', '3',
        '4', '5', '6',
        '7', '8', '9',
        '*', '0', '#',
    )
    const val COLS = 3
    const val ROWS = 4
    /** Center key — initial focus so the first DOWN is not required. */
    const val DEFAULT_INDEX = 4 // '5'

    fun indexOf(key: Char): Int = KEYS.indexOf(key)

    fun keyAt(index: Int): Char = KEYS[index.coerceIn(0, KEYS.lastIndex)]

    fun neighbor(index: Int, dx: Int, dy: Int): Int {
        val col = index % COLS
        val row = index / COLS
        val nextCol = ((col + dx) % COLS + COLS) % COLS
        val nextRow = ((row + dy) % ROWS + ROWS) % ROWS
        return nextRow * COLS + nextCol
    }

    fun moveLeft(index: Int): Int = neighbor(index, -1, 0)
    fun moveRight(index: Int): Int = neighbor(index, 1, 0)
    fun moveUp(index: Int): Int = neighbor(index, 0, -1)
    fun moveDown(index: Int): Int = neighbor(index, 0, 1)

    fun isDigitKey(keyCode: Int): Char? = when (keyCode) {
        android.view.KeyEvent.KEYCODE_0, android.view.KeyEvent.KEYCODE_NUMPAD_0 -> '0'
        android.view.KeyEvent.KEYCODE_1, android.view.KeyEvent.KEYCODE_NUMPAD_1 -> '1'
        android.view.KeyEvent.KEYCODE_2, android.view.KeyEvent.KEYCODE_NUMPAD_2 -> '2'
        android.view.KeyEvent.KEYCODE_3, android.view.KeyEvent.KEYCODE_NUMPAD_3 -> '3'
        android.view.KeyEvent.KEYCODE_4, android.view.KeyEvent.KEYCODE_NUMPAD_4 -> '4'
        android.view.KeyEvent.KEYCODE_5, android.view.KeyEvent.KEYCODE_NUMPAD_5 -> '5'
        android.view.KeyEvent.KEYCODE_6, android.view.KeyEvent.KEYCODE_NUMPAD_6 -> '6'
        android.view.KeyEvent.KEYCODE_7, android.view.KeyEvent.KEYCODE_NUMPAD_7 -> '7'
        android.view.KeyEvent.KEYCODE_8, android.view.KeyEvent.KEYCODE_NUMPAD_8 -> '8'
        android.view.KeyEvent.KEYCODE_9, android.view.KeyEvent.KEYCODE_NUMPAD_9 -> '9'
        android.view.KeyEvent.KEYCODE_STAR, android.view.KeyEvent.KEYCODE_NUMPAD_MULTIPLY -> '*'
        android.view.KeyEvent.KEYCODE_POUND -> '#'
        else -> null
    }
}
