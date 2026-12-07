package com.github.gezimos.inkos.ui.phone

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PhoneContactsLoaderTest {

    @Test
    fun seedOnPrependsTestContacts() {
        val system = listOf(PhoneContact("1", "Real", listOf("111")))
        val merged = PhoneContactsLoader.mergeWithTestSeeds(system, seedEnabled = true)
        assertEquals(TestContacts.all.size + 1, merged.size)
        assertEquals(TestContacts.all.first().id, merged.first().id)
        assertEquals("1", merged.last().id)
    }

    @Test
    fun seedOffLeavesSystemOnly() {
        val system = listOf(PhoneContact("1", "Real", listOf("111")))
        assertEquals(system, PhoneContactsLoader.mergeWithTestSeeds(system, seedEnabled = false))
    }

    @Test
    fun seedOnWorksWithEmptySystem() {
        val merged = PhoneContactsLoader.mergeWithTestSeeds(emptyList(), seedEnabled = true)
        assertEquals(TestContacts.all, merged)
        assertTrue(merged.all { it.numbers.isNotEmpty() })
    }
}
