package com.github.gezimos.inkos.ui.phone

import org.junit.Assert.assertEquals
import org.junit.Test

class KeypadFocusTest {

    @Test
    fun defaultIndexIsFive() {
        assertEquals('5', KeypadFocus.keyAt(KeypadFocus.DEFAULT_INDEX))
    }

    @Test
    fun wrapsHorizontallyWithinRow() {
        // '1' left → '3'
        assertEquals(KeypadFocus.indexOf('3'), KeypadFocus.moveLeft(KeypadFocus.indexOf('1')))
        // '3' right → '1'
        assertEquals(KeypadFocus.indexOf('1'), KeypadFocus.moveRight(KeypadFocus.indexOf('3')))
        // '0' right → '#' (row is * 0 #)
        assertEquals(KeypadFocus.indexOf('#'), KeypadFocus.moveRight(KeypadFocus.indexOf('0')))
        // '#' right wraps → '*'
        assertEquals(KeypadFocus.indexOf('*'), KeypadFocus.moveRight(KeypadFocus.indexOf('#')))
    }

    @Test
    fun wrapsVerticallyWithinColumn() {
        // '2' up wraps to '0'
        assertEquals(KeypadFocus.indexOf('0'), KeypadFocus.moveUp(KeypadFocus.indexOf('2')))
        // '0' down wraps to '2'
        assertEquals(KeypadFocus.indexOf('2'), KeypadFocus.moveDown(KeypadFocus.indexOf('0')))
        // '5' down → '8'
        assertEquals(KeypadFocus.indexOf('8'), KeypadFocus.moveDown(KeypadFocus.indexOf('5')))
    }

    @Test
    fun digitKeyCodesMap() {
        assertEquals('5', KeypadFocus.isDigitKey(android.view.KeyEvent.KEYCODE_5))
        assertEquals('*', KeypadFocus.isDigitKey(android.view.KeyEvent.KEYCODE_STAR))
        assertEquals('#', KeypadFocus.isDigitKey(android.view.KeyEvent.KEYCODE_POUND))
        assertEquals(null, KeypadFocus.isDigitKey(android.view.KeyEvent.KEYCODE_A))
    }
}
