package com.jabulile.zaka.ui.cards

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GuessStoreTest {
    private val mine = listOf("6005559999990" to "Dis-Chem", "9771234567003" to "Clicks")

    @Test
    fun `same length and first six digits as a saved card`() {
        assertEquals("Dis-Chem", guessStore("6005551234984", mine))
    }

    @Test
    fun `no guess without a match, for short numbers, or for letters`() {
        assertNull(guessStore("1234561234567", mine))
        assertNull(guessStore("600555", mine))
        assertNull(guessStore("600555ABCDEFG", mine))
        assertNull(guessStore("60055512349", mine)) // shorter than the saved one
    }

    @Test
    fun `a card already saved is recognised as itself`() {
        assertEquals("Dis-Chem", guessStore("6005559999990", mine))
    }
}

class StoreChipMatchTest {
    @Test
    fun `a name that starts with the store lights its chip`() {
        org.junit.Assert.assertTrue("Dis-Chem Benefit".isStore("Dis-Chem"))
        org.junit.Assert.assertTrue(" clicks ".isStore("Clicks"))
        org.junit.Assert.assertFalse("Clicksy".isStore("Clicks"))
        org.junit.Assert.assertFalse("My Clicks".isStore("Clicks"))
    }
}
