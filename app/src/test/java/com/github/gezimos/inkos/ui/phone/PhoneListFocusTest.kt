package com.github.gezimos.inkos.ui.phone

import android.view.KeyEvent
import org.junit.Assert.assertEquals
import org.junit.Test

class PhoneListFocusTest {

    @Test
    fun emptyListOnlyExitsUp() {
        assertEquals(PhoneListFocus.Result.ExitUp, PhoneListFocus.onKey(KeyEvent.KEYCODE_DPAD_UP, 0, 0))
        assertEquals(PhoneListFocus.Result.Ignored, PhoneListFocus.onKey(KeyEvent.KEYCODE_DPAD_DOWN, 0, 0))
        assertEquals(PhoneListFocus.Result.Ignored, PhoneListFocus.onKey(KeyEvent.KEYCODE_DPAD_CENTER, 0, 0))
    }

    @Test
    fun downMovesUntilEnd() {
        assertEquals(PhoneListFocus.Result.Index(1), PhoneListFocus.onKey(KeyEvent.KEYCODE_DPAD_DOWN, 0, 3))
        assertEquals(PhoneListFocus.Result.Index(2), PhoneListFocus.onKey(KeyEvent.KEYCODE_DPAD_DOWN, 2, 3))
    }

    @Test
    fun upExitsFromFirstRowOtherwiseMoves() {
        assertEquals(PhoneListFocus.Result.ExitUp, PhoneListFocus.onKey(KeyEvent.KEYCODE_DPAD_UP, 0, 3))
        assertEquals(PhoneListFocus.Result.Index(0), PhoneListFocus.onKey(KeyEvent.KEYCODE_DPAD_UP, 1, 3))
    }

    @Test
    fun centerEnterCallActivate() {
        assertEquals(PhoneListFocus.Result.Activate, PhoneListFocus.onKey(KeyEvent.KEYCODE_DPAD_CENTER, 1, 3))
        assertEquals(PhoneListFocus.Result.Activate, PhoneListFocus.onKey(KeyEvent.KEYCODE_ENTER, 1, 3))
        assertEquals(PhoneListFocus.Result.Activate, PhoneListFocus.onKey(KeyEvent.KEYCODE_CALL, 1, 3))
    }

    @Test
    fun scrollOnlyWhenIndexLeavesFullyVisibleWindow() {
        assertEquals(false, PhoneListFocus.shouldScrollToIndex(1, firstFullyVisible = 0, lastFullyVisible = 4))
        assertEquals(false, PhoneListFocus.shouldScrollToIndex(0, firstFullyVisible = 0, lastFullyVisible = 4))
        assertEquals(true, PhoneListFocus.shouldScrollToIndex(5, firstFullyVisible = 0, lastFullyVisible = 4))
        assertEquals(true, PhoneListFocus.shouldScrollToIndex(0, firstFullyVisible = 2, lastFullyVisible = 6))
        assertEquals(true, PhoneListFocus.shouldScrollToIndex(0, firstFullyVisible = -1, lastFullyVisible = -1))
    }
}
