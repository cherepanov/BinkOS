package com.github.gezimos.inkos.ui.phone

import org.junit.Assert.assertEquals
import org.junit.Test

class DialerLongPressTest {

    @Test
    fun plusReplacesTrailingStar() {
        assertEquals("+", DialerLongPress.insertPlus("*"))
        assertEquals("7+", DialerLongPress.insertPlus("7*"))
    }

    @Test
    fun plusAppendsWhenNoTrailingStar() {
        assertEquals("+", DialerLongPress.insertPlus(""))
        assertEquals("12+", DialerLongPress.insertPlus("12"))
    }
}
