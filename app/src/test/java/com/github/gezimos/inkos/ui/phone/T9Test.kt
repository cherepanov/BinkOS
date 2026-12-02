package com.github.gezimos.inkos.ui.phone

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class T9Test {

    private val alice = PhoneContact("1", "Alice Smith", listOf("+15551212"))
    private val bob = PhoneContact("2", "Bob Jones", listOf("5559999"))
    private val ivan = PhoneContact("3", "Иван Петров", listOf("79001234567"))

    @Test
    fun suggestByNumberDigits() {
        val hits = T9.suggest("555", listOf(alice, bob))
        assertEquals(listOf(alice, bob).map { it.id }.toSet(), hits.map { it.contact.id }.toSet())
    }

    @Test
    fun suggestByNameT9() {
        // A=2 L=5 I=4 C=2 E=3 → "25423"
        val hits = T9.suggest("254", listOf(alice, bob))
        assertEquals(1, hits.size)
        assertEquals("Alice Smith", hits[0].contact.displayName)
    }

    @Test
    fun encodeMapsCyrillic() {
        assertEquals("4", T9.encode("иван").take(1)) // и → key 4
        assertEquals("4", T9.encode("ivan").take(1)) // i → key 4
    }

    @Test
    fun emptyQueryYieldsNothing() {
        assertTrue(T9.suggest("", listOf(alice)).isEmpty())
        assertTrue(T9.suggest("*#", listOf(alice)).isEmpty())
    }

    @Test
    fun keypadLabelLatinOnly() {
        val label = T9.keypadLabel('2', showsCyrillic = false)
        assertEquals("ABC", label)
    }
}
