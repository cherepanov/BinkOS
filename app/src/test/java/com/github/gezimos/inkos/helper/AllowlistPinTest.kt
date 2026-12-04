package com.github.gezimos.inkos.helper

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AllowlistPinTest {

    @Test
    fun validFormat() {
        assertTrue(AllowlistPin.isValidFormat("1234"))
        assertTrue(AllowlistPin.isValidFormat("12345678"))
        assertFalse(AllowlistPin.isValidFormat("123"))
        assertFalse(AllowlistPin.isValidFormat("123456789"))
        assertFalse(AllowlistPin.isValidFormat("12ab"))
    }

    @Test
    fun hashRoundTrip() {
        val salt = AllowlistPin.newSalt()
        val hash = AllowlistPin.hash("4242", salt)
        assertTrue(AllowlistPin.matches("4242", salt, hash))
        assertFalse(AllowlistPin.matches("4243", salt, hash))
        assertEquals(64, hash.length)
    }
}
